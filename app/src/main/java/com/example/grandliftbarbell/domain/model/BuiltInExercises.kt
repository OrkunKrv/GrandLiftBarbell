package com.example.grandliftbarbell.domain.model

/**
 * Uygulamayla birlikte gelen hareketler (karar 4). Kütüphane bunlarla **dolu** açılır: kullanıcı
 * hiçbir şeye dokunmadan Bench Press, Squat, Deadlift… yerindedir.
 *
 * İçerik **her kas grubunun en çok kullanılan beş hareketi** (karar 54). Grup üyeliği birincil kasa
 * göre, çünkü listedeki grup filtresi de öyle çalışıyor (`filterBy`): "Göğüs"e dokunan kullanıcı beş
 * hareket görmeli. Deadlift iki grupta birden sayılıyor, hem kalça/hamstring hem bel birincil kası;
 * o yüzden otuz satırlık tabloda yirmi dokuz hareket var.
 *
 * Katalog burada, tohumlama `data/local/BuiltInExerciseSeed.kt` içinde: veritabanı her açıldığında
 * eksik olanlar yazılır, yani bu listeye eklenen bir hareket mevcut kurulumlarda da belirir.
 *
 * Yerleşik hareketler silinemez ve adları değiştirilemez (karar 43); adın sabit kalması tohumlamanın
 * dayanağı: "eksik mi" sorusu ada göre sorulduğu için ad serbest olsaydı aynı hareket ikinci kez
 * eklenirdi. Diğer alanlar (açıklama, kas, ekipman, video) kullanıcıya açık.
 *
 * Adların yazımı iki yere daha bağlı, ikisi de testle korunuyor: ad önerileri
 * ([STANDARD_EXERCISE_NAMES]) ve yerleşik form animasyonlarının anahtarları (karar 40). Animasyonu
 * olan yedi hareket bu listede; kalanlar animasyonsuz, hareket detayında kas haritasıyla yetinir.
 *
 * Açıklama alanı bilerek boş: açıklama kullanıcı verisi, veritabanına tek dilde yazılırdı ve
 * cihaz dili değişince öyle kalırdı. Kas ve ekipman bilgisi ise dilden bağımsız.
 */
val BUILT_IN_EXERCISES: List<ExerciseDraft> = listOf(

    // --- Göğüs ---------------------------------------------------------------------------------

    ExerciseDraft(
        name = "Bench Press",
        equipment = Equipment.BARBELL,
        primaryMuscles = setOf(Muscle.CHEST),
        secondaryMuscles = setOf(Muscle.FRONT_DELTS, Muscle.TRICEPS),
    ),
    ExerciseDraft(
        name = "Incline Bench Press",
        equipment = Equipment.BARBELL,
        primaryMuscles = setOf(Muscle.CHEST),
        secondaryMuscles = setOf(Muscle.FRONT_DELTS, Muscle.TRICEPS),
    ),
    ExerciseDraft(
        name = "Dumbbell Bench Press",
        equipment = Equipment.DUMBBELL,
        primaryMuscles = setOf(Muscle.CHEST),
        secondaryMuscles = setOf(Muscle.FRONT_DELTS, Muscle.TRICEPS),
    ),
    ExerciseDraft(
        name = "Chest Fly",
        equipment = Equipment.DUMBBELL,
        primaryMuscles = setOf(Muscle.CHEST),
        secondaryMuscles = setOf(Muscle.FRONT_DELTS),
    ),
    ExerciseDraft(
        name = "Push-Up",
        isBodyweight = true,
        primaryMuscles = setOf(Muscle.CHEST),
        secondaryMuscles = setOf(Muscle.FRONT_DELTS, Muscle.TRICEPS, Muscle.ABS),
    ),

    // --- Sırt ----------------------------------------------------------------------------------

    ExerciseDraft(
        name = "Deadlift",
        equipment = Equipment.BARBELL,
        primaryMuscles = setOf(Muscle.GLUTES, Muscle.HAMSTRINGS, Muscle.LOWER_BACK),
        secondaryMuscles = setOf(Muscle.QUADRICEPS, Muscle.TRAPS, Muscle.LATS, Muscle.FOREARMS),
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
        name = "Lat Pulldown",
        equipment = Equipment.CABLE,
        primaryMuscles = setOf(Muscle.LATS),
        secondaryMuscles = setOf(Muscle.UPPER_BACK, Muscle.BICEPS, Muscle.REAR_DELTS),
    ),
    ExerciseDraft(
        name = "Seated Cable Row",
        equipment = Equipment.CABLE,
        primaryMuscles = setOf(Muscle.UPPER_BACK, Muscle.LATS),
        secondaryMuscles = setOf(Muscle.BICEPS, Muscle.REAR_DELTS, Muscle.FOREARMS),
    ),

    // --- Omuz ----------------------------------------------------------------------------------

    ExerciseDraft(
        name = "Overhead Press",
        equipment = Equipment.BARBELL,
        primaryMuscles = setOf(Muscle.FRONT_DELTS),
        secondaryMuscles = setOf(Muscle.SIDE_DELTS, Muscle.TRICEPS, Muscle.TRAPS, Muscle.ABS),
    ),
    ExerciseDraft(
        name = "Dumbbell Shoulder Press",
        equipment = Equipment.DUMBBELL,
        primaryMuscles = setOf(Muscle.FRONT_DELTS),
        secondaryMuscles = setOf(Muscle.SIDE_DELTS, Muscle.TRICEPS, Muscle.TRAPS),
    ),
    ExerciseDraft(
        name = "Lateral Raise",
        equipment = Equipment.DUMBBELL,
        primaryMuscles = setOf(Muscle.SIDE_DELTS),
        secondaryMuscles = setOf(Muscle.FRONT_DELTS, Muscle.TRAPS),
    ),
    ExerciseDraft(
        name = "Rear Delt Fly",
        equipment = Equipment.DUMBBELL,
        primaryMuscles = setOf(Muscle.REAR_DELTS),
        secondaryMuscles = setOf(Muscle.UPPER_BACK, Muscle.TRAPS),
    ),
    ExerciseDraft(
        name = "Face Pull",
        equipment = Equipment.CABLE,
        primaryMuscles = setOf(Muscle.REAR_DELTS),
        secondaryMuscles = setOf(Muscle.UPPER_BACK, Muscle.TRAPS),
    ),

    // --- Kol -----------------------------------------------------------------------------------

    ExerciseDraft(
        name = "Barbell Curl",
        equipment = Equipment.BARBELL,
        primaryMuscles = setOf(Muscle.BICEPS),
        secondaryMuscles = setOf(Muscle.FOREARMS),
    ),
    ExerciseDraft(
        name = "Dumbbell Curl",
        equipment = Equipment.DUMBBELL,
        primaryMuscles = setOf(Muscle.BICEPS),
        secondaryMuscles = setOf(Muscle.FOREARMS),
    ),
    // Çekiç tutuş ön kolu da asıl çalışanlardan yapıyor; katalogdaki tek birincil ön kol hareketi.
    ExerciseDraft(
        name = "Hammer Curl",
        equipment = Equipment.DUMBBELL,
        primaryMuscles = setOf(Muscle.BICEPS, Muscle.FOREARMS),
    ),
    ExerciseDraft(
        name = "Triceps Pushdown",
        equipment = Equipment.CABLE,
        primaryMuscles = setOf(Muscle.TRICEPS),
    ),
    ExerciseDraft(
        name = "Skull Crusher",
        equipment = Equipment.BARBELL,
        primaryMuscles = setOf(Muscle.TRICEPS),
    ),

    // --- Bacak ---------------------------------------------------------------------------------
    // Deadlift bacakta da sayılıyor (birincil kasları kalça ve hamstring), yukarıda sırtta duruyor.

    ExerciseDraft(
        name = "Squat",
        equipment = Equipment.BARBELL,
        primaryMuscles = setOf(Muscle.QUADRICEPS, Muscle.GLUTES),
        secondaryMuscles = setOf(Muscle.HAMSTRINGS, Muscle.ADDUCTORS, Muscle.LOWER_BACK),
    ),
    ExerciseDraft(
        name = "Leg Press",
        equipment = Equipment.MACHINE,
        primaryMuscles = setOf(Muscle.QUADRICEPS, Muscle.GLUTES),
        secondaryMuscles = setOf(Muscle.HAMSTRINGS, Muscle.ADDUCTORS),
    ),
    ExerciseDraft(
        name = "Romanian Deadlift",
        equipment = Equipment.BARBELL,
        primaryMuscles = setOf(Muscle.HAMSTRINGS, Muscle.GLUTES),
        secondaryMuscles = setOf(Muscle.LOWER_BACK, Muscle.FOREARMS),
    ),
    ExerciseDraft(
        name = "Calf Raise",
        equipment = Equipment.MACHINE,
        primaryMuscles = setOf(Muscle.CALVES),
    ),

    // --- Karın / Core --------------------------------------------------------------------------

    ExerciseDraft(
        name = "Plank",
        isBodyweight = true,
        primaryMuscles = setOf(Muscle.ABS),
        secondaryMuscles = setOf(Muscle.OBLIQUES, Muscle.LOWER_BACK),
    ),
    ExerciseDraft(
        name = "Crunch",
        isBodyweight = true,
        primaryMuscles = setOf(Muscle.ABS),
        secondaryMuscles = setOf(Muscle.OBLIQUES),
    ),
    ExerciseDraft(
        name = "Hanging Leg Raise",
        isBodyweight = true,
        primaryMuscles = setOf(Muscle.ABS),
        secondaryMuscles = setOf(Muscle.OBLIQUES, Muscle.FOREARMS),
    ),
    ExerciseDraft(
        name = "Russian Twist",
        equipment = Equipment.PLATE,
        primaryMuscles = setOf(Muscle.OBLIQUES),
        secondaryMuscles = setOf(Muscle.ABS),
    ),
    ExerciseDraft(
        name = "Cable Crunch",
        equipment = Equipment.CABLE,
        primaryMuscles = setOf(Muscle.ABS),
        secondaryMuscles = setOf(Muscle.OBLIQUES),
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
