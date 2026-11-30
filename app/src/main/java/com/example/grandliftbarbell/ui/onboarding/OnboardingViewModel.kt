package com.example.grandliftbarbell.ui.onboarding

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.domain.model.UserProfile
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import com.example.grandliftbarbell.domain.repository.UserProfileRepository
import com.example.grandliftbarbell.ui.common.BodyInput
import com.example.grandliftbarbell.ui.common.appContainer
import com.example.grandliftbarbell.ui.common.textFieldValueOf
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val unit: WeightUnit,
    val height: TextFieldValue = TextFieldValue(),
    /** [unit] cinsinden. */
    val weight: TextFieldValue = TextFieldValue(),
    val heightError: Boolean = false,
    val weightError: Boolean = false,
    val isSaving: Boolean = false,
)

/**
 * İlk açılış: boy, kilo ve ağırlık birimi. Kaydedince profil oluşur ve uygulama kökü
 * ([com.example.grandliftbarbell.ui.GrandLiftApp]) kendiliğinden ana ekrana geçer; burada navigasyon yok.
 */
class OnboardingViewModel(
    private val userProfileRepository: UserProfileRepository,
    private val settingsRepository: SettingsRepository,
    initialUnit: WeightUnit = BodyInput.defaultUnit(),
) : ViewModel() {

    var uiState by mutableStateOf(OnboardingUiState(unit = initialUnit))
        private set

    /** Birim değişince yazılmış kilo da yeni birime çevrilir (80 kg -> 176.4 lb). */
    fun onUnitChange(unit: WeightUnit) {
        val s = uiState
        if (unit == s.unit) return
        uiState = s.copy(
            unit = unit,
            weight = textFieldValueOf(BodyInput.convertWeightText(s.weight.text, s.unit, unit)),
            weightError = false,
        )
    }

    fun onHeightChange(value: TextFieldValue) {
        uiState = uiState.copy(height = value, heightError = false)
    }

    fun onWeightChange(value: TextFieldValue) {
        uiState = uiState.copy(weight = value, weightError = false)
    }

    fun submit() {
        val s = uiState
        if (s.isSaving) return
        val heightOk = BodyInput.isValidHeight(s.height.text)
        val weightOk = BodyInput.isValidWeight(s.weight.text, s.unit)
        if (!heightOk || !weightOk) {
            uiState = s.copy(heightError = !heightOk, weightError = !weightOk)
            return
        }
        uiState = s.copy(isSaving = true)

        val profile = UserProfile(
            heightCm = BodyInput.parseHeight(s.height.text)!!,
            bodyWeightKg = s.unit.toKg(BodyInput.parseWeight(s.weight.text)!!),
        )
        viewModelScope.launch {
            // Önce birim: profil kaydedildiği an ana ekran açılır ve doğru birimle gelmeli.
            settingsRepository.setWeightUnit(s.unit)
            userProfileRepository.saveProfile(profile)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = appContainer()
                OnboardingViewModel(c.userProfileRepository, c.settingsRepository)
            }
        }
    }
}
