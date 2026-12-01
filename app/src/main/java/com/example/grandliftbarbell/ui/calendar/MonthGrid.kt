package com.example.grandliftbarbell.ui.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * Ay görünümünün hücreleri, satır satır (7'nin katı). Ay dışındaki baş/son hücreler `null`.
 *
 * @param firstDayOfWeek Haftanın ilk günü; bölgeye göre değişir (TR: Pazartesi, US: Pazar).
 */
fun monthGrid(month: YearMonth, firstDayOfWeek: DayOfWeek): List<LocalDate?> {
    val first = month.atDay(1)
    val leading = (first.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val days = (1..month.lengthOfMonth()).map { month.atDay(it) }
    val trailing = (7 - (leading + days.size) % 7) % 7
    return List(leading) { null } + days + List(trailing) { null }
}

/** [firstDayOfWeek]'ten başlayarak haftanın 7 günü. */
fun weekDays(firstDayOfWeek: DayOfWeek): List<DayOfWeek> = List(7) { firstDayOfWeek.plus(it.toLong()) }
