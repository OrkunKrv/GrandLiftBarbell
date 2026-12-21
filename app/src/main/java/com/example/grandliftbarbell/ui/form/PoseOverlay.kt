package com.example.grandliftbarbell.ui.form

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.grandliftbarbell.ui.theme.Background
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import kotlin.math.max

/**
 * Kamera önizlemesinin üstüne bulunan iskeleti çizer.
 *
 * [frame] bilerek lambda: poz saniyede 20-30 kez değişiyor ve değeri doğrudan parametre olarak
 * alsaydık her karede bu bileşen (ve üstündeki ağaç) yeniden bestelenirdi. Lambda, durumu çizim
 * aşamasının içinde okutuyor; Compose o zaman besteleme ve yerleşimi atlayıp yalnız yeniden çiziyor.
 */
@Composable
internal fun PoseOverlay(frame: () -> PoseFrame?, modifier: Modifier = Modifier) {
    val boneColor = MaterialTheme.colorScheme.primary
    val jointColor = MaterialTheme.colorScheme.onPrimary
    Canvas(modifier = modifier) {
        val pose = frame() ?: return@Canvas
        val bone = BONE_WIDTH.toPx()
        val joint = JOINT_RADIUS.toPx()

        val crop = poseCropTransform(size.width, size.height, pose.sourceAspect)
        fun PosePoint.toOffset() = Offset(crop.left + x * crop.width, crop.top + y * crop.height)

        POSE_BONES.forEach { (from, to) ->
            val a = pose[from]?.takeIf { it.isVisible } ?: return@forEach
            val b = pose[to]?.takeIf { it.isVisible } ?: return@forEach
            drawLine(
                color = boneColor,
                start = a.toOffset(),
                end = b.toOffset(),
                strokeWidth = bone,
                cap = StrokeCap.Round,
            )
        }

        pose.joints.values.forEach { point ->
            if (point.isVisible) drawCircle(color = jointColor, radius = joint, center = point.toOffset())
        }
    }
}

private val PosePoint.isVisible: Boolean get() = confidence >= MIN_JOINT_CONFIDENCE

/**
 * Normalize poz kutusunun ekrandaki yeri ve büyüklüğü.
 *
 * @property left kutunun sol kenarının ekrandaki x'i; kadraj yanlardan kırpılmışsa negatif.
 * @property top aynısı üst kenar için.
 * @property width 0..1 aralığındaki x'in karşılığı olan genişlik (ölçek).
 */
internal data class PoseCrop(val left: Float, val top: Float, val width: Float, val height: Float)

/**
 * Analiz karesini `PreviewView.ScaleType.FILL_CENTER` gibi yerleştirir: oranı bozmadan kutuyu
 * tamamen dolduracak kadar büyütür, taşan tarafı iki uçtan eşit kırpar.
 *
 * Çizim tarafından ayrı bir fonksiyon olarak duruyor çünkü yanlış olduğunda belirtisi "iskelet
 * görüntüyle biraz kaymış" oluyor — gözle ayırması zor, testle kolay (bkz. `PoseOverlayTest`).
 *
 * @param sourceAspect analiz karesinin en/boy oranı ([PoseFrame.sourceAspect]).
 */
internal fun poseCropTransform(viewWidth: Float, viewHeight: Float, sourceAspect: Float): PoseCrop {
    // Normalize kutusu: genişlik 1, yükseklik 1/oran. Ekrana sığdıran değil, dolduran ölçek seçiliyor.
    val boxHeight = 1f / sourceAspect
    val scale = max(viewWidth, viewHeight / boxHeight)
    val width = scale
    val height = boxHeight * scale
    return PoseCrop(
        left = (viewWidth - width) / 2f,
        top = (viewHeight - height) / 2f,
        width = width,
        height = height,
    )
}

/** Kalınlıklar form animasyonundakinden (FormDemo) ince: orada figür tek başına, burada görüntünün üstünde. */
private val BONE_WIDTH = 4.dp
private val JOINT_RADIUS = 3.dp

// Önizleme: gerçek kamera olmadan çizimin doğru durup durmadığına bakmak için elle kurulmuş,
// hafifçe çömelmiş, önden duran bir figür. Koordinatlar 0..1 (bkz. PoseFrame).
private val PREVIEW_POSE = PoseFrame(
    sourceAspect = 3f / 4f,
    joints = mapOf(
        PoseJoint.NOSE to PosePoint(0.50f, 0.16f, 1f),
        PoseJoint.LEFT_SHOULDER to PosePoint(0.40f, 0.26f, 1f),
        PoseJoint.RIGHT_SHOULDER to PosePoint(0.60f, 0.26f, 1f),
        PoseJoint.LEFT_ELBOW to PosePoint(0.36f, 0.38f, 1f),
        PoseJoint.RIGHT_ELBOW to PosePoint(0.64f, 0.38f, 1f),
        PoseJoint.LEFT_WRIST to PosePoint(0.38f, 0.49f, 1f),
        PoseJoint.RIGHT_WRIST to PosePoint(0.62f, 0.49f, 1f),
        PoseJoint.LEFT_HIP to PosePoint(0.44f, 0.52f, 1f),
        PoseJoint.RIGHT_HIP to PosePoint(0.56f, 0.52f, 1f),
        PoseJoint.LEFT_KNEE to PosePoint(0.42f, 0.70f, 1f),
        PoseJoint.RIGHT_KNEE to PosePoint(0.58f, 0.70f, 1f),
        PoseJoint.LEFT_ANKLE to PosePoint(0.43f, 0.88f, 1f),
        PoseJoint.RIGHT_ANKLE to PosePoint(0.57f, 0.88f, 1f),
        PoseJoint.LEFT_HEEL to PosePoint(0.42f, 0.91f, 1f),
        PoseJoint.RIGHT_HEEL to PosePoint(0.58f, 0.91f, 1f),
        PoseJoint.LEFT_FOOT to PosePoint(0.46f, 0.93f, 1f),
        PoseJoint.RIGHT_FOOT to PosePoint(0.54f, 0.93f, 1f),
    ),
)

@Preview(widthDp = 240, heightDp = 400)
@Composable
private fun PoseOverlayPreview() {
    GrandLiftBarbellTheme {
        PoseOverlay(
            frame = { PREVIEW_POSE },
            modifier = Modifier.fillMaxSize().background(Background),
        )
    }
}

/** Kadrajın önizlemeden geniş olduğu hâl: iskelet yanlardan kırpılmış görünmeli. */
@Preview(widthDp = 400, heightDp = 240)
@Composable
private fun PoseOverlayWidePreview() {
    GrandLiftBarbellTheme {
        PoseOverlay(
            frame = { PREVIEW_POSE },
            modifier = Modifier.size(400.dp, 240.dp).background(Background),
        )
    }
}

