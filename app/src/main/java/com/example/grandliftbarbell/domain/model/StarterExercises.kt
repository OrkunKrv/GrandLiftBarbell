package com.example.grandliftbarbell.domain.model

/**
 * Hareket listesindeki "standart hareketleri ekle" satırının eklediği paket (karar 43).
 *
 * Kütüphane boş başlıyor (karar 4) ve hareketi kullanıcı ekliyor; bu paket o kararı kaldırmıyor,
 * sadece tek dokunuşla hızlandırıyor: kimse basmazsa hiçbir şey eklenmez, eklenen hareket de
 * diğerleri gibi düzenlenip silinebilir.
 *
 * İçerik yerleşik form animasyonu olan hareketler (karar 40): paketin asıl işi animasyonlu
 * hareketleri kütüphaneye sokmak. Yazımları animasyon katalogundaki anahtarlarla birebir aynı,
 * `FormDemoTest` bunu zorluyor.
 *
 * Açıklama alanı bilerek boş: açıklama kullanıcı verisi, veritabanına tek dilde yazılırdı ve
 * cihaz dili değişince öyle kalırdı. Kas ve ekipman bilgisi ise dilden bağımsız.
 */
val STARTER_EXERCISES: List<ExerciseDraft> = listOf(
    ExerciseDraft(
        name = "Bench Press",
        equipment = Equipment.BARBELL,
        primaryMuscles = setOf(Muscle.CHEST),
        secondaryMuscles = setOf(Muscle.FRONT_DELTS, Muscle.TRICEPS),
    ),
    ExerciseDraft(
        name = "Squat",
        equipment = Equipment.BARBELL,
        primaryMuscles = setOf(Muscle.QUADRICEPS, Muscle.GLUTES),
        secondaryMuscles = setOf(Muscle.HAMSTRINGS, Muscle.ADDUCTORS, Muscle.LOWER_BACK),
    ),
    ExerciseDraft(
        name = "Deadlift",
        equipment = Equipment.BARBELL,
        primaryMuscles = setOf(Muscle.GLUTES, Muscle.HAMSTRINGS, Muscle.LOWER_BACK),
        secondaryMuscles = setOf(Muscle.QUADRICEPS, Muscle.TRAPS, Muscle.LATS, Muscle.FOREARMS),
    ),
    ExerciseDraft(
        name = "Overhead Press",
        equipment = Equipment.BARBELL,
        primaryMuscles = setOf(Muscle.FRONT_DELTS),
        secondaryMuscles = setOf(Muscle.SIDE_DELTS, Muscle.TRICEPS, Muscle.TRAPS, Muscle.ABS),
    ),
    ExerciseDraft(
        name = "Barbell Row",
        equipment = Equipment.BARBELL,
        primaryMuscles = setOf(Muscle.LATS, Muscle.UPPER_BACK),
        secondaryMuscles = setOf(Muscle.REAR_DELTS, Muscle.BICEPS, Muscle.LOWER_BACK),
    ),
    ExerciseDraft(
        name = "Pull-Up",
        isBodyweight = true,
        primaryMuscles = setOf(Muscle.LATS),
        secondaryMuscles = setOf(Muscle.UPPER_BACK, Muscle.BICEPS, Muscle.REAR_DELTS, Muscle.FOREARMS),
    ),
    ExerciseDraft(
        name = "Push-Up",
        isBodyweight = true,
        primaryMuscles = setOf(Muscle.CHEST),
        secondaryMuscles = setOf(Muscle.FRONT_DELTS, Muscle.TRICEPS, Muscle.ABS),
    ),
)

/**
 * Pakette olup kütüphanede olmayan hareketler. [activeNames] aktif hareketlerin adları;
 * silinmiş hareket "eksik" sayılır, çünkü eklemek onu geri getirir (karar 10).
 */
fun missingStarterExercises(activeNames: Collection<String>): List<ExerciseDraft> {
    val taken = activeNames.mapTo(mutableSetOf(), ::exerciseNameKey)
    return STARTER_EXERCISES.filterNot { exerciseNameKey(it.name) in taken }
}
