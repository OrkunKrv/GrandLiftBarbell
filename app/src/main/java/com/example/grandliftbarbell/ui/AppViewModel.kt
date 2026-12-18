package com.example.grandliftbarbell.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.domain.repository.AuthRepository
import com.example.grandliftbarbell.domain.repository.UserProfileRepository
import com.example.grandliftbarbell.ui.common.appContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn

enum class AppStart { LOADING, AUTH, ONBOARDING, READY }

/**
 * Açılışta hangi akışın gösterileceğine karar verir. Sıra: oturum yoksa hesap ekranları,
 * oturum var ama profil yoksa onboarding, ikisi de varsa ana uygulama.
 *
 * Hesap ile profil bilerek ayrı: hesap kimliği doğruluyor, onboarding boy/kiloyu soruyor (karar 45).
 */
class AppViewModel(
    authRepository: AuthRepository,
    userProfileRepository: UserProfileRepository,
) : ViewModel() {

    val start: StateFlow<AppStart> =
        combine(
            authRepository.observeSession(),
            userProfileRepository.observeProfile(),
        ) { user, profile ->
            when {
                user == null -> AppStart.AUTH
                profile == null -> AppStart.ONBOARDING
                else -> AppStart.READY
            }
        }
            .distinctUntilChanged()
            // İkisi de okunana kadar LOADING kalır; giriş ekranı bir an görünüp kaybolmasın.
            .stateIn(viewModelScope, SharingStarted.Eagerly, AppStart.LOADING)

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = appContainer()
                AppViewModel(c.authRepository, c.userProfileRepository)
            }
        }
    }
}
