package com.example.grandliftbarbell.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.WeightUnit
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Ağırlığı kullanıcının biriminde, en fazla 1 ondalıkla yazar (karar #12). Birim eki eklemez.
 * Tam sayılarda ondalık gösterilmez: 80.0 -> "80", 61.23 -> "61.2" (TR: "61,2").
 */
fun formatWeight(kg: Double, unit: WeightUnit, locale: Locale = Locale.getDefault()): String =
    NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 1
    }.format(unit.fromKg(kg))

/** Hacim gibi büyük değerler için: ondalıksız, binlik ayraçlı. 12450.0 -> "12,450" (TR: "12.450"). */
fun formatVolume(kg: Double, unit: WeightUnit, locale: Locale = Locale.getDefault()): String =
    NumberFormat.getIntegerInstance(locale).format(unit.fromKg(kg))

@Composable
@ReadOnlyComposable
fun unitLabel(unit: WeightUnit): String = when (unit) {
    WeightUnit.KG -> stringResource(R.string.unit_kg)
    WeightUnit.LB -> stringResource(R.string.unit_lb)
}

/** 64 -> "1h 4min" / "1sa 4dk", 45 -> "45min" / "45dk". */
@Composable
@ReadOnlyComposable
fun formatDuration(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) stringResource(R.string.duration_h_min, h, m) else stringResource(R.string.duration_min, m)
}

/** "Bugün", "Dün" ya da "Pzt, 24 Kas" / "Mon, 24 Nov". Geçen yıldan eskiyse yıl da yazılır. */
@Composable
fun formatWorkoutDate(instant: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
    val locale = LocalConfiguration.current.locales[0]
    val date = instant.atZone(zone).toLocalDate()
    val today = LocalDate.now(zone)
    return when (date) {
        today -> stringResource(R.string.today)
        today.minusDays(1) -> stringResource(R.string.yesterday)
        else -> {
            val pattern = if (date.year == today.year) "EEE, d MMM" else "d MMM yyyy"
            DateTimeFormatter.ofPattern(pattern, locale).format(date)
        }
    }
}

/** Antrenman detayının başlığı: "Pazartesi, 30 Kasım 2026 · 18:42" / "Monday, 30 November 2026 · 6:42 PM". */
@Composable
fun formatWorkoutDateTime(instant: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
    val locale = LocalConfiguration.current.locales[0]
    val dateTime = instant.atZone(zone)
    val date = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale).format(dateTime)
    val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(dateTime)
    return "$date · $time"
}

/** Grafik ekseni gibi dar yerler için: "24 Kas" / "24 Nov". */
@Composable
fun formatShortDate(instant: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
    val locale = LocalConfiguration.current.locales[0]
    return DateTimeFormatter.ofPattern("d MMM", locale).format(instant.atZone(zone))
}

/** Aktif antrenman sayacı: 245 -> "4:05", 3725 -> "1:02:05". */
fun formatElapsed(totalSeconds: Long): String {
    val s = totalSeconds.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(Locale.ROOT, h, m, sec) else "%d:%02d".format(Locale.ROOT, m, sec)
}
