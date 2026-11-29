package com.example.grandliftbarbell.ui.exercise.list

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.MuscleGroup
import com.example.grandliftbarbell.domain.model.exerciseNameKey
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.ui.common.appContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ExerciseListUiState(
    val isLoading: Boolean = true,
    /** Arama ve filtre uygulanmış liste, ada göre sıralı. */
    val exercises: List<Exercise> = emptyList(),
    /** Kütüphanedeki toplam aktif hareket; "kütüphane boş" ile "sonuç yok"u ayırmak için. */
    val totalCount: Int = 0,
    val selectedGroup: MuscleGroup? = null,
    /** Silinen hareket sayısı; 0'dan büyükse listenin altında "Silinen hareketler" satırı çıkar. */
    val deletedCount: Int = 0,
)

class ExerciseListViewModel(repository: ExerciseRepository) : ViewModel() {

    // Arama metni Compose state'i olarak tutulur; StateFlow üzerinden TextField'a bağlamak
    // hızlı yazarken imlecin zıplamasına yol açabiliyor.
    var query by mutableStateOf("")
        private set

    private var selectedGroup by mutableStateOf<MuscleGroup?>(null)

    val uiState: StateFlow<ExerciseListUiState> =
        combine(
            repository.observeActiveExercises(),
            repository.observeDeletedExercises(),
            snapshotFlow { query },
            snapshotFlow { selectedGroup },
        ) { all, deleted, q, group ->
            val key = exerciseNameKey(q)
            ExerciseListUiState(
                isLoading = false,
                exercises = all.filter { exercise ->
                    (key.isEmpty() || exerciseNameKey(exercise.name).contains(key)) &&
                        (group == null || exercise.primaryMuscles.any { it.group == group })
                },
                totalCount = all.size,
                selectedGroup = group,
                deletedCount = deleted.size,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseListUiState())

    fun onQueryChange(value: String) {
        query = value
    }

    /** Seçili gruba tekrar dokunulursa filtre kalkar. */
    fun onGroupClick(group: MuscleGroup?) {
        selectedGroup = if (group == selectedGroup) null else group
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { ExerciseListViewModel(appContainer().exerciseRepository) }
        }
    }
}
