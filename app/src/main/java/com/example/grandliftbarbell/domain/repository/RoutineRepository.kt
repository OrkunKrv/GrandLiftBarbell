package com.example.grandliftbarbell.domain.repository

import com.example.grandliftbarbell.domain.model.Routine
import com.example.grandliftbarbell.domain.model.RoutineDraft
import kotlinx.coroutines.flow.Flow

/**
 * Rutinler (şablonlar).
 *
 * - Rutin silme gerçek silmedir. O rutinden başlatılmış antrenman kayıtları korunur,
 *   sadece `WorkoutSession.routineId` `null` olur.
 * - Rutindeki hareketler, hareket güncellendiğinde güncel halleriyle gelir.
 */
interface RoutineRepository {

    /** Tüm rutinler, oluşturulma sırasına göre. */
    fun observeRoutines(): Flow<List<Routine>>

    fun observeRoutine(id: Long): Flow<Routine?>

    /** @return yeni rutinin id'si. */
    suspend fun createRoutine(draft: RoutineDraft): Long

    /** Ad, not ve hareket listesini (sırasıyla birlikte) tamamen [draft] ile değiştirir. */
    suspend fun updateRoutine(id: Long, draft: RoutineDraft)

    suspend fun deleteRoutine(id: Long)
}
