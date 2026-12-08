package com.roadlogbook.app

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Converts the ISO date stored in the database into a locale-aware display date.
 * Invalid legacy values are returned unchanged rather than hidden or discarded.
 */
internal fun formatDisplayDate(isoDate: String, locale: Locale): String =
    runCatching {
        LocalDate.parse(isoDate)
            .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
    }.getOrDefault(isoDate)
