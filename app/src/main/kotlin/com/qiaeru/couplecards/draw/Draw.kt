package com.qiaeru.couplecards.draw

import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.deck.Pile
import com.qiaeru.couplecards.state.HistoryEntry
import com.qiaeru.couplecards.state.PlayerState
import kotlin.random.Random

object DrawRules {
  const val FOIL_WEIGHT = 0.3
  const val RECENT_EXCLUDE_HOME = 3
  const val RECENT_EXCLUDE_OUTDOOR = 5
  const val LOW_PILE_THRESHOLD = 2
}

fun recentCardIds(pile: Pile, history: List<HistoryEntry>, cardsById: Map<String, Card>): List<String> {
  val limit = when (pile) {
    Pile.HOME -> DrawRules.RECENT_EXCLUDE_HOME
    Pile.OUTDOOR -> DrawRules.RECENT_EXCLUDE_OUTDOOR
  }
  val ids = mutableListOf<String>()
  for (entry in history) {
    if (ids.size >= limit) break
    val card = cardsById[entry.cardId]
    if (card != null && card.pile == pile) {
      ids.add(entry.cardId)
    }
  }
  return ids
}

fun drawCard(
  pile: Pile,
  cards: List<Card>,
  bans: Set<String>,
  recentIds: List<String>,
  random: Random
): Card? {
  val pool = cards.filter { it.pile == pile && it.id !in bans }
  if (pool.isEmpty()) return null

  val filtered = pool.filterNot { it.id in recentIds }
  val candidates = if (filtered.isEmpty()) pool else filtered

  val weights = candidates.map { if (it.foil) DrawRules.FOIL_WEIGHT else 1.0 }
  val totalWeight = weights.sum()
  var r = random.nextDouble() * totalWeight
  for (index in candidates.indices) {
    r -= weights[index]
    if (r <= 0) return candidates[index]
  }
  return candidates.last()
}

data class PileCount(val remaining: Int, val total: Int) {
  val isEmpty: Boolean get() = remaining == 0
  val isLow: Boolean get() = remaining in 1..DrawRules.LOW_PILE_THRESHOLD
}

fun pileCounts(cards: List<Card>, bans: Set<String>): Map<Pile, PileCount> {
  return Pile.entries.associateWith { pile ->
    val pileCards = cards.filter { it.pile == pile }
    PileCount(remaining = pileCards.count { it.id !in bans }, total = pileCards.size)
  }
}

fun discoveredIds(state: PlayerState): Set<String> = state.history.mapTo(HashSet(state.drawnBefore.keys)) { it.cardId }
