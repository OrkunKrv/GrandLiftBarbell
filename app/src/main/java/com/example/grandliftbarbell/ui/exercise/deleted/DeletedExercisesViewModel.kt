package com.example.grandliftbarbell.ui.exercise.deleted

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.ui.common.appContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DeletedExercisesUiState(
    val isLoading: Boolean = true,
    /** En son silinen önce. */
    val exercises: List<Exercise> = emptyList(),
)

class DeletedExercisesViewModel(private val repository: ExerciseRepository) : ViewModel() {

    val uiState: StateFlow<DeletedExercisesUiState> =
        repository.observeDeletedExercises()
            .map { DeletedExercisesUiState(isLoading = false, exercises = it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DeletedExercisesUiState())

    /** Geri getirilen hareketin adı; ekran snackbar gösterince [onRestoredMessageShown] çağırır. */
    var restoredName by mutableStateOf<String?>(null)
        private set

    fun restore(exercise: Exercise) {
        viewModelScope.launch {
            repository.restoreExercise(exercise.id)
            restoredName = exercise.name
        }
    }

    fun onRestoredMessageShown() {
        restoredName = null
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { DeletedExercisesViewModel(appContainer().exerciseRepository) }
        }
    }
}
