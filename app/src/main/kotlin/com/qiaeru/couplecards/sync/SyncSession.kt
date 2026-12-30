package com.qiaeru.couplecards.sync

import com.qiaeru.couplecards.state.PlayerStateRepository
import com.qiaeru.couplecards.state.SharedState
import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Keeps two phones alike for as long as they stay connected: each sends its
 * state now and after every change, and merges what it receives. Ends with an
 * [IOException] once the other phone is gone. [onSynced] comes with every state
 * received. Knows nothing of Bluetooth, so it can be tested on the JVM.
 */
internal suspend fun runSyncSession(
  input: InputStream,
  output: OutputStream,
  connection: Closeable,
  repository: PlayerStateRepository,
  onSynced: () -> Unit
) = closingOnCancel(connection) {
  coroutineScope {
    // What the other phone is known to have: it needs no copy of it.
    val theirs = AtomicReference<SharedState>()
    launch(Dispatchers.IO) {
      val out = DataOutputStream(output.buffered())
      repository.shared.collect { if (it != theirs.get()) out.writeState(it) }
    }
    val source = DataInputStream(input.buffered())
    while (true) {
      val state = withContext(Dispatchers.IO) { source.readState() }
      theirs.set(state)
      repository.merge(state)
      onSynced()
    }
  }
}

/**
 * Runs [block], and closes [connection] when it ends or is cancelled: nothing
 * else wakes a thread that waits on a socket.
 */
internal suspend fun closingOnCancel(connection: Closeable, block: suspend () -> Unit) = coroutineScope {
  // Undispatched, or a cancellation could come before it has started.
  val closer = launch(start = CoroutineStart.UNDISPATCHED) {
    try {
      awaitCancellation()
    } finally {
      try {
        connection.close()
      } catch (_: IOException) {
      }
    }
  }
  // A failure cancels the closer along with the rest.
  block()
  closer.cancel()
}

private val json = Json { ignoreUnknownKeys = true }

/** A state travels as the version of the format, its length, then its JSON. */
internal fun DataOutputStream.writeState(state: SharedState) {
  val bytes = json.encodeToString(SharedState.serializer(), state).toByteArray()
  writeInt(FORMAT)
  writeInt(bytes.size)
  write(bytes)
  flush()
}

internal fun DataInputStream.readState(): SharedState {
  if (readInt() != FORMAT) throw IOException("The other phone has another version of the app")
  val size = readInt()
  if (size !in 0..MAX_BYTES) throw IOException("Unexpected size: $size")
  val bytes = ByteArray(size).also { readFully(it) }
  return try {
    json.decodeFromString(SharedState.serializer(), bytes.decodeToString())
  } catch (e: IllegalArgumentException) {
    throw IOException("Unreadable state", e)
  }
}

private const val FORMAT = 1

/** Far above a full history (some 80 KB), and low enough not to fill the memory. */
private const val MAX_BYTES = 4 * 1024 * 1024
