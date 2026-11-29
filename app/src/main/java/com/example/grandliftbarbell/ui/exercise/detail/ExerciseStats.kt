package com.example.grandliftbarbell.ui.exercise.detail

import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.SetEntry
import com.example.grandliftbarbell.domain.model.WorkoutSession
import com.example.grandliftbarbell.domain.model.effectiveLoadKg
import java.time.Instant

/** Bir hareketin tek bir antrenmandaki kaydı. */
data class ExerciseSession(
    val workoutId: Long,
    val workoutName: String,
    val date: Instant,
    val bodyWeightKg: Double,
    val sets: List<SetEntry>,
)

/** Grafikte ve rekorlarda gösterilebilen ölçüler. */
enum class ExerciseMetric(val isWeight: Boolean) {
    /** Kaldırılan en yüksek ağırlık. Vücut ağırlığı hareketlerinde eklenen ağırlık. */
    HEAVIEST_WEIGHT(isWeight = true),

    /** Tahmini tek tekrar maksimumu (Epley): yük × (1 + tekrar / 30). */
    ONE_REP_MAX(isWeight = true),

    /** Tek bir setin hacmi: tekrar × yük. */
    BEST_SET_VOLUME(isWeight = true),

    /** Antrenmandaki toplam hacim. */
    SESSION_VOLUME(isWeight = true),

    /** Tek bir setteki en yüksek tekrar. */
    MOST_REPS(isWeight = false),

    /** Antrenmandaki toplam tekrar. */
    TOTAL_REPS(isWeight = false),
}

/** Harekete uygun ölçüler. Vücut ağırlığı hareketlerinde kilo yerine tekrar önemli. */
fun metricsFor(exercise: Exercise): List<ExerciseMetric> =
    if (exercise.isBodyweight) {
        listOf(ExerciseMetric.MOST_REPS, ExerciseMetric.TOTAL_REPS, ExerciseMetric.SESSION_VOLUME)
    } else {
        listOf(
            ExerciseMetric.HEAVIEST_WEIGHT,
            ExerciseMetric.ONE_REP_MAX,
            ExerciseMetric.BEST_SET_VOLUME,
            ExerciseMetric.SESSION_VOLUME,
        )
    }

/**
 * Hareketin geçtiği antrenmanlar, en yeni önce. Aynı hareket bir antrenmanda iki kez
 * eklenmişse setleri birleştirilir.
 */
fun exerciseSessions(exerciseId: Long, workouts: List<WorkoutSession>): List<ExerciseSession> =
    workouts
        .mapNotNull { workout ->
            val sets = workout.exercises.filter { it.exercise.id == exerciseId }.flatMap { it.sets }
            if (sets.isEmpty()) {
                null
            } else {
                ExerciseSession(workout.id, workout.name, workout.startedAt, workout.bodyWeightKg, sets)
            }
        }
        .sortedByDescending { it.date }

/** Ölçünün bu antrenmandaki değeri (ağırlıksa kg). Hesaplanamıyorsa `null`. */
fun ExerciseSession.value(metric: ExerciseMetric, exercise: Exercise): Double? {
    fun load(set: SetEntry) = set.effectiveLoadKg(exercise, bodyWeightKg)
    val counted = sets.filter { it.reps > 0 }
    if (counted.isEmpty()) return null
    return when (metric) {
        ExerciseMetric.HEAVIEST_WEIGHT -> counted.maxOf { it.weightKg }
        ExerciseMetric.ONE_REP_MAX -> counted.maxOf { estimatedOneRepMax(load(it), it.reps) }
        ExerciseMetric.BEST_SET_VOLUME -> counted.maxOf { load(it) * it.reps }
        ExerciseMetric.SESSION_VOLUME -> counted.sumOf { load(it) * it.reps }
        ExerciseMetric.MOST_REPS -> counted.maxOf { it.reps }.toDouble()
        ExerciseMetric.TOTAL_REPS -> counted.sumOf { it.reps }.toDouble()
    }
}

/** Epley formülü. Tek tekrarlık sette yükün kendisi. */
fun estimatedOneRepMax(loadKg: Double, reps: Int): Double =
    if (reps <= 1) loadKg else loadKg * (1 + reps / 30.0)

/** Bir ölçünün tüm zamanların en iyisi. */
data class PersonalRecord(
    val metric: ExerciseMetric,
    val value: Double,
    val date: Instant,
    /** En iyi set hacmi rekorunda o set; diğerlerinde `null`. */
    val set: SetEntry? = null,
)

/** Her ölçü için rekor. Eşitlikte ilk ulaşılan tarih geçerlidir. */
fun personalRecords(exercise: Exercise, sessions: List<ExerciseSession>): List<PersonalRecord> =
    metricsFor(exercise).mapNotNull { metric ->
        val best = sessions
            .sortedBy { it.date }
            .mapNotNull { session -> session.value(metric, exercise)?.let { session to it } }
            .fold(null as Pair<ExerciseSession, Double>?) { acc, next ->
                if (acc == null || next.second > acc.second) next else acc
            } ?: return@mapNotNull null
        val (session, value) = best
        PersonalRecord(
            metric = metric,
            value = value,
            date = session.date,
            set = if (metric == ExerciseMetric.BEST_SET_VOLUME) {
                session.sets.maxBy { it.effectiveLoadKg(exercise, session.bodyWeightKg) * it.reps }
            } else {
                null
            },
        )
    }

/** Grafik noktası: eski → yeni sıralı. */
data class ChartPoint(val date: Instant, val value: Double)

fun chartPoints(metric: ExerciseMetric, exercise: Exercise, sessions: List<ExerciseSession>): List<ChartPoint> =
    sessions
        .sortedBy { it.date }
        .mapNotNull { session -> session.value(metric, exercise)?.let { ChartPoint(session.date, it) } }
