package com.qiaeru.couplecards.draw

import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.deck.Pile
import com.qiaeru.couplecards.state.HistoryAction
import com.qiaeru.couplecards.state.HistoryEntry
import com.qiaeru.couplecards.state.PlayerState
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawRulesTest {

  @Test
  fun drawCardNeverReturnsABannedCard() {
    val cards = listOf(card("a", Pile.HOME), card("b", Pile.HOME))
    repeat(100) { i ->
      val drawn = drawCard(Pile.HOME, cards, bans = setOf("b"), recentIds = emptyList(), Random(i))
      assertEquals("a", drawn?.id)
    }
  }

  @Test
  fun drawCardNeverReturnsARecentCardWhenAnotherIsAvailable() {
    val cards = listOf(card("a", Pile.HOME), card("b", Pile.HOME), card("c", Pile.HOME))
    repeat(100) { i ->
      val drawn = drawCard(Pile.HOME, cards, bans = emptySet(), recentIds = listOf("a"), Random(i))
      assertTrue(drawn?.id in setOf("b", "c"))
    }
  }

  @Test
  fun drawCardReturnsARecentCardWhenThePoolHasOnlyRecentCards() {
    val cards = listOf(card("a", Pile.HOME), card("b", Pile.HOME))
    val drawn = drawCard(Pile.HOME, cards, bans = emptySet(), recentIds = listOf("a", "b"), Random(42))
    assertTrue(drawn?.id in setOf("a", "b"))
  }

  @Test
  fun drawCardReturnsNullOnAnEmptyPool() {
    val cards = listOf(card("a", Pile.OUTDOOR))
    assertNull(drawCard(Pile.HOME, cards, bans = emptySet(), recentIds = emptyList(), Random(1)))
    assertNull(drawCard(Pile.HOME, cards, bans = setOf("a"), recentIds = emptyList(), Random(1)))
  }

  @Test
  fun foilIsPickedWithWeightZeroPointThree() {
    val cards = listOf(card("std", Pile.HOME, foil = false), card("foil", Pile.HOME, foil = true))
    val random = Random(seed = 12345)
    val draws = 20_000
    val foilDraws = (0 until draws).count {
      drawCard(Pile.HOME, cards, emptySet(), emptyList(), random)?.id == "foil"
    }
    val share = foilDraws.toDouble() / draws
    // Expected 0.3 / 1.3 ~ 0.23, allow a loose band around the seed variance.
    assertTrue("foil share was $share", share in 0.20..0.26)
  }

  @Test
  fun recentCardIdsCapsHomeAtThree() {
    val cards = homeCards(5)
    val history = (1..5).map { entry("c$it", "c$it") }

    assertEquals(listOf("c1", "c2", "c3"), recentCardIds(Pile.HOME, history, cards))
  }

  @Test
  fun recentCardIdsCapsOutdoorAtFive() {
    val cards = (1..7).associate { "c$it" to card("c$it", Pile.OUTDOOR) }
    val history = (1..7).map { entry("c$it", "c$it") }

    assertEquals(listOf("c1", "c2", "c3", "c4", "c5"), recentCardIds(Pile.OUTDOOR, history, cards))
  }

  @Test
  fun recentCardIdsSkipsOtherPileAndUnknownCards() {
    val cards = mapOf(
      "h1" to card("h1", Pile.HOME),
      "o1" to card("o1", Pile.OUTDOOR)
    )
    val history = listOf(
      entry("x1", "h1"),
      entry("x2", "unknown"),
      entry("x3", "o1"),
      entry("x4", "h1")
    )

    assertEquals(listOf("h1", "h1"), recentCardIds(Pile.HOME, history, cards))
  }

  @Test
  fun pileCountsFlagsLowAndEmpty() {
    val cards = listOf(
      card("h1", Pile.HOME), card("h2", Pile.HOME), card("h3", Pile.HOME),
      card("o1", Pile.OUTDOOR)
    )

    val allBanned = pileCounts(cards, bans = setOf("h1", "h2", "h3"))
    assertTrue(allBanned.getValue(Pile.HOME).isEmpty)
    assertEquals(PileCount(0, 3), allBanned.getValue(Pile.HOME))

    val twoLeft = pileCounts(cards, bans = setOf("h1"))
    assertTrue(twoLeft.getValue(Pile.HOME).isLow)
    assertEquals(PileCount(2, 3), twoLeft.getValue(Pile.HOME))

    val oneLeft = pileCounts(cards, bans = setOf("h1", "h2"))
    assertTrue(oneLeft.getValue(Pile.HOME).isLow)

    val noneBanned = pileCounts(cards, bans = emptySet())
    assertEquals(PileCount(3, 3), noneBanned.getValue(Pile.HOME))
    assertEquals(PileCount(1, 1), noneBanned.getValue(Pile.OUTDOOR))
    assertTrue(noneBanned.getValue(Pile.OUTDOOR).isLow)
  }

  @Test
  fun pileCountsAlwaysIncludesBothPiles() {
    val counts = pileCounts(emptyList(), bans = emptySet())
    assertEquals(setOf(Pile.HOME, Pile.OUTDOOR), counts.keys)
  }

  @Test
  fun discoveredIdsCollectsEveryCardId() {
    val history = listOf(entry("x1", "a"), entry("x2", "b"), entry("x3", "a"))

    assertEquals(setOf("a", "b", "c"), discoveredIds(PlayerState(history = history, drawnBefore = mapOf("c" to 1L))))
  }

  private fun card(id: String, pile: Pile, foil: Boolean = false) =
    Card(id = id, pile = pile, foil = foil, emoji = null, translations = emptyMap())

  private fun homeCards(count: Int) = (1..count).associate { "c$it" to card("c$it", Pile.HOME) }

  private fun entry(id: String, cardId: String) =
    HistoryEntry(id = id, cardId = cardId, action = HistoryAction.SKIPPED, drawnAt = 0L)
}
