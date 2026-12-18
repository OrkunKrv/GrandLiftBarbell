package com.example.grandliftbarbell.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.domain.model.AuthUser
import com.example.grandliftbarbell.domain.model.UserProfile
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.repository.AuthRepository
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import com.example.grandliftbarbell.domain.repository.UserProfileRepository
import com.example.grandliftbarbell.ui.common.appContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isLoading: Boolean = true,
    val profile: UserProfile? = null,
    val weightUnit: WeightUnit = WeightUnit.KG,
    /** Giriş yapmış kullanıcı. Bu ekrana oturumsuz gelinemez, yine de yükleme anında `null` olabilir. */
    val user: AuthUser? = null,
)

/**
 * Ağırlık birimi, boy/kilo ve hesap. Kilo değişince geçmiş antrenmanlar etkilenmez:
 * her kayıt o günkü kiloyu kendi içinde tutar (`WorkoutSession.bodyWeightKg`).
 */
class SettingsViewModel(
    private val userProfileRepository: UserProfileRepository,
    private val settingsRepository: SettingsRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> =
        combine(
            userProfileRepository.observeProfile(),
            settingsRepository.observeWeightUnit(),
            authRepository.observeSession(),
        ) { profile, unit, user ->
            SettingsUiState(isLoading = false, profile = profile, weightUnit = unit, user = user)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun onWeightUnitChange(unit: WeightUnit) {
        viewModelScope.launch { settingsRepository.setWeightUnit(unit) }
    }

    fun saveHeight(heightCm: Int) = updateProfile { copy(heightCm = heightCm) }

    fun saveBodyWeight(bodyWeightKg: Double) = updateProfile { copy(bodyWeightKg = bodyWeightKg) }

    /**
     * Oturumu kapatır. Ekran kapatma işini üstlenmez: oturum düşünce uygulama kökü zaten hesap
     * akışına döner, bu ekran da onunla birlikte gider.
     */
    fun signOut() {
        viewModelScope.launch { authRepository.signOut() }
    }

    private fun updateProfile(change: UserProfile.() -> UserProfile) {
        // Onboarding bitmeden bu ekrana gelinemez; profil yoksa yapacak bir şey yok.
        val profile = uiState.value.profile ?: return
        viewModelScope.launch { userProfileRepository.saveProfile(profile.change()) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = appContainer()
                SettingsViewModel(c.userProfileRepository, c.settingsRepository, c.authRepository)
            }
        }
    }
}
