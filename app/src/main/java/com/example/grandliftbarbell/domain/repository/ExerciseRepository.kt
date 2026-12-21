package com.example.grandliftbarbell.domain.repository

import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.ExerciseDraft
import kotlinx.coroutines.flow.Flow

/**
 * Hareket kütüphanesi.
 *
 * Kurallar (implementasyon bunları garanti etmeli):
 * - Ad benzersizdir; karşılaştırma `exerciseNameKey(name)` ile yapılır ve **silinmiş hareketler dahildir**.
 *   Yani aynı anahtara sahip iki kayıt (aktif ya da silinmiş) hiçbir zaman olmaz.
 * - Silme soft delete'tir: kayıt durur, `deletedAt` dolar. Geçmiş antrenmanlar hareketi görmeye devam eder.
 * - Kaydedilen ad `trim()` edilmiş haliyle saklanır.
 * - Bir kas hem birincil hem ikincil olamaz; çakışırsa birincil kabul edilir.
 * - **Yerleşik hareket** ([Exercise.isBuiltIn], karar 4) uygulamayla gelir: silinemez ve adı
 *   değiştirilemez. Öteki alanları (açıklama, ekipman, kaslar, video) normal şekilde güncellenir.
 *   Yerleşik kayıt bu arayüzden **oluşturulamaz**; onu veritabanının tohumlaması yazar.
 *
 * Flow'lar veri değiştikçe yeni değer yayar. Listeler ada göre (büyük/küçük harf duyarsız) sıralıdır.
 */
interface ExerciseRepository {

    /** Silinmemiş hareketler. */
    fun observeActiveExercises(): Flow<List<Exercise>>

    /** Soft delete edilmiş hareketler ("Silinenler" ekranı), en son silinen önce. */
    fun observeDeletedExercises(): Flow<List<Exercise>>

    /** Tek hareket (silinmiş olsa da döner). Yoksa `null`. */
    fun observeExercise(id: Long): Flow<Exercise?>

    /**
     * Yeni hareket ekler.
     * - Aynı adlı aktif hareket varsa hiçbir şey değişmez, [AddExerciseResult.AlreadyExists] döner.
     * - Aynı adlı silinmiş hareket varsa o kayıt **olduğu gibi** geri getirilir ([draft] uygulanmaz),
     *   [AddExerciseResult.Restored] döner.
     */
    suspend fun addExercise(draft: ExerciseDraft): AddExerciseResult

    /**
     * Hareketi günceller. Yeni ad başka bir harekete (aktif ya da silinmiş) aitse güncellemez.
     * Yerleşik harekette ad yok sayılır, kayıttaki ad korunur; sonuç yine [UpdateExerciseResult.Updated].
     */
    suspend fun updateExercise(id: Long, draft: ExerciseDraft): UpdateExerciseResult

    /** Soft delete. Zaten silinmişse, yoksa veya **yerleşikse** bir şey yapmaz. */
    suspend fun deleteExercise(id: Long)

    /** Silinmiş hareketi geri getirir. Aktifse veya yoksa bir şey yapmaz. */
    suspend fun restoreExercise(id: Long)
}

sealed interface AddExerciseResult {
    data class Created(val id: Long) : AddExerciseResult
    data class AlreadyExists(val existingId: Long) : AddExerciseResult
    data class Restored(val id: Long) : AddExerciseResult
}

sealed interface UpdateExerciseResult {
    data object Updated : UpdateExerciseResult
    data object NotFound : UpdateExerciseResult

    /** @param isDeleted çakışan hareket silinmişse `true`; arayüz "Silinenler'den geri getir" önerebilir. */
    data class NameTaken(val existingId: Long, val isDeleted: Boolean) : UpdateExerciseResult
}
