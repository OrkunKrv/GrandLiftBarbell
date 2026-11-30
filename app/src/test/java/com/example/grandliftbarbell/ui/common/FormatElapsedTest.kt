package com.example.grandliftbarbell.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatElapsedTest {

    @Test
    fun `minutes and seconds under an hour, hours after`() {
        assertEquals("0:00", formatElapsed(0))
        assertEquals("4:05", formatElapsed(245))
        assertEquals("59:59", formatElapsed(3599))
        assertEquals("1:02:05", formatElapsed(3725))
    }
}
