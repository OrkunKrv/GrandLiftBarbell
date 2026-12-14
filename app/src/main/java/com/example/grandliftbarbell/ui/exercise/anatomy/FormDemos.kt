package com.example.grandliftbarbell.ui.exercise.anatomy

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import com.example.grandliftbarbell.domain.model.exerciseNameKey

// Yerleşik form animasyonlarının çizim verisi. Kas haritasının (BodyMapPaths) aksine burada şekil
// değil eklem yeri tutuluyor: animasyon için iki path'i birbirine dönüştürmek yerine eklemleri
// kaydırmak hem daha sağlam hem de harekete daha çok benziyor.
//
// Koordinatlar: yandan görünüş, [DEMO_WIDTH] x [DEMO_HEIGHT] birimlik alan. Baş solda, ayaklar sağda.
// Zemin y = 112. Bir pozu değiştirince sonucu FormDemo.kt'deki önizlemede görebilirsiniz.

internal const val DEMO_WIDTH = 200f
internal const val DEMO_HEIGHT = 120f

/** Figürün bir andaki hâli: tek kol ve tek bacak çizilir (yandan görünüşte diğerleri arkada kalır). */
internal data class Pose(
    val head: Offset,
    val neck: Offset,
    val shoulder: Offset,
    val elbow: Offset,
    val wrist: Offset,
    val hip: Offset,
    val knee: Offset,
    val ankle: Offset,
    val toe: Offset,
)

/** @property at Döngü içindeki yeri (0..1). İlk kare 0, son kare 1 olmalı ve ikisi aynı pozu vermeli. */
internal data class FormKeyframe(val at: Float, val pose: Pose)

/** Hareketin arkasındaki sabit öğeler. */
internal enum class FormScenery { FLOOR, BENCH }

/**
 * Bir hareketin form animasyonu.
 *
 * @property load `true` ise bilek hizasına barbell (yandan görünüşte plaka) çizilir.
 */
internal class FormDemo(
    val keyframes: List<FormKeyframe>,
    val scenery: FormScenery,
    val cycleMillis: Int,
    val load: Boolean = true,
)

/**
 * Döngünün [progress] anındaki poz. Kareler arası geçişte yumuşatma var: hareket dönüş
 * noktalarında (kilit ve göğüs) yavaşlıyor, arada hızlanıyor.
 */
internal fun FormDemo.poseAt(progress: Float): Pose {
    val time = progress.coerceIn(0f, 1f)
    val index = keyframes.indexOfLast { it.at <= time }.coerceAtLeast(0)
    val from = keyframes[index]
    val to = keyframes.getOrNull(index + 1) ?: return from.pose
    val span = to.at - from.at
    if (span <= 0f) return to.pose
    val local = ((time - from.at) / span).coerceIn(0f, 1f)
    return lerp(from.pose, to.pose, FastOutSlowInEasing.transform(local))
}

internal fun lerp(start: Pose, stop: Pose, fraction: Float) = Pose(
    head = lerp(start.head, stop.head, fraction),
    neck = lerp(start.neck, stop.neck, fraction),
    shoulder = lerp(start.shoulder, stop.shoulder, fraction),
    elbow = lerp(start.elbow, stop.elbow, fraction),
    wrist = lerp(start.wrist, stop.wrist, fraction),
    hip = lerp(start.hip, stop.hip, fraction),
    knee = lerp(start.knee, stop.knee, fraction),
    ankle = lerp(start.ankle, stop.ankle, fraction),
    toe = lerp(start.toe, stop.toe, fraction),
)

/**
 * Hareketin adına karşılık gelen yerleşik animasyon, yoksa `null`.
 *
 * Eşleşme [exerciseNameKey] üzerinden: uygulamada hazır hareket listesi yok (karar 4), kullanıcının
 * yazdığı ad tek bağlama noktası. Bu yüzden yaygın yazımlar ve Türkçe karşılıklar da anahtar olarak
 * duruyor.
 */
internal fun formDemoFor(exerciseName: String): FormDemo? = FORM_DEMOS[exerciseNameKey(exerciseName)]

internal val FORM_DEMOS: Map<String, FormDemo> = buildMap {
    demo(
        BenchPress.demo,
        "Bench Press",
        "Barbell Bench Press",
        "Bench Press (Barbell)",
        "Flat Bench Press",
        "Bench",
        "Göğüs Presi",
        "Bench Pres",
        "Düz Bench Press",
    )
}

private fun MutableMap<String, FormDemo>.demo(demo: FormDemo, vararg names: String) {
    names.forEach { put(exerciseNameKey(it), demo) }
}

/**
 * Düz bench press. Sırtüstü, ayaklar yerde; bar kilit pozisyonundan göğse iner ve geri çıkar.
 * İniş çıkıştan yavaş, göğüste kısa bir duraklama var.
 */
private object BenchPress {

    /** Gövde, bacak ve baş hareket boyunca sabit; değişen sadece kol ve bar. */
    private fun pose(elbow: Offset, wrist: Offset) = Pose(
        // Baş ile boyun arasında ince bir boşluk var: parçaların ayrı durması kas haritasıyla
        // (karar 36) aynı görsel dil.
        head = Offset(35f, 64f),
        neck = Offset(52f, 69f),
        shoulder = Offset(58f, 69f),
        elbow = elbow,
        wrist = wrist,
        // Kalça pedin bittiği yere yakın; bacak bench'in kenarından aşağı iniyor, ayak yerde.
        hip = Offset(118f, 71f),
        knee = Offset(138f, 90f),
        ankle = Offset(140f, 108f),
        toe = Offset(154f, 112f),
    )

    /** Kilit: kol dikey, bar omuz hizasının üstünde. */
    private val lockout = pose(elbow = Offset(62f, 50f), wrist = Offset(66f, 32f))

    /**
     * Göğüs: bar göğse değiyor. Dirsek yana açıldığı için yandan görünüşte üst kol kısalmış görünür
     * (gerçek bir yan görüntüde de öyle); dirsek pedin hizasında kalıyor, bench'in altına inmiyor.
     */
    private val chest = pose(elbow = Offset(61f, 79f), wrist = Offset(67f, 61f))

    val demo = FormDemo(
        keyframes = listOf(
            FormKeyframe(0f, lockout),
            FormKeyframe(0.08f, lockout),
            FormKeyframe(0.46f, chest),
            FormKeyframe(0.56f, chest),
            FormKeyframe(0.92f, lockout),
            FormKeyframe(1f, lockout),
        ),
        scenery = FormScenery.BENCH,
        cycleMillis = 3600,
    )
}
