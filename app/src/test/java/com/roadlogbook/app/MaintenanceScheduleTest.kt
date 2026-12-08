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
}
