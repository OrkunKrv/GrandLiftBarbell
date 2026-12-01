package com.example.grandliftbarbell.ui.workout.active

import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.SessionExercise
import com.example.grandliftbarbell.domain.model.SessionExerciseDraft
import com.example.grandliftbarbell.domain.model.SetEntry
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.model.WorkoutDraft
import com.example.grandliftbarbell.domain.model.WorkoutSession
import com.example.grandliftbarbell.domain.model.volumeKg
import com.example.grandliftbarbell.ui.common.NumberInput
import com.example.grandliftbarbell.ui.exercise.detail.exerciseSessions
import java.time.Duration
import java.time.Instant
import java.util.Locale

// Devam eden antrenmanın modeli ve kuralları. Compose'a bağımlı değil; testleri ActiveWorkoutTest'te.

/**
 * Devam eden antrenmandaki bir set. Değerler kutuya yazıldığı gibi, kullanıcının biriminde tutulur;
 * kg'a çevirme sadece kaydederken yapılır. Vücut ağırlığı hareketlerinde [weight] eklenen ağırlıktır.
 *
 * @property id Ekrandaki kimlik (Compose key). Veritabanı id'si değil.
 * @property savedWeightKg Kutuya hazır bir kg değerinden yazılan ağırlık (düzenlenen antrenmanın kaydı ya da
 *   "Önceki" sütunundan doldurma). Kutudaki metin hâlâ [savedWeightText] ise bu değer aynen kullanılır;
 *   yuvarlanmış metni geri çevirmek kg'ı kaydırırdı (örn. lb gösteriminde).
 */
data class ActiveSet(
    val id: Long,
    val weight: String = "",
    val reps: String = "",
    val isDone: Boolean = false,
    val savedWeightKg: Double? = null,
    val savedWeightText: String? = null,
)

/** @property id Ekrandaki kimlik; aynı hareket antrenmana iki kez eklenebildiği için hareket id'si yetmez. */
data class ActiveExercise(
    val id: Long,
    val exercise: Exercise,
    val sets: List<ActiveSet>,
)

object SetRules {
    /** Ağırlık kutusu: 4 hane (bacak preste lb ile 1000 geçebilir) ve 2 ondalık (1.25'lik plakalar). */
    fun filterWeight(text: String): String = NumberInput.filterDecimal(text, maxIntDigits = 4, maxDecimals = 2)

    fun filterReps(text: String): String = NumberInput.filterInt(text, maxDigits = 3)

    /** Set tamamlanabilir mi: tekrar en az 1 olmalı. Ağırlık boşsa 0 sayılır (örn. ek yüksüz barfiks). */
    fun canComplete(set: ActiveSet): Boolean = (set.reps.toIntOrNull() ?: 0) > 0 && parseWeight(set.weight) != null

    /** Seti kayda çevirir; tamamlanamıyorsa `null`. */
    fun toEntry(set: ActiveSet, unit: WeightUnit): SetEntry? {
        if (!canComplete(set)) return null
        val weightKg = if (set.savedWeightKg != null && set.weight == set.savedWeightText) {
            set.savedWeightKg
        } else {
            unit.toKg(parseWeight(set.weight)!!)
        }
        return SetEntry(weightKg = weightKg, reps = set.reps.toInt())
    }

    private fun parseWeight(text: String): Double? = if (text.isBlank()) 0.0 else NumberInput.parseDecimal(text)
}

/** Sadece tamamlanmış setler; hiç tamamlanmış seti olmayan hareketler atılır. Hacim ve kayıt bunu kullanır. */
fun List<ActiveExercise>.completed(unit: WeightUnit): List<SessionExercise> =
    mapNotNull { item ->
        val sets = item.sets.filter { it.isCounted }.mapNotNull { SetRules.toEntry(it, unit) }
        if (sets.isEmpty()) null else SessionExercise(item.exercise, sets)
    }

fun List<ActiveExercise>.completedVolumeKg(unit: WeightUnit, bodyWeightKg: Double): Double =
    completed(unit).sumOf { it.volumeKg(bodyWeightKg) }

/** Set kayda girer mi: ✓'lenmiş ve değerleri geçerli. ✓'li ama tekrarı silinmiş set sayılmaz. */
val ActiveSet.isCounted: Boolean get() = isDone && SetRules.canComplete(this)

/** ✓'li ama o an geçersiz (tekrarı boş) set; ekranda kırmızı çerçeveyle gösterilir. */
val ActiveSet.isDoneButInvalid: Boolean get() = isDone && !SetRules.canComplete(this)

fun List<ActiveExercise>.completedSetCount(): Int = sumOf { e -> e.sets.count { it.isCounted } }

/** Kayda girmeyecek set sayısı; "Bitir" derken bunların kaydedilmeyeceği söylenir. */
fun List<ActiveExercise>.pendingSetCount(): Int = sumOf { e -> e.sets.count { !it.isCounted } }

/**
 * Kaydedilecek antrenman. Tamamlanmamış setler kaydedilmez. Süre en az 1 dakika.
 */
fun buildWorkoutDraft(
    exercises: List<ActiveExercise>,
    routineId: Long?,
    name: String,
    startedAt: Instant,
    finishedAt: Instant,
    bodyWeightKg: Double,
    unit: WeightUnit,
): WorkoutDraft = WorkoutDraft(
    routineId = routineId,
    name = name,
    startedAt = startedAt,
    durationMinutes = Duration.between(startedAt, finishedAt).toMinutes().toInt().coerceAtLeast(1),
    note = "",
    bodyWeightKg = bodyWeightKg,
    exercises = exercises.completed(unit).map { item ->
        SessionExerciseDraft(exerciseId = item.exercise.id, sets = item.sets)
    },
)

/** Kaydedilmiş antrenmanı düzenlemek için açar: bütün setler tamamlanmış olarak gelir. */
fun WorkoutSession.toActiveExercises(
    unit: WeightUnit,
    newId: () -> Long,
    locale: Locale = Locale.getDefault(),
): List<ActiveExercise> = exercises.map { item ->
    ActiveExercise(
        id = newId(),
        exercise = item.exercise,
        sets = item.sets.map { set ->
            val text = weightText(set.weightKg, unit, locale)
            ActiveSet(
                id = newId(),
                weight = text,
                reps = set.reps.toString(),
                isDone = true,
                savedWeightKg = set.weightKg,
                savedWeightText = text,
            )
        },
    )
}

/**
 * Düzenlenen antrenmanın yeni hali. Sadece hareketler ve setler değişir; ad, tarih, süre, not ve o günkü
 * vücut ağırlığı kayıttaki gibi kalır.
 */
fun buildEditedDraft(original: WorkoutSession, exercises: List<ActiveExercise>, unit: WeightUnit): WorkoutDraft =
    WorkoutDraft(
        routineId = original.routineId,
        name = original.name,
        startedAt = original.startedAt,
        durationMinutes = original.durationMinutes,
        note = original.note,
        bodyWeightKg = original.bodyWeightKg,
        exercises = exercises.completed(unit).map { SessionExerciseDraft(it.exercise.id, it.sets) },
    )

/** Ağırlık kutusuna yazılacak metin, kullanıcının biriminde ve 2 ondalığa kadar. 0 kg boş kutu demek. */
fun weightText(kg: Double, unit: WeightUnit, locale: Locale = Locale.getDefault()): String =
    if (kg == 0.0) "" else NumberInput.formatDecimal(unit.fromKg(kg), maxDecimals = 2, locale = locale)

/**
 * "Önceki" sütunu: her hareketin, [before] anından önceki en yeni antrenmandaki setleri.
 * Düzenlenen antrenmanın kendisi ([excludeWorkoutId]) sayılmaz. Aynı hareket o antrenmanda iki kez
 * yapıldıysa setleri sırayla birleşir. Hareket daha önce hiç yapılmadıysa anahtarı yoktur.
 */
fun previousSets(
    exerciseIds: Collection<Long>,
    workouts: List<WorkoutSession>,
    before: Instant,
    excludeWorkoutId: Long? = null,
): Map<Long, List<SetEntry>> {
    val earlier = workouts.filter { it.startedAt < before && it.id != excludeWorkoutId }
    return exerciseIds.toSet()
        .mapNotNull { id -> exerciseSessions(id, earlier).firstOrNull()?.let { id to it.sets } }
        .toMap()
}

/** Önceki setin değerlerini kutulara yazar. ✓ durumu değişmez; kg değeri yuvarlanmadan korunur. */
fun ActiveSet.filledFrom(previous: SetEntry, unit: WeightUnit, locale: Locale = Locale.getDefault()): ActiveSet {
    val text = weightText(previous.weightKg, unit, locale)
    return copy(weight = text, reps = previous.reps.toString(), savedWeightKg = previous.weightKg, savedWeightText = text)
}
