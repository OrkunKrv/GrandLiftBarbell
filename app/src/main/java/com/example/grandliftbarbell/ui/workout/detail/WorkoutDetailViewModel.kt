package com.example.grandliftbarbell.ui.workout.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.model.WorkoutSession
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import com.example.grandliftbarbell.domain.repository.WorkoutRepository
import com.example.grandliftbarbell.ui.common.appContainer
import com.example.grandliftbarbell.ui.navigation.Routes
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WorkoutDetailUiState(
    val isLoading: Boolean = true,
    /** Yüklendikten sonra `null` ise kayıt yok (silindi); ekran kapanır. */
    val workout: WorkoutSession? = null,
    val weightUnit: WeightUnit = WeightUnit.KG,
)

class WorkoutDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val workoutRepository: WorkoutRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val workoutId = savedStateHandle.toRoute<Routes.WorkoutDetail>().workoutId

    // Düzenleme ekranından dönünce güncel hali kendiliğinden gelir.
    val uiState: StateFlow<WorkoutDetailUiState> =
        combine(
            workoutRepository.observeWorkout(workoutId),
            settingsRepository.observeWeightUnit(),
        ) { workout, unit ->
            WorkoutDetailUiState(isLoading = false, workout = workout, weightUnit = unit)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkoutDetailUiState())

    /** Kayıt silinince [uiState]'teki antrenman `null` olur ve ekran kapanır. */
    fun delete() {
        viewModelScope.launch { workoutRepository.deleteWorkout(workoutId) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = appContainer()
                WorkoutDetailViewModel(createSavedStateHandle(), c.workoutRepository, c.settingsRepository)
            }
        }
    }
}
