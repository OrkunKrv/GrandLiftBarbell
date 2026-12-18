package com.example.grandliftbarbell.ui.auth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme

/**
 * Marka işareti: yandan görünen bir halter. Hazır ikon yerine çizim, anatomi görselinde olduğu gibi
 * (karar 3) — tek renkle ölçeklenir, lisans derdi yok.
 *
 * Verilen genişliğin yarısı kadar yükselir; kutuyu çağıran belirler ([Modifier.width] yeter).
 * Şekil orantılarla kurulu, yani 40 dp'de de 200 dp'de de aynı görünür.
 */
@Composable
fun BarbellMark(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    barColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Canvas(modifier = modifier.aspectRatio(BAR_ASPECT)) {
        val w = size.width
        val h = size.height
        val cy = h / 2f

        // Önce bar: plakalar üstüne binsin.
        val barHalf = h * 0.055f
        drawRoundRect(
            color = barColor,
            topLeft = Offset(0f, cy - barHalf),
            size = Size(w, barHalf * 2),
            cornerRadius = CornerRadius(barHalf),
        )

        val plateRadius = CornerRadius(w * 0.012f)
        // Dışarıdan içeri: küçük plaka dışta, büyük içte (gerçekte de ağır plaka içeri dizilir).
        plates.forEach { plate ->
            val plateHalf = h * plate.heightFraction / 2f
            val plateWidth = w * plate.widthFraction
            val plateColor = color.copy(alpha = plate.alpha)
            listOf(w * plate.inset, w * (1f - plate.inset) - plateWidth).forEach { x ->
                drawRoundRect(
                    color = plateColor,
                    topLeft = Offset(x, cy - plateHalf),
                    size = Size(plateWidth, plateHalf * 2),
                    cornerRadius = plateRadius,
                )
            }
        }
    }
}

/** Barın bir ucundaki tek plaka. [inset] plakanın sol kenarının bara uzaklığı (genişliğin oranı). */
private data class Plate(
    val inset: Float,
    val widthFraction: Float,
    val heightFraction: Float,
    val alpha: Float,
)

private val plates = listOf(
    Plate(inset = 0.055f, widthFraction = 0.075f, heightFraction = 0.44f, alpha = 0.5f),
    Plate(inset = 0.170f, widthFraction = 0.090f, heightFraction = 0.82f, alpha = 1f),
)

/** Genişlik / yükseklik. Markanın her yerde aynı durması için tek yerde. */
private const val BAR_ASPECT = 2f

/**
 * Markanın uygulama ikonu gibi duran hâli: yuvarlatılmış kare zemin içinde halter.
 * Karşılama ekranının tepesinde kullanılır.
 */
@Composable
fun BarbellBadge(modifier: Modifier = Modifier, size: Dp = 88.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), MaterialTheme.shapes.large),
        contentAlignment = Alignment.Center,
    ) {
        BarbellMark(modifier = Modifier.width(size * 0.62f))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E, widthDp = 220, heightDp = 140)
@Composable
private fun BarbellMarkPreview() {
    GrandLiftBarbellTheme {
        BarbellMark(modifier = Modifier.padding(20.dp).width(180.dp))
    }
}
