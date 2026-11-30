package com.example.grandliftbarbell.ui.routine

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
import com.example.grandliftbarbell.domain.model.RoutineDraft
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.domain.repository.RoutineRepository
import com.example.grandliftbarbell.ui.common.appContainer
import com.example.grandliftbarbell.ui.navigation.Routes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class RoutineEditUiState(
    val isNew: Boolean,
    val isLoading: Boolean,
    val name: String = "",
    val note: String = "",
    /** Rutindeki sırayla. Sonradan silinmiş hareketler de burada durur ([Exercise.isDeleted]). */
    val exercises: List<Exercise> = emptyList(),
    val nameMissing: Boolean = false,
    val exercisesMissing: Boolean = false,
    val isSaving: Boolean = false,
    /** `true` olunca ekran kapanır (kaydedildi ya da rutin bulunamadı). */
    val isDone: Boolean = false,
)

class RoutineEditViewModel(
    savedStateHandle: SavedStateHandle,
    private val routineRepository: RoutineRepository,
    private val exerciseRepository: ExerciseRepository,
) : ViewModel() {

    private val routineId = savedStateHandle.toRoute<Routes.RoutineEdit>().routineId
    private val isNew = routineId == Routes.RoutineEdit.NEW

    var uiState by mutableStateOf(RoutineEditUiState(isNew = isNew, isLoading = !isNew))
        private set

    init {
        if (!isNew) {
            viewModelScope.launch {
                val routine = routineRepository.observeRoutine(routineId).first()
                uiState = if (routine == null) {
                    uiState.copy(isLoading = false, isDone = true)
                } else {
                    uiState.copy(
                        isLoading = false,
                        name = routine.name,
                        note = routine.note,
                        exercises = routine.exercises,
                    )
                }
            }
        }
    }

    fun onNameChange(value: String) {
        uiState = uiState.copy(name = value, nameMissing = false)
    }

    fun onNoteChange(value: String) {
        uiState = uiState.copy(note = value)
    }

    fun move(from: Int, to: Int) {
        val list = uiState.exercises.toMutableList()
        list.add(to, list.removeAt(from))
        uiState = uiState.copy(exercises = list)
    }

    fun remove(exerciseId: Long) {
        uiState = uiState.copy(exercises = uiState.exercises.filterNot { it.id == exerciseId })
    }

    /** Seçiciden gelenleri sona ekler. Rutinde zaten olan hareket ikinci kez eklenmez. */
    fun addExercises(ids: List<Long>) {
        viewModelScope.launch {
            val byId = exerciseRepository.observeActiveExercises().first().associateBy { it.id }
            val existing = uiState.exercises.map { it.id }.toSet()
            val added = ids.filterNot { it in existing }.mapNotNull(byId::get)
            uiState = uiState.copy(exercises = uiState.exercises + added, exercisesMissing = false)
        }
    }

    fun save() {
        val s = uiState
        if (s.isSaving) return
        val nameMissing = s.name.isBlank()
        val exercisesMissing = s.exercises.isEmpty()
        if (nameMissing || exercisesMissing) {
            uiState = s.copy(nameMissing = nameMissing, exercisesMissing = exercisesMissing)
            return
        }
        uiState = s.copy(isSaving = true)
        val draft = RoutineDraft(name = s.name.trim(), note = s.note.trim(), exerciseIds = s.exercises.map { it.id })
        viewModelScope.launch {
            if (isNew) routineRepository.createRoutine(draft) else routineRepository.updateRoutine(routineId, draft)
            uiState = uiState.copy(isDone = true)
        }
    }

    /** Gerçek silme (karar #17). Bu rutinden yapılmış antrenmanlar kalır. */
    fun delete() {
        if (isNew || uiState.isSaving) return
        uiState = uiState.copy(isSaving = true)
        viewModelScope.launch {
            routineRepository.deleteRoutine(routineId)
            uiState = uiState.copy(isDone = true)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = appContainer()
                RoutineEditViewModel(createSavedStateHandle(), c.routineRepository, c.exerciseRepository)
            }
        }
    }
}
