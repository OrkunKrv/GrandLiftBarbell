package com.example.grandliftbarbell.ui.exercise.detail

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.example.grandliftbarbell.data.media.ExerciseVideoStore
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import com.example.grandliftbarbell.domain.repository.WorkoutRepository
import com.example.grandliftbarbell.ui.common.appContainer
import com.example.grandliftbarbell.ui.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExerciseDetailUiState(
    val isLoading: Boolean = true,
    /** `null` ve yüklenme bittiyse hareket bulunamadı. */
    val exercise: Exercise? = null,
    /** Hareketin yapıldığı antrenmanlar, en yeni önce. */
    val sessions: List<ExerciseSession> = emptyList(),
    val records: List<PersonalRecord> = emptyList(),
    /** Grafikte seçilebilen ölçüler. */
    val metrics: List<ExerciseMetric> = emptyList(),
    val selectedMetric: ExerciseMetric? = null,
    /** Seçili ölçünün grafiği, eski → yeni. */
    val chart: List<ChartPoint> = emptyList(),
    val weightUnit: WeightUnit = WeightUnit.KG,
    /** Form videosu. Hareketin videosu yoksa ya da dosyası kaybolmuşsa `null`. */
    val videoUri: Uri? = null,
)

class ExerciseDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val exerciseRepository: ExerciseRepository,
    workoutRepository: WorkoutRepository,
    settingsRepository: SettingsRepository,
    private val videoStore: ExerciseVideoStore,
) : ViewModel() {

    private val exerciseId = savedStateHandle.toRoute<Routes.ExerciseDetail>().exerciseId

    /** Kullanıcı seçmediyse harekete uygun ilk ölçü kullanılır. */
    private val selectedMetric = MutableStateFlow<ExerciseMetric?>(null)

    // TODO(backend): tüm antrenmanları okuyup filtrelemek az veriyle sorun değil; Room'a geçince
    //  "bu hareketin geçtiği antrenmanlar" için ayrı bir sorgu istenebilir.
    val uiState: StateFlow<ExerciseDetailUiState> =
        combine(
            exerciseRepository.observeExercise(exerciseId),
            workoutRepository.observeWorkouts(),
            settingsRepository.observeWeightUnit(),
            selectedMetric,
        ) { exercise, workouts, unit, selected ->
            if (exercise == null) return@combine ExerciseDetailUiState(isLoading = false)
            val sessions = exerciseSessions(exercise.id, workouts)
            val metrics = metricsFor(exercise)
            val metric = selected?.takeIf { it in metrics } ?: metrics.first()
            ExerciseDetailUiState(
                isLoading = false,
                exercise = exercise,
                sessions = sessions,
                records = personalRecords(exercise, sessions),
                metrics = metrics,
                selectedMetric = metric,
                chart = chartPoints(metric, exercise, sessions),
                weightUnit = unit,
                // Jetonu URI'ye çevirmek tek bir "dosya duruyor mu" kontrolü; ayrı iş parçacığı gerektirmiyor.
                videoUri = videoStore.resolve(exercise.videoUri),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseDetailUiState())

    fun onMetricSelect(metric: ExerciseMetric) {
        selectedMetric.value = metric
    }

    /** Silinmiş hareket açıldığında (Silinenler ekranından) geri getirmek için. */
    fun restore() {
        viewModelScope.launch { exerciseRepository.restoreExercise(exerciseId) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = appContainer()
                ExerciseDetailViewModel(
                    createSavedStateHandle(),
                    c.exerciseRepository,
                    c.workoutRepository,
                    c.settingsRepository,
                    c.exerciseVideoStore,
                )
            }
        }
    }
}
