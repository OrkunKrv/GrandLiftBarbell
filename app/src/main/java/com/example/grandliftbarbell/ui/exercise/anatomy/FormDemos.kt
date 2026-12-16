package com.example.grandliftbarbell.ui.exercise.anatomy

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import com.example.grandliftbarbell.domain.model.exerciseNameKey

// Yerleşik form animasyonlarının çizim verisi. Kas haritasının (BodyMapPaths) aksine burada şekil
// değil eklem yeri tutuluyor: animasyon için iki path'i birbirine dönüştürmek yerine eklemleri
// kaydırmak hem daha sağlam hem de harekete daha çok benziyor.
//
// Koordinatlar yandan görünüş; birim alan harekete göre değişiyor ([FormDemo.width] x
// [FormDemo.height]). Yatan hareketler geniş kutuyu kullanır (baş solda, ayaklar sağda), ayakta
// yapılanlar dar ve yüksek kutuyu (baş yukarıda). Zemin ikisinde de [FormDemo.floorY].
// Bir pozu değiştirince sonucu FormDemo.kt'deki önizlemelerde görebilirsiniz.

/** Yatan figürün kutusu: bench press, şınav. */
internal const val DEMO_WIDTH = 200f
internal const val DEMO_HEIGHT = 120f

/**
 * Ayakta duran figürün kutusu. Dar ve yüksek: uzuv kalınlıkları ile kafa yarıçapı sabit olduğu için
 * figürü büyütmek yerine kutuyu figüre uydurmak gerekiyor, yoksa baş gövdeye göre iri kalıyor.
 * Yükseklik baş üstü press'in kilidine göre seçildi: bar en tepede kutuya sığmalı.
 */
internal const val STANDING_WIDTH = 130f
internal const val STANDING_HEIGHT = 160f

/** Zemin çizgisinin alt kenara uzaklığı. */
internal const val FLOOR_INSET = 8f

/**
 * Barfikste elin barı tuttuğu yer; dekordaki bar da buradan geçiyor. Katalogdan önce durmalı:
 * dosya düzeyindeki değerler sırayla başlatılıyor, aşağıda kalırsa pozlara sıfır girer.
 */
internal val PULL_UP_GRIP = Offset(55f, 18f)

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
internal enum class FormScenery { FLOOR, BENCH, PULL_UP_BAR }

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
    val width: Float = DEMO_WIDTH,
    val height: Float = DEMO_HEIGHT,
)

/** Zemin çizgisinin y değeri; pozlardaki ayak yüksekliği buna göre verilir. */
internal val FormDemo.floorY: Float get() = height - FLOOR_INSET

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
 * duruyor. Tire boşluk sayılmıyor, o yüzden "Push-Up" ile "Push Up" ayrı anahtar.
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
    demo(
        Squat.demo,
        "Squat",
        "Squats",
        "Back Squat",
        "Barbell Squat",
        "Barbell Back Squat",
        "Squat (Barbell)",
        "Skuat",
        "Arka Squat",
    )
    demo(
        Deadlift.demo,
        "Deadlift",
        "Deadlifts",
        "Barbell Deadlift",
        "Conventional Deadlift",
        "Deadlift (Barbell)",
        "Ölü Kaldırış",
        "Ölü Kaldırma",
    )
    demo(
        OverheadPress.demo,
        "Overhead Press",
        "Barbell Overhead Press",
        "Military Press",
        "Shoulder Press",
        "Barbell Shoulder Press",
        "Standing Shoulder Press",
        "OHP",
        "Omuz Presi",
        "Askeri Pres",
        "Baş Üstü Pres",
    )
    demo(
        BarbellRow.demo,
        "Barbell Row",
        "Barbell Rows",
        "Bent Over Row",
        "Bent-Over Row",
        "Barbell Bent Over Row",
        "Row (Barbell)",
        "Barbell Kürek",
        "Öne Eğik Kürek",
    )
    demo(
        PushUp.demo,
        "Push-Up",
        "Push Up",
        "Pushup",
        "Push-Ups",
        "Push Ups",
        "Şınav",
    )
    demo(
        PullUp.demo,
        "Pull-Up",
        "Pull Up",
        "Pullup",
        "Pull-Ups",
        "Pull Ups",
        "Chin-Up",
        "Chin Up",
        "Barfiks",
    )
}

private fun MutableMap<String, FormDemo>.demo(demo: FormDemo, vararg names: String) {
    names.forEach { put(exerciseNameKey(it), demo) }
}

/**
 * Dik duruş: squat ile deadlift'in kilit pozisyonu, press'in hareket boyunca sabit kalan gövdesi.
 * [STANDING_WIDTH] x [STANDING_HEIGHT] kutusuna göre; ayak tabanı zeminde, baş üstü y = 31.
 *
 * Uzuv boyları buradan geliyor ve her pozda korunuyor: gövde 33, uyluk 28, baldır 28, üst kol 22,
 * ön kol 19. Bir pozu elle değiştirirken bu boylar tutmazsa figür uzayıp kısalır.
 */
private object Stand {
    val HEAD = Offset(60f, 44f)
    val NECK = Offset(60f, 52f)
    val SHOULDER = Offset(60f, 57f)
    val HIP = Offset(60f, 90f)
    val KNEE = Offset(60f, 118f)
    val ANKLE = Offset(60f, 146f)
    val TOE = Offset(75f, 152f)

    /** Gövde ve bacak dik dururken sadece kolun değiştiği pozlar için. */
    fun pose(elbow: Offset, wrist: Offset) = Pose(
        head = HEAD,
        neck = NECK,
        shoulder = SHOULDER,
        elbow = elbow,
        wrist = wrist,
        hip = HIP,
        knee = KNEE,
        ankle = ANKLE,
        toe = TOE,
    )
}

/** Ayakta (ya da barda asılı) yapılan hareketlerin ortak kutusu. */
private fun standingDemo(
    keyframes: List<FormKeyframe>,
    cycleMillis: Int,
    scenery: FormScenery = FormScenery.FLOOR,
    load: Boolean = true,
) = FormDemo(
    keyframes = keyframes,
    scenery = scenery,
    cycleMillis = cycleMillis,
    load = load,
    width = STANDING_WIDTH,
    height = STANDING_HEIGHT,
)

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

/**
 * Back squat. Bar sırtta (yandan görünüşte ense hizasında bir plaka), kalça geriye ve aşağı gider,
 * diz öne çıkar, gövde öne eğilir. Dipte kalça dizin altında: paralelin altı.
 */
private object Squat {

    /** Ayakta: kol aşağı-geriye katlanmış, el bar hizasında. Squat tutuşunun yandan silueti bu. */
    private val stand = Stand.pose(elbow = Offset(54f, 78f), wrist = Offset(49f, 60f))

    /**
     * Dip. Baldır öne eğik, uyluk neredeyse yatay, gövde 45°. Üst gövdenin bütün noktaları (baş,
     * boyun, kol, bar) kalça çevresinde aynı açıyla döndüğü için bar sırtta kalıyor.
     */
    private val bottom = Pose(
        head = Offset(76f, 94f),
        neck = Offset(70f, 99f),
        shoulder = Offset(67f, 103f),
        elbow = Offset(48f, 114f),
        wrist = Offset(57f, 97f),
        hip = Offset(44f, 126f),
        knee = Offset(72f, 121f),
        ankle = Offset(60f, 146f),
        toe = Offset(75f, 152f),
    )

    val demo = standingDemo(
        keyframes = listOf(
            FormKeyframe(0f, stand),
            FormKeyframe(0.08f, stand),
            FormKeyframe(0.48f, bottom),
            FormKeyframe(0.58f, bottom),
            FormKeyframe(0.92f, stand),
            FormKeyframe(1f, stand),
        ),
        cycleMillis = 3800,
    )
}

/**
 * Konvansiyonel deadlift. Döngü yerden başlıyor: bar zeminde, kol dik, omuz barın az önünde.
 * Çekişte bar bacağa yakın dikey gidiyor, kilitte üst uylukta duruyor.
 */
private object Deadlift {

    /**
     * Başlangıç. Omuz yüksekliğini kol boyu belirliyor: bar zeminde (plaka yarıçapı kadar yukarıda)
     * ve kol dik olduğu için omuz oraya çivili. Kalça dizin üstünde ama omzun altında; sırt bu
     * yüzden görece yatık, gerçek bir yan fotoğrafta da öyle. Diz barın hemen arkasında: bar
     * baldırı sıyırarak çıkıyor.
     */
    private val floor = Pose(
        // Baş gövde hattının biraz üstünde: bakış ileride, sırt yüzükoyun görünmüyor.
        head = Offset(80f, 96f),
        neck = Offset(72f, 100f),
        shoulder = Offset(67f, 102f),
        elbow = Offset(67f, 124f),
        wrist = Offset(67f, 143f),
        hip = Offset(35f, 110f),
        knee = Offset(62f, 118f),
        ankle = Offset(60f, 146f),
        toe = Offset(75f, 152f),
    )

    /** Kilit: dik duruş, kol asılı, bar üst uylukta. */
    private val lockout = Stand.pose(elbow = Offset(63f, 79f), wrist = Offset(66f, 97f))

    val demo = standingDemo(
        keyframes = listOf(
            FormKeyframe(0f, floor),
            FormKeyframe(0.10f, floor),
            FormKeyframe(0.46f, lockout),
            FormKeyframe(0.58f, lockout),
            FormKeyframe(0.92f, floor),
            FormKeyframe(1f, floor),
        ),
        cycleMillis = 3800,
    )
}

/**
 * Ayakta baş üstü press. Gövde ve bacak sabit, bar köprücük hizasından çıkıp omzun üstünde
 * kilitleniyor. Rack pozisyonunda ön kol dikey: dirsek barın altında.
 */
private object OverheadPress {

    /** Rack: bar köprücük hizasında, gövdenin az önünde. */
    private val rack = Stand.pose(elbow = Offset(73f, 75f), wrist = Offset(73f, 56f))

    /** Kilit: kol dik, bar omuz çizgisinin tam üstünde. */
    private val lockout = Stand.pose(elbow = Offset(58f, 35f), wrist = Offset(57f, 16f))

    val demo = standingDemo(
        keyframes = listOf(
            FormKeyframe(0f, rack),
            FormKeyframe(0.08f, rack),
            FormKeyframe(0.44f, lockout),
            FormKeyframe(0.56f, lockout),
            FormKeyframe(0.92f, rack),
            FormKeyframe(1f, rack),
        ),
        cycleMillis = 3400,
    )
}

/**
 * Öne eğik barbell kürek. Gövde kalçadan kırık ve hareket boyunca sabit; bar asılı konumdan
 * karına çekiliyor, dirsek sırtın arkasına geçiyor.
 */
private object BarbellRow {

    /** Kalçadan kırık duruş: diz hafif bükük, gövde yataya 25°. */
    private fun pose(elbow: Offset, wrist: Offset) = Pose(
        head = Offset(79f, 94f),
        neck = Offset(72f, 97f),
        shoulder = Offset(67f, 99f),
        elbow = elbow,
        wrist = wrist,
        hip = Offset(37f, 113f),
        knee = Offset(64f, 119f),
        ankle = Offset(60f, 146f),
        toe = Offset(75f, 152f),
    )

    /** Asılı: kol dik, bar zeminin az üstünde. */
    private val hang = pose(elbow = Offset(67f, 121f), wrist = Offset(67f, 140f))

    /** Çekiş: bar gövdeye değiyor, dirsek sırtın arkasında. */
    private val pull = pose(elbow = Offset(45f, 104f), wrist = Offset(62f, 112f))

    val demo = standingDemo(
        keyframes = listOf(
            FormKeyframe(0f, hang),
            FormKeyframe(0.08f, hang),
            FormKeyframe(0.40f, pull),
            FormKeyframe(0.52f, pull),
            FormKeyframe(0.90f, hang),
            FormKeyframe(1f, hang),
        ),
        cycleMillis = 3000,
    )
}

/**
 * Şınav. Eller yerde sabit, vücut ayak ucu çevresinde dönüyor: tepede kol dik ve gövde eğik,
 * dipte gövde zemine paralel, dirsek gövde boyunca geriye katlı. Bar yok (vücut ağırlığı).
 */
private object PushUp {

    /** Tepe: kol dik, el omzun altında, vücut baştan topuğa düz bir hat. */
    private val top = Pose(
        head = Offset(52f, 69f),
        neck = Offset(59f, 70f),
        shoulder = Offset(64f, 71f),
        elbow = Offset(66f, 93f),
        wrist = Offset(68f, 112f),
        hip = Offset(95f, 81f),
        knee = Offset(122f, 90f),
        ankle = Offset(149f, 98f),
        toe = Offset(157f, 112f),
    )

    /** Dip: göğüs zemine yakın. Bilek ve ayak ucu tepedekiyle aynı; aradaki her şey döndü. */
    private val bottom = Pose(
        head = Offset(44f, 102f),
        neck = Offset(51f, 100f),
        shoulder = Offset(56f, 100f),
        elbow = Offset(78f, 96f),
        wrist = Offset(68f, 112f),
        hip = Offset(89f, 100f),
        knee = Offset(117f, 101f),
        ankle = Offset(145f, 101f),
        toe = Offset(157f, 112f),
    )

    val demo = FormDemo(
        keyframes = listOf(
            FormKeyframe(0f, top),
            FormKeyframe(0.06f, top),
            FormKeyframe(0.44f, bottom),
            FormKeyframe(0.52f, bottom),
            FormKeyframe(0.90f, top),
            FormKeyframe(1f, top),
        ),
        scenery = FormScenery.FLOOR,
        cycleMillis = 2600,
        load = false,
    )
}

/**
 * Barfiks. El barda sabit, vücut yukarı çıkıyor: tepede çene barın üstünde, dirsek aşağı-geriye
 * katlı. Diz bükülü, ayak zeminin epey üstünde.
 */
private object PullUp {

    /** Gövde ve bacak bir bütün olarak [lift] kadar yukarı taşınıyor; ayrıca değişen tek şey dirsek. */
    private fun pose(lift: Float, elbow: Offset) = Pose(
        // Baş gövdenin az önünde: yukarı uzanan kol tam baştan geçmesin diye.
        head = Offset(68f, 47f - lift),
        neck = Offset(62f, 54f - lift),
        shoulder = Offset(60f, 59f - lift),
        elbow = elbow,
        wrist = PULL_UP_GRIP,
        hip = Offset(64f, 92f - lift),
        knee = Offset(62f, 120f - lift),
        // Diz bükülü, baldır geriye katlı: düz bacakla ayak zemine değerdi.
        ankle = Offset(40f, 103f - lift),
        toe = Offset(25f, 110f - lift),
    )

    /** Ölü asılma: kol dik. */
    private val hang = pose(lift = 0f, elbow = Offset(57f, 37f))

    /** Tepe: omuz barın hemen altında, dirsek dışarı-aşağı. */
    private val top = pose(lift = 37f, elbow = Offset(39f, 28f))

    val demo = standingDemo(
        keyframes = listOf(
            FormKeyframe(0f, hang),
            FormKeyframe(0.10f, hang),
            FormKeyframe(0.46f, top),
            FormKeyframe(0.56f, top),
            FormKeyframe(0.92f, hang),
            FormKeyframe(1f, hang),
        ),
        cycleMillis = 3200,
        scenery = FormScenery.PULL_UP_BAR,
        load = false,
    )
}
