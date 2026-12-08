package com.roadlogbook.app

import java.util.Calendar
import java.util.TimeZone

/**
 * Calculates the next local 09:00 reminder. Calendar.add preserves the local
 * wall-clock time across daylight-saving transitions.
 */
internal object ReminderTiming {
    fun nextDailyReminderMillis(nowMillis: Long, timeZone: TimeZone): Long {
        val next = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis) add(Calendar.DAY_OF_YEAR, 1)
        }
        return next.timeInMillis
    }
}
