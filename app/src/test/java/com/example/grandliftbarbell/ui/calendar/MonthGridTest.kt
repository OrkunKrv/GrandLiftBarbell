package com.example.grandliftbarbell.ui.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class MonthGridTest {

    @Test
    fun `december 2026 starting on monday`() {
        // 1 Aralık 2026 Salı: önde 1 boş hücre. 1 + 31 = 32 → 35'e tamamlanır.
        val grid = monthGrid(YearMonth.of(2026, 12), DayOfWeek.MONDAY)
        assertEquals(35, grid.size)
        assertNull(grid[0])
        assertEquals(LocalDate.of(2026, 12, 1), grid[1])
        assertEquals(LocalDate.of(2026, 12, 31), grid[31])
        assertNull(grid[34])
    }

    @Test
    fun `december 2026 starting on sunday`() {
        val grid = monthGrid(YearMonth.of(2026, 12), DayOfWeek.SUNDAY)
        assertNull(grid[1])
        assertEquals(LocalDate.of(2026, 12, 1), grid[2])
        assertEquals(35, grid.size)
    }

    @Test
    fun `month that fits exactly has no padding`() {
        // Şubat 2027: 1'i Pazartesi, 28 gün → tam 4 satır.
        val grid = monthGrid(YearMonth.of(2027, 2), DayOfWeek.MONDAY)
        assertEquals(28, grid.size)
        assertEquals(LocalDate.of(2027, 2, 1), grid.first())
        assertEquals(LocalDate.of(2027, 2, 28), grid.last())
    }

    @Test
    fun `grid is always whole weeks`() {
        for (m in 1..12) for (first in DayOfWeek.entries) {
            assertEquals(0, monthGrid(YearMonth.of(2026, m), first).size % 7)
        }
    }

    @Test
    fun `week days start from the given day`() {
        assertEquals(DayOfWeek.SUNDAY, weekDays(DayOfWeek.SUNDAY).first())
        assertEquals(DayOfWeek.SATURDAY, weekDays(DayOfWeek.SUNDAY).last())
    }
}
