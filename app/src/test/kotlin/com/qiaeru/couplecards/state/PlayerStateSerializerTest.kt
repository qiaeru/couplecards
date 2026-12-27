package com.qiaeru.couplecards.state

import androidx.datastore.core.CorruptionException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class PlayerStateSerializerTest {

  @Test
  fun roundTrip() = runTest {
    val state = PlayerState(
      bans = mapOf("card-a" to 1_700_000_000_000L),
      history = listOf(HistoryEntry("id-1", "card-a", HistoryAction.BANNED, 1_700_000_000_000L)),
      settings = Settings(vibrations = false, sounds = true)
    )

    val output = ByteArrayOutputStream()
    PlayerStateSerializer.writeTo(state, output)

    val restored = PlayerStateSerializer.readFrom(ByteArrayInputStream(output.toByteArray()))
    assertEquals(state, restored)
  }

  @Test
  fun defaultValueIsAnEmptyState() {
    assertEquals(PlayerState(), PlayerStateSerializer.defaultValue)
  }

  @Test
  fun unknownThemeFromANewerVersionFallsBackAndKeepsTheRest() = runTest {
    val json = """{"bans":{"card-a":1700000000000},"settings":{"theme":"sepia","sounds":false}}"""

    val restored = PlayerStateSerializer.readFrom(ByteArrayInputStream(json.toByteArray()))

    assertEquals(mapOf("card-a" to 1_700_000_000_000L), restored.bans)
    assertEquals(Settings(sounds = false, theme = ThemeMode.SYSTEM), restored.settings)
  }

  @Test
  fun stateWrittenBeforePaletteExistedReadsAsTheDefaultPalette() = runTest {
    val json = """{"bans":{"card-a":1700000000000},"settings":{"theme":"light"}}"""

    val restored = PlayerStateSerializer.readFrom(ByteArrayInputStream(json.toByteArray()))

    assertEquals(mapOf("card-a" to 1_700_000_000_000L), restored.bans)
    assertEquals(Settings(theme = ThemeMode.LIGHT), restored.settings)
  }

  @Test
  fun unknownPaletteFallsBackAndKeepsTheRest() = runTest {
    val json = """{"bans":{"card-a":1700000000000},"settings":{"palette":"neon","sounds":false}}"""

    val restored = PlayerStateSerializer.readFrom(ByteArrayInputStream(json.toByteArray()))

    assertEquals(mapOf("card-a" to 1_700_000_000_000L), restored.bans)
    assertEquals(Settings(sounds = false, palette = PaletteChoice.COUPLECARDS), restored.settings)
  }

  @Test
  fun corruptedInputThrowsCorruptionException() = runTest {
    try {
      PlayerStateSerializer.readFrom(ByteArrayInputStream("not json".toByteArray()))
      fail("Expected a CorruptionException")
    } catch (e: CorruptionException) {
      assertTrue(e.cause is SerializationException)
    }
  }
}
