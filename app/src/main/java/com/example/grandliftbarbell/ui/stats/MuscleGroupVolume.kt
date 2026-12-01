package com.example.grandliftbarbell.ui.stats

import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.MuscleGroup
import com.example.grandliftbarbell.domain.model.WorkoutSession
import com.example.grandliftbarbell.domain.model.volumeKg

/** İkincil kasın hacimden aldığı pay (karar #2, #33). */
const val SECONDARY_SHARE = 0.5

/**
 * Hareketin bir kas grubuna katkı oranı: grupta birincil kas varsa 1, sadece ikincil varsa
 * [SECONDARY_SHARE], hiç yoksa 0.
 *
 * Aynı gruptan birden fazla kas sayılmaz: Squat (quadriceps + glutes, ikisi de Bacak) bacağa
 * hacmini iki kez değil bir kez yazar. Yoksa çok kaslı hareketler grafiği şişirirdi.
 */
fun Exercise.shareOf(group: MuscleGroup): Double = when {
    primaryMuscles.any { it.group == group } -> 1.0
    secondaryMuscles.any { it.group == group } -> SECONDARY_SHARE
    else -> 0.0
}

/**
 * Antrenmanlardaki hacmin (kg) kas gruplarına dağılımı. Her grup anahtarı her zaman vardır.
 * Hacim = Σ tekrar × efektif yük; vücut ağırlığı hareketlerinde o günkü kilo eklenir.
 */
fun muscleGroupVolumes(workouts: List<WorkoutSession>): Map<MuscleGroup, Double> {
    val totals = MuscleGroup.entries.associateWith { 0.0 }.toMutableMap()
    for (workout in workouts) {
        for (item in workout.exercises) {
            val volume = item.volumeKg(workout.bodyWeightKg)
            if (volume <= 0.0) continue
            for (group in MuscleGroup.entries) {
                val share = item.exercise.shareOf(group)
                if (share > 0.0) totals[group] = totals.getValue(group) + volume * share
            }
        }
    }
    return totals
}

/**
 * Grafiğe uygun ölçek: en yüksek grup 100, diğerleri ona oranla. Hepsi 0 ise hepsi 0 döner.
 * Sonuç [MuscleGroup.entries] sırasındadır (grafiğin eksen sırası).
 */
fun normalize(volumes: Map<MuscleGroup, Double>): List<Double> {
    val max = volumes.values.maxOrNull() ?: 0.0
    return MuscleGroup.entries.map { group ->
        if (max <= 0.0) 0.0 else (volumes[group] ?: 0.0) / max * 100.0
    }
}
