package com.qiaeru.couplecards.deck

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Pile {
  @SerialName("home")
  HOME,

  @SerialName("outdoor")
  OUTDOOR
}

@Serializable
data class CardText(val title: String, val description: String)

data class Card(
  val id: String,
  val pile: Pile,
  val foil: Boolean,
  val emoji: String?,
  val translations: Map<String, CardText>
)

val SUPPORTED_LOCALES = listOf("fr", "en", "de", "it", "es")
const val FALLBACK_LOCALE = "en"

data class ResolvedText(val title: String, val description: String, val locale: String)

fun Card.textFor(locale: String): ResolvedText {
  translations[locale]?.let { return ResolvedText(it.title, it.description, locale) }
  translations[FALLBACK_LOCALE]?.let {
    return ResolvedText(it.title, it.description, FALLBACK_LOCALE)
  }
  val firstLocale = SUPPORTED_LOCALES.firstOrNull { translations.containsKey(it) }
  if (firstLocale != null) {
    val text = translations.getValue(firstLocale)
    return ResolvedText(text.title, text.description, firstLocale)
  }
  return ResolvedText("", "", locale)
}

fun Card.emojiOrDefault(): String = emoji ?: when (pile) {
  Pile.HOME -> "house"
  Pile.OUTDOOR -> "city"
}
