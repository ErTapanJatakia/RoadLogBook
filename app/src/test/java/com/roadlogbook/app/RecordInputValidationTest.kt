package com.roadlogbook.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordInputValidationTest {
    @Test
    fun acceptsFiniteNonNegativeAmountsAndOdometers() {
        assertTrue(isValidRecordInput("Fuel", 0.0, 0L))
        assertTrue(isValidRecordInput("Fuel", 42.75, 120_000L))
    }

    @Test
    fun rejectsNonFiniteAmounts() {
        assertFalse(isValidRecordInput("Fuel", Double.NaN, 120_000L))
        assertFalse(isValidRecordInput("Fuel", Double.POSITIVE_INFINITY, 120_000L))
        assertFalse(isValidRecordInput("Fuel", Double.NEGATIVE_INFINITY, 120_000L))
    }

    @Test
    fun rejectsNegativeAmountsOdometersAndBlankTitles() {
        assertFalse(isValidRecordInput("Fuel", -0.01, 120_000L))
        assertFalse(isValidRecordInput("Fuel", 10.0, -1L))
        assertFalse(isValidRecordInput("  ", 10.0, 120_000L))
    }
}
