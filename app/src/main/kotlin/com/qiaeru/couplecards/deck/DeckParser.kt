package com.qiaeru.couplecards.deck

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object DeckParser {

  private val json = Json { ignoreUnknownKeys = true }

  @Serializable
  private data class DeckFile(val cards: List<DeckCard> = emptyList())

  @Serializable
  private data class DeckCard(
    val id: String,
    val pile: Pile,
    val foil: Boolean? = null,
    val emoji: String? = null,
    val title: String = "",
    val description: String = "",
    val explanation: String = ""
  )

  fun parse(filesByLocale: Map<String, String>): List<Card> {
    val locales = SUPPORTED_LOCALES.filter { filesByLocale.containsKey(it) }
    val cardsByLocale = locales.associateWith { locale ->
      json.decodeFromString(DeckFile.serializer(), filesByLocale.getValue(locale)).cards
    }

    val byId = LinkedHashMap<String, MutableMap<String, DeckCard>>()
    for ((locale, cards) in cardsByLocale) {
      for (deckCard in cards) {
        byId.getOrPut(deckCard.id) { linkedMapOf() }[locale] = deckCard
      }
    }

    val orderedIds = linkedSetOf<String>()
    cardsByLocale[FALLBACK_LOCALE]?.forEach { orderedIds.add(it.id) }
    for (locale in locales) {
      cardsByLocale.getValue(locale).forEach { orderedIds.add(it.id) }
    }

    // English decides pile, foil and emoji when it has the card; the first
    // locale in SUPPORTED_LOCALES order that has it breaks the tie otherwise.
    val metaLocales = listOf(FALLBACK_LOCALE) + locales.filter { it != FALLBACK_LOCALE }

    return orderedIds.map { id ->
      val byLocale = byId.getValue(id)
      val metaSource = metaLocales.firstNotNullOf { byLocale[it] }
      Card(
        id = id,
        pile = metaSource.pile,
        foil = metaSource.foil ?: false,
        emoji = metaSource.emoji,
        translations = byLocale.mapValues { it.value.toText() }
      )
    }
  }

  private fun DeckCard.toText() = CardText(title, description, explanation)
}
