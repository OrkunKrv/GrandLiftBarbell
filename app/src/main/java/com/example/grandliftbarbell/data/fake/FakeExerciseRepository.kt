package com.example.grandliftbarbell.data.fake

import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.ExerciseDraft
import com.example.grandliftbarbell.domain.model.builtInExercisesMissingFrom
import com.example.grandliftbarbell.domain.model.exerciseNameKey
import com.example.grandliftbarbell.domain.repository.AddExerciseResult
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.domain.repository.UpdateExerciseResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant

/** Bellekte çalışan [ExerciseRepository]. Geliştirme, önizleme ve testler için. */
class FakeExerciseRepository(
    initial: List<Exercise> = emptyList(),
    private val clock: () -> Instant = Instant::now,
) : ExerciseRepository {

    private val state = MutableStateFlow(initial)
    private val mutex = Mutex()
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    /** Silinmişler dahil tüm hareketler; diğer fake repository'ler ilişki kurmak için kullanır. */
    val allExercises: StateFlow<List<Exercise>> = state.asStateFlow()

    override fun observeActiveExercises(): Flow<List<Exercise>> =
        state.map { list -> list.filterNot { it.isDeleted }.sortedBy { exerciseNameKey(it.name) } }
            .distinctUntilChanged()

    override fun observeDeletedExercises(): Flow<List<Exercise>> =
        state.map { list -> list.filter { it.isDeleted }.sortedByDescending { it.deletedAt } }
            .distinctUntilChanged()

    override fun observeExercise(id: Long): Flow<Exercise?> =
        state.map { list -> list.find { it.id == id } }.distinctUntilChanged()

    override suspend fun addExercise(draft: ExerciseDraft): AddExerciseResult = mutex.withLock {
        val existing = findByName(draft.name)
        when {
            existing == null -> {
                val created = draft.toExercise(id = nextId++)
                state.value += created
                AddExerciseResult.Created(created.id)
            }
            existing.isDeleted -> {
                replace(existing.copy(deletedAt = null))
                AddExerciseResult.Restored(existing.id)
            }
            else -> AddExerciseResult.AlreadyExists(existing.id)
        }
    }

    override suspend fun updateExercise(id: Long, draft: ExerciseDraft): UpdateExerciseResult =
        mutex.withLock {
            val current = state.value.find { it.id == id } ?: return UpdateExerciseResult.NotFound
            val clash = findByName(draft.name)
            if (clash != null && clash.id != id) {
                return UpdateExerciseResult.NameTaken(clash.id, clash.isDeleted)
            }
            val edited = draft.toExercise(id = id, isBuiltIn = current.isBuiltIn, deletedAt = current.deletedAt)
            // Yerleşik hareketin adı kayıttaki gibi kalır (karar 43).
            replace(if (current.isBuiltIn) edited.copy(name = current.name) else edited)
            UpdateExerciseResult.Updated
        }

    /** Yerleşik hareket silinmez (karar 43). */
    override suspend fun deleteExercise(id: Long) {
        mutex.withLock {
            val current = state.value.find { it.id == id } ?: return
            if (!current.isDeleted && !current.isBuiltIn) replace(current.copy(deletedAt = clock()))
        }
    }

    override suspend fun restoreExercise(id: Long) {
        mutex.withLock {
            val current = state.value.find { it.id == id }
            if (current != null && current.isDeleted) replace(current.copy(deletedAt = null))
        }
    }

    /**
     * Uygulamayla gelen hareketleri ekler (karar 4). Room tarafında bu işi veritabanının tohumlaması
     * yapıyor (`data/local/BuiltInExerciseSeed.kt`); kütüphaneyi gerçek uygulamadaki gibi dolu
     * başlatmak isteyen testler burada aynı kapıyı kullanıyor.
     *
     * Depo arayüzünde yeri yok: yerleşik kayıt kullanıcı verisi değil, uygulamanın kendi içeriği.
     * Tekrar çağrılabilir, eksik olmayan hareketi ikinci kez eklemez.
     */
    suspend fun seedBuiltInExercises() {
        mutex.withLock {
            val existing = state.value.mapTo(mutableSetOf()) { exerciseNameKey(it.name) }
            val missing = builtInExercisesMissingFrom(existing)
            state.value += missing.map { it.toExercise(id = nextId++, isBuiltIn = true) }
        }
    }

    private fun findByName(name: String): Exercise? {
        val key = exerciseNameKey(name)
        return state.value.find { exerciseNameKey(it.name) == key }
    }

    private fun replace(exercise: Exercise) {
        state.value = state.value.map { if (it.id == exercise.id) exercise else it }
    }
}

private fun ExerciseDraft.toExercise(
    id: Long,
    isBuiltIn: Boolean = false,
    deletedAt: Instant? = null,
) = Exercise(
    id = id,
    name = name.trim(),
    description = description,
    equipment = equipment,
    isBodyweight = isBodyweight,
    primaryMuscles = primaryMuscles,
    secondaryMuscles = secondaryMuscles - primaryMuscles,
    videoUri = videoUri,
    isBuiltIn = isBuiltIn,
    deletedAt = deletedAt,
)
