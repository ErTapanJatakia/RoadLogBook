package com.roadlogbook.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FuelEconomyTest {
    @Test
    fun calculatesFullToFullEstimate() {
        val result = FuelEconomy.litresPer100Km(
            listOf(
                FuelReading(1000, 40.0),
                FuelReading(1500, 30.0),
                FuelReading(2000, 35.0)
            )
        )
        assertEquals(6.5, result!!, 0.0001)
    }

    @Test
    fun sortsReadingsByOdometerBeforeCalculating() {
        val result = FuelEconomy.litresPer100Km(
            listOf(FuelReading(2000, 35.0), FuelReading(1000, 40.0), FuelReading(1500, 30.0))
        )
        assertEquals(6.5, result!!, 0.0001)
    }

    @Test
    fun requiresAtLeastTwoReadings() {
        assertNull(FuelEconomy.litresPer100Km(listOf(FuelReading(1000, 40.0))))
    }

    @Test
    fun rejectsDuplicateOdometerReadings() {
        assertNull(FuelEconomy.litresPer100Km(listOf(FuelReading(1000, 40.0), FuelReading(1000, 35.0))))
    }

    @Test
    fun rejectsInvalidLitres() {
        assertNull(FuelEconomy.litresPer100Km(listOf(FuelReading(1000, 40.0), FuelReading(1500, 0.0))))
        assertNull(FuelEconomy.litresPer100Km(listOf(FuelReading(1000, 40.0), FuelReading(1500, Double.NaN))))
    }

    @Test
    fun rejectsNegativeOdometer() {
        assertNull(FuelEconomy.litresPer100Km(listOf(FuelReading(-1, 40.0), FuelReading(1500, 35.0))))
    }
}
