package com.example.grandliftbarbell.data.fake

import com.example.grandliftbarbell.domain.model.SessionExercise
import com.example.grandliftbarbell.domain.model.WorkoutDraft
import com.example.grandliftbarbell.domain.model.WorkoutSession
import com.example.grandliftbarbell.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Instant
import java.util.concurrent.atomic.AtomicLong

/** Bellekte çalışan [WorkoutRepository]. Hareketleri [exercises] üzerinden çözer. */
class FakeWorkoutRepository(
    private val exercises: FakeExerciseRepository,
    initial: List<WorkoutRecord> = emptyList(),
) : WorkoutRepository {

    data class WorkoutRecord(val id: Long, val draft: WorkoutDraft)

    private val records = MutableStateFlow(initial)
    private val nextId = AtomicLong((initial.maxOfOrNull { it.id } ?: 0L) + 1)

    override fun observeWorkouts(): Flow<List<WorkoutSession>> =
        combine(records, exercises.allExercises) { workouts, all ->
            val byId = all.associateBy { it.id }
            workouts
                .map { record ->
                    val d = record.draft
                    WorkoutSession(
                        id = record.id,
                        routineId = d.routineId,
                        name = d.name.trim(),
                        startedAt = d.startedAt,
                        durationMinutes = d.durationMinutes,
                        note = d.note,
                        bodyWeightKg = d.bodyWeightKg,
                        exercises = d.exercises.mapNotNull { e ->
                            byId[e.exerciseId]?.let { SessionExercise(it, e.sets) }
                        },
                    )
                }
                .sortedByDescending { it.startedAt }
        }.distinctUntilChanged()

    override fun observeWorkoutsBetween(from: Instant, to: Instant): Flow<List<WorkoutSession>> =
        observeWorkouts().map { list -> list.filter { it.startedAt >= from && it.startedAt < to } }
            .distinctUntilChanged()

    override fun observeWorkout(id: Long): Flow<WorkoutSession?> =
        observeWorkouts().map { list -> list.find { it.id == id } }.distinctUntilChanged()

    override suspend fun saveWorkout(draft: WorkoutDraft): Long {
        val id = nextId.getAndIncrement()
        records.update { it + WorkoutRecord(id, draft) }
        return id
    }

    override suspend fun updateWorkout(id: Long, draft: WorkoutDraft) {
        records.update { list -> list.map { if (it.id == id) WorkoutRecord(id, draft) else it } }
    }

    override suspend fun deleteWorkout(id: Long) {
        records.update { list -> list.filterNot { it.id == id } }
    }

    /** Rutin silindiğinde çağrılır; o rutine bağlı kayıtların `routineId`'sini `null` yapar. */
    fun detachRoutine(routineId: Long) {
        records.update { list ->
            list.map {
                if (it.draft.routineId == routineId) it.copy(draft = it.draft.copy(routineId = null)) else it
            }
        }
    }
}
