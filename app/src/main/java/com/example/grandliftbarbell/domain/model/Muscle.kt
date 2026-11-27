package com.example.grandliftbarbell.domain.model

/**
 * Altıgen (radar) grafiğin 6 ekseni. Sıra, grafikteki eksen sırasıdır.
 */
enum class MuscleGroup {
    CHEST,
    BACK,
    SHOULDERS,
    ARMS,
    LEGS,
    CORE,
}

/**
 * Anatomi görselinde ayrı çizilen kas bölgeleri. Her kas tek bir [MuscleGroup]'a bağlıdır.
 *
 * Sabit bir listedir; veritabanında enum adı ([name]) olarak saklanır.
 * Bir sabitin adını değiştirmek kayıtlı veriyi bozar, sadece yeni sabit eklenmeli.
 */
enum class Muscle(val group: MuscleGroup) {
    // Göğüs
    CHEST(MuscleGroup.CHEST),

    // Sırt
    TRAPS(MuscleGroup.BACK),
    UPPER_BACK(MuscleGroup.BACK),
    LATS(MuscleGroup.BACK),
    LOWER_BACK(MuscleGroup.BACK),

    // Omuz
    FRONT_DELTS(MuscleGroup.SHOULDERS),
    SIDE_DELTS(MuscleGroup.SHOULDERS),
    REAR_DELTS(MuscleGroup.SHOULDERS),

    // Kol
    BICEPS(MuscleGroup.ARMS),
    TRICEPS(MuscleGroup.ARMS),
    FOREARMS(MuscleGroup.ARMS),

    // Bacak
    QUADRICEPS(MuscleGroup.LEGS),
    HAMSTRINGS(MuscleGroup.LEGS),
    GLUTES(MuscleGroup.LEGS),
    ADDUCTORS(MuscleGroup.LEGS),
    CALVES(MuscleGroup.LEGS),

    // Karın / Core
    ABS(MuscleGroup.CORE),
    OBLIQUES(MuscleGroup.CORE),
}
