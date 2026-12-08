package com.roadlogbook.app

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class MaintenanceScheduleTest {
    private val completed = LocalDate.of(2026, 1, 1)

    @Test
    fun upcomingWhenBothIntervalsAreOutsideWarningWindow() {
        val rule = MaintenanceRule("Oil change", completed, 10000, intervalDays = 180, intervalKm = 5000)
        val result = MaintenanceSchedule.assess(rule, completed.plusDays(30), 12000)
        assertEquals(MaintenanceStatus.UPCOMING, result.status)
        assertEquals(150L, result.daysRemaining)
        assertEquals(3000L, result.kilometresRemaining)
    }

    @Test
    fun dueSoonWhenEitherLimitEntersWarningWindow() {
        val rule = MaintenanceRule("Oil change", completed, 10000, intervalDays = 180, intervalKm = 5000)
        val result = MaintenanceSchedule.assess(rule, completed.plusDays(170), 12000)
        assertEquals(MaintenanceStatus.DUE_SOON, result.status)
    }

    @Test
    fun overdueWhenTimeLimitHasElapsed() {
        val rule = MaintenanceRule("Inspection", completed, 10000, intervalDays = 30)
        val result = MaintenanceSchedule.assess(rule, completed.plusDays(31), 10000)
        assertEquals(MaintenanceStatus.OVERDUE, result.status)
        assertEquals(-1L, result.daysRemaining)
    }

    @Test
    fun overdueWhenDistanceLimitHasElapsed() {
        val rule = MaintenanceRule("Tyres", completed, 10000, intervalKm = 4000)
        val result = MaintenanceSchedule.assess(rule, completed.plusDays(1), 14001)
        assertEquals(MaintenanceStatus.OVERDUE, result.status)
        assertEquals(-1L, result.kilometresRemaining)
    }

    @Test
    fun supportsDistanceOnlyAndTimeOnlyRules() {
        val distance = MaintenanceRule("Tyres", completed, 10000, intervalKm = 3000)
        val time = MaintenanceRule("Inspection", completed, 10000, intervalDays = 90)
        assertEquals(2000L, MaintenanceSchedule.assess(distance, completed, 11000).kilometresRemaining)
        assertEquals(60L, MaintenanceSchedule.assess(time, completed.plusDays(30), 10000).daysRemaining)
    }

    @Test
    fun distanceDueOdometerSaturatesInsteadOfOverflowing() {
        val rule = MaintenanceRule(
            "High mileage component",
            completed,
            Long.MAX_VALUE - 100,
            intervalKm = 200
        )
        val beforeLimit = MaintenanceSchedule.assess(
            rule, completed, Long.MAX_VALUE - 50, warningKm = 0
        )
        assertEquals(MaintenanceStatus.UPCOMING, beforeLimit.status)
        assertEquals(50L, beforeLimit.kilometresRemaining)

        val atLimit = MaintenanceSchedule.assess(
            rule, completed, Long.MAX_VALUE, warningKm = 0
        )
        assertEquals(MaintenanceStatus.OVERDUE, atLimit.status)
        assertEquals(0L, atLimit.kilometresRemaining)
    }

    @Test
    fun futureCompletionDateCannotOverflowLargeDayInterval() {
        val rule = MaintenanceRule(
            "Long interval",
            completed.plusDays(10),
            10000,
            intervalDays = Long.MAX_VALUE
        )
        val result = MaintenanceSchedule.assess(
            rule, completed, 10000, warningDays = 0
        )
        assertEquals(MaintenanceStatus.UPCOMING, result.status)
        assertEquals(Long.MAX_VALUE, result.daysRemaining)
    }

    @Test
    fun rejectsNegativeWarningWindows() {
        val rule = MaintenanceRule("Oil change", completed, 10000, intervalKm = 3000)
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            MaintenanceSchedule.assess(rule, completed, 11000, warningKm = -1)
        }
    }
}
