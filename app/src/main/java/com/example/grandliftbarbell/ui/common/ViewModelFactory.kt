package com.example.grandliftbarbell.ui.common

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.grandliftbarbell.GrandLiftApplication
import com.example.grandliftbarbell.di.AppContainer

/**
 * ViewModel factory'leri içinde repository'lere ulaşmak için.
 *
 * Kullanım (her ViewModel'in companion'ında):
 * ```
 * companion object {
 *     val Factory = viewModelFactory {
 *         initializer { HomeViewModel(appContainer().workoutRepository) }
 *     }
 * }
 * ```
 * Ekranda: `viewModel(factory = HomeViewModel.Factory)`.
 */
fun CreationExtras.appContainer(): AppContainer =
    (checkNotNull(this[APPLICATION_KEY]) as GrandLiftApplication).container
