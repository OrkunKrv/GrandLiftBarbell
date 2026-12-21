package com.example.grandliftbarbell.ui.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.ui.common.appContainer
import com.example.grandliftbarbell.ui.navigation.Routes
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Form analizi ekranının hareket bilgisi.
 *
 * Bulunan poz bilerek burada **değil**: saniyede 20-30 kez değişen bir değeri ViewModel'de
 * tutmak her karede bütün ekranı yeniden bestelerdi. Poz, ekranın kendi `remember`'ında duruyor ve
 * yalnız çizim aşamasında okunuyor (bkz. [PoseOverlay]). ViewModel yalnız yavaş değişen,
 * depodan gelen şeyi taşıyor.
 */
data class FormAnalysisUiState(
    val isLoading: Boolean = true,
    /** Hareketin adı; başlıkta görünür. Hareket bulunamazsa boş. */
    val exerciseName: String = "",
)

class FormAnalysisViewModel(
    savedStateHandle: SavedStateHandle,
    exerciseRepository: ExerciseRepository,
) : ViewModel() {

    private val exerciseId = savedStateHandle.toRoute<Routes.FormAnalysis>().exerciseId

    val uiState: StateFlow<FormAnalysisUiState> = exerciseRepository.observeExercise(exerciseId)
        .map { exercise ->
            FormAnalysisUiState(isLoading = false, exerciseName = exercise?.name.orEmpty())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FormAnalysisUiState(),
        )

    companion object {
        val Factory = viewModelFactory {
            initializer {
                FormAnalysisViewModel(createSavedStateHandle(), appContainer().exerciseRepository)
            }
        }
    }
}
