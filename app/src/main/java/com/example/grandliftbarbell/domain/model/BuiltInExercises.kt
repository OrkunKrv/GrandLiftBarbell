package com.example.grandliftbarbell.domain.model

/**
 * Uygulamayla birlikte gelen hareketler (karar 4). Kütüphane bunlarla **dolu** açılır: kullanıcı
 * hiçbir şeye dokunmadan Bench Press, Squat, Deadlift… yerindedir.
 *
 * Katalog burada, tohumlama `data/local/BuiltInExerciseSeed.kt` içinde: veritabanı her açıldığında
 * eksik olanlar yazılır, yani bu listeye eklenen bir hareket mevcut kurulumlarda da belirir.
 *
 * Yerleşik hareketler silinemez ve adları değiştirilemez (karar 43); adın sabit kalması tohumlamanın
 * dayanağı: "eksik mi" sorusu ada göre sorulduğu için ad serbest olsaydı aynı hareket ikinci kez
 * eklenirdi. Diğer alanlar (açıklama, kas, ekipman, video) kullanıcıya açık.
 *
 * İçerik yerleşik form animasyonu olan hareketler (karar 40). Yazımları animasyon katalogundaki
 * anahtarlarla birebir aynı, `FormDemoTest` bunu zorluyor.
 *
 * Açıklama alanı bilerek boş: açıklama kullanıcı verisi, veritabanına tek dilde yazılırdı ve
 * cihaz dili değişince öyle kalırdı. Kas ve ekipman bilgisi ise dilden bağımsız.
 */
val BUILT_IN_EXERCISES: List<ExerciseDraft> = listOf(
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
 * Katalogda olup veritabanında olmayan hareketler; tohumlamanın yazacağı satırlar.
 *
 * @param existingNameKeys Veritabanındaki **bütün** hareketlerin `exerciseNameKey` değerleri,
 * silinmişler dahil: ad benzersizliği silinmiş kayıtları da kapsıyor (karar 10), o yüzden adı
 * tutulmuş bir hareket "eksik" sayılamaz — ikinci kez eklemek unique index'e çarpardı.
 */
fun builtInExercisesMissingFrom(existingNameKeys: Set<String>): List<ExerciseDraft> =
    BUILT_IN_EXERCISES.filterNot { exerciseNameKey(it.name) in existingNameKeys }
