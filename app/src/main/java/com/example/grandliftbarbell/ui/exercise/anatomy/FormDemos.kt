package com.example.grandliftbarbell.ui.exercise.anatomy

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import com.example.grandliftbarbell.domain.model.exerciseNameKey

// Yerleşik form animasyonlarının çizim verisi. Kas haritasının (BodyMapPaths) aksine burada şekil
// değil eklem yeri tutuluyor: animasyon için iki path'i birbirine dönüştürmek yerine eklemleri
// kaydırmak hem daha sağlam hem de harekete daha çok benziyor.
//
// Koordinatlar yandan görünüş ve hepsi aynı kutuda ([DEMO_WIDTH] x [DEMO_HEIGHT]): hareketler arasında
// figür büyüyüp küçülmesin, çizgi kalınlıkları kaymasın diye. Figür sağa bakar (yatan hareketlerde baş
// sağda), zemin [FLOOR_Y], uzuv boyları her pozda [Limb] tablosundaki değerler.
// Bir pozu değiştirince sonucu FormDemo.kt'deki önizlemelerde görebilirsiniz.

/** Bütün animasyonların ortak kutusu: ayakta duran figürün boyuna göre dar ve yüksek. */
internal const val DEMO_WIDTH = 170f
internal const val DEMO_HEIGHT = 160f

/** Zemin çizgisinin alt kenara uzaklığı ve y değeri; pozlardaki ayak yüksekliği buna göre verilir. */
internal const val FLOOR_INSET = 8f
internal const val FLOOR_Y = DEMO_HEIGHT - FLOOR_INSET

/**
 * Başın ve bar plakasının yarıçapı. Çizim ölçüsü ama pozları bağlıyor: ikisi de eklem noktasının
 * çevresine çiziliyor, yani baş da bar da kutu kenarına ancak yarıçapı kadar yaklaşabilir.
 */
internal const val HEAD_RADIUS = 8.5f
internal const val PLATE_RADIUS = 9f

/**
 * İskeletin uzuv boyları. Her pozda korunuyor (bkz. FormDemoTest): bir hareketin figürü ötekinden
 * uzun ya da kısa olursa animasyonlar arasında geçerken figür başka bir figüre dönüşmüş gibi duruyor.
 * Pozlar bu boylara göre hesaplanıp tam sayıya yuvarlandı; elle değiştirirken boyları tutturmak gerek.
 */
internal object Limb {
    const val HEAD = 8f
    const val NECK = 5f
    const val TORSO = 33f
    const val THIGH = 28f
    const val SHIN = 28f
    const val FOOT = 16f
    const val UPPER_ARM = 22f
    const val FOREARM = 19f

    /**
     * Dirsek düzlemin dışına, yana açıldığında üst kol yandan görünüşte kısalır (barfiksin tepesi;
     * gerçek bir yan fotoğrafta da öyle). Ön kol düzlemde kaldığı için hep [FOREARM].
     */
    const val FLARED_UPPER_ARM = 15f
}

/** Barfikste elin barı tuttuğu yer; dekordaki bar da buradan geçiyor. */
internal val PULL_UP_GRIP = Offset(85f, 22f)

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
 * Barın figüre göre yeri. Yandan görünüşte plaka figürle çakışıyor, hangisinin üste çizileceğini
 * bu belirliyor: squat'ta bar ensede, yani figürün arkasında; öteki hareketlerde önünde.
 */
internal enum class FormLoad { NONE, IN_FRONT, BEHIND }

/** Bütün animasyonların döngü süresi: hareketler aynı tempoda nefes alsın diye tek değer. */
internal const val CYCLE_MILLIS = 3200

/** Uçlardaki duraklamanın döngü içindeki payı. */
private const val HOLD = 0.08f

/**
 * Bir hareketin form animasyonu: dinlenme pozundan ([start]) çalışma pozuna ([end]) gidip geri dönen
 * bir döngü. İki poz yetiyor; aradaki kareler ve ritim her harekette aynı (bkz. [formKeyframes]).
 *
 * @property load [FormLoad.NONE] değilse bilek hizasına barbell (yandan görünüşte plaka) çizilir.
 */
internal class FormDemo(
    val start: Pose,
    val end: Pose,
    val scenery: FormScenery = FormScenery.FLOOR,
    val load: FormLoad = FormLoad.IN_FRONT,
) {
    val keyframes: List<FormKeyframe> = formKeyframes(start, end)

    /**
     * Kutunun boş kalan üst bandı: çizerken kırpılıyor.
     *
     * Kutu ortak ki figür her harekette aynı büyüklükte dursun, ama yatan bir hareket kutunun üst
     * yarısını hiç kullanmıyor; kırpmazsak kartın yarısı boşluk oluyor. Kırpma sadece pencereyi
     * daraltıyor, ölçeği değiştirmiyor.
     */
    val viewTop: Float = when (scenery) {
        // Barfiks sehpasının dikmeleri kutunun tepesinden çıkıyor, kırpacak boşluk yok.
        FormScenery.PULL_UP_BAR -> 0f
        else -> (minOf(start.topMost(load), end.topMost(load)) - VIEW_MARGIN).coerceAtLeast(0f)
    }

    /** Çizilen pencerenin yüksekliği; kutunun oranı buradan çıkıyor. */
    val viewHeight: Float get() = DEMO_HEIGHT - viewTop
}

/** Pozun en üst noktası: baş ile plaka eklem noktasının çevresine çizildiği için yarıçaplarıyla. */
private fun Pose.topMost(load: FormLoad): Float {
    val joints = minOf(neck.y, shoulder.y, elbow.y, wrist.y, hip.y, knee.y, ankle.y, toe.y)
    val withHead = minOf(joints, head.y - HEAD_RADIUS)
    return if (load == FormLoad.NONE) withHead else minOf(withHead, wrist.y - PLATE_RADIUS)
}

/** İçerikle kutunun üst kenarı arasındaki boşluk; zemin çizgisinin alttaki payıyla aynı. */
internal const val VIEW_MARGIN = FLOOR_INSET

/**
 * Döngünün kareleri: uçlarda kısa duraklama, arada eşit süreli gidiş dönüş. Dinlenme pozundaki
 * duraklama iki katı, çünkü döngünün başı ile sonu orada birleşiyor.
 */
private fun formKeyframes(start: Pose, end: Pose) = listOf(
    FormKeyframe(0f, start),
    FormKeyframe(HOLD, start),
    FormKeyframe(0.5f - HOLD / 2f, end),
    FormKeyframe(0.5f + HOLD / 2f, end),
    FormKeyframe(1f - HOLD, start),
    FormKeyframe(1f, start),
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
    // Duraklama: iki kare de aynı pozu gösteriyor. Ara değer hesabı sayıları kıl payı kaydırdığı
    // için pozu olduğu gibi döndürüyoruz, yoksa figür duraklarken fark edilmeden titriyor.
    if (from.pose === to.pose) return from.pose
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
 * Ayak tabanı zeminde ([FLOOR_Y]), figür kutunun ortasında (x = 85), baş üstü y = 35.5.
 */
private object Stand {
    val HEAD = Offset(85f, 44f)
    val NECK = Offset(85f, 52f)
    val SHOULDER = Offset(85f, 57f)
    val HIP = Offset(85f, 90f)
    val KNEE = Offset(85f, 118f)
    val ANKLE = Offset(85f, 146f)
    val TOE = Offset(100f, 152f)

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

    /** Asılı kol: dik, gövdenin bir tık önünde. Deadlift'in kilidi ile kürek çekişin başı bu. */
    val HANGING_ELBOW = Offset(87f, 79f)
    val HANGING_WRIST = Offset(89f, 98f)
}

/**
 * Düz bench press. Sırtüstü, baş sağda, ayaklar pedin solunda yerde; bar kilit pozisyonundan göğse
 * iner ve geri çıkar. Omurga pedin üstünde yatay: gövde, bacak ve baş hareket boyunca sabit.
 */
private object BenchPress {

    private fun pose(elbow: Offset, wrist: Offset) = Pose(
        // Baş ile boyun arasında ince bir boşluk var: parçaların ayrı durması kas haritasıyla
        // (karar 36) aynı görsel dil.
        head = Offset(124f, 110f),
        neck = Offset(116f, 111f),
        shoulder = Offset(111f, 111f),
        elbow = elbow,
        wrist = wrist,
        hip = Offset(78f, 111f),
        // Bacak pedin solundan aşağı iniyor, ayak tabanı zeminde.
        knee = Offset(51f, 118f),
        ankle = Offset(56f, 146f),
        toe = Offset(41f, 152f),
    )

    /** Kilit: kol dikey, bar omzun tam üstünde. */
    private val lockout = pose(elbow = Offset(111f, 89f), wrist = Offset(111f, 70f))

    /**
     * Göğüs: bar göğsün ortasına (omuzla kalça arasının dörtte birine) değiyor, dirsek gövde
     * boyunca geriye katlanıyor ama pedin hizasında kalıyor, bench'in altına inmiyor.
     */
    private val chest = pose(elbow = Offset(89f, 113f), wrist = Offset(104f, 101f))

    val demo = FormDemo(start = lockout, end = chest, scenery = FormScenery.BENCH)
}

/**
 * Back squat. Bar sırtta (yandan görünüşte ense hizasında bir plaka), kalça geriye ve aşağı gider,
 * diz öne çıkar, gövde öne eğilir. Dipte kalça dizin altında: paralelin altı.
 */
private object Squat {

    /** Ayakta: kol aşağı-geriye katlanmış, el bar hizasında. Squat tutuşunun yandan silueti bu. */
    private val stand = Stand.pose(elbow = Offset(79f, 78f), wrist = Offset(71f, 61f))

    /**
     * Dip. Baldır öne eğik, uyluk neredeyse yatay, gövde 45°. Üst gövdenin bütün noktaları (baş,
     * boyun, kol, bar) kalça çevresinde aynı açıyla döndüğü için bar sırtta kalıyor: eğik gövdede
     * sırt yukarı baktığından bar da omzun üstünde görünüyor.
     */
    private val bottom = Pose(
        head = Offset(101f, 92f),
        neck = Offset(96f, 99f),
        shoulder = Offset(93f, 102f),
        elbow = Offset(74f, 113f),
        wrist = Offset(80f, 95f),
        hip = Offset(69f, 125f),
        knee = Offset(97f, 121f),
        ankle = Stand.ANKLE,
        toe = Stand.TOE,
    )

    val demo = FormDemo(start = stand, end = bottom, load = FormLoad.BEHIND)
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
        head = Offset(104f, 95f),
        neck = Offset(98f, 100f),
        shoulder = Offset(93f, 102f),
        elbow = Offset(95f, 124f),
        wrist = Offset(97f, 143f),
        hip = Offset(63f, 116f),
        knee = Offset(91f, 119f),
        ankle = Stand.ANKLE,
        toe = Stand.TOE,
    )

    /** Kilit: dik duruş, kol asılı, bar üst uylukta. */
    private val lockout = Stand.pose(elbow = Stand.HANGING_ELBOW, wrist = Stand.HANGING_WRIST)

    val demo = FormDemo(start = floor, end = lockout)
}

/**
 * Ayakta baş üstü press. Gövde ve bacak sabit, bar köprücük hizasından çıkıp omzun üstünde
 * kilitleniyor. Rack pozisyonunda ön kol dikey: dirsek barın altında.
 */
private object OverheadPress {

    /** Rack: bar köprücük hizasında, gövdenin az önünde. */
    private val rack = Stand.pose(elbow = Offset(91f, 78f), wrist = Offset(94f, 60f))

    /** Kilit: kol dik, bar omuz çizgisinin üstünde. Üst kolun bir bölümü başın arkasında kalıyor. */
    private val lockout = Stand.pose(elbow = Offset(87f, 35f), wrist = Offset(89f, 16f))

    val demo = FormDemo(start = rack, end = lockout)
}

/**
 * Öne eğik barbell kürek. Gövde kalçadan kırık ve hareket boyunca sabit; bar asılı konumdan
 * karına çekiliyor, dirsek sırtın arkasına geçiyor.
 */
private object BarbellRow {

    /** Kalçadan kırık duruş: diz hafif bükük, gövde yataya 20°. */
    private fun pose(elbow: Offset, wrist: Offset) = Pose(
        head = Offset(104f, 92f),
        neck = Offset(97f, 96f),
        shoulder = Offset(93f, 97f),
        elbow = elbow,
        wrist = wrist,
        hip = Offset(62f, 109f),
        knee = Offset(88f, 118f),
        ankle = Stand.ANKLE,
        toe = Stand.TOE,
    )

    /** Asılı: kol dik, bar zeminin az üstünde. */
    private val hang = pose(elbow = Offset(95f, 119f), wrist = Offset(96f, 138f))

    /** Çekiş: bar gövdeye değiyor, dirsek sırtın arkasında. */
    private val pull = pose(elbow = Offset(71f, 103f), wrist = Offset(88f, 112f))

    val demo = FormDemo(start = hang, end = pull)
}

/**
 * Şınav. Baş sağda, eller omzun altında yerde sabit, vücut ayak ucu çevresinde dönüyor: tepede kol
 * dik ve gövde eğik, dipte gövde zemine paralel, dirsek gövde boyunca geriye katlı. Bar yok.
 */
private object PushUp {

    /** Tepe: kol dik, el omzun altında, vücut baştan topuğa düz bir hat. */
    private val top = Pose(
        head = Offset(126f, 107f),
        neck = Offset(118f, 110f),
        shoulder = Offset(113f, 111f),
        elbow = Offset(113f, 133f),
        wrist = Offset(113f, 152f),
        hip = Offset(82f, 121f),
        knee = Offset(55f, 129f),
        ankle = Offset(28f, 137f),
        toe = Offset(23f, 152f),
    )

    /**
     * Dip: göğüs zemine yakın. Bilek ve ayak ucu tepedekiyle aynı, aradaki her şey ayak ucu
     * çevresinde 15,5° döndü; dirsek gövde boyunca geriye katlanıyor.
     */
    private val bottom = Pose(
        head = Offset(133f, 131f),
        neck = Offset(125f, 132f),
        shoulder = Offset(120f, 132f),
        elbow = Offset(99f, 139f),
        wrist = top.wrist,
        hip = Offset(87f, 134f),
        knee = Offset(59f, 137f),
        ankle = Offset(31f, 139f),
        toe = top.toe,
    )

    val demo = FormDemo(start = top, end = bottom, load = FormLoad.NONE)
}

/**
 * Barfiks. El barda sabit, vücut yukarı çıkıyor: tepede çene barın hizasında, dirsek aşağı-geriye
 * katlı. Diz bükülü, topuk geriye toplanmış, ayak zeminin epey üstünde.
 */
private object PullUp {

    /** Gövde ve bacak bir bütün olarak [lift] kadar yukarı taşınıyor; ayrıca değişen tek şey dirsek. */
    private fun pose(lift: Float, elbow: Offset) = Pose(
        // Baş gövdenin az önünde; yukarı uzanan kol başın arkasında kalıyor.
        head = Offset(88f, 50f - lift),
        neck = Offset(85f, 58f - lift),
        shoulder = Offset(85f, 63f - lift),
        elbow = elbow,
        wrist = PULL_UP_GRIP,
        hip = Offset(85f, 96f - lift),
        knee = Offset(85f, 124f - lift),
        // Diz bükülü, baldır geriye katlı: düz bacakla ayak zemine değerdi.
        ankle = Offset(59f, 114f - lift),
        toe = Offset(44f, 120f - lift),
    )

    /** Ölü asılma: kol dik. */
    private val hang = pose(lift = 0f, elbow = Offset(85f, 41f))

    /**
     * Tepe: omuz barın hemen altında, dirsek aşağı-geriye katlı. Üst kol burada da kısalmış
     * görünüyor ([Limb.FLARED_UPPER_ARM]): dirsek düzlemin dışına, yana açılıyor.
     */
    private val top = pose(lift = 34f, elbow = Offset(73f, 37f))

    val demo =
        FormDemo(start = hang, end = top, scenery = FormScenery.PULL_UP_BAR, load = FormLoad.NONE)
}
