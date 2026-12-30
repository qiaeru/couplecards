package com.qiaeru.couplecards.deck

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Checks the deck the app ships: a card is edited by hand, in five files. */
class DeckFilesTest {

  private val assets = File("src/main/assets")
  private val byLocale = SUPPORTED_LOCALES.associateWith { locale ->
    DeckParser.parse(mapOf(locale to File(assets, "cards/cards.$locale.json").readText()))
  }

  @Test
  fun `every language has the same cards in the same order`() {
    val reference = byLocale.getValue(FALLBACK_LOCALE).map { listOf(it.id, it.pile, it.foil, it.emoji) }
    for ((locale, cards) in byLocale) {
      assertEquals(locale, reference, cards.map { listOf(it.id, it.pile, it.foil, it.emoji) })
    }
  }

  @Test
  fun `every card has a title and a text in every language`() {
    for ((locale, cards) in byLocale) for (card in cards) {
      val text = card.translations.getValue(locale)
      assertTrue("$locale ${card.id}", text.title.isNotBlank() && text.description.isNotBlank())
    }
  }

  @Test
  fun `every card has a short explanation in every language`() {
    for ((locale, cards) in byLocale) for (card in cards) {
      val explanation = card.translations.getValue(locale).explanation
      assertTrue("$locale ${card.id}", explanation.isNotBlank() && explanation.length <= 180)
    }
  }

  @Test
  fun `the emoji images are those the cards use`() {
    val used = byLocale.getValue(FALLBACK_LOCALE).map { it.emojiOrDefault() }.toSet() + setOf("house", "city")
    val shipped = File(assets, "emoji").list().orEmpty().map { it.removeSuffix(".webp") }.toSet()
    assertEquals(used, shipped)
  }
}
