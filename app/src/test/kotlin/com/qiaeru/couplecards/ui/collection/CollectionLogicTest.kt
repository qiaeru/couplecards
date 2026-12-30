package com.qiaeru.couplecards.ui.collection

import com.qiaeru.couplecards.deck.Card
import com.qiaeru.couplecards.deck.CardText
import com.qiaeru.couplecards.deck.Pile
import org.junit.Assert.assertEquals
import org.junit.Test

class CollectionLogicTest {

  private val cards = listOf(
    card("home-a", Pile.HOME, foil = false),
    card("home-b", Pile.HOME, foil = true),
    card("outdoor-a", Pile.OUTDOOR, foil = false),
    card("outdoor-b", Pile.OUTDOOR, foil = true)
  )

  @Test
  fun allKeepsEveryCard() {
    assertEquals(cards, scopeCards(cards, CollectionFilter.ALL, discovered = emptySet(), banned = emptySet()))
  }

  @Test
  fun pileScopesMatchThePile() {
    assertEquals(
      listOf(cards[0], cards[1]),
      scopeCards(cards, CollectionFilter.HOME, emptySet(), emptySet())
    )
    assertEquals(
      listOf(cards[2], cards[3]),
      scopeCards(cards, CollectionFilter.OUTDOOR, emptySet(), emptySet())
    )
  }

  @Test
  fun rareScopeKeepsFoilCardsOnly() {
    assertEquals(
      listOf(cards[1], cards[3]),
      scopeCards(cards, CollectionFilter.RARE, emptySet(), emptySet())
    )
  }

  @Test
  fun bannedScopeKeepsBannedCardsOnly() {
    assertEquals(
      listOf(cards[0], cards[3]),
      scopeCards(cards, CollectionFilter.BANNED, emptySet(), setOf("home-a", "outdoor-b"))
    )
  }

  @Test
  fun undiscoveredScopeKeepsCardsNeverDrawn() {
    assertEquals(
      listOf(cards[2], cards[3]),
      scopeCards(cards, CollectionFilter.UNDISCOVERED, discovered = setOf("home-a", "home-b"), banned = emptySet())
    )
  }

  @Test
  fun progressCountsDiscoveredCardsOfTheScopedList() {
    val scoped = scopeCards(cards, CollectionFilter.HOME, emptySet(), emptySet())

    assertEquals(
      CollectionProgress(seen = 1, total = 2),
      collectionProgress(scoped, discovered = setOf("home-a", "outdoor-a"))
    )
  }

  @Test
  fun progressOfAnEmptyScopeIsZeroOverZero() {
    assertEquals(CollectionProgress(seen = 0, total = 0), collectionProgress(emptyList(), emptySet()))
  }

  @Test
  fun aBlankQueryReturnsTheScopedList() {
    assertEquals(cards, searchCards(cards, "", emptySet(), "en"))
    assertEquals(cards, searchCards(cards, "   ", emptySet(), "en"))
  }

  @Test
  fun searchMatchesTitleAndDescriptionCaseInsensitively() {
    val byTitle = searchCards(cards, "  TITLE home-A ", setOf("home-a"), "en")
    assertEquals(listOf(cards[0]), byTitle)

    val byDescription = searchCards(cards, "description outdoor", setOf("outdoor-a"), "en")
    assertEquals(listOf(cards[2]), byDescription)
  }

  @Test
  fun searchIgnoresAccents() {
    val accented = Card(
      id = "fr-a",
      pile = Pile.HOME,
      foil = false,
      emoji = null,
      translations = mapOf("fr" to CardText(title = "Pique-nique d'été", description = "Sous un arbre"))
    )
    assertEquals(listOf(accented), searchCards(listOf(accented), "ETE", setOf("fr-a"), "fr"))
    assertEquals(listOf(accented), searchCards(listOf(accented), "été", setOf("fr-a"), "fr"))
  }

  @Test
  fun searchIgnoresLigaturesAndCurlyApostrophes() {
    val french = Card(
      id = "fr-b",
      pile = Pile.HOME,
      foil = false,
      emoji = null,
      translations = mapOf("fr" to CardText(title = "Chef-d'œuvre", description = "Große Straße"))
    )
    listOf("oeuvre", "ŒUVRE", "d’oeuvre", "strasse", "GROß").forEach { query ->
      assertEquals(query, listOf(french), searchCards(listOf(french), query, setOf("fr-b"), "fr"))
    }
  }

  @Test
  fun searchOnlyCoversDiscoveredCards() {
    val byTitle = searchCards(cards, "home-b", emptySet(), "en")
    assertEquals(emptyList<Card>(), byTitle)
  }

  private fun card(id: String, pile: Pile, foil: Boolean) = Card(
    id = id,
    pile = pile,
    foil = foil,
    emoji = null,
    translations = mapOf("en" to CardText(title = "Title $id", description = "Description $id"))
  )
}
