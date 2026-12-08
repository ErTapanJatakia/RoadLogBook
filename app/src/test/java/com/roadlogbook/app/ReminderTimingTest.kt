package com.roadlogbook.app

import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderTimingTest {
    private val zone = TimeZone.getTimeZone("Asia/Kolkata")

    private fun instant(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int = 0): Long =
        Calendar.getInstance(zone).apply {
            set(year, month - 1, day, hour, minute, second)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun schedulesAtNineOnTheSameLocalDayBeforeNine() {
        val now = instant(2026, 12, 8, 8, 59, 59)
        val expected = instant(2026, 12, 8, 9, 0)
        assertEquals(expected, ReminderTiming.nextDailyReminderMillis(now, zone))
    }

    @Test
    fun schedulesTomorrowWhenCurrentTimeIsExactlyNine() {
        val now = instant(2026, 12, 8, 9, 0)
        val expected = instant(2026, 12, 9, 9, 0)
        assertEquals(expected, ReminderTiming.nextDailyReminderMillis(now, zone))
    }

    @Test
    fun preservesNineAmAcrossDaylightSavingTransition() {
        val dstZone = TimeZone.getTimeZone("America/New_York")
        val now = Calendar.getInstance(dstZone).apply {
            set(2026, Calendar.MARCH, 7, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val expected = Calendar.getInstance(dstZone).apply {
            set(2026, Calendar.MARCH, 8, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals(expected, ReminderTiming.nextDailyReminderMillis(now, dstZone))
    }
}
