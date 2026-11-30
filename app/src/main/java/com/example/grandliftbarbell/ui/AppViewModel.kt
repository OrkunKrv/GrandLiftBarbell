package com.example.grandliftbarbell.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.domain.repository.UserProfileRepository
import com.example.grandliftbarbell.ui.common.appContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class AppStart { LOADING, ONBOARDING, READY }

/** Açılışta onboarding mi ana uygulama mı gösterileceğine karar verir: profil yoksa onboarding. */
class AppViewModel(userProfileRepository: UserProfileRepository) : ViewModel() {

    val start: StateFlow<AppStart> = userProfileRepository.observeProfile()
        .map { if (it == null) AppStart.ONBOARDING else AppStart.READY }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppStart.LOADING)

    companion object {
        val Factory = viewModelFactory {
            initializer { AppViewModel(appContainer().userProfileRepository) }
        }
    }
}
