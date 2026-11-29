package com.example.grandliftbarbell.ui.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.domain.model.Routine
import com.example.grandliftbarbell.domain.repository.RoutineRepository
import com.example.grandliftbarbell.ui.common.appContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class WorkoutTabUiState(
    val isLoading: Boolean = true,
    val routines: List<Routine> = emptyList(),
)

class WorkoutTabViewModel(routineRepository: RoutineRepository) : ViewModel() {

    val uiState: StateFlow<WorkoutTabUiState> =
        routineRepository.observeRoutines()
            .map { WorkoutTabUiState(isLoading = false, routines = it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkoutTabUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer { WorkoutTabViewModel(appContainer().routineRepository) }
        }
    }
}
