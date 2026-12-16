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
import com.example.grandliftbarbell.domain.model.STARTER_EXERCISES
import com.example.grandliftbarbell.domain.model.missingStarterExercises
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.ui.common.appContainer
import com.example.grandliftbarbell.ui.exercise.filterBy
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExerciseListUiState(
    val isLoading: Boolean = true,
    /** Arama ve filtre uygulanmış liste, ada göre sıralı. */
    val exercises: List<Exercise> = emptyList(),
    /** Kütüphanedeki toplam aktif hareket; "kütüphane boş" ile "sonuç yok"u ayırmak için. */
    val totalCount: Int = 0,
    val selectedGroup: MuscleGroup? = null,
    /** Silinen hareket sayısı; 0'dan büyükse listenin altında "Silinen hareketler" satırı çıkar. */
    val deletedCount: Int = 0,
    /** Standart pakette olup kütüphanede olmayan hareket sayısı; 0'dan büyükse ekleme satırı çıkar. */
    val missingStarters: Int = 0,
)

class ExerciseListViewModel(private val repository: ExerciseRepository) : ViewModel() {

    // Arama metni Compose state'i olarak tutulur; StateFlow üzerinden TextField'a bağlamak
    // hızlı yazarken imlecin zıplamasına yol açabiliyor.
    var query by mutableStateOf("")
        private set

    private var selectedGroup by mutableStateOf<MuscleGroup?>(null)

    /** Paket eklenirken ikinci dokunuş aynı işi tekrar başlatmasın. */
    private var isAddingStarters = false

    val uiState: StateFlow<ExerciseListUiState> =
        combine(
            repository.observeActiveExercises(),
            repository.observeDeletedExercises(),
            snapshotFlow { query },
            snapshotFlow { selectedGroup },
        ) { all, deleted, q, group ->
            ExerciseListUiState(
                isLoading = false,
                exercises = all.filterBy(q, group),
                totalCount = all.size,
                selectedGroup = group,
                deletedCount = deleted.size,
                missingStarters = missingStarterExercises(all.map { it.name }).size,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseListUiState())

    /** Aynı adlı hareket varsa repository dokunmuyor, silinmişse geri getiriyor (karar 10). */
    fun onAddStarterExercises() {
        if (isAddingStarters) return
        isAddingStarters = true
        viewModelScope.launch {
            STARTER_EXERCISES.forEach { repository.addExercise(it) }
            isAddingStarters = false
        }
    }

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
