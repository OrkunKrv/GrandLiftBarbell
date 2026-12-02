package com.example.grandliftbarbell.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {

    /** Oluşturulma sırası = artan `id`. */
    @Transaction
    @Query("SELECT * FROM routines ORDER BY id")
    fun observeAll(): Flow<List<RoutineWithExercises>>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :id")
    fun observe(id: Long): Flow<RoutineWithExercises?>

    @Query("SELECT EXISTS(SELECT 1 FROM routines WHERE id = :id)")
    suspend fun exists(id: Long): Boolean

    @Insert
    suspend fun insert(routine: RoutineEntity): Long

    @Update
    suspend fun update(routine: RoutineEntity)

    /** Gerçek silme; `workouts.routineId` foreign key sayesinde NULL olur. */
    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun delete(id: Long)

    @Insert
    suspend fun insertExercises(rows: List<RoutineExerciseEntity>)

    @Query("DELETE FROM routine_exercises WHERE routineId = :routineId")
    suspend fun deleteExercises(routineId: Long)
}
