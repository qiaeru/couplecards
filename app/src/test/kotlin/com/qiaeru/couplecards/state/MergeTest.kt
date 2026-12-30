package com.qiaeru.couplecards.state

import com.qiaeru.couplecards.draw.discoveredIds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MergeTest {

  @Test
  fun bothPhonesEndUpWithTheCardsOfEach() {
    val mine = PlayerState(history = listOf(entry("1", "a", 10)), bans = mapOf("x" to 5L))
    val theirs = PlayerState(history = listOf(entry("2", "b", 20)), bans = mapOf("y" to 6L), drawnBefore = mapOf("c" to 1L))

    val merged = mine.mergedWith(theirs.shared())

    assertEquals(listOf("2", "1"), merged.history.map { it.id })
    assertEquals(setOf("x", "y"), merged.bans.keys)
    assertEquals(setOf("a", "b", "c"), discoveredIds(merged))
  }

  @Test
  fun theLastDecisionAboutACardWins() {
    val banned = PlayerState(bans = mapOf("a" to 10L))
    val restoredLater = PlayerState(unbans = mapOf("a" to 11L))
    val restoredBefore = PlayerState(unbans = mapOf("a" to 9L))

    assertTrue(banned.mergedWith(restoredLater.shared()).bans.isEmpty())
    assertTrue(restoredLater.mergedWith(banned.shared()).bans.isEmpty())
    assertEquals(setOf("a"), banned.mergedWith(restoredBefore.shared()).bans.keys)
    assertEquals(setOf("a"), restoredBefore.mergedWith(banned.shared()).bans.keys)
  }

  @Test
  fun anUndoneEntryDoesNotComeBack() {
    val undone = PlayerState(undone = setOf("1"))
    val stillThere = PlayerState(history = listOf(entry("1", "a", 10)))

    assertTrue(undone.mergedWith(stillThere.shared()).history.isEmpty())
    assertTrue(stillThere.mergedWith(undone.shared()).history.isEmpty())
  }

  @Test
  fun aResetErasesTheOtherPhoneUpToItsTime() {
    val reset = PlayerState(resetAt = 50)
    val other = PlayerState(
      history = listOf(entry("2", "b", 60), entry("1", "a", 40)),
      bans = mapOf("x" to 30L, "y" to 70L),
      drawnBefore = mapOf("c" to 20L)
    )

    val merged = other.mergedWith(reset.shared())

    assertEquals(listOf("2"), merged.history.map { it.id })
    assertEquals(setOf("y"), merged.bans.keys)
    assertEquals(setOf("b"), discoveredIds(merged))
    assertEquals(merged.shared(), reset.mergedWith(other.shared()).shared())
  }

  @Test
  fun settingsAndPartnerStayWithEachPhone() {
    val mine = PlayerState(settings = Settings(sounds = false), partner = Partner("00", "Theirs"))

    val merged = mine.mergedWith(PlayerState(bans = mapOf("a" to 1L)).shared())

    assertEquals(mine.settings, merged.settings)
    assertEquals(mine.partner, merged.partner)
  }

  @Test
  fun aLongHistoryKeepsItsCapAndForgetsNoCard() {
    val mine = PlayerState(history = (0 until HISTORY_CAP).map { entry("m$it", "m$it", 10_000L - 2 * it) })
    val theirs = PlayerState(history = (0 until HISTORY_CAP).map { entry("t$it", "t$it", 9_999L - 2 * it) })

    val merged = mine.mergedWith(theirs.shared())

    assertEquals(HISTORY_CAP, merged.history.size)
    assertEquals(2 * HISTORY_CAP, discoveredIds(merged).size)
  }

  @Test
  fun twoPhonesAlwaysAgreeAndThenSettle() {
    repeat(500) { seed ->
      val random = Random(seed)
      val a = randomState(random)
      val b = randomState(random)

      val onA = a.mergedWith(b.shared())
      val onB = b.mergedWith(a.shared())

      assertEquals("seed $seed", onA.shared(), onB.shared())
      assertEquals("seed $seed", onA, onA.mergedWith(onB.shared()))
      assertTrue("seed $seed", (onA.bans.keys intersect onA.unbans.keys).isEmpty())
    }
  }

  private fun randomState(random: Random): PlayerState {
    fun times() = ('a'..'f').filter { random.nextBoolean() }.associate { it.toString() to random.nextLong(1, 20) }
    val bans = times()
    // The same id always is the same entry, as on real phones.
    val history = (1..12).filter { random.nextBoolean() }.map { entry("$it", "${'a' + it % 6}", it * 7L % 20) }
    return PlayerState(
      bans = bans,
      unbans = times() - bans.keys,
      history = history.sortedByDescending { it.drawnAt },
      undone = (1..12).filter { random.nextInt(6) == 0 }.map { "$it" }.toSet(),
      drawnBefore = times(),
      resetAt = if (random.nextInt(3) == 0) random.nextLong(20) else 0
    ).let { it.copy(history = it.history.filterNot { entry -> entry.id in it.undone }) }
  }

  private fun entry(id: String, cardId: String, at: Long) = HistoryEntry(id, cardId, HistoryAction.PLAYED, at)
}
