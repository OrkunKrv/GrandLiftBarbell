package com.example.grandliftbarbell.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface ExerciseDao {

    /** `nameKey` zaten küçük harfli olduğu için bu sıra büyük/küçük harf duyarsızdır. */
    @Transaction
    @Query("SELECT * FROM exercises WHERE deletedAt IS NULL ORDER BY nameKey")
    fun observeActive(): Flow<List<ExerciseWithMuscles>>

    @Transaction
    @Query("SELECT * FROM exercises WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC, id DESC")
    fun observeDeleted(): Flow<List<ExerciseWithMuscles>>

    @Transaction
    @Query("SELECT * FROM exercises WHERE id = :id")
    fun observe(id: Long): Flow<ExerciseWithMuscles?>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun find(id: Long): ExerciseEntity?

    /** Ad çakışması kontrolü; silinmiş kayıtlar da dahildir. */
    @Query("SELECT * FROM exercises WHERE nameKey = :nameKey LIMIT 1")
    suspend fun findByNameKey(nameKey: String): ExerciseEntity?

    /** Var olan hareket id'leri; FK hatası yerine sessizce atlamak için. */
    @Query("SELECT id FROM exercises WHERE id IN (:ids)")
    suspend fun existingIds(ids: List<Long>): List<Long>

    @Insert
    suspend fun insert(exercise: ExerciseEntity): Long

    @Update
    suspend fun update(exercise: ExerciseEntity)

    @Insert
    suspend fun insertMuscles(muscles: List<ExerciseMuscleEntity>)

    @Query("DELETE FROM exercise_muscles WHERE exerciseId = :exerciseId")
    suspend fun deleteMuscles(exerciseId: Long)

    /**
     * Soft delete. Zaten silinmişse, kayıt yoksa ya da hareket **yerleşikse** hiçbir satır etkilenmez
     * (karar 43: uygulamayla gelen hareket silinemez).
     */
    @Query(
        "UPDATE exercises SET deletedAt = :deletedAt " +
            "WHERE id = :id AND deletedAt IS NULL AND isBuiltIn = 0"
    )
    suspend fun softDelete(id: Long, deletedAt: Instant)

    /** Geri getirme. Aktifse veya kayıt yoksa hiçbir satır etkilenmez. */
    @Query("UPDATE exercises SET deletedAt = NULL WHERE id = :id AND deletedAt IS NOT NULL")
    suspend fun restore(id: Long)
}
