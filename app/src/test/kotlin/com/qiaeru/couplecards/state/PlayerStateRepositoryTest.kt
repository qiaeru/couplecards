package com.qiaeru.couplecards.state

import androidx.datastore.core.DataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PlayerStateRepositoryTest {

  @get:Rule
  val temporaryFolder = TemporaryFolder()

  @Test
  fun banKeepsTheFirstTime() = runTest {
    var now = 1_000L
    val repository = repository(clock = { now++ })

    repository.ban("card-a")
    now = 2_000L
    repository.ban("card-a")
    repository.ban("card-b")

    val state = repository.state.first()
    assertEquals(1_000L, state.bans["card-a"])
    // The duplicate ban did not read the clock, so the second ban lands at 2_000.
    assertEquals(2_000L, state.bans["card-b"])
  }

  @Test
  fun unbanRemovesTheBan() = runTest {
    val repository = repository(clock = { 1_000L })

    repository.ban("card-a")
    repository.unban("card-a")

    assertTrue(repository.state.first().bans.isEmpty())
  }

  @Test
  fun historyIsCappedAtFiveHundred() = runTest {
    var counter = 0
    val repository = repository(newId = { "id-${++counter}" })

    repeat(505) { repository.addHistory("card-$it", HistoryAction.SKIPPED) }

    val state = repository.state.first()
    val history = state.history
    assertEquals(HISTORY_CAP, history.size)
    // What the cap drops is still remembered as drawn.
    assertEquals((0..4).map { "card-$it" }.toSet(), state.drawnBefore.keys)
    assertEquals("id-505", history.first().id)
    assertEquals("id-6", history.last().id)
  }

  @Test
  fun historyIsNewestFirst() = runTest {
    var counter = 0
    val repository = repository(newId = { "id-${++counter}" })

    repository.addHistory("card-a", HistoryAction.SKIPPED)
    repository.addHistory("card-b", HistoryAction.BANNED)

    val history = repository.state.first().history
    assertEquals(listOf("id-2", "id-1"), history.map { it.id })
    assertEquals(HistoryAction.BANNED, history.first().action)
  }

  @Test
  fun banDrawnBansAndLogsInOneWrite() = runTest {
    var counter = 0
    val repository = repository(clock = { 5_000L }, newId = { "id-${++counter}" })

    val entry = repository.banDrawn("card-a")

    val state = repository.state.first()
    assertEquals(mapOf("card-a" to 5_000L), state.bans)
    assertEquals(listOf(entry), state.history)
    assertEquals(HistoryAction.BANNED, entry.action)
  }

  @Test
  fun undoBanDrawnLiftsTheBanAndDropsOnlyItsEntry() = runTest {
    var counter = 0
    val repository = repository(newId = { "id-${++counter}" })
    repository.addHistory("card-a", HistoryAction.SKIPPED)
    val entry = repository.banDrawn("card-b")

    repository.undoBanDrawn("card-b", entry.id)

    val state = repository.state.first()
    assertTrue(state.bans.isEmpty())
    assertEquals(listOf("id-1"), state.history.map { it.id })
  }

  @Test
  fun updateSettingsStoresOneSettingAndLeavesTheOtherSettingsAlone() = runTest {
    val repository = repository()
    repository.updateSettings { it.copy(vibrations = false) }
    repository.updateSettings { it.copy(theme = ThemeMode.DARK) }

    repository.updateSettings { it.copy(palette = PaletteChoice.SUNSET) }

    val state = repository.state.first()
    assertEquals(PaletteChoice.SUNSET, state.settings.palette)
    assertFalse(state.settings.vibrations)
    assertEquals(ThemeMode.DARK, state.settings.theme)
    assertTrue(state.settings.sounds)
  }

  @Test
  fun aRestoreCountsAsLaterThanTheBanEvenIfTheClockWentBack() = runTest {
    var now = 1_000L
    val repository = repository(clock = { now })
    repository.ban("card-a")
    now = 500L

    repository.unban("card-a")

    val state = repository.state.first()
    assertTrue(state.bans.isEmpty())
    assertEquals(mapOf("card-a" to 1_001L), state.unbans)
  }

  @Test
  fun aResetReachesOnlyThePartnerItWasMadeWith() = runTest {
    val repository = repository(clock = { 1_000L })
    repository.resetData()
    assertEquals(0L, repository.state.first().resetAt)

    repository.setPartner(Partner("one", "One"))
    repository.resetData()
    assertEquals(1_000L, repository.state.first().resetAt)
    assertEquals("one", repository.state.first().partner?.address)

    repository.setPartner(Partner("two", "Two"))
    assertEquals(0L, repository.state.first().resetAt)
  }

  @Test
  fun resetDataClearsBansAndHistoryButKeepsSettings() = runTest {
    var counter = 0
    val repository = repository(newId = { "id-${++counter}" })
    repository.updateSettings { it.copy(sounds = false) }
    repository.updateSettings { it.copy(palette = PaletteChoice.LAGOON) }
    repository.ban("card-a")
    repeat(HISTORY_CAP + 1) { repository.addHistory("card-$it", HistoryAction.BANNED) }

    repository.resetData()

    val state = repository.state.first()
    assertTrue(state.bans.isEmpty())
    assertTrue(state.history.isEmpty())
    assertTrue(state.drawnBefore.isEmpty())
    assertFalse(state.settings.sounds)
    assertEquals(PaletteChoice.LAGOON, state.settings.palette)
  }

  private fun repository(
    clock: () -> Long = { 0L },
    newId: () -> String = { "id" }
  ): PlayerStateRepository {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    // The file must not exist yet: DataStore reads an existing empty file as
    // corruption instead of treating it as the default value.
    val file = temporaryFolder.root.resolve("player_state.json")
    val dataStore = DataStoreFactory.create(
      scope = scope,
      produceFile = { file },
      serializer = PlayerStateSerializer
    )
    return PlayerStateRepository(dataStore, clock = clock, newId = newId)
  }
}
