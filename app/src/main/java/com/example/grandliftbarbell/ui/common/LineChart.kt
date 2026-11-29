package com.example.grandliftbarbell.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.tabular
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

private const val GRID_LINES = 3

/** Sağdaki eksen etiketlerine ayrılan genişlik. */
private val AxisWidth = 44.dp

/** İlk/son nokta kenara yapışmasın diye bırakılan boşluk. */
private val PlotInset = 8.dp

/**
 * Basit çizgi grafik. Noktalar eşit aralıklı dizilir (her nokta bir antrenman).
 * Dokunma/sürükleme ile en yakın nokta seçilir; seçili değeri göstermek çağıranın işi.
 *
 * @param values Eski → yeni sıralı değerler.
 * @param formatAxis Sağdaki eksen etiketleri için.
 */
@Composable
fun LineChart(
    values: List<Double>,
    selectedIndex: Int?,
    onSelect: (Int) -> Unit,
    formatAxis: (Double) -> String,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = GrandLiftTheme.colors.divider
    val background = MaterialTheme.colorScheme.surfaceContainer
    val labelStyle = MaterialTheme.typography.labelSmall.tabular.copy(color = GrandLiftTheme.colors.textTertiary)
    val textMeasurer = rememberTextMeasurer()

    val (yMin, yMax) = axisRange(values)

    /** Dokunulan x konumuna en yakın noktanın index'i. */
    fun indexAt(xInPlot: Float, plotWidth: Float): Int {
        if (values.size <= 1 || plotWidth <= 0f) return 0
        val step = plotWidth / (values.size - 1)
        return (xInPlot / step).roundToInt().coerceIn(0, values.lastIndex)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .pointerInput(values) {
                val inset = PlotInset.toPx()
                val plotWidth = size.width - AxisWidth.toPx() - inset * 2
                detectTapGestures { onSelect(indexAt(it.x - inset, plotWidth)) }
            }
            .pointerInput(values) {
                val inset = PlotInset.toPx()
                val plotWidth = size.width - AxisWidth.toPx() - inset * 2
                detectHorizontalDragGestures { change, _ -> onSelect(indexAt(change.position.x - inset, plotWidth)) }
            },
    ) {
        if (values.isEmpty()) return@Canvas

        val axisWidth = AxisWidth.toPx()
        val inset = PlotInset.toPx()
        val top = 8.dp.toPx()
        val bottom = size.height - 8.dp.toPx()
        val plotLeft = inset
        val plotRight = size.width - axisWidth - inset
        val plotWidth = plotRight - plotLeft

        fun y(value: Double): Float =
            (bottom - (value - yMin) / (yMax - yMin) * (bottom - top)).toFloat()

        fun x(index: Int): Float =
            if (values.size == 1) plotLeft + plotWidth / 2 else plotLeft + plotWidth * index / (values.size - 1)

        // Yatay kılavuz çizgileri + etiketler
        repeat(GRID_LINES) { i ->
            val value = yMin + (yMax - yMin) * i / (GRID_LINES - 1)
            val gy = y(value)
            drawLine(gridColor, Offset(0f, gy), Offset(size.width - axisWidth, gy), strokeWidth = 1.dp.toPx())
            val layout = textMeasurer.measure(formatAxis(value), labelStyle)
            drawText(
                layout,
                topLeft = Offset(
                    size.width - layout.size.width,
                    (gy - layout.size.height / 2).coerceIn(0f, size.height - layout.size.height),
                ),
            )
        }

        // Seçili noktanın dikey çizgisi
        selectedIndex?.takeIf { it in values.indices }?.let { i ->
            drawLine(gridColor, Offset(x(i), top), Offset(x(i), bottom), strokeWidth = 1.dp.toPx())
        }

        // Çizgi
        if (values.size > 1) {
            val path = Path().apply {
                values.forEachIndexed { i, v -> if (i == 0) moveTo(x(i), y(v)) else lineTo(x(i), y(v)) }
            }
            drawPath(path, lineColor, style = Stroke(width = 2.5.dp.toPx()))
        }

        // Noktalar: içi zemin renginde halka, seçili olan dolu ve büyük
        values.forEachIndexed { i, v ->
            val center = Offset(x(i), y(v))
            if (i == selectedIndex) {
                drawCircle(lineColor, radius = 6.dp.toPx(), center = center)
            } else {
                drawCircle(background, radius = 4.dp.toPx(), center = center)
                drawCircle(lineColor, radius = 4.dp.toPx(), center = center, style = Stroke(2.dp.toPx()))
            }
        }
    }
}

/**
 * Eksen aralığı: kılavuz çizgileri yuvarlak değerlere denk gelsin diye adım 1, 2, 2.5, 5 × 10ⁿ
 * şeklinde seçilir. Örn. 72.5–75 kg → 72 / 74 / 76.
 */
internal fun axisRange(values: List<Double>): Pair<Double, Double> {
    val min = values.minOrNull() ?: 0.0
    val max = values.maxOrNull() ?: 0.0
    val intervals = GRID_LINES - 1
    if (max <= min) {
        // Tek değer (ya da hepsi aynı): değer ortadaki çizgiye gelsin, alta yapışmasın.
        val step = niceStep(maxOf(max * 0.1, 1.0))
        val low = (floor(min / step) * step - step).coerceAtLeast(0.0)
        return low to low + step * intervals
    }
    var step = niceStep((max - min) / intervals)
    var low = floor(min / step) * step
    while (low + step * intervals < max) {
        step = niceStep(step * 1.01)
        low = floor(min / step) * step
    }
    return low.coerceAtLeast(0.0) to low.coerceAtLeast(0.0) + step * intervals
}

private fun niceStep(raw: Double): Double {
    val magnitude = 10.0.pow(floor(log10(raw)))
    val fraction = raw / magnitude
    val nice = when {
        fraction <= 1.0 -> 1.0
        fraction <= 2.0 -> 2.0
        fraction <= 2.5 -> 2.5
        fraction <= 5.0 -> 5.0
        else -> 10.0
    }
    return nice * magnitude
}

@Preview(showBackground = true, backgroundColor = 0xFF121A2B)
@Composable
private fun LineChartPreview() {
    GrandLiftBarbellTheme {
        LineChart(
            values = listOf(60.0, 65.0, 65.0, 70.0, 72.5, 70.0, 75.0),
            selectedIndex = 6,
            onSelect = {},
            formatAxis = { it.roundToInt().toString() },
        )
    }
}
