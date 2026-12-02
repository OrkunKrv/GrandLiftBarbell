package com.example.grandliftbarbell.data.local

import androidx.room.withTransaction
import com.example.grandliftbarbell.domain.model.Routine
import com.example.grandliftbarbell.domain.model.RoutineDraft
import com.example.grandliftbarbell.domain.repository.RoutineRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * [RoutineRepository]'nin Room implementasyonu.
 *
 * Rutin silme gerçek silmedir; `workouts.routineId` foreign key'i `ON DELETE SET NULL` olduğu için
 * o rutinden yapılmış antrenmanlar korunur, sadece bağları kopar (bkz. PROJECT_SPEC.md, karar 17).
 */
class RoomRoutineRepository(private val db: AppDatabase) : RoutineRepository {

    private val dao = db.routineDao()
    private val exerciseDao = db.exerciseDao()

    override fun observeRoutines(): Flow<List<Routine>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }.distinctUntilChanged()

    override fun observeRoutine(id: Long): Flow<Routine?> =
        dao.observe(id).map { it?.toDomain() }.distinctUntilChanged()

    override suspend fun createRoutine(draft: RoutineDraft): Long = db.withTransaction {
        val id = dao.insert(RoutineEntity(name = draft.name.trim(), note = draft.note))
        dao.insertExercises(exerciseRows(id, draft.exerciseIds))
        id
    }

    override suspend fun updateRoutine(id: Long, draft: RoutineDraft) {
        db.withTransaction {
            if (!dao.exists(id)) return@withTransaction
            dao.update(RoutineEntity(id = id, name = draft.name.trim(), note = draft.note))
            dao.deleteExercises(id)
            dao.insertExercises(exerciseRows(id, draft.exerciseIds))
        }
    }

    override suspend fun deleteRoutine(id: Long) {
        dao.delete(id)
    }

    /**
     * Aynı hareket rutine iki kez girmez (bkz. PROJECT_SPEC.md, karar 28); ilk sırası korunur.
     * Soft delete edilmiş hareket rutinde kalır, hiç var olmayan id sessizce atlanır — foreign key
     * ihlaliyle tüm kaydı düşürmek yerine.
     */
    private suspend fun exerciseRows(
        routineId: Long,
        exerciseIds: List<Long>,
    ): List<RoutineExerciseEntity> {
        val unique = exerciseIds.distinct()
        if (unique.isEmpty()) return emptyList()
        val existing = exerciseDao.existingIds(unique).toSet()
        return unique.filter { it in existing }
            .mapIndexed { index, exerciseId -> RoutineExerciseEntity(routineId, exerciseId, index) }
    }
}
