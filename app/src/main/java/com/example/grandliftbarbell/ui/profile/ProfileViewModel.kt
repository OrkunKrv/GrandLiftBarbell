package com.example.grandliftbarbell.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.domain.model.UserProfile
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import com.example.grandliftbarbell.domain.repository.UserProfileRepository
import com.example.grandliftbarbell.ui.common.appContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ProfileUiState(
    val profile: UserProfile? = null,
    val weightUnit: WeightUnit = WeightUnit.KG,
)

class ProfileViewModel(
    userProfileRepository: UserProfileRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> =
        combine(
            userProfileRepository.observeProfile(),
            settingsRepository.observeWeightUnit(),
        ) { profile, unit -> ProfileUiState(profile, unit) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = appContainer()
                ProfileViewModel(c.userProfileRepository, c.settingsRepository)
            }
        }
    }
}
