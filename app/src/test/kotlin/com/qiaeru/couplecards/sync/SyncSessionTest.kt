package com.qiaeru.couplecards.sync

import androidx.datastore.core.DataStoreFactory
import com.qiaeru.couplecards.state.HistoryAction
import com.qiaeru.couplecards.state.Partner
import com.qiaeru.couplecards.state.PlayerState
import com.qiaeru.couplecards.state.PlayerStateRepository
import com.qiaeru.couplecards.state.PlayerStateSerializer
import com.qiaeru.couplecards.state.SharedState
import com.qiaeru.couplecards.state.shared
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Two phones on two ends of a local socket, which blocks and closes like a Bluetooth one. */
class SyncSessionTest {

  @get:Rule
  val temporaryFolder = TemporaryFolder()

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val sockets = ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
    val caller = Socket(server.inetAddress, server.localPort)
    caller to server.accept()
  }

  @After
  fun tearDown() {
    scope.cancel()
    sockets.first.close()
    sockets.second.close()
  }

  @Test
  fun phonesShareThePastThenEachChange() = onTwoPhones { a, b ->
    a.addHistory("before-a", HistoryAction.PLAYED)
    b.banDrawn("before-b")
    connect(a, b)

    agreeOn(a, b) { it.history.size == 2 && "before-b" in it.bans }

    a.banDrawn("live-a")
    agreeOn(a, b) { "live-a" in it.bans }
    b.unban("live-a")
    agreeOn(a, b) { "live-a" !in it.bans && it.history.size == 3 }
  }

  @Test
  fun anUndoAndAResetReachTheOtherPhone() = onTwoPhones { a, b ->
    a.setPartner(Partner("b", "B"))
    connect(a, b)
    val entry = a.banDrawn("card")
    agreeOn(a, b) { "card" in it.bans }

    a.undoBanDrawn("card", entry.id)
    agreeOn(a, b) { it.bans.isEmpty() && it.history.isEmpty() }

    b.addHistory("other", HistoryAction.SKIPPED)
    agreeOn(a, b) { it.history.size == 1 }
    a.resetData()
    agreeOn(a, b) { it.resetAt > 0 && it.history.isEmpty() }
    // Life goes on after a reset.
    b.addHistory("again", HistoryAction.PLAYED)
    agreeOn(a, b) { it.history.size == 1 }
  }

  @Test
  fun phonesStopTalkingOnceTheyAgree() = onTwoPhones { a, b ->
    val received = AtomicInteger()
    connect(a, b, onSynced = { received.incrementAndGet() })
    a.addHistory("one", HistoryAction.PLAYED)
    agreeOn(a, b) { it.history.size == 1 }

    Thread.sleep(300)
    val settled = received.get()
    Thread.sleep(300)

    assertEquals(settled, received.get())
    assertTrue("$settled messages", settled <= 6)
  }

  @Test
  fun cancellingClosesTheConnection() = onTwoPhones { a, b ->
    val session = connect(a, b)
    agreeOn(a, b) { true }

    withTimeout(5_000) { session.cancelAndJoin() }

    assertTrue(sockets.first.isClosed)
  }

  @Test
  fun aBrokenOrUnknownMessageEndsTheConnection() {
    fun read(write: DataOutputStream.() -> Unit) {
      val bytes = ByteArrayOutputStream().also { DataOutputStream(it).write() }.toByteArray()
      DataInputStream(ByteArrayInputStream(bytes)).readState()
    }
    val state = SharedState(bans = mapOf("a" to 1L))
    read { writeState(state) }
    assertThrows(IOException::class.java) { read { writeInt(99) } }
    assertThrows(IOException::class.java) { read { writeInt(1); writeInt(Int.MAX_VALUE) } }
    assertThrows(IOException::class.java) { read { writeInt(1); writeInt(-1) } }
    assertThrows(IOException::class.java) { read { writeInt(1); writeInt(3); write("{\"b".toByteArray()) } }
  }

  /** Returns the session of [a]. */
  private fun connect(a: PlayerStateRepository, b: PlayerStateRepository, onSynced: () -> Unit = {}) =
    listOf(sockets.first to a, sockets.second to b).map { (socket, phone) ->
      scope.launch {
        try {
          runSyncSession(socket.getInputStream(), socket.getOutputStream(), socket, phone, onSynced)
        } catch (_: IOException) {
        }
      }
    }.first()

  private suspend fun agreeOn(a: PlayerStateRepository, b: PlayerStateRepository, condition: (PlayerState) -> Boolean) =
    withTimeout(5_000) {
      combine(a.state, b.state, ::Pair).first { (a, b) -> condition(a) && a.shared() == b.shared() }
    }

  private fun onTwoPhones(test: suspend (PlayerStateRepository, PlayerStateRepository) -> Unit) = runBlocking {
    test(phone("a"), phone("b"))
  }

  private fun phone(name: String) = PlayerStateRepository(
    DataStoreFactory.create(PlayerStateSerializer, scope = scope) { temporaryFolder.root.resolve("$name.json") }
  )
}
