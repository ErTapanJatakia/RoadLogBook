package com.roadlogbook.app

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * A recurring maintenance rule measured by elapsed time, distance, or both.
 * When both limits are supplied, whichever is reached first makes the item due.
 */
data class MaintenanceRule(
    val title: String,
    val lastCompletedDate: LocalDate,
    val lastCompletedOdometerKm: Long,
    val intervalDays: Long? = null,
    val intervalKm: Long? = null
) {
    init {
        require(title.isNotBlank()) { "Maintenance title is required." }
        require(lastCompletedOdometerKm >= 0) { "Odometer cannot be negative." }
        require(intervalDays == null || intervalDays > 0) { "Day interval must be positive." }
        require(intervalKm == null || intervalKm > 0) { "Distance interval must be positive." }
        require(intervalDays != null || intervalKm != null) { "At least one interval is required." }
    }

    /** Subtracts without wrapping when a future completion date meets a huge interval. */
    private fun saturatingSubtract(left: Long, right: Long): Long {
        if (right > 0 && left < Long.MIN_VALUE + right) return Long.MIN_VALUE
        if (right < 0 && left > Long.MAX_VALUE + right) return Long.MAX_VALUE
        return left - right
    }
}

enum class MaintenanceStatus { UPCOMING, DUE_SOON, OVERDUE }

data class MaintenanceAssessment(
    val status: MaintenanceStatus,
    val daysRemaining: Long?,
    val kilometresRemaining: Long?
)

object MaintenanceSchedule {
    /**
     * Evaluates both interval limits. A negative remaining value means overdue.
     * A maintenance item is overdue if either configured limit has elapsed.
     * It is due soon when either limit is within the supplied warning window.
     */
    fun assess(
        rule: MaintenanceRule,
        today: LocalDate,
        currentOdometerKm: Long,
        warningDays: Long = 14,
        warningKm: Long = 500
    ): MaintenanceAssessment {
        require(currentOdometerKm >= 0) { "Odometer cannot be negative." }
        require(warningDays >= 0 && warningKm >= 0) { "Warning windows cannot be negative." }

        val daysLeft: Long? = rule.intervalDays?.let { interval ->
            saturatingSubtract(interval, ChronoUnit.DAYS.between(rule.lastCompletedDate, today))
        }
        val kmLeft: Long? = rule.intervalKm?.let { interval ->
            val dueAt = if (interval > Long.MAX_VALUE - rule.lastCompletedOdometerKm) {
                Long.MAX_VALUE
            } else {
                rule.lastCompletedOdometerKm + interval
            }
            dueAt - currentOdometerKm
        }

        val overdue = (daysLeft != null && daysLeft <= 0) || (kmLeft != null && kmLeft <= 0)
        val dueSoon = (daysLeft != null && daysLeft <= warningDays) ||
            (kmLeft != null && kmLeft <= warningKm)

        val status = when {
            overdue -> MaintenanceStatus.OVERDUE
            dueSoon -> MaintenanceStatus.DUE_SOON
            else -> MaintenanceStatus.UPCOMING
        }
        return MaintenanceAssessment(status, daysLeft, kmLeft)
    }

    /** Subtracts without wrapping when a future completion date meets a huge interval. */
    private fun saturatingSubtract(left: Long, right: Long): Long {
        if (right > 0 && left < Long.MIN_VALUE + right) return Long.MIN_VALUE
        if (right < 0 && left > Long.MAX_VALUE + right) return Long.MAX_VALUE
        return left - right
    }
}
