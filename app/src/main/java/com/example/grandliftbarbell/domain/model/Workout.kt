package com.example.grandliftbarbell.domain.model

import java.time.Instant

/**
 * Belirli bir tarihte fiilen yapılmış antrenman kaydı.
 *
 * @property routineId Başlatıldığı rutin; boş antrenmansa veya rutin silindiyse `null`.
 * @property name Kayıt anındaki ad. Rutin sonradan yeniden adlandırılsa da değişmez.
 * @property bodyWeightKg O günkü vücut ağırlığı (snapshot). Kullanıcı kilosunu güncellese de
 *   eski antrenmanların hacmi değişmez.
 * @property exercises Sıralı liste; sıra = antrenmandaki sıra.
 */
data class WorkoutSession(
    val id: Long,
    val routineId: Long?,
    val name: String,
    val startedAt: Instant,
    val durationMinutes: Int?,
    val note: String,
    val bodyWeightKg: Double,
    val exercises: List<SessionExercise>,
)

/** Antrenmanda yapılan bir hareket. Set numarası = [sets] içindeki index + 1. */
data class SessionExercise(
    val exercise: Exercise,
    val sets: List<SetEntry>,
)

/**
 * Tek bir set. Ağırlık her zaman kg saklanır; lb sadece gösterimde dönüştürülür.
 *
 * Vücut ağırlığı hareketlerinde [weightKg] eklenen ağırlıktır (eklenmediyse 0).
 */
data class SetEntry(
    val weightKg: Double,
    val reps: Int,
)

/** Antrenman kaydetme / düzenleme verisi. */
data class WorkoutDraft(
    val routineId: Long?,
    val name: String,
    val startedAt: Instant,
    val durationMinutes: Int?,
    val note: String,
    val bodyWeightKg: Double,
    val exercises: List<SessionExerciseDraft>,
)

data class SessionExerciseDraft(
    val exerciseId: Long,
    val sets: List<SetEntry>,
)

/** Bir setin efektif yükü (kg). Vücut ağırlığı hareketlerinde kişinin kilosu eklenir. */
fun SetEntry.effectiveLoadKg(exercise: Exercise, bodyWeightKg: Double): Double =
    if (exercise.isBodyweight) bodyWeightKg + weightKg else weightKg

/** Hareketin toplam hacmi (kg): Σ tekrar × efektif yük. */
fun SessionExercise.volumeKg(bodyWeightKg: Double): Double =
    sets.sumOf { it.reps * it.effectiveLoadKg(exercise, bodyWeightKg) }

/** Antrenmanın toplam hacmi (kg). */
val WorkoutSession.volumeKg: Double
    get() = exercises.sumOf { it.volumeKg(bodyWeightKg) }
