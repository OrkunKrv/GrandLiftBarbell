package com.example.grandliftbarbell.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Transaction
    @Query("SELECT * FROM workouts ORDER BY startedAt DESC, id DESC")
    fun observeAll(): Flow<List<WorkoutWithExercises>>

    /** [fromEpochMilli] dahil, [toEpochMilli] hariç. */
    @Transaction
    @Query(
        """
        SELECT * FROM workouts
        WHERE startedAt >= :fromEpochMilli AND startedAt < :toEpochMilli
        ORDER BY startedAt DESC, id DESC
        """,
    )
    fun observeBetween(fromEpochMilli: Long, toEpochMilli: Long): Flow<List<WorkoutWithExercises>>

    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :id")
    fun observe(id: Long): Flow<WorkoutWithExercises?>

    @Query("SELECT EXISTS(SELECT 1 FROM workouts WHERE id = :id)")
    suspend fun exists(id: Long): Boolean

    @Insert
    suspend fun insert(workout: WorkoutEntity): Long

    @Update
    suspend fun update(workout: WorkoutEntity)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun delete(id: Long)

    @Insert
    suspend fun insertExercise(row: WorkoutExerciseEntity): Long

    @Insert
    suspend fun insertSets(sets: List<WorkoutSetEntity>)

    /** Setler foreign key cascade ile birlikte silinir. */
    @Query("DELETE FROM workout_exercises WHERE workoutId = :workoutId")
    suspend fun deleteExercises(workoutId: Long)
}
