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

data class PasswordResetUiState(
    val email: TextFieldValue = TextFieldValue(),
    val emailError: Boolean = false,
    val error: AuthError? = null,
    val isSubmitting: Boolean = false,
    /** Gönderildi ekranına geçildi mi. Form yerine onay metni gösterilir. */
    val isSent: Boolean = false,
    /** Onay metninde gösterilen adres; kutu sonradan değişse de yazılan adres kalsın diye ayrı tutuluyor. */
    val sentTo: String = "",
)

/**
 * Parola sıfırlama bağlantısı isteme.
 *
 * Hesap olmasa da başarı dönüyor (karar 47), o yüzden onay metni "gönderildi" değil
 * "hesap varsa yoldadır" diyor; depo başka türlüsünü söyleyemez.
 */
class PasswordResetViewModel(private val authRepository: AuthRepository) : ViewModel() {

    var uiState by mutableStateOf(PasswordResetUiState())
        private set

    fun onEmailChange(value: TextFieldValue) {
        uiState = uiState.copy(email = value, emailError = false, error = null)
    }

    fun submit() {
        val s = uiState
        if (s.isSubmitting || s.isSent) return
        if (!AuthInput.isValidEmail(s.email.text)) {
            uiState = s.copy(emailError = true, error = null)
            return
        }

        val email = AuthInput.normalizeEmail(s.email.text)
        uiState = s.copy(isSubmitting = true, error = null)
        viewModelScope.launch {
            uiState = when (val result = authRepository.sendPasswordReset(email)) {
                AuthResult.Success -> uiState.copy(isSubmitting = false, isSent = true, sentTo = email)
                is AuthResult.Failure -> uiState.copy(isSubmitting = false, error = result.error)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { PasswordResetViewModel(appContainer().authRepository) }
        }
    }
}
