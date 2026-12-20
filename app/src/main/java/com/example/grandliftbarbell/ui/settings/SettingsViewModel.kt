package com.example.grandliftbarbell.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.di.AppContainer
import com.example.grandliftbarbell.domain.model.AuthError
import com.example.grandliftbarbell.domain.model.AuthResult
import com.example.grandliftbarbell.domain.model.AuthUser
import com.example.grandliftbarbell.domain.model.UserProfile
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.repository.AuthRepository
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import com.example.grandliftbarbell.domain.repository.UserProfileRepository
import com.example.grandliftbarbell.ui.common.appContainer
import kotlinx.coroutines.flow.MutableStateFlow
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
    val deleteAccount: DeleteAccountState = DeleteAccountState(),
)

/** Hesap silme penceresinin durumu. */
data class DeleteAccountState(
    val isSubmitting: Boolean = false,
    /** Yanlış parola ya da ağ hatası; pencerenin içinde gösterilir. */
    val error: AuthError? = null,
)

/**
 * Ağırlık birimi, boy/kilo ve hesap. Kilo değişince geçmiş antrenmanlar etkilenmez:
 * her kayıt o günkü kiloyu kendi içinde tutar (`WorkoutSession.bodyWeightKg`).
 */
class SettingsViewModel(
    private val container: AppContainer,
    private val userProfileRepository: UserProfileRepository,
    private val settingsRepository: SettingsRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val deleteAccountState = MutableStateFlow(DeleteAccountState())

    val uiState: StateFlow<SettingsUiState> =
        combine(
            userProfileRepository.observeProfile(),
            settingsRepository.observeWeightUnit(),
            authRepository.observeSession(),
            deleteAccountState,
        ) { profile, unit, user, deleteAccount ->
            SettingsUiState(
                isLoading = false,
                profile = profile,
                weightUnit = unit,
                user = user,
                deleteAccount = deleteAccount,
            )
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

    /**
     * Hesabı ve cihazdaki verisini siler (karar 53). Başarıda bir şey yapılmaz: oturum düşünce
     * uygulama kökü hesap ekranlarına döner, bu ekran da onunla gider. Yerel temizliğin bu ViewModel
     * yok edildikten sonra da sürmesini [AppContainer.deleteAccount] garanti ediyor.
     *
     * Başarıda [DeleteAccountState.isSubmitting] açık bırakılıyor: ekran değişene kadar buton kilitli
     * kalsın, aynı parolayla ikinci bir silme denemesi gitmesin.
     */
    fun deleteAccount(password: String) {
        if (deleteAccountState.value.isSubmitting) return
        deleteAccountState.value = DeleteAccountState(isSubmitting = true)
        viewModelScope.launch {
            when (val result = container.deleteAccount(password)) {
                AuthResult.Success -> Unit
                is AuthResult.Failure ->
                    deleteAccountState.value = DeleteAccountState(error = result.error)
            }
        }
    }

    /** Pencere kapanınca önceki hatanın bir dahaki açılışta durmaması için. */
    fun onDeleteAccountDismissed() {
        if (!deleteAccountState.value.isSubmitting) deleteAccountState.value = DeleteAccountState()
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
                SettingsViewModel(c, c.userProfileRepository, c.settingsRepository, c.authRepository)
            }
        }
    }
}
