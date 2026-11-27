package com.example.grandliftbarbell.domain.repository

import com.example.grandliftbarbell.domain.model.WorkoutDraft
import com.example.grandliftbarbell.domain.model.WorkoutSession
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/**
 * Tamamlanmış antrenman kayıtları.
 *
 * Devam eden antrenman ViewModel'de tutulur; kullanıcı "Bitir" deyince [saveWorkout] ile kaydedilir.
 * Kayıttaki hareketler silinmiş olsa bile [WorkoutSession.exercises] içinde gelir.
 */
interface WorkoutRepository {

    /** Tüm antrenmanlar, en yeni önce. */
    fun observeWorkouts(): Flow<List<WorkoutSession>>

    /** `startedAt` değeri [from] (dahil) ile [to] (hariç) arasındaki antrenmanlar, en yeni önce. */
    fun observeWorkoutsBetween(from: Instant, to: Instant): Flow<List<WorkoutSession>>

    fun observeWorkout(id: Long): Flow<WorkoutSession?>

    /** @return yeni kaydın id'si. */
    suspend fun saveWorkout(draft: WorkoutDraft): Long

    /** Kaydın tüm alanlarını, hareketlerini ve setlerini [draft] ile değiştirir. */
    suspend fun updateWorkout(id: Long, draft: WorkoutDraft)

    suspend fun deleteWorkout(id: Long)
}
