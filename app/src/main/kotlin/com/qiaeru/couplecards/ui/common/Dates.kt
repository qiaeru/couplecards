package com.qiaeru.couplecards.ui.common

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

// Building a localized formatter costs far more than using one, and History
// formats two per row.
private val dateFormatters = ConcurrentHashMap<Locale, DateTimeFormatter>()
private val timeFormatters = ConcurrentHashMap<Locale, DateTimeFormatter>()

/** The date and the time of an instant, formatted for [locale] in [zone]. */
fun formatDrawnAt(epochMillis: Long, locale: Locale, zone: ZoneId): Pair<String, String> {
  val instant = Instant.ofEpochMilli(epochMillis).atZone(zone)
  val date = dateFormatters
    .getOrPut(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale) }
    .format(instant)
  val time = timeFormatters
    .getOrPut(locale) { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale) }
    .format(instant)
  return date to time
}
