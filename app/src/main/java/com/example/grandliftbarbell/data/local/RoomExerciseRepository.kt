package com.example.grandliftbarbell.data.local

import androidx.room.withTransaction
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.ExerciseDraft
import com.example.grandliftbarbell.domain.model.exerciseNameKey
import com.example.grandliftbarbell.domain.repository.AddExerciseResult
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.domain.repository.UpdateExerciseResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Instant

/**
 * [ExerciseRepository]'nin Room implementasyonu.
 *
 * Ad benzersizliği `exercises.nameKey` üzerindeki unique index ile veritabanı seviyesinde
 * garanti altındadır; buradaki kontroller sözleşmenin beklediği sonucu (`AlreadyExists` /
 * `Restored` / `NameTaken`) üretmek için var. Davranış `FakeExerciseRepository` ile aynıdır;
 * ikisi de `ExerciseRepositoryContractTest` ile sınanır.
 */
class RoomExerciseRepository(
    private val db: AppDatabase,
    private val clock: () -> Instant = Instant::now,
) : ExerciseRepository {

    private val dao = db.exerciseDao()

    override fun observeActiveExercises(): Flow<List<Exercise>> =
        dao.observeActive().map { rows -> rows.map { it.toDomain() } }.distinctUntilChanged()

    override fun observeDeletedExercises(): Flow<List<Exercise>> =
        dao.observeDeleted().map { rows -> rows.map { it.toDomain() } }.distinctUntilChanged()

    override fun observeExercise(id: Long): Flow<Exercise?> =
        dao.observe(id).map { it?.toDomain() }.distinctUntilChanged()

    override suspend fun addExercise(draft: ExerciseDraft): AddExerciseResult = db.withTransaction {
        val existing = dao.findByNameKey(exerciseNameKey(draft.name))
        when {
            existing == null -> {
                val id = dao.insert(draft.toEntity())
                dao.insertMuscles(draft.muscleRows(id))
                AddExerciseResult.Created(id)
            }
            // Silinmiş kayıt olduğu gibi geri gelir, draft uygulanmaz (sözleşme kuralı).
            existing.deletedAt != null -> {
                dao.restore(existing.id)
                AddExerciseResult.Restored(existing.id)
            }
            else -> AddExerciseResult.AlreadyExists(existing.id)
        }
    }

    override suspend fun updateExercise(id: Long, draft: ExerciseDraft): UpdateExerciseResult =
        db.withTransaction {
            val current = dao.find(id) ?: return@withTransaction UpdateExerciseResult.NotFound
            val clash = dao.findByNameKey(exerciseNameKey(draft.name))
            if (clash != null && clash.id != id) {
                return@withTransaction UpdateExerciseResult.NameTaken(clash.id, clash.deletedAt != null)
            }
            val edited = draft.toEntity(id = id, isBuiltIn = current.isBuiltIn, deletedAt = current.deletedAt)
            // Yerleşik hareketin adı kayıttaki gibi kalır (karar 43): tohumlama "eksik mi" sorusunu
            // ada göre soruyor, ad değişseydi aynı hareket bir daha eklenirdi.
            dao.update(if (current.isBuiltIn) edited.copy(name = current.name, nameKey = current.nameKey) else edited)
            dao.deleteMuscles(id)
            dao.insertMuscles(draft.muscleRows(id))
            UpdateExerciseResult.Updated
        }

    /**
     * Sorgudaki `deletedAt IS NULL` koşulu sayesinde zaten silinmiş kayıt, `isBuiltIn = 0` koşulu
     * sayesinde de uygulamayla gelen hareket etkilenmez (karar 43).
     */
    override suspend fun deleteExercise(id: Long) {
        dao.softDelete(id, clock())
    }

    override suspend fun restoreExercise(id: Long) {
        dao.restore(id)
    }
}
