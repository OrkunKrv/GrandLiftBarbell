package com.example.grandliftbarbell.ui.exercise.anatomy

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.Spacing

/**
 * Hareketin form animasyonu: yandan görünüşte stilize bir figür hareketi döngüde tekrarlar.
 *
 * Kullanıcının kendi videosu varsa bu gösterilmez (bkz. hareket detayı); yerleşik animasyon video
 * olmayan hareketler için duruyor. Kas haritası gibi bu da dekoratif, metin içermiyor.
 */
@Composable
internal fun ExerciseFormDemo(demo: FormDemo, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "form-demo")
    // Kareler arası yumuşatma poseAt içinde; buradaki ilerleme bilerek doğrusal.
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = demo.cycleMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "progress",
    )

    val body = MaterialTheme.colorScheme.outline
    val colors = DemoColors(
        body = body,
        // Çalışan uzuv bir ton açık: alt pozisyonda kol gövdenin siluetine giriyor, aynı renkte
        // olsa hareket okunmaz olurdu. Oran kas haritasındaki ikincil kas karışımıyla aynı.
        arm = lerp(body, MaterialTheme.colorScheme.primary, ARM_MIX),
        scenery = MaterialTheme.colorScheme.surfaceContainerHighest,
        load = MaterialTheme.colorScheme.primary,
    )

    // Kutunun oranı harekete göre değişiyor (yatan figür geniş, ayakta duran dar ve yüksek), o
    // yüzden genişliği kaplamak yerine yüksekliği sınırlıyoruz: ekranda her hareket aynı boyda
    // duruyor, dar olanı ortalanıyor.
    BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val ratio = demo.width / demo.height
        val width = minOf(maxWidth, MAX_HEIGHT * ratio)
        Canvas(modifier = Modifier.width(width).aspectRatio(ratio)) {
            val pose = demo.poseAt(progress)
            scale(size.width / demo.width, pivot = Offset.Zero) {
                drawScenery(demo, colors.scenery)
                drawFigure(pose, colors)
                if (demo.load) drawBarbell(pose.wrist, colors.load)
            }
        }
    }
}

private data class DemoColors(val body: Color, val arm: Color, val scenery: Color, val load: Color)

/**
 * Zemin ve hareketin arkasındaki sabit öğeler. Bench'in pedi ile barfiks barı tek bir harekette
 * kullanıldığı için ölçüleri burada sabit; ikisi de kendi hareketinin kutusuna göre verilmiş.
 */
private fun DrawScope.drawScenery(demo: FormDemo, color: Color) {
    drawLine(
        color = color,
        start = Offset(FLOOR_INSET + 2f, demo.floorY),
        end = Offset(demo.width - FLOOR_INSET - 2f, demo.floorY),
        strokeWidth = 2f,
        cap = StrokeCap.Round,
    )
    when (demo.scenery) {
        FormScenery.FLOOR -> Unit

        FormScenery.BENCH -> {
            drawRoundRect(
                color = color,
                topLeft = Offset(26f, 76f),
                size = Size(102f, 8f),
                cornerRadius = CornerRadius(4f),
            )
            listOf(44f, 116f).forEach { x ->
                drawLine(
                    color = color,
                    start = Offset(x, 84f),
                    end = Offset(x, demo.floorY),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round,
                )
            }
        }

        // Bar elin hizasında; dikmeler kutunun üstünden çıkıyor, sehpanın tamamı görünmüyor.
        FormScenery.PULL_UP_BAR -> {
            val y = PULL_UP_GRIP.y
            drawLine(
                color = color,
                start = Offset(15f, y),
                end = Offset(115f, y),
                strokeWidth = 4f,
                cap = StrokeCap.Round,
            )
            listOf(15f, 115f).forEach { x ->
                drawLine(color = color, start = Offset(x, y), end = Offset(x, 0f), strokeWidth = 4f)
            }
        }
    }
}

private fun DrawScope.drawFigure(pose: Pose, colors: DemoColors) {
    val color = colors.body
    limb(pose.hip, pose.knee, THIGH, color)
    limb(pose.knee, pose.ankle, SHIN, color)
    limb(pose.ankle, pose.toe, FOOT, color)
    limb(pose.shoulder, pose.hip, TORSO, color)
    limb(pose.neck, pose.shoulder, TORSO, color)
    // Kol gövdenin üstünde ama başın altında: baş üstüne uzanan harekette (press, barfiks) kol
    // başın hizasından geçiyor, üste çizilse yüzü ortadan ikiye bölerdi.
    limb(pose.shoulder, pose.elbow, ARM, colors.arm)
    limb(pose.elbow, pose.wrist, ARM, colors.arm)
    drawCircle(color = color, radius = HEAD_RADIUS, center = pose.head)
}

/** Yandan görünüşte bar, plakasıyla birlikte gövdenin önünde kaldığı için en üste çizilir. */
private fun DrawScope.drawBarbell(wrist: Offset, color: Color) {
    drawCircle(color = color, radius = PLATE_RADIUS, center = wrist, style = Stroke(width = 1.5f))
    drawCircle(color = color, radius = BAR_RADIUS, center = wrist)
}

private fun DrawScope.limb(from: Offset, to: Offset, width: Float, color: Color) {
    drawLine(color = color, start = from, end = to, strokeWidth = width, cap = StrokeCap.Round)
}

/** Ayakta duran figür kartın içinde kaybolmasın diye yüksek; yatan figürü zaten genişlik sınırlar. */
private val MAX_HEIGHT = 260.dp
private const val HEAD_RADIUS = 8.5f
private const val TORSO = 14f
private const val THIGH = 10f
private const val SHIN = 7f
private const val FOOT = 5f
private const val ARM = 7f
private const val PLATE_RADIUS = 9f
private const val BAR_RADIUS = 3.5f
private const val ARM_MIX = 0.45f

@Preview(showBackground = true, backgroundColor = 0xFF121A2B, widthDp = 320)
@Composable
private fun ExerciseFormDemoBenchPreview() {
    GrandLiftBarbellTheme {
        ExerciseFormDemo(
            demo = checkNotNull(formDemoFor("Bench Press")),
            modifier = Modifier.padding(Spacing.l),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF121A2B, widthDp = 320)
@Composable
private fun ExerciseFormDemoSquatPreview() {
    GrandLiftBarbellTheme {
        ExerciseFormDemo(
            demo = checkNotNull(formDemoFor("Squat")),
            modifier = Modifier.padding(Spacing.l),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF121A2B, widthDp = 320)
@Composable
private fun ExerciseFormDemoPullUpPreview() {
    GrandLiftBarbellTheme {
        ExerciseFormDemo(
            demo = checkNotNull(formDemoFor("Pull-Up")),
            modifier = Modifier.padding(Spacing.l),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF121A2B, widthDp = 320)
@Composable
private fun ExerciseFormDemoPushUpPreview() {
    GrandLiftBarbellTheme {
        ExerciseFormDemo(
            demo = checkNotNull(formDemoFor("Push-Up")),
            modifier = Modifier.padding(Spacing.l),
        )
    }
}
