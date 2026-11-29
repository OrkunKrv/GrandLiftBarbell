package com.example.grandliftbarbell.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AxisRangeTest {

    @Test
    fun `small weight range gets round steps`() {
        // Aralık 2.5 → çizgi başına 1.25 → adım 2: 72 / 74 / 76
        assertEquals(72.0 to 76.0, axisRange(listOf(72.5, 75.0)))
    }

    @Test
    fun `volume range covers all values with round bounds`() {
        val (low, high) = axisRange(listOf(1850.0, 2030.0, 1990.0))
        assertTrue(low <= 1850.0 && high >= 2030.0)
        assertEquals(0.0, low % 50, 0.0001)
    }

    @Test
    fun `single value and zero do not break`() {
        val (low, high) = axisRange(listOf(75.0))
        assertTrue(low <= 75.0 && high >= 75.0 && high > low)
        assertEquals(0.0 to 2.0, axisRange(listOf(0.0)))
    }
}
