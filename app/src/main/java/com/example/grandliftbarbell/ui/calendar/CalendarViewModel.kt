package com.example.grandliftbarbell.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.model.WorkoutSession
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import com.example.grandliftbarbell.domain.repository.WorkoutRepository
import com.example.grandliftbarbell.ui.common.appContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class CalendarUiState(
    val isLoading: Boolean = true,
    val month: YearMonth = YearMonth.now(),
    /** Geri gidilebilecek en eski ay: ilk antrenmanın ayı (antrenman yoksa bu ay). */
    val minMonth: YearMonth = month,
    /** İleri gidilebilecek en yeni ay: bu ay. */
    val maxMonth: YearMonth = month,
    val today: LocalDate = LocalDate.now(),
    /** Gösterilen ayda antrenman yapılan günler ve o günkü antrenman sayısı. */
    val workoutDays: Map<LocalDate, Int> = emptyMap(),
    /** Seçili gün; `null` ise ayın tamamı listelenir. */
    val selectedDate: LocalDate? = null,
    /** Seçili günün ya da ayın antrenmanları, en yeni önce. */
    val workouts: List<WorkoutSession> = emptyList(),
    /** Ayın toplam antrenman sayısı (gün seçiliyken de). */
    val monthWorkoutCount: Int = 0,
    val weightUnit: WeightUnit = WeightUnit.KG,
) {
    val canGoBack: Boolean get() = month > minMonth
    val canGoForward: Boolean get() = month < maxMonth
}

/** Takvim: ay ay antrenman yapılan günler; güne dokununca o günün antrenmanları. */
class CalendarViewModel(
    workoutRepository: WorkoutRepository,
    settingsRepository: SettingsRepository,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now(zone))
    private val selectedDate = MutableStateFlow<LocalDate?>(null)

    val uiState: StateFlow<CalendarUiState> =
        combine(
            workoutRepository.observeWorkouts(),
            settingsRepository.observeWeightUnit(),
            month,
            selectedDate,
        ) { workouts, unit, month, selected ->
            val today = LocalDate.now(zone)
            val current = YearMonth.from(today)
            val byDate = workouts.groupBy { it.startedAt.atZone(zone).toLocalDate() }
            val inMonth = workouts.filter { YearMonth.from(it.startedAt.atZone(zone)) == month }
            // Seçili gün silinmiş bir antrenmanın günüyse (ör. detaydan silindi) seçim düşer.
            val day = selected?.takeIf { byDate.containsKey(it) && YearMonth.from(it) == month }
            CalendarUiState(
                isLoading = false,
                month = month,
                minMonth = workouts.lastOrNull()?.let { YearMonth.from(it.startedAt.atZone(zone)) }?.coerceAtMost(current) ?: current,
                maxMonth = current,
                today = today,
                workoutDays = byDate.filterKeys { YearMonth.from(it) == month }.mapValues { it.value.size },
                selectedDate = day,
                workouts = if (day != null) byDate.getValue(day) else inMonth,
                monthWorkoutCount = inMonth.size,
                weightUnit = unit,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarUiState())

    fun previousMonth() = changeMonth(-1)

    fun nextMonth() = changeMonth(1)

    /** Antrenmanlı güne dokununca o gün seçilir; seçili güne tekrar dokununca ayın tamamına dönülür. */
    fun onDayClick(date: LocalDate) {
        selectedDate.update { if (it == date) null else date }
    }

    fun clearSelection() {
        selectedDate.value = null
    }

    private fun changeMonth(delta: Long) {
        val state = uiState.value
        val target = month.value.plusMonths(delta)
        if (target < state.minMonth || target > state.maxMonth) return
        month.value = target
        selectedDate.value = null
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = appContainer()
                CalendarViewModel(c.workoutRepository, c.settingsRepository)
            }
        }
    }
}
