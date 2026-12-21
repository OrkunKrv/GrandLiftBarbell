package com.example.grandliftbarbell.ui.form

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions

/**
 * CameraX'in kare akışını ML Kit'e verip bulunan iskeleti [onPose] ile bildirir.
 *
 * Görüntü cihazdan çıkmaz (karar 55): model uygulamanın içinde koşuyor, kareler ne diske yazılıyor
 * ne bir yere gönderiliyor. Elde kalan tek şey eklem koordinatları, o da sadece bellekte.
 *
 * `STREAM_MODE` canlı akış için: model önceki karede bulduğu iskeleti başlangıç tahmini olarak
 * kullanıyor, bu hem daha hızlı hem de noktalar kareden kareye daha az titriyor.
 *
 * @param mirrored ön kamera mı. Önizleme ön kamerayı aynalayarak gösteriyor ama analize gelen kare
 * aynalanmamış; bu bayrak açıkken x burada çevriliyor, böylece [PoseFrame] doğrudan ekranda görünen
 * uzayda oluyor ve çizim tarafının aynalamadan haberi olmuyor.
 * @param onPose **analiz iş parçacığından** çağrılır, ana iş parçacığından değil.
 */
internal class PoseAnalyzer(
    private val mirrored: Boolean,
    private val onPose: (PoseFrame?) -> Unit,
) : ImageAnalysis.Analyzer {

    private val detector = PoseDetection.getClient(
        PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build(),
    )

    // Kotlin'ın `kotlin.OptIn`'i burada yetmiyor: CameraX'in işareti Java tarafında tanımlı,
    // lint (`UnsafeOptInUsageError`) androidx sürümünü şart koşuyor.
    @OptIn(markerClass = [ExperimentalGetImage::class])
    override fun analyze(proxy: ImageProxy) {
        // `proxy.image` deneysel API olarak işaretli ama ML Kit'e kareyi kopyasız veren yol bu;
        // alternatifi (`proxy.toBitmap()`) her karede bir bitmap üretiyor.
        val media = proxy.image
        if (media == null) {
            proxy.close()
            return
        }

        val rotation = proxy.imageInfo.rotationDegrees
        // ML Kit sonucu **döndürülmüş** (dik) kare uzayında veriyor, dolayısıyla normalize ederken
        // bölünecek ölçü de dik karenin ölçüsü: 90/270'te sensörün eni ile boyu yer değiştiriyor.
        val uprightWidth = if (rotation == 90 || rotation == 270) proxy.height else proxy.width
        val uprightHeight = if (rotation == 90 || rotation == 270) proxy.width else proxy.height

        detector.process(InputImage.fromMediaImage(media, rotation))
            .addOnSuccessListener { pose -> onPose(pose.toFrame(uprightWidth, uprightHeight, mirrored)) }
            // Tek karenin başarısızlığı ekranı boşaltır, akışı durdurmaz: bir sonraki kare gelir.
            .addOnFailureListener { onPose(null) }
            // Kare her hâlükârda kapanmalı, yoksa akış ikinci karede tıkanıyor.
            .addOnCompleteListener { proxy.close() }
    }

    /** Modeli serbest bırakır. Ekrandan çıkarken çağrılmazsa model bellekte kalır. */
    fun close() {
        detector.close()
    }
}

private fun Pose.toFrame(width: Int, height: Int, mirrored: Boolean): PoseFrame? {
    if (width <= 0 || height <= 0) return null
    val joints = buildMap {
        PoseJoint.entries.forEach { joint ->
            val landmark = getPoseLandmark(joint.landmarkType) ?: return@forEach
            val x = landmark.position.x / width
            put(
                joint,
                PosePoint(
                    x = if (mirrored) 1f - x else x,
                    y = landmark.position.y / height,
                    confidence = landmark.inFrameLikelihood,
                ),
            )
        }
    }
    return PoseFrame(joints = joints, sourceAspect = width.toFloat() / height)
}

/** [PoseJoint] ile ML Kit'in nokta numaraları arasındaki tek eşleşme yeri. Testten görünür. */
internal val PoseJoint.landmarkType: Int
    get() = when (this) {
        PoseJoint.NOSE -> PoseLandmark.NOSE
        PoseJoint.LEFT_SHOULDER -> PoseLandmark.LEFT_SHOULDER
        PoseJoint.RIGHT_SHOULDER -> PoseLandmark.RIGHT_SHOULDER
        PoseJoint.LEFT_ELBOW -> PoseLandmark.LEFT_ELBOW
        PoseJoint.RIGHT_ELBOW -> PoseLandmark.RIGHT_ELBOW
        PoseJoint.LEFT_WRIST -> PoseLandmark.LEFT_WRIST
        PoseJoint.RIGHT_WRIST -> PoseLandmark.RIGHT_WRIST
        PoseJoint.LEFT_HIP -> PoseLandmark.LEFT_HIP
        PoseJoint.RIGHT_HIP -> PoseLandmark.RIGHT_HIP
        PoseJoint.LEFT_KNEE -> PoseLandmark.LEFT_KNEE
        PoseJoint.RIGHT_KNEE -> PoseLandmark.RIGHT_KNEE
        PoseJoint.LEFT_ANKLE -> PoseLandmark.LEFT_ANKLE
        PoseJoint.RIGHT_ANKLE -> PoseLandmark.RIGHT_ANKLE
        PoseJoint.LEFT_HEEL -> PoseLandmark.LEFT_HEEL
        PoseJoint.RIGHT_HEEL -> PoseLandmark.RIGHT_HEEL
        PoseJoint.LEFT_FOOT -> PoseLandmark.LEFT_FOOT_INDEX
        PoseJoint.RIGHT_FOOT -> PoseLandmark.RIGHT_FOOT_INDEX
    }
