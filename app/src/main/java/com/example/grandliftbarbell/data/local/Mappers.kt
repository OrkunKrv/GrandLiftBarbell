package com.example.grandliftbarbell.data.local

import com.example.grandliftbarbell.domain.model.Equipment
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.ExerciseDraft
import com.example.grandliftbarbell.domain.model.Muscle
import com.example.grandliftbarbell.domain.model.Routine
import com.example.grandliftbarbell.domain.model.SessionExercise
import com.example.grandliftbarbell.domain.model.SetEntry
import com.example.grandliftbarbell.domain.model.UserProfile
import com.example.grandliftbarbell.domain.model.WorkoutDraft
import com.example.grandliftbarbell.domain.model.WorkoutSession
import com.example.grandliftbarbell.domain.model.exerciseNameKey
import java.time.Instant

/**
 * Room satırları <-> domain modelleri.
 *
 * Enum'lar sütunlarda ad olarak saklanır ve burada çözülür. Bilinmeyen bir ad (eski sürümde
 * olmayan yeni bir sabit, ya da elle bozulmuş veri) çökertmez: ekipman [Equipment.OTHER] olur,
 * tanınmayan kas atlanır.
 */

private val musclesByName: Map<String, Muscle> = Muscle.entries.associateBy { it.name }
private val equipmentByName: Map<String, Equipment> = Equipment.entries.associateBy { it.name }

// --- Hareket ----------------------------------------------------------------------------------

internal fun ExerciseWithMuscles.toDomain(): Exercise {
    val primary = musclesWithRole(MuscleRole.PRIMARY)
    return Exercise(
        id = exercise.id,
        name = exercise.name,
        description = exercise.description,
        equipment = equipmentByName[exercise.equipment] ?: Equipment.OTHER,
        isBodyweight = exercise.isBodyweight,
        primaryMuscles = primary,
        secondaryMuscles = musclesWithRole(MuscleRole.SECONDARY) - primary,
        videoUri = exercise.videoUri,
        isBuiltIn = exercise.isBuiltIn,
        deletedAt = exercise.deletedAt,
    )
}

private fun ExerciseWithMuscles.musclesWithRole(role: MuscleRole): Set<Muscle> =
    muscles.filter { it.role == role.name }.mapNotNullTo(mutableSetOf()) { musclesByName[it.muscle] }

/**
 * @param isBuiltIn Güncellemede kayıttaki değer korunmalı; kullanıcının açtığı yeni kayıtta `false`.
 *   Yerleşik satırları form değil `BuiltInExerciseSeed` yazar.
 * @param deletedAt Güncellemede mevcut soft delete durumu korunmalı; yeni kayıtta `null`.
 */
internal fun ExerciseDraft.toEntity(
    id: Long = 0,
    isBuiltIn: Boolean = false,
    deletedAt: Instant? = null,
) = ExerciseEntity(
    id = id,
    name = name.trim(),
    nameKey = exerciseNameKey(name),
    description = description,
    equipment = equipment.name,
    isBodyweight = isBodyweight,
    videoUri = videoUri,
    isBuiltIn = isBuiltIn,
    deletedAt = deletedAt,
)

/** Bir kas hem birincil hem ikincil olamaz; çakışırsa birincil kabul edilir (sözleşme kuralı). */
internal fun ExerciseDraft.muscleRows(exerciseId: Long): List<ExerciseMuscleEntity> {
    val primary = primaryMuscles.map { ExerciseMuscleEntity(exerciseId, it.name, MuscleRole.PRIMARY.name) }
    val secondary = (secondaryMuscles - primaryMuscles)
        .map { ExerciseMuscleEntity(exerciseId, it.name, MuscleRole.SECONDARY.name) }
    return primary + secondary
}

// --- Rutin ------------------------------------------------------------------------------------

internal fun RoutineWithExercises.toDomain() = Routine(
    id = routine.id,
    name = routine.name,
    note = routine.note,
    // @Relation sıra garanti etmez; rutindeki sıra position sütunundadır.
    exercises = exercises.sortedBy { it.ref.position }.map { it.exercise.toDomain() },
)

// --- Antrenman --------------------------------------------------------------------------------

internal fun WorkoutWithExercises.toDomain() = WorkoutSession(
    id = workout.id,
    routineId = workout.routineId,
    name = workout.name,
    startedAt = workout.startedAt,
    durationMinutes = workout.durationMinutes,
    note = workout.note,
    bodyWeightKg = workout.bodyWeightKg,
    exercises = exercises.sortedBy { it.ref.position }.map { row ->
        SessionExercise(
            exercise = row.exercise.toDomain(),
            sets = row.sets.sortedBy { it.setNumber }.map { SetEntry(it.weightKg, it.reps) },
        )
    },
)

internal fun WorkoutDraft.toEntity(id: Long = 0) = WorkoutEntity(
    id = id,
    routineId = routineId,
    name = name.trim(),
    startedAt = startedAt,
    durationMinutes = durationMinutes,
    note = note,
    bodyWeightKg = bodyWeightKg,
)

// --- Profil -----------------------------------------------------------------------------------

internal fun UserProfileEntity.toDomain() = UserProfile(heightCm = heightCm, bodyWeightKg = bodyWeightKg)

internal fun UserProfile.toEntity() = UserProfileEntity(heightCm = heightCm, bodyWeightKg = bodyWeightKg)
