package com.qiaeru.couplecards.deck

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeckParserTest {

  @Test
  fun mergeOfTwoLocales() {
    val en = deck(
      card("a", title = "A en", description = "Desc en"),
      card("b", title = "B en", description = "Desc en")
    )
    val fr = deck(
      card("a", title = "A fr", description = "Desc fr"),
      card("c", title = "C fr", description = "Desc fr")
    )

    val cards = DeckParser.parse(mapOf("en" to en, "fr" to fr))

    assertEquals(listOf("a", "b", "c"), cards.map { it.id })
    val a = cards.first { it.id == "a" }
    assertEquals(CardText("A en", "Desc en"), a.translations["en"])
    assertEquals(CardText("A fr", "Desc fr"), a.translations["fr"])
    assertEquals(1, cards.first { it.id == "b" }.translations.size)
    assertEquals(1, cards.first { it.id == "c" }.translations.size)
  }

  @Test
  fun missingFoilAndEmojiUseDefaults() {
    val en = """
      { "version": 1, "cards": [ { "id": "a", "pile": "home", "title": "T", "description": "D" } ] }
    """.trimIndent()

    val card = DeckParser.parse(mapOf("en" to en)).single()

    assertFalse(card.foil)
    assertNull(card.emoji)
    assertEquals("house", card.emojiOrDefault())
  }

  @Test
  fun cardOnlyInFrenchKeepsItsData() {
    val en = deck(card("a", title = "A en"))
    val fr = deck(card("b", pile = "outdoor", foil = true, emoji = "city-hall", title = "B fr"))

    val card = DeckParser.parse(mapOf("fr" to fr, "en" to en)).first { it.id == "b" }

    assertEquals(Pile.OUTDOOR, card.pile)
    assertTrue(card.foil)
    assertEquals("city-hall", card.emoji)
    assertEquals(CardText("B fr", "D b"), card.translations["fr"])
  }

  @Test
  fun orderFollowsEnglishFile() {
    val en = deck(card("b"), card("a"))
    val fr = deck(card("c"), card("b"))

    val cards = DeckParser.parse(mapOf("fr" to fr, "en" to en))

    assertEquals(listOf("b", "a", "c"), cards.map { it.id })
  }

  @Test
  fun englishMetaWinsOverFrench() {
    val en = deck(card("a", pile = "outdoor", foil = true))
    val fr = deck(card("a", pile = "home"))

    val card = DeckParser.parse(mapOf("fr" to fr, "en" to en)).single()

    assertEquals(Pile.OUTDOOR, card.pile)
    assertTrue(card.foil)
  }

  private fun deck(vararg cards: String) =
    """{ "version": 1, "cards": [${cards.joinToString(", ")}] }"""

  private fun card(
    id: String,
    pile: String = "home",
    foil: Boolean? = null,
    emoji: String? = null,
    title: String = "T $id",
    description: String = "D $id"
  ): String {
    val parts = mutableListOf("\"id\": \"$id\"", "\"pile\": \"$pile\"", "\"title\": \"$title\"")
    parts.add("\"description\": \"$description\"")
    if (foil != null) parts.add("\"foil\": $foil")
    if (emoji != null) parts.add("\"emoji\": \"$emoji\"")
    return "{ ${parts.joinToString(", ")} }"
  }
}
