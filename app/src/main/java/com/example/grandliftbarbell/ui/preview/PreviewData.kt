package com.example.grandliftbarbell.ui.preview

import com.example.grandliftbarbell.data.fake.SampleData
import com.example.grandliftbarbell.domain.model.Routine
import com.example.grandliftbarbell.domain.model.SessionExercise
import com.example.grandliftbarbell.domain.model.WorkoutSession

/** Sadece `@Preview` fonksiyonları için hazır domain nesneleri. Uygulama kodunda kullanılmaz. */
object PreviewData {

    private val exercisesById = SampleData.exercises.associateBy { it.id }

    val workouts: List<WorkoutSession> by lazy {
        SampleData.workouts()
            .map { record ->
                val d = record.draft
                WorkoutSession(
                    id = record.id,
                    routineId = d.routineId,
                    name = d.name,
                    startedAt = d.startedAt,
                    durationMinutes = d.durationMinutes,
                    note = d.note,
                    bodyWeightKg = d.bodyWeightKg,
                    exercises = d.exercises.map { SessionExercise(exercisesById.getValue(it.exerciseId), it.sets) },
                )
            }
            .sortedByDescending { it.startedAt }
    }

    val routines: List<Routine> by lazy {
        SampleData.routines.map { record ->
            Routine(
                id = record.id,
                name = record.draft.name,
                note = record.draft.note,
                exercises = record.draft.exerciseIds.map(exercisesById::getValue),
            )
        }
    }

    val profile = SampleData.profile
}
