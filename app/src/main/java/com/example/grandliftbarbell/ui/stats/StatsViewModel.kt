package com.example.grandliftbarbell.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.domain.model.MuscleGroup
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.model.WorkoutSession
import com.example.grandliftbarbell.domain.model.volumeKg
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import com.example.grandliftbarbell.domain.repository.WorkoutRepository
import com.example.grandliftbarbell.ui.common.appContainer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Altıgen grafiğin dönemi. Gün sayısı bugünü de kapsar: "son 7 gün" = bugün + önceki 6 gün. */
enum class StatsPeriod(val days: Long?) {
    WEEK(7),
    MONTH(30),
    ALL(null);

    /** Dönemin [başlangıç, bitiş) aralığı; [ALL] için `null` (filtre yok). */
    fun range(today: LocalDate, zone: ZoneId): Pair<Instant, Instant>? {
        val days = days ?: return null
        val from = today.minusDays(days - 1).atStartOfDay(zone).toInstant()
        val to = today.plusDays(1).atStartOfDay(zone).toInstant()
        return from to to
    }
}

/** Bir kas grubunun dönemdeki hacmi. */
data class GroupVolume(
    val group: MuscleGroup,
    val volumeKg: Double,
    /** En çok çalışan gruba göre 0–100. */
    val relative: Double,
)

data class StatsUiState(
    val isLoading: Boolean = true,
    val period: StatsPeriod = StatsPeriod.MONTH,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val workoutCount: Int = 0,
    /** Antrenmanların toplam hacmi (kas paylarına bölünmemiş). */
    val totalVolumeKg: Double = 0.0,
    val totalSets: Int = 0,
    /** [MuscleGroup.entries] sırasında; grafiğin eksenleri. */
    val groups: List<GroupVolume> = MuscleGroup.entries.map { GroupVolume(it, 0.0, 0.0) },
) {
    val hasVolume: Boolean get() = groups.any { it.volumeKg > 0.0 }
}

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(
    private val workoutRepository: WorkoutRepository,
    settingsRepository: SettingsRepository,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    private val period = MutableStateFlow(StatsPeriod.MONTH)

    val uiState: StateFlow<StatsUiState> =
        combine(
            period.flatMapLatest { p -> workoutsIn(p).map { p to it } },
            settingsRepository.observeWeightUnit(),
        ) { (p, workouts), unit ->
            val volumes = muscleGroupVolumes(workouts)
            val relative = normalize(volumes)
            StatsUiState(
                isLoading = false,
                period = p,
                weightUnit = unit,
                workoutCount = workouts.size,
                totalVolumeKg = workouts.sumOf { it.volumeKg },
                totalSets = workouts.sumOf { w -> w.exercises.sumOf { it.sets.size } },
                groups = MuscleGroup.entries.mapIndexed { i, g -> GroupVolume(g, volumes.getValue(g), relative[i]) },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    fun onPeriodSelect(p: StatsPeriod) {
        period.value = p
    }

    private fun workoutsIn(p: StatsPeriod): Flow<List<WorkoutSession>> {
        val range = p.range(LocalDate.now(zone), zone) ?: return workoutRepository.observeWorkouts()
        return workoutRepository.observeWorkoutsBetween(range.first, range.second)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = appContainer()
                StatsViewModel(c.workoutRepository, c.settingsRepository)
            }
        }
    }
}
