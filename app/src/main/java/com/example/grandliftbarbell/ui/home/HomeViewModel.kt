package com.example.grandliftbarbell.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.model.WorkoutSession
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import com.example.grandliftbarbell.domain.repository.WorkoutRepository
import com.example.grandliftbarbell.ui.common.appContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val isLoading: Boolean = true,
    val workouts: List<WorkoutSession> = emptyList(),
    val weightUnit: WeightUnit = WeightUnit.KG,
)

class HomeViewModel(
    workoutRepository: WorkoutRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> =
        combine(
            workoutRepository.observeWorkouts(),
            settingsRepository.observeWeightUnit(),
        ) { workouts, unit ->
            HomeUiState(isLoading = false, workouts = workouts, weightUnit = unit)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = appContainer()
                HomeViewModel(c.workoutRepository, c.settingsRepository)
            }
        }
    }
}
