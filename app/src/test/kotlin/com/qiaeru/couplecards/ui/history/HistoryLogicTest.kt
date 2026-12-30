package com.qiaeru.couplecards.ui.history

import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.deck.CardText
import com.qiaeru.couplecards.deck.Pile
import com.qiaeru.couplecards.state.HistoryAction
import com.qiaeru.couplecards.state.HistoryEntry
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryLogicTest {

  private val cards = listOf(
    card("home-a", Pile.HOME),
    card("outdoor-a", Pile.OUTDOOR)
  )
  private val cardsById = cards.associateBy { it.id }

  private val homeEntry = entry("e1", "home-a", HistoryAction.SKIPPED, 0)
  private val outdoorEntry = entry("e2", "outdoor-a", HistoryAction.BANNED, 1)
  private val missingEntry = entry("e3", "gone", HistoryAction.SKIPPED, 2)
  private val entries = listOf(homeEntry, outdoorEntry, missingEntry)

  @Test
  fun allKeepsEveryEntry() {
    assertEquals(entries, filterHistory(entries, HistoryFilter.ALL, cardsById, setOf("outdoor-a")))
  }

  @Test
  fun returnedAndBannedMatchTheAction() {
    assertEquals(listOf(homeEntry, missingEntry), filterHistory(entries, HistoryFilter.SKIPPED, cardsById, setOf("outdoor-a")))
    assertEquals(listOf(outdoorEntry), filterHistory(entries, HistoryFilter.BANNED, cardsById, setOf("outdoor-a")))
  }

  @Test
  fun aRestoredCardLeavesTheBannedFilterButStaysInTheHistory() {
    assertEquals(emptyList<HistoryEntry>(), filterHistory(entries, HistoryFilter.BANNED, cardsById, emptySet()))
    assertEquals(entries, filterHistory(entries, HistoryFilter.ALL, cardsById, emptySet()))
  }

  @Test
  fun onlyTheLastBanOfACardStands() {
    val again = entry("e0", "outdoor-a", HistoryAction.BANNED, 3)

    assertEquals(listOf(again), standingBans(listOf(again) + entries, setOf("outdoor-a")))
  }

  @Test
  fun pileFiltersMatchTheCardPile() {
    assertEquals(listOf(homeEntry), filterHistory(entries, HistoryFilter.HOME, cardsById, setOf("outdoor-a")))
    assertEquals(listOf(outdoorEntry), filterHistory(entries, HistoryFilter.OUTDOOR, cardsById, setOf("outdoor-a")))
  }

  @Test
  fun anEntryWithAMissingCardOnlyMatchesAllAndItsVerdict() {
    val result = filterHistory(entries, HistoryFilter.ALL, cardsById, setOf("outdoor-a"))
    assertEquals(listOf(missingEntry), result.filter { it.id == "e3" })
    assertEquals(emptyList<HistoryEntry>(), filterHistory(entries, HistoryFilter.HOME, cardsById, setOf("outdoor-a")).filter { it.id == "e3" })
    assertEquals(emptyList<HistoryEntry>(), filterHistory(entries, HistoryFilter.OUTDOOR, cardsById, setOf("outdoor-a")).filter { it.id == "e3" })
  }

  @Test
  fun groupsCoverTodayYesterdayWeekMonthAndOlder() {
    val now = ZonedDateTime.of(2026, 6, 15, 12, 0, 0, 0, ZoneId.of("UTC"))
    val today = entry("today", "home-a", HistoryAction.SKIPPED, now.toEpochSecond() * 1000 - 60_000)
    val yesterday = entry("yesterday", "home-a", HistoryAction.SKIPPED, now.minusDays(1).toInstant().toEpochMilli())
    val thisWeek = entry("week", "home-a", HistoryAction.SKIPPED, now.minusDays(3).toInstant().toEpochMilli())
    val lastWeek = entry("last-week", "home-a", HistoryAction.SKIPPED, now.minusDays(7).toInstant().toEpochMilli())
    val thisMonth = entry("month", "home-a", HistoryAction.SKIPPED, now.minusDays(10).toInstant().toEpochMilli())
    val lastMonth = entry("last-month", "home-a", HistoryAction.SKIPPED, now.minusDays(30).toInstant().toEpochMilli())
    val older = entry("older", "home-a", HistoryAction.SKIPPED, now.minusDays(31).toInstant().toEpochMilli())

    val groups = groupHistory(
      listOf(today, yesterday, thisWeek, lastWeek, thisMonth, lastMonth, older),
      now
    )

    assertEquals(
      listOf(
        HistoryGroup.TODAY to listOf(today),
        HistoryGroup.YESTERDAY to listOf(yesterday),
        HistoryGroup.WEEK to listOf(thisWeek, lastWeek),
        HistoryGroup.MONTH to listOf(thisMonth, lastMonth),
        HistoryGroup.OLDER to listOf(older)
      ),
      groups
    )
  }

  @Test
  fun groupingKeepsEntryOrderAndSkipsEmptyGroups() {
    val now = ZonedDateTime.of(2026, 6, 15, 12, 0, 0, 0, ZoneId.of("UTC"))
    val first = entry("first", "home-a", HistoryAction.SKIPPED, now.minusDays(10).toInstant().toEpochMilli())
    val second = entry("second", "home-a", HistoryAction.SKIPPED, now.minusDays(20).toInstant().toEpochMilli())

    val groups = groupHistory(listOf(first, second), now)

    assertEquals(listOf(HistoryGroup.MONTH to listOf(first, second)), groups)
  }

  @Test
  fun yesterdayAcrossTheDaylightSavingShift() {
    // 2026-03-29 is the daylight saving day in Europe/Paris: 23:30 on the 29th
    // is yesterday seen from the morning of the 30th.
    val zone = ZoneId.of("Europe/Paris")
    val now = ZonedDateTime.of(2026, 3, 30, 10, 0, 0, 0, zone)
    val drawnAt = ZonedDateTime.of(2026, 3, 29, 23, 30, 0, 0, zone).toInstant().toEpochMilli()
    val entry = entry("dst", "home-a", HistoryAction.SKIPPED, drawnAt)

    assertEquals(listOf(HistoryGroup.YESTERDAY to listOf(entry)), groupHistory(listOf(entry), now))
  }

  private fun entry(id: String, cardId: String, action: HistoryAction, drawnAt: Long) = HistoryEntry(
    id = id,
    cardId = cardId,
    action = action,
    drawnAt = drawnAt
  )

  private fun card(id: String, pile: Pile) = Card(
    id = id,
    pile = pile,
    foil = false,
    emoji = null,
    translations = mapOf("en" to CardText(title = "Title $id", description = "Description $id"))
  )
}
