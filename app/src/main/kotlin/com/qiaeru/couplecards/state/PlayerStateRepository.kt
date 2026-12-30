package com.qiaeru.couplecards.state

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class PlayerStateRepository(
  private val dataStore: DataStore<PlayerState>,
  private val clock: () -> Long = System::currentTimeMillis,
  private val newId: () -> String = { java.util.UUID.randomUUID().toString() }
) {

  val state: Flow<PlayerState> = dataStore.data

  /** What the partner's phone gets to see, each time it changes. */
  val shared: Flow<SharedState> = dataStore.data.map { it.shared() }.distinctUntilChanged()

  val partner: Flow<Partner?> = dataStore.data.map { it.partner }.distinctUntilChanged()

  suspend fun ban(cardId: String) {
    dataStore.updateData { state -> state.withBan(cardId) }
  }

  suspend fun unban(cardId: String) {
    dataStore.updateData { state -> state.withoutBan(cardId) }
  }

  suspend fun addHistory(cardId: String, action: HistoryAction): HistoryEntry {
    val id = newId()
    return dataStore.updateData { state -> state.withEntry(id, cardId, action) }.history.first { it.id == id }
  }

  /** Bans a drawn card and logs it in one write, so neither can exist without the other. */
  suspend fun banDrawn(cardId: String): HistoryEntry {
    val id = newId()
    return dataStore.updateData { state -> state.withBan(cardId).withEntry(id, cardId, HistoryAction.BANNED) }
      .history.first { it.id == id }
  }

  /** Undoes [banDrawn]: lifts the ban and drops its history entry in one write. */
  suspend fun undoBanDrawn(cardId: String, entryId: String) {
    dataStore.updateData { state ->
      state.withoutBan(cardId).copy(
        history = state.history.filterNot { it.id == entryId },
        undone = state.undone + entryId
      )
    }
  }

  suspend fun updateSettings(change: (Settings) -> Settings) {
    dataStore.updateData { state -> state.copy(settings = change(state.settings)) }
  }

  /** Erases everything but the settings, on the partner's phone too once the two meet. */
  suspend fun resetData() {
    dataStore.updateData { state ->
      PlayerState(
        settings = state.settings,
        partner = state.partner,
        // Without a partner there is nobody to tell. The time would only erase
        // the cards of the next one.
        resetAt = if (state.partner == null) 0 else maxOf(clock(), state.latestTime())
      )
    }
  }

  /** Syncs with [partner] from now on, or with nobody. */
  suspend fun setPartner(partner: Partner?) {
    dataStore.updateData { state ->
      // An erasure concerned the couple it was made in.
      val sameAsBefore = partner?.address == state.partner?.address
      state.copy(partner = partner, resetAt = if (sameAsBefore) state.resetAt else 0)
    }
  }

  suspend fun merge(theirs: SharedState) {
    dataStore.updateData { state -> state.mergedWith(theirs) }
  }

  // The clocks of two phones differ a little: a new event always counts as
  // later than the one it follows.
  private fun PlayerState.now(after: Long = 0) = maxOf(clock(), resetAt + 1, after + 1)

  private fun PlayerState.withBan(cardId: String) = if (cardId in bans) {
    this
  } else {
    copy(bans = bans + (cardId to now(after = unbans[cardId] ?: 0)), unbans = unbans - cardId)
  }

  private fun PlayerState.withoutBan(cardId: String): PlayerState {
    val banned = bans[cardId] ?: return this
    return copy(bans = bans - cardId, unbans = unbans + (cardId to now(after = banned)))
  }

  private fun PlayerState.withEntry(id: String, cardId: String, action: HistoryAction) =
    withHistory(listOf(HistoryEntry(id, cardId, action, now())) + history)
}
