package com.example.grandliftbarbell.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.domain.model.UserProfile
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.model.WorkoutSession
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import com.example.grandliftbarbell.domain.repository.UserProfileRepository
import com.example.grandliftbarbell.domain.repository.WorkoutRepository
import com.example.grandliftbarbell.ui.common.appContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ProfileUiState(
    val isLoading: Boolean = true,
    val profile: UserProfile? = null,
    val weightUnit: WeightUnit = WeightUnit.KG,
    /** Tüm antrenmanlar, en yeni önce. */
    val workouts: List<WorkoutSession> = emptyList(),
)

class ProfileViewModel(
    userProfileRepository: UserProfileRepository,
    settingsRepository: SettingsRepository,
    workoutRepository: WorkoutRepository,
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> =
        combine(
            userProfileRepository.observeProfile(),
            settingsRepository.observeWeightUnit(),
            workoutRepository.observeWorkouts(),
        ) { profile, unit, workouts ->
            ProfileUiState(isLoading = false, profile = profile, weightUnit = unit, workouts = workouts)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = appContainer()
                ProfileViewModel(c.userProfileRepository, c.settingsRepository, c.workoutRepository)
            }
        }
    }
}
