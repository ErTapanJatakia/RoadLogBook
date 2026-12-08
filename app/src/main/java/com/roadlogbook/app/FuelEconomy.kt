package com.roadlogbook.app

/**
 * A fuel fill-up reading. The estimate assumes the first and subsequent
 * fill-ups represent a consistent full-to-full measurement sequence.
 */
data class FuelReading(
    val odometerKm: Long,
    val litres: Double
)

object FuelEconomy {
    /**
     * Returns estimated litres per 100 km, or null when the readings cannot
     * produce a meaningful estimate. Readings are ordered by odometer.
     *
     * The first fill-up establishes the baseline; litres from later fill-ups
     * are divided by the distance between the first and last readings.
     */
    fun litresPer100Km(readings: List<FuelReading>): Double? {
        if (readings.size < 2) return null
        if (readings.any { it.odometerKm < 0 || !it.litres.isFinite() || it.litres <= 0.0 }) return null

        val ordered = readings.sortedBy { it.odometerKm }
        val distance = ordered.last().odometerKm - ordered.first().odometerKm
        if (distance <= 0L) return null

        val litresUsed = ordered.drop(1).sumOf { it.litres }
        if (!litresUsed.isFinite() || litresUsed <= 0.0) return null

        return litresUsed * 100.0 / distance.toDouble()
    }
}
