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

/** [explanation] says plainly what the [description] jokes about. */
@Serializable
data class CardText(val title: String, val description: String, val explanation: String = "")

data class Card(
  val id: String,
  val pile: Pile,
  val foil: Boolean,
  val emoji: String?,
  val translations: Map<String, CardText>
)

val SUPPORTED_LOCALES = listOf("fr", "en", "de", "it", "es")
const val FALLBACK_LOCALE = "en"

data class ResolvedText(val title: String, val description: String, val locale: String, val explanation: String = "")

fun Card.textFor(locale: String): ResolvedText {
  val found = (listOf(locale, FALLBACK_LOCALE) + SUPPORTED_LOCALES).firstOrNull { translations.containsKey(it) }
    ?: return ResolvedText("", "", locale)
  val text = translations.getValue(found)
  return ResolvedText(text.title, text.description, found, text.explanation)
}

fun Card.emojiOrDefault(): String = emoji ?: when (pile) {
  Pile.HOME -> "house"
  Pile.OUTDOOR -> "city"
}
