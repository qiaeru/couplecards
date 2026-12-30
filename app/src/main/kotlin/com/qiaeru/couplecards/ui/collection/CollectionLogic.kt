package com.qiaeru.couplecards.ui.collection

import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.deck.Pile
import com.qiaeru.couplecards.deck.textFor
import java.text.Normalizer
import java.util.Locale

enum class CollectionFilter { ALL, HOME, OUTDOOR, RARE, BANNED, UNDISCOVERED }

fun scopeCards(
  cards: List<Card>,
  filter: CollectionFilter,
  discovered: Set<String>,
  banned: Set<String>
): List<Card> = when (filter) {
  CollectionFilter.ALL -> cards
  CollectionFilter.HOME -> cards.filter { it.pile == Pile.HOME }
  CollectionFilter.OUTDOOR -> cards.filter { it.pile == Pile.OUTDOOR }
  CollectionFilter.RARE -> cards.filter { it.foil }
  CollectionFilter.BANNED -> cards.filter { it.id in banned }
  CollectionFilter.UNDISCOVERED -> cards.filter { it.id !in discovered }
}

data class CollectionProgress(val seen: Int, val total: Int)

fun collectionProgress(cards: List<Card>, discovered: Set<String>): CollectionProgress =
  CollectionProgress(
    seen = cards.count { it.id in discovered },
    total = cards.size
  )

fun searchCards(
  scoped: List<Card>,
  query: String,
  discovered: Set<String>,
  language: String
): List<Card> {
  val needle = query.trim().folded()
  if (needle.isEmpty()) return scoped
  return scoped.filter { card ->
    // The search covers discovered cards only, or it would give the others away.
    if (card.id !in discovered) return@filter false
    val text = card.textFor(language)
    text.title.folded().contains(needle) || text.description.folded().contains(needle)
  }
}

private val Marks = Regex("\\p{M}+")

/** Lowercase without accents, so "ete" finds "été". Unicode does not split ligatures or "ß", hence the replacements. */
private fun String.folded(): String =
  Normalizer.normalize(lowercase(Locale.ROOT), Normalizer.Form.NFD)
    .replace(Marks, "")
    .replace("œ", "oe")
    .replace("æ", "ae")
    .replace("ß", "ss")
    .replace('’', '\'')
