package com.qiaeru.couplecards.sync

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.qiaeru.couplecards.state.Partner
import com.qiaeru.couplecards.state.PlayerStateRepository
import java.io.IOException
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class SyncStatus {
  /** The phone has no Bluetooth. */
  UNAVAILABLE,

  /** Android has not been asked for the permission, or refused it. */
  NOT_ALLOWED,
  BLUETOOTH_OFF,
  NO_PARTNER,

  /** Paired once, but Android has forgotten the partner's phone since. */
  UNPAIRED,

  /** Until the partner opens the app nearby. */
  WAITING,
  CONNECTED
}

/** A phone that asks to sync with this one. Its state stays unread until [answer] is true. */
class SyncRequest(val name: String, internal val answer: CompletableDeferred<Boolean> = CompletableDeferred())

/**
 * Keeps this phone and the partner's alike over Bluetooth, while the app is on
 * screen on both. Each phone listens and calls the other in turn, so it does
 * not matter who opens the app first. The phones must be paired in the
 * settings of Android, which also encrypts what they say.
 */
// Everything that needs the permission runs once ready is true.
@SuppressLint("MissingPermission")
class PartnerSync(private val context: Context, private val repository: PlayerStateRepository) {

  private val adapter: BluetoothAdapter? = context.getSystemService(BluetoothManager::class.java)?.adapter
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  private val foreground = MutableStateFlow(false)
  private val pageOpen = MutableStateFlow(false)
  private val allowed = MutableStateFlow(false)
  private val switchedOn = MutableStateFlow(false)
  private val paired = MutableStateFlow(emptyList<Partner>())

  /** Open connections that have brought a state. Both phones can call at once, which does no harm. */
  private val synced = MutableStateFlow(0)
  private val retry = MutableStateFlow(0)
  private val declined = mutableSetOf<String>()

  private val mutableRequest = MutableStateFlow<SyncRequest?>(null)
  val request: StateFlow<SyncRequest?> = mutableRequest

  /** The phones paired with this one that could be the partner's. */
  val candidates: StateFlow<List<Partner>> = paired

  val partner: StateFlow<Partner?> = repository.partner.stateIn(scope, SharingStarted.Eagerly, null)

  val status: StateFlow<SyncStatus> =
    combine(combine(allowed, switchedOn, ::Pair), partner, paired, synced) { (allowed, on), partner, paired, synced ->
      when {
        adapter == null -> SyncStatus.UNAVAILABLE
        !allowed -> SyncStatus.NOT_ALLOWED
        !on -> SyncStatus.BLUETOOTH_OFF
        partner == null -> SyncStatus.NO_PARTNER
        synced > 0 -> SyncStatus.CONNECTED
        paired.none { it.address == partner.address } -> SyncStatus.UNPAIRED
        else -> SyncStatus.WAITING
      }
    }.stateIn(scope, SharingStarted.Eagerly, if (adapter == null) SyncStatus.UNAVAILABLE else SyncStatus.NOT_ALLOWED)

  init {
    if (adapter != null) {
      val changes = IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED).apply {
        addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
      }
      val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refresh()
      }
      ContextCompat.registerReceiver(context, receiver, changes, ContextCompat.RECEIVER_EXPORTED)
      val ready = combine(foreground, allowed, switchedOn) { foreground, allowed, on -> foreground && allowed && on }
      scope.launch {
        // A stranger is only heard while the sync page is open.
        whileTrue(combine(ready, partner, pageOpen) { ready, partner, page -> ready && (partner != null || page) }) {
          listen(adapter)
        }
      }
      scope.launch {
        combine(ready, partner, paired) { ready, partner, paired ->
          partner?.address?.takeIf { ready && paired.any { phone -> phone.address == it } }
        }.distinctUntilChanged().collectLatest { address -> if (address != null) call(adapter.getRemoteDevice(address)) }
      }
    }
  }

  private suspend fun whileTrue(condition: Flow<Boolean>, block: suspend () -> Unit) =
    condition.distinctUntilChanged().collectLatest { if (it) block() }

  fun setForeground(visible: Boolean) {
    // The permission and the paired phones may have changed in the settings.
    if (visible) refresh()
    foreground.value = visible
  }

  fun setPageOpen(open: Boolean) {
    if (open) synchronized(declined) { declined.clear() }
    pageOpen.value = open
    if (open) tryNow()
  }

  /** Reads again what Android can change behind the app: the permission, Bluetooth and the paired phones. */
  fun refresh() {
    val adapter = adapter ?: return
    allowed.value = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
      context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
    switchedOn.value = adapter.isEnabled
    paired.value = if (allowed.value && switchedOn.value) {
      adapter.bondedDevices.orEmpty().filter { it.canRunTheApp() }.map { it.toPartner() }.sortedBy { it.name.lowercase() }
    } else {
      emptyList()
    }
  }

  /** Calls the partner again without waiting for the next try. */
  fun tryNow() = retry.update { it + 1 }

  fun choose(partner: Partner?) {
    // The former partner keeps calling: do not ask about it right after a stop.
    if (partner == null) this.partner.value?.let { synchronized(declined) { declined += it.address } }
    scope.launch { repository.setPartner(partner) }
  }

  fun answer(request: SyncRequest, accept: Boolean) {
    request.answer.complete(accept)
  }

  /** Takes calls for as long as it runs. */
  private suspend fun listen(adapter: BluetoothAdapter) = coroutineScope {
    while (true) {
      try {
        val server = withContext(Dispatchers.IO) { adapter.listenUsingRfcommWithServiceRecord("Couplecards", SERVICE) }
        closingOnCancel(server) {
          while (true) {
            val socket = withContext(Dispatchers.IO) { server.accept() }
            launch { orHangUp { receive(socket) } }
          }
        }
      } catch (_: IOException) {
        // Bluetooth is going off, or the system is out of channels.
        delay(5_000)
      }
    }
  }

  private suspend fun receive(socket: BluetoothSocket) = closingOnCancel(socket) {
    val caller = socket.remoteDevice.toPartner()
    if (caller.address == partner.value?.address || accepts(caller)) talk(socket)
  }

  /** Asks the user about a phone other than the partner's. */
  private suspend fun accepts(caller: Partner): Boolean {
    if (!pageOpen.value || synchronized(declined) { caller.address in declined }) return false
    val request = SyncRequest(caller.name)
    // One question at a time: the other phone will call again.
    if (!mutableRequest.compareAndSet(null, request)) return false
    val accepted = try {
      withTimeoutOrNull(60_000) { request.answer.await() }
    } finally {
      mutableRequest.value = null
    }
    if (accepted == true) repository.setPartner(caller)
    if (accepted == false) synchronized(declined) { declined += caller.address }
    return accepted == true
  }

  /** Calls the partner until it answers, less and less often, and again whenever the connection drops. */
  private suspend fun call(device: BluetoothDevice) {
    var wait = FIRST_WAIT_MS
    while (true) {
      val tries = retry.value
      if (synced.value == 0) {
        orHangUp {
          val socket = device.createRfcommSocketToServiceRecord(SERVICE)
          closingOnCancel(socket) {
            withContext(Dispatchers.IO) { socket.connect() }
            talk(socket) { wait = FIRST_WAIT_MS }
          }
        }
      }
      // The random part keeps two phones from always calling at the same time.
      val called = withTimeoutOrNull(wait + Random.nextLong(wait / 2)) { retry.first { it != tries } }
      wait = if (called != null) FIRST_WAIT_MS else (wait * 2).coerceAtMost(LAST_WAIT_MS)
    }
  }

  private suspend fun talk(socket: BluetoothSocket, onSynced: () -> Unit = {}) = coroutineScope {
    val address = socket.remoteDevice.address
    // Ends the conversation as soon as the user picks another phone, or none.
    val watch = launch {
      repository.partner.first { it?.address != address }
      throw IOException("No longer the partner")
    }
    var counted = false
    try {
      runSyncSession(socket.inputStream, socket.outputStream, socket, repository) {
        if (!counted) synced.update { it + 1 }
        counted = true
        onSynced()
      }
    } finally {
      watch.cancel()
      if (counted) synced.update { it - 1 }
    }
  }

  /** A phone out of reach or a permission taken back ends a call, never the app. */
  private suspend fun orHangUp(block: suspend () -> Unit) {
    try {
      block()
    } catch (_: IOException) {
    } catch (_: SecurityException) {
    }
  }

  private fun BluetoothDevice.toPartner() = Partner(address, name ?: address)

  /** Leaves out headphones, watches, cars and the like. */
  private fun BluetoothDevice.canRunTheApp() = when (bluetoothClass?.majorDeviceClass) {
    null, BluetoothClass.Device.Major.PHONE, BluetoothClass.Device.Major.COMPUTER,
    BluetoothClass.Device.Major.MISC, BluetoothClass.Device.Major.UNCATEGORIZED -> true
    else -> false
  }

  private companion object {
    /** Names this service among those of the other phone. Changing it cuts off older versions. */
    val SERVICE: UUID = UUID.fromString("7f0d0c0e-8c52-4c55-9d0a-6f5b1f7a2c31")
    const val FIRST_WAIT_MS = 5_000L
    const val LAST_WAIT_MS = 120_000L
  }
}
