package com.qiaeru.couplecards.ui.history

import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.deck.Pile
import com.qiaeru.couplecards.state.HistoryAction
import com.qiaeru.couplecards.state.HistoryEntry
import java.time.Instant
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

enum class HistoryFilter { ALL, HOME, OUTDOOR, RETURNED, BANNED }

fun filterHistory(
  entries: List<HistoryEntry>,
  filter: HistoryFilter,
  cardsById: Map<String, Card>
): List<HistoryEntry> = when (filter) {
  HistoryFilter.ALL -> entries
  HistoryFilter.RETURNED -> entries.filter { it.action == HistoryAction.RETURNED }
  HistoryFilter.BANNED -> entries.filter { it.action == HistoryAction.BANNED }
  // A card missing from the deck has no pile: such entries only match ALL,
  // RETURNED and BANNED.
  HistoryFilter.HOME -> entries.filter { cardsById[it.cardId]?.pile == Pile.HOME }
  HistoryFilter.OUTDOOR -> entries.filter { cardsById[it.cardId]?.pile == Pile.OUTDOOR }
}

enum class HistoryGroup { TODAY, YESTERDAY, WEEK, MONTH, OLDER }

fun groupHistory(
  entries: List<HistoryEntry>,
  now: ZonedDateTime
): List<Pair<HistoryGroup, List<HistoryEntry>>> {
  val today = now.toLocalDate()
  val groups = LinkedHashMap<HistoryGroup, MutableList<HistoryEntry>>()
  for (entry in entries) {
    // Calendar days, not 24 h steps, so a daylight saving shift keeps the
    // entry in the group the user sees on their calendar.
    val drawnOn = Instant.ofEpochMilli(entry.drawnAt).atZone(now.zone).toLocalDate()
    val daysAgo = ChronoUnit.DAYS.between(drawnOn, today)
    val group = when {
      daysAgo <= 0 -> HistoryGroup.TODAY
      daysAgo == 1L -> HistoryGroup.YESTERDAY
      daysAgo <= 7 -> HistoryGroup.WEEK
      daysAgo <= 30 -> HistoryGroup.MONTH
      else -> HistoryGroup.OLDER
    }
    groups.getOrPut(group) { mutableListOf() }.add(entry)
  }
  return groups.toList()
}
