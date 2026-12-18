package com.example.grandliftbarbell.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.domain.model.AuthError
import com.example.grandliftbarbell.domain.model.AuthResult
import com.example.grandliftbarbell.domain.repository.AuthRepository
import com.example.grandliftbarbell.ui.common.appContainer
import kotlinx.coroutines.launch

/** Kayıt formunun hangi kutusunun neden takıldığı. Kutunun altında ayrı cümleler gösteriliyor. */
enum class SignUpFieldError { PASSWORD_SHORT, PASSWORD_MISMATCH }

data class SignUpUiState(
    val email: TextFieldValue = TextFieldValue(),
    val password: TextFieldValue = TextFieldValue(),
    val confirm: TextFieldValue = TextFieldValue(),
    val emailError: Boolean = false,
    val passwordError: SignUpFieldError? = null,
    val confirmError: SignUpFieldError? = null,
    val passwordVisible: Boolean = false,
    val error: AuthError? = null,
    val isSubmitting: Boolean = false,
) {
    /** Parola kutusunun altındaki güç göstergesi. Kaydı engellemez. */
    val strength: PasswordStrength get() = AuthInput.strength(password.text)
}

/**
 * Yeni hesap. Başarılı kayıtta navigasyon yapmaz: oturum açılınca uygulama kökü onboarding'e geçer
 * (boy/kilo hâlâ sorulur, hesap onu getirmiyor).
 */
class SignUpViewModel(private val authRepository: AuthRepository) : ViewModel() {

    var uiState by mutableStateOf(SignUpUiState())
        private set

    fun onEmailChange(value: TextFieldValue) {
        uiState = uiState.copy(email = value, emailError = false, error = null)
    }

    fun onPasswordChange(value: TextFieldValue) {
        // Parola değişince doğrulama kutusunun "eşleşmiyor" hatası da anlamını yitirir.
        uiState = uiState.copy(password = value, passwordError = null, confirmError = null, error = null)
    }

    fun onConfirmChange(value: TextFieldValue) {
        uiState = uiState.copy(confirm = value, confirmError = null, error = null)
    }

    fun togglePasswordVisibility() {
        uiState = uiState.copy(passwordVisible = !uiState.passwordVisible)
    }

    fun submit() {
        val s = uiState
        if (s.isSubmitting) return

        val emailOk = AuthInput.isValidEmail(s.email.text)
        val passwordOk = AuthInput.isValidNewPassword(s.password.text)
        // Eşleşme ancak parolanın kendisi geçerliyse sorulur; iki hatayı birden göstermek kafa karıştırır.
        val confirmOk = !passwordOk || s.confirm.text == s.password.text
        if (!emailOk || !passwordOk || !confirmOk) {
            uiState = s.copy(
                emailError = !emailOk,
                passwordError = if (passwordOk) null else SignUpFieldError.PASSWORD_SHORT,
                confirmError = if (confirmOk) null else SignUpFieldError.PASSWORD_MISMATCH,
                error = null,
            )
            return
        }

        uiState = s.copy(isSubmitting = true, error = null)
        viewModelScope.launch {
            when (val result = authRepository.signUp(AuthInput.normalizeEmail(s.email.text), s.password.text)) {
                // Başarıda isSubmitting açık kalıyor: kök ekranı değiştirene kadar buton kilitli dursun.
                AuthResult.Success -> Unit
                is AuthResult.Failure -> uiState = uiState.copy(isSubmitting = false, error = result.error)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { SignUpViewModel(appContainer().authRepository) }
        }
    }
}
