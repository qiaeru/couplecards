package com.qiaeru.couplecards.deck

import android.content.Context
import java.io.IOException

class DeckLoader(private val context: Context) {

  fun load(): List<Card> {
    val filesByLocale = SUPPORTED_LOCALES.mapNotNull { locale ->
      val text = try {
        context.assets.open("cards/cards.$locale.json").use { it.readBytes().decodeToString() }
      } catch (e: IOException) {
        null
      }
      text?.let { locale to it }
    }.toMap()
    return DeckParser.parse(filesByLocale)
  }
}
