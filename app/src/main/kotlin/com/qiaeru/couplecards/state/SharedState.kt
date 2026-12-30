package com.qiaeru.couplecards.state

import kotlinx.serialization.Serializable

/** The part of [PlayerState] that two phones have in common; the settings stay with each. */
@Serializable
data class SharedState(
  val bans: Map<String, Long> = emptyMap(),
  val unbans: Map<String, Long> = emptyMap(),
  val history: List<HistoryEntry> = emptyList(),
  val undone: Set<String> = emptySet(),
  val drawnBefore: Map<String, Long> = emptyMap(),
  val resetAt: Long = 0
)

fun PlayerState.shared() = SharedState(bans, unbans, history, undone, drawnBefore, resetAt)

/**
 * Adds what happened on the other phone. Both phones get the same result
 * whichever way round they merge, and merging the same state again changes
 * nothing, so they can swap states at any time.
 */
fun PlayerState.mergedWith(theirs: SharedState): PlayerState {
  val reset = maxOf(resetAt, theirs.resetAt)
  fun latest(a: Map<String, Long>, b: Map<String, Long>): Map<String, Long> =
    (a.keys + b.keys).associateWith { maxOf(a[it] ?: 0, b[it] ?: 0) }.filterValues { it > reset }

  // The last decision about a card wins, on whichever phone it was made.
  val banned = latest(bans, theirs.bans)
  val restored = latest(unbans, theirs.unbans)
  val allUndone = undone + theirs.undone
  val entries = (history + theirs.history)
    .distinctBy { it.id }
    .filter { it.drawnAt > reset && it.id !in allUndone }
    .sortedWith(compareByDescending<HistoryEntry> { it.drawnAt }.thenBy { it.id })
  return copy(
    bans = banned.filter { (card, at) -> at >= (restored[card] ?: 0) },
    unbans = restored.filter { (card, at) -> at > (banned[card] ?: 0) },
    undone = allUndone,
    drawnBefore = latest(drawnBefore, theirs.drawnBefore),
    resetAt = reset
  ).withHistory(entries)
}

/** Keeps the newest of [entries], newest first, and remembers the cards of the others. */
internal fun PlayerState.withHistory(entries: List<HistoryEntry>): PlayerState {
  val before = drawnBefore.toMutableMap()
  for (entry in entries.drop(HISTORY_CAP)) before[entry.cardId] = maxOf(before[entry.cardId] ?: 0, entry.drawnAt)
  return copy(history = entries.take(HISTORY_CAP), drawnBefore = before)
}

/** The time of the last event, which a fast clock can put in the future. */
internal fun PlayerState.latestTime(): Long =
  (bans.values + unbans.values + drawnBefore.values + history.map { it.drawnAt }).maxOrNull() ?: 0
