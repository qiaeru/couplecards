package com.qiaeru.couplecards.state

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow

class PlayerStateRepository(
  private val dataStore: DataStore<PlayerState>,
  private val clock: () -> Long = System::currentTimeMillis,
  private val newId: () -> String = { java.util.UUID.randomUUID().toString() }
) {

  val state: Flow<PlayerState> = dataStore.data

  suspend fun ban(cardId: String) {
    dataStore.updateData { state ->
      if (cardId in state.bans) state else state.copy(bans = state.bans + (cardId to clock()))
    }
  }

  suspend fun unban(cardId: String) {
    dataStore.updateData { state ->
      state.copy(bans = state.bans - cardId)
    }
  }

  suspend fun addHistory(cardId: String, action: HistoryAction): HistoryEntry {
    val entry = HistoryEntry(id = newId(), cardId = cardId, action = action, drawnAt = clock())
    dataStore.updateData { state -> state.withEntry(entry) }
    return entry
  }

  /** Bans a drawn card and logs it in one write, so neither can exist without the other. */
  suspend fun banDrawn(cardId: String): HistoryEntry {
    val now = clock()
    val entry = HistoryEntry(id = newId(), cardId = cardId, action = HistoryAction.BANNED, drawnAt = now)
    dataStore.updateData { state ->
      val bans = if (cardId in state.bans) state.bans else state.bans + (cardId to now)
      state.withEntry(entry).copy(bans = bans)
    }
    return entry
  }

  /** Undoes [banDrawn]: lifts the ban and drops its history entry in one write. */
  suspend fun undoBanDrawn(cardId: String, entryId: String) {
    dataStore.updateData { state ->
      state.copy(bans = state.bans - cardId, history = state.history.filterNot { it.id == entryId })
    }
  }

  private fun PlayerState.withEntry(entry: HistoryEntry) =
    copy(history = (listOf(entry) + history).take(HISTORY_CAP))

  suspend fun updateSettings(change: (Settings) -> Settings) {
    dataStore.updateData { state -> state.copy(settings = change(state.settings)) }
  }

  suspend fun resetData() {
    dataStore.updateData { state ->
      state.copy(bans = emptyMap(), history = emptyList())
    }
  }
}
