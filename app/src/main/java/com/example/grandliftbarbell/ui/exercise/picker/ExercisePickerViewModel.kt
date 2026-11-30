package com.example.grandliftbarbell.ui.exercise.picker

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.MuscleGroup
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.ui.common.appContainer
import com.example.grandliftbarbell.ui.exercise.filterBy
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ExercisePickerUiState(
    val isLoading: Boolean = true,
    val exercises: List<Exercise> = emptyList(),
    /** Kütüphanedeki aktif hareket sayısı; "kütüphane boş" ile "sonuç yok"u ayırmak için. */
    val totalCount: Int = 0,
    val selectedGroup: MuscleGroup? = null,
)

/**
 * Rutin ve aktif antrenman için çoklu hareket seçici. Sonucun çağıran ekrana nasıl döndüğü
 * PickedExercises.kt'de.
 */
class ExercisePickerViewModel(repository: ExerciseRepository) : ViewModel() {

    var query by mutableStateOf("")
        private set

    private var selectedGroup by mutableStateOf<MuscleGroup?>(null)

    /** Seçim sırası korunur; hareketler rutine/antrenmana bu sırayla eklenir. */
    val selectedIds = mutableStateListOf<Long>()

    val uiState: StateFlow<ExercisePickerUiState> =
        combine(
            repository.observeActiveExercises(),
            snapshotFlow { query },
            snapshotFlow { selectedGroup },
        ) { all, q, group ->
            ExercisePickerUiState(
                isLoading = false,
                exercises = all.filterBy(q, group),
                totalCount = all.size,
                selectedGroup = group,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExercisePickerUiState())

    fun onQueryChange(value: String) {
        query = value
    }

    fun onGroupClick(group: MuscleGroup?) {
        selectedGroup = if (group == selectedGroup) null else group
    }

    fun toggle(exerciseId: Long) {
        if (!selectedIds.remove(exerciseId)) selectedIds.add(exerciseId)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { ExercisePickerViewModel(appContainer().exerciseRepository) }
        }
    }
}
