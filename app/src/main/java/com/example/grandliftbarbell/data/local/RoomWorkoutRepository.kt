package com.example.grandliftbarbell.data.local

import androidx.room.withTransaction
import com.example.grandliftbarbell.domain.model.WorkoutDraft
import com.example.grandliftbarbell.domain.model.WorkoutSession
import com.example.grandliftbarbell.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Instant

/**
 * [WorkoutRepository]'nin Room implementasyonu.
 *
 * Kaydetme ve düzenleme tek transaction'da yapılır: hareket satırları silinip [WorkoutDraft]'tan
 * yeniden yazılır (setler foreign key cascade ile birlikte gider). Soft delete edilmiş hareketler
 * kayıtta görünmeye devam eder, çünkü `exercises` satırları hiç silinmez.
 */
class RoomWorkoutRepository(private val db: AppDatabase) : WorkoutRepository {

    private val dao = db.workoutDao()
    private val exerciseDao = db.exerciseDao()

    override fun observeWorkouts(): Flow<List<WorkoutSession>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }.distinctUntilChanged()

    override fun observeWorkoutsBetween(from: Instant, to: Instant): Flow<List<WorkoutSession>> =
        dao.observeBetween(from.toEpochMilli(), to.toEpochMilli())
            .map { rows -> rows.map { it.toDomain() } }
            .distinctUntilChanged()

    override fun observeWorkout(id: Long): Flow<WorkoutSession?> =
        dao.observe(id).map { it?.toDomain() }.distinctUntilChanged()

    override suspend fun saveWorkout(draft: WorkoutDraft): Long = db.withTransaction {
        val id = dao.insert(draft.toEntity())
        insertExercises(id, draft)
        id
    }

    override suspend fun updateWorkout(id: Long, draft: WorkoutDraft) {
        db.withTransaction {
            if (!dao.exists(id)) return@withTransaction
            dao.update(draft.toEntity(id = id))
            dao.deleteExercises(id)
            insertExercises(id, draft)
        }
    }

    override suspend fun deleteWorkout(id: Long) {
        dao.delete(id)
    }

    /**
     * Set numarası listedeki sıradır (1'den başlar). Var olmayan hareket id'si sessizce atlanır.
     * Rutinin aksine burada tekrar eden hareket id'si serbest; her satırın kendi birincil anahtarı var.
     */
    private suspend fun insertExercises(workoutId: Long, draft: WorkoutDraft) {
        val referenced = draft.exercises.map { it.exerciseId }.distinct()
        if (referenced.isEmpty()) return
        val existing = exerciseDao.existingIds(referenced).toSet()
        var position = 0
        for (exercise in draft.exercises) {
            if (exercise.exerciseId !in existing) continue
            val rowId = dao.insertExercise(
                WorkoutExerciseEntity(
                    workoutId = workoutId,
                    exerciseId = exercise.exerciseId,
                    position = position++,
                ),
            )
            dao.insertSets(
                exercise.sets.mapIndexed { index, set ->
                    WorkoutSetEntity(
                        workoutExerciseId = rowId,
                        setNumber = index + 1,
                        weightKg = set.weightKg,
                        reps = set.reps,
                    )
                },
            )
        }
    }
}
