package com.qiaeru.couplecards.state

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.json.Json

object PlayerStateSerializer : Serializer<PlayerState> {

  private val json = Json {
    ignoreUnknownKeys = true
    // A value written by a newer version (say, a new theme) falls back to the default.
    coerceInputValues = true
  }

  override val defaultValue: PlayerState = PlayerState()

  override suspend fun readFrom(input: InputStream): PlayerState = try {
    json.decodeFromString(PlayerState.serializer(), input.readBytes().decodeToString())
  } catch (e: IllegalArgumentException) {
    // SerializationException extends IllegalArgumentException, which kotlinx
    // also throws directly for some malformed input.
    throw CorruptionException("Cannot read player state file", e)
  }

  override suspend fun writeTo(t: PlayerState, output: OutputStream) {
    output.write(json.encodeToString(PlayerState.serializer(), t).toByteArray(Charsets.UTF_8))
  }
}
