package com.example.grandliftbarbell.domain.model

/**
 * Hareket ekleme formunda önerilen standart hareket adları.
 *
 * Kütüphanenin kendisi değil ([BUILT_IN_EXERCISES] orada): buradan veritabanına hiçbir şey yazılmaz,
 * öneri sadece ad alanını doldurur. Kütüphanede zaten olan ad önerilmediği için yerleşik hareketler
 * listede çıkmaz; geriye kullanıcının kendi ekleyebileceği adlar kalır. İki işe yarıyor:
 * - Adlar standart kalıyor (karar 10), aynı hareket iki farklı adla iki kez açılmıyor.
 * - Yerleşik form animasyonu olan hareketler (karar 40) bulunabiliyor. Animasyon ada göre
 *   eşleştiği için "Bacak Squatı" yazan kullanıcı animasyonu hiç göremezdi.
 *
 * Liste tek dil (İngilizce): ad kullanıcı verisi, cihaz diline göre değişirse aynı hareket iki
 * farklı adla kaydedilir. Türkçe yazan kullanıcı animasyonu yine görür, karşılıkları animasyon
 * katalogunda anahtar olarak duruyor.
 *
 * Sıra kataloğunkiyle aynı (önce animasyonu olanlar, sonra kas grubu sırası). Alan boşken listenin
 * başı öneriliyor ama pratikte ilk sıralar eleniyor: yerleşik hareketlerin hepsi zaten kütüphanede,
 * geriye bu listenin kütüphanede olmayan adları kalıyor.
 *
 * Buradaki yazım animasyon katalogundaki (`FormDemos.kt`) anahtarlarla birebir tutmalı; `FormDemoTest`
 * bunu test ediyor.
 */
val STANDARD_EXERCISE_NAMES: List<String> = listOf(
    "Bench Press",
    "Squat",
    "Deadlift",
    "Overhead Press",
    "Barbell Row",
    "Pull-Up",
    "Push-Up",
    "Incline Bench Press",
    "Dumbbell Bench Press",
    "Chest Fly",
    "Dips",
    "Lat Pulldown",
    "Seated Cable Row",
    "Dumbbell Row",
    "Face Pull",
    "Chin-Up",
    "Shrug",
    "Dumbbell Shoulder Press",
    "Lateral Raise",
    "Rear Delt Fly",
    "Barbell Curl",
    "Dumbbell Curl",
    "Hammer Curl",
    "Triceps Pushdown",
    "Skull Crusher",
    "Overhead Triceps Extension",
    "Front Squat",
    "Romanian Deadlift",
    "Leg Press",
    "Lunge",
    "Bulgarian Split Squat",
    "Hip Thrust",
    "Leg Extension",
    "Leg Curl",
    "Calf Raise",
    "Plank",
    "Crunch",
    "Hanging Leg Raise",
    "Russian Twist",
    "Cable Crunch",
    "Back Extension",
)

/** Formda aynı anda gösterilen en fazla öneri. */
const val EXERCISE_NAME_SUGGESTION_LIMIT = 6

/**
 * [query] ile eşleşen standart adlar, en iyi eşleşme başta.
 *
 * Yazılan ad boşsa listenin başı (animasyonu olan hareketler) önerilir. Kullanıcının yazdığının
 * birebir aynısı önerilmez; [taken] içindeki anahtarlar da elenir, zaten var olan bir hareketin
 * adını önermek "bu ad kullanılıyor" hatasından başka bir şey vermez.
 */
fun suggestExerciseNames(
    query: String,
    limit: Int = EXERCISE_NAME_SUGGESTION_LIMIT,
    taken: Set<String> = emptySet(),
): List<String> {
    val pool = STANDARD_EXERCISE_NAMES.filter { exerciseNameKey(it) !in taken }
    val key = exerciseNameKey(query)
    if (key.isEmpty()) return pool.take(limit)
    return pool
        .mapNotNull { name -> matchRank(exerciseNameKey(name), key)?.let { rank -> rank to name } }
        .sortedBy { (rank, _) -> rank }
        .take(limit)
        .map { (_, name) -> name }
}

/**
 * Eşleşmenin iyiliği: 0 adın başı, 1 bir kelimenin başı, 2 adın içinde geçiyor. Eşleşme yoksa
 * `null`; kullanıcının yazdığının aynısı da `null` (önermenin anlamı yok).
 */
private fun matchRank(nameKey: String, query: String): Int? = when {
    nameKey == query -> null
    nameKey.startsWith(query) -> 0
    nameKey.split(' ').any { word -> word.startsWith(query) } -> 1
    query in nameKey -> 2
    else -> null
}
