package com.example.grandliftbarbell.ui.workout.active

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.model.WorkoutSession
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.domain.repository.RoutineRepository
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import com.example.grandliftbarbell.domain.repository.UserProfileRepository
import com.example.grandliftbarbell.domain.repository.WorkoutRepository
import com.example.grandliftbarbell.ui.common.appContainer
import com.example.grandliftbarbell.ui.navigation.Routes
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class WorkoutClosed { SAVED, DISCARDED }

data class ActiveWorkoutUiState(
    val isLoading: Boolean = true,
    /** Kaydedilmiş antrenmanı düzenleme modu: sayaç yok, "Kaydet" kaydı günceller. */
    val isEdit: Boolean = false,
    /** Düzenleme modunda kayıttaki süre; yeni antrenmanda süre [startedAt]'ten canlı hesaplanır. */
    val durationMinutes: Int? = null,
    val routineId: Long? = null,
    /** Rutinden başlatıldıysa rutinin adı; boş antrenmanda `null` (ekran varsayılan adı yazar). */
    val routineName: String? = null,
    val startedAt: Instant = Instant.now(),
    val exercises: List<ActiveExercise> = emptyList(),
    val weightUnit: WeightUnit = WeightUnit.KG,
    /** O günkü kilo (snapshot). Vücut ağırlığı hareketlerinin hacmi buna göre. */
    val bodyWeightKg: Double = 0.0,
    /** ✓'ye basılmış ama tekrarı girilmemiş setler; kutuları kırmızı çerçeveyle gösterilir. */
    val invalidSetIds: Set<Long> = emptySet(),
    val isSaving: Boolean = false,
    /** Dolunca ekran kapanır. */
    val closed: WorkoutClosed? = null,
) {
    val volumeKg: Double get() = exercises.completedVolumeKg(weightUnit, bodyWeightKg)
    val completedSets: Int get() = exercises.completedSetCount()
    val pendingSets: Int get() = exercises.pendingSetCount()
}

/**
 * Devam eden antrenman. Karar #16: bu ViewModel'de tutulur, sadece "Bitir" ile kaydedilir;
 * yarım antrenman diske yazılmaz. Ekran açık kaldığı sürece (hareket seçiciye gidip gelmek dahil) yaşar.
 *
 * Aynı ekran kaydedilmiş bir antrenmanı düzenlemek için de açılır ([Routes.ActiveWorkout.workoutId]).
 * O modda sadece hareketler ve setler değişir; ad, tarih, süre ve o günkü kilo kayıttaki gibi kalır.
 */
class ActiveWorkoutViewModel(
    savedStateHandle: SavedStateHandle,
    private val routineRepository: RoutineRepository,
    private val exerciseRepository: ExerciseRepository,
    private val workoutRepository: WorkoutRepository,
    private val userProfileRepository: UserProfileRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<Routes.ActiveWorkout>()
    private val routineId = route.routineId.takeUnless { it == Routes.ActiveWorkout.EMPTY }

    var uiState by mutableStateOf(ActiveWorkoutUiState(isEdit = route.isEdit, routineId = routineId))
        private set

    /** Düzenleme modunda açılan kayıt. */
    private var original: WorkoutSession? = null

    private var nextId = 1L
    private fun newId() = nextId++

    init {
        viewModelScope.launch {
            val unit = settingsRepository.observeWeightUnit().first()
            if (route.isEdit) {
                loadForEdit(unit)
                return@launch
            }
            val bodyWeight = userProfileRepository.observeProfile().first()?.bodyWeightKg ?: 0.0
            val routine = routineId?.let { routineRepository.observeRoutine(it).first() }
            uiState = uiState.copy(
                isLoading = false,
                routineName = routine?.name,
                weightUnit = unit,
                bodyWeightKg = bodyWeight,
                // Rutinde sonradan silinmiş hareketler antrenmana gelmez.
                exercises = routine?.exercises.orEmpty().filterNot { it.isDeleted }.map(::newExercise),
            )
        }
    }

    private suspend fun loadForEdit(unit: WeightUnit) {
        val workout = workoutRepository.observeWorkout(route.workoutId).first()
        if (workout == null) {
            uiState = uiState.copy(isLoading = false, closed = WorkoutClosed.DISCARDED)
            return
        }
        original = workout
        uiState = uiState.copy(
            isLoading = false,
            routineName = workout.name,
            startedAt = workout.startedAt,
            durationMinutes = workout.durationMinutes,
            weightUnit = unit,
            bodyWeightKg = workout.bodyWeightKg,
            exercises = workout.toActiveExercises(unit, ::newId),
        )
    }

    fun onWeightChange(exerciseId: Long, setId: Long, value: String) =
        updateSet(exerciseId, setId) { copy(weight = SetRules.filterWeight(value)) }

    fun onRepsChange(exerciseId: Long, setId: Long, value: String) =
        updateSet(exerciseId, setId) { copy(reps = SetRules.filterReps(value)) }

    /** Tekrar girilmemişse set tamamlanmaz, kutular işaretlenir. */
    fun toggleDone(exerciseId: Long, setId: Long) {
        val set = uiState.exercises.find { it.id == exerciseId }?.sets?.find { it.id == setId } ?: return
        if (!set.isDone && !SetRules.canComplete(set)) {
            uiState = uiState.copy(invalidSetIds = uiState.invalidSetIds + setId)
            return
        }
        updateSet(exerciseId, setId) { copy(isDone = !isDone) }
    }

    /** Yeni set bir öncekinin ağırlık ve tekrarıyla gelir; çoğu zaman aynı değerle devam edilir. */
    fun addSet(exerciseId: Long) = updateExercise(exerciseId) {
        val last = sets.lastOrNull()
        copy(sets = sets + ActiveSet(id = newId(), weight = last?.weight.orEmpty(), reps = last?.reps.orEmpty()))
    }

    fun removeSet(exerciseId: Long, setId: Long) = updateExercise(exerciseId) {
        copy(sets = sets.filterNot { it.id == setId })
    }

    fun removeExercise(exerciseId: Long) {
        uiState = uiState.copy(exercises = uiState.exercises.filterNot { it.id == exerciseId })
    }

    fun addExercises(ids: List<Long>) {
        viewModelScope.launch {
            val byId = exerciseRepository.observeActiveExercises().first().associateBy { it.id }
            val added = ids.mapNotNull(byId::get).map(::newExercise)
            uiState = uiState.copy(exercises = uiState.exercises + added)
        }
    }

    /** [defaultName]: boş antrenmanın adı ("Antrenman"); string kaynağı ekrandan gelir. */
    fun finish(defaultName: String) {
        val s = uiState
        if (s.isSaving || s.completedSets == 0) return
        uiState = s.copy(isSaving = true)
        original?.let { workout ->
            val edited = buildEditedDraft(workout, s.exercises, s.weightUnit)
            viewModelScope.launch {
                workoutRepository.updateWorkout(workout.id, edited)
                uiState = uiState.copy(closed = WorkoutClosed.SAVED)
            }
            return
        }
        val draft = buildWorkoutDraft(
            exercises = s.exercises,
            routineId = s.routineId,
            name = s.routineName ?: defaultName,
            startedAt = s.startedAt,
            finishedAt = Instant.now(),
            bodyWeightKg = s.bodyWeightKg,
            unit = s.weightUnit,
        )
        viewModelScope.launch {
            workoutRepository.saveWorkout(draft)
            uiState = uiState.copy(closed = WorkoutClosed.SAVED)
        }
    }

    fun discard() {
        uiState = uiState.copy(closed = WorkoutClosed.DISCARDED)
    }

    private fun newExercise(exercise: Exercise) = ActiveExercise(
        id = newId(),
        exercise = exercise,
        sets = listOf(ActiveSet(id = newId())),
    )

    private inline fun updateExercise(exerciseId: Long, change: ActiveExercise.() -> ActiveExercise) {
        uiState = uiState.copy(exercises = uiState.exercises.map { if (it.id == exerciseId) it.change() else it })
    }

    /**
     * Tamamlanmış setin değeri düzenlenirken ✓ yerinde kalır (tekrarı silip yeniden yazmak seti düşürmesin).
     * O sırada geçersizse kırmızı çerçeveyle gösterilir ve sayılmaz; bkz. [isCounted].
     */
    private inline fun updateSet(exerciseId: Long, setId: Long, crossinline change: ActiveSet.() -> ActiveSet) {
        updateExercise(exerciseId) { copy(sets = sets.map { if (it.id == setId) it.change() else it }) }
        if (setId in uiState.invalidSetIds) uiState = uiState.copy(invalidSetIds = uiState.invalidSetIds - setId)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = appContainer()
                ActiveWorkoutViewModel(
                    createSavedStateHandle(),
                    c.routineRepository,
                    c.exerciseRepository,
                    c.workoutRepository,
                    c.userProfileRepository,
                    c.settingsRepository,
                )
            }
        }
    }
}
