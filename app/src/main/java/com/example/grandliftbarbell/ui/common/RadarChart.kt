package com.example.grandliftbarbell.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Kılavuz halkaları: %25, %50, %75, %100. */
private const val RINGS = 4

/** Etiketlerle grafik arasındaki boşluk. */
private val LabelGap = 10.dp

/** Etiketler için kenarlarda bırakılan yer. */
private val LabelSpace = 28.dp

/**
 * Radar (altıgen) grafik. İlk eksen tepededir, diğerleri saat yönünde dizilir.
 *
 * @param values 0–100 arası değerler, [labels] ile aynı sırada.
 * @param description Ekran okuyucu için grafiğin metin karşılığı.
 */
@Composable
fun RadarChart(
    values: List<Double>,
    labels: List<String>,
    description: String,
    modifier: Modifier = Modifier,
) {
    require(values.size == labels.size && values.size >= 3) { "Radar chart needs ≥3 axes with labels" }

    val accent = MaterialTheme.colorScheme.primary
    val gridColor = GrandLiftTheme.colors.divider
    val axisColor = MaterialTheme.colorScheme.outline
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val textMeasurer = rememberTextMeasurer()

    // Dönem değişince şekil yumuşakça yeni değerlere geçer. Eksen sayısı sabit, döngüde çağırmak güvenli.
    val animated = values.map { animateFloatAsState(it.toFloat().coerceIn(0f, 100f), tween(450), label = "radar").value }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.1f)
            .semantics { contentDescription = description },
    ) {
        val n = values.size
        val center = Offset(size.width / 2, size.height / 2)
        val radius = minOf(size.width, size.height) / 2 - LabelSpace.toPx() - LabelGap.toPx()

        fun point(axis: Int, fraction: Float): Offset {
            val angle = -PI / 2 + 2 * PI * axis / n
            return Offset(
                center.x + (cos(angle) * radius * fraction).toFloat(),
                center.y + (sin(angle) * radius * fraction).toFloat(),
            )
        }

        fun polygon(fractionOf: (Int) -> Float) = Path().apply {
            for (i in 0 until n) {
                val p = point(i, fractionOf(i))
                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
            close()
        }

        val hairline = 1.dp.toPx()

        // Kılavuz: iç halkalar kesikli, dış halka düz
        for (ring in 1..RINGS) {
            val f = ring.toFloat() / RINGS
            drawPath(
                polygon { f },
                gridColor,
                style = Stroke(
                    width = hairline,
                    pathEffect = if (ring < RINGS) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())) else null,
                ),
            )
        }
        for (i in 0 until n) drawLine(gridColor, center, point(i, 1f), strokeWidth = hairline)

        // Veri
        if (animated.any { it > 0f }) {
            val shape = polygon { animated[it] / 100f }
            drawPath(shape, accent.copy(alpha = 0.22f))
            drawPath(shape, accent, style = Stroke(width = 2.dp.toPx()))
            for (i in 0 until n) {
                val p = point(i, animated[i] / 100f)
                drawCircle(accent, radius = 3.5.dp.toPx(), center = p)
            }
        } else {
            drawCircle(axisColor, radius = 2.dp.toPx(), center = center)
        }

        // Etiketler: köşenin dışında, köşenin bulunduğu tarafa doğru hizalı
        for (i in 0 until n) {
            val layout = textMeasurer.measure(labels[i], labelStyle)
            val angle = -PI / 2 + 2 * PI * i / n
            val cx = cos(angle).toFloat()
            val cy = sin(angle).toFloat()
            val anchor = point(i, 1f) + Offset(cx * LabelGap.toPx(), cy * LabelGap.toPx())
            val w = layout.size.width.toFloat()
            val h = layout.size.height.toFloat()
            val x = when {
                abs(cx) < 0.1f -> anchor.x - w / 2
                cx > 0 -> anchor.x
                else -> anchor.x - w
            }
            val y = when {
                abs(cy) > 0.9f -> if (cy < 0) anchor.y - h else anchor.y
                else -> anchor.y - h / 2
            }
            drawText(layout, topLeft = Offset(x.coerceIn(0f, size.width - w), y.coerceIn(0f, size.height - h)))
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF121A2B)
@Composable
private fun RadarChartPreview() {
    GrandLiftBarbellTheme {
        RadarChart(
            values = listOf(100.0, 72.0, 55.0, 64.0, 88.0, 20.0),
            labels = listOf("Chest", "Back", "Shoulders", "Arms", "Legs", "Core"),
            description = "",
        )
    }
}
