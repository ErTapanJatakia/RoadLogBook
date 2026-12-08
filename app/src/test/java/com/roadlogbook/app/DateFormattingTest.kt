package com.roadlogbook.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.util.Locale

class DateFormattingTest {
    @Test
    fun formatsIsoDateUsingRequestedLocale() {
        val isoDate = "2026-12-08"

        val english = formatDisplayDate(isoDate, Locale.US)
        val russian = formatDisplayDate(isoDate, Locale.forLanguageTag("ru-RU"))

        assertNotEquals(isoDate, english)
        assertNotEquals(isoDate, russian)
        assertNotEquals(english, russian)
    }

    @Test
    fun preservesUnparseableLegacyDateInsteadOfThrowing() {
        assertEquals("unknown-date", formatDisplayDate("unknown-date", Locale.US))
    }
}
