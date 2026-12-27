package com.qiaeru.couplecards.deck

import org.junit.Assert.assertEquals
import org.junit.Test

class CardTextResolutionTest {

  private fun cardWith(vararg locales: Pair<String, Pair<String, String>>) = Card(
    id = "a",
    pile = Pile.HOME,
    foil = false,
    emoji = null,
    translations = locales.associate { (locale, text) -> locale to CardText(text.first, text.second) }
  )

  @Test
  fun askedLocaleIsUsed() {
    val card = cardWith("fr" to ("Titre" to "Desc"), "en" to ("Title" to "Desc"))

    val resolved = card.textFor("fr")

    assertEquals(ResolvedText("Titre", "Desc", "fr"), resolved)
  }

  @Test
  fun fallsBackToEnglish() {
    val card = cardWith("fr" to ("Titre" to "Desc"), "en" to ("Title" to "Desc"))

    val resolved = card.textFor("de")

    assertEquals(ResolvedText("Title", "Desc", "en"), resolved)
  }

  @Test
  fun fallsBackToFirstAvailableLocaleInSupportedOrder() {
    val card = cardWith("de" to ("Deutsch" to "Desc"), "es" to ("Espanol" to "Desc"))

    val resolved = card.textFor("it")

    assertEquals(ResolvedText("Deutsch", "Desc", "de"), resolved)
  }

  @Test
  fun emptyCaseUsesAskedLocale() {
    val resolved = cardWith().textFor("es")

    assertEquals(ResolvedText("", "", "es"), resolved)
  }
}
