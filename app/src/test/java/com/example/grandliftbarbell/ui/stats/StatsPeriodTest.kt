package com.example.grandliftbarbell.ui.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class StatsPeriodTest {

    private val zone = ZoneId.of("Europe/Istanbul") // UTC+3
    private val today = LocalDate.of(2026, 12, 1)

    @Test
    fun `last 7 days includes today and the 6 days before`() {
        val (from, to) = StatsPeriod.WEEK.range(today, zone)!!
        assertEquals(Instant.parse("2026-11-24T21:00:00Z"), from) // 25 Kas 00:00 yerel
        assertEquals(Instant.parse("2026-11-30T21:00:00Z"), to.minusSeconds(86_400)) // 2 Ara 00:00 yerel
    }

    @Test
    fun `last 30 days starts 29 days before today`() {
        val (from, _) = StatsPeriod.MONTH.range(today, zone)!!
        assertEquals(LocalDate.of(2026, 11, 2).atStartOfDay(zone).toInstant(), from)
    }

    @Test
    fun `all time has no range`() {
        assertNull(StatsPeriod.ALL.range(today, zone))
    }
}
