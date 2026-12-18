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

data class SignInUiState(
    val email: TextFieldValue = TextFieldValue(),
    val password: TextFieldValue = TextFieldValue(),
    val emailError: Boolean = false,
    val passwordError: Boolean = false,
    val passwordVisible: Boolean = false,
    /** Sunucudan dönen hata; butonun üstündeki şeritte gösterilir. */
    val error: AuthError? = null,
    val isSubmitting: Boolean = false,
)

/**
 * Giriş ekranı. Başarılı girişte navigasyon yapmaz: oturum açılınca uygulama kökü
 * ([com.example.grandliftbarbell.ui.GrandLiftApp]) kendiliğinden ana uygulamaya geçer.
 */
class SignInViewModel(private val authRepository: AuthRepository) : ViewModel() {

    var uiState by mutableStateOf(SignInUiState())
        private set

    fun onEmailChange(value: TextFieldValue) {
        uiState = uiState.copy(email = value, emailError = false, error = null)
    }

    fun onPasswordChange(value: TextFieldValue) {
        uiState = uiState.copy(password = value, passwordError = false, error = null)
    }

    fun togglePasswordVisibility() {
        uiState = uiState.copy(passwordVisible = !uiState.passwordVisible)
    }

    fun submit() {
        val s = uiState
        if (s.isSubmitting) return

        val emailOk = AuthInput.isValidEmail(s.email.text)
        // Girişte parola uzunluğu denetlenmez: var olan hesabınki bugünkü kuraldan kısa olabilir,
        // "en az 8 karakter" demek kullanıcıyı yanlış yere bakmaya iter.
        val passwordOk = s.password.text.isNotEmpty()
        if (!emailOk || !passwordOk) {
            uiState = s.copy(emailError = !emailOk, passwordError = !passwordOk, error = null)
            return
        }

        uiState = s.copy(isSubmitting = true, error = null)
        viewModelScope.launch {
            when (val result = authRepository.signIn(AuthInput.normalizeEmail(s.email.text), s.password.text)) {
                // Başarıda isSubmitting açık kalıyor: kök ekranı değiştirene kadar buton kilitli dursun.
                AuthResult.Success -> Unit
                is AuthResult.Failure -> uiState = uiState.copy(isSubmitting = false, error = result.error)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { SignInViewModel(appContainer().authRepository) }
        }
    }
}
