package com.example.grandliftbarbell.ui.calendar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.ui.common.EmptyState
import com.example.grandliftbarbell.ui.common.GlCard
import com.example.grandliftbarbell.ui.common.GrandLiftTopBar
import com.example.grandliftbarbell.ui.common.WorkoutSummaryCard
import com.example.grandliftbarbell.ui.preview.PreviewData
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing
import com.example.grandliftbarbell.ui.theme.tabular
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun CalendarRoute(
    onBack: () -> Unit,
    onWorkoutClick: (workoutId: Long) -> Unit,
    viewModel: CalendarViewModel = viewModel(factory = CalendarViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CalendarScreen(
        state = state,
        onBack = onBack,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onDayClick = viewModel::onDayClick,
        onClearSelection = viewModel::clearSelection,
        onWorkoutClick = onWorkoutClick,
    )
}

/** Ay görünümünde antrenman yapılan günler; altta seçili günün ya da ayın antrenmanları. */
@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onBack: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
    onClearSelection: () -> Unit,
    onWorkoutClick: (workoutId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { GrandLiftTopBar(title = stringResource(R.string.calendar_title), onBack = onBack) },
    ) { padding ->
        if (state.isLoading) return@Scaffold
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = Spacing.l),
        ) {
            item {
                MonthCard(
                    state = state,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onDayClick = onDayClick,
                    modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.s),
                )
            }

            // Boş ayda "Bu ay 0 antrenman" başlığı boş durum metnini tekrarlardı.
            if (state.workouts.isNotEmpty()) {
                item {
                    ListHeader(
                        state = state,
                        onClearSelection = onClearSelection,
                        modifier = Modifier.padding(start = Spacing.screen, end = Spacing.xs, top = Spacing.m),
                    )
                }
            }

            if (state.workouts.isEmpty()) {
                item {
                    EmptyState(
                        title = stringResource(R.string.calendar_empty_month),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                items(state.workouts, key = { it.id }) { workout ->
                    WorkoutSummaryCard(
                        workout = workout,
                        weightUnit = state.weightUnit,
                        onClick = { onWorkoutClick(workout.id) },
                        modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs + 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthCard(
    state: CalendarUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = WeekFields.of(locale).firstDayOfWeek

    GlCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(start = Spacing.s, end = Spacing.s, bottom = Spacing.m)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatMonth(state.month, locale),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = Spacing.s),
                )
                MonthArrow(
                    contentDescription = stringResource(R.string.calendar_previous_month),
                    enabled = state.canGoBack,
                    pointsLeft = true,
                    onClick = onPreviousMonth,
                )
                MonthArrow(
                    contentDescription = stringResource(R.string.calendar_next_month),
                    enabled = state.canGoForward,
                    pointsLeft = false,
                    onClick = onNextMonth,
                )
            }

            Row(modifier = Modifier.padding(bottom = Spacing.xs)) {
                weekDays(firstDay).forEach { day ->
                    Text(
                        text = day.getDisplayName(TextStyle.SHORT, locale),
                        style = MaterialTheme.typography.labelSmall,
                        color = GrandLiftTheme.colors.textTertiary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            monthGrid(state.month, firstDay).chunked(7).forEach { week ->
                Row {
                    week.forEach { date ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (date != null) {
                                DayCell(
                                    date = date,
                                    hasWorkout = state.workoutDays.containsKey(date),
                                    isToday = date == state.today,
                                    isSelected = date == state.selectedDate,
                                    isFuture = date > state.today,
                                    onClick = { onDayClick(date) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Gün seçiminin renk geçişi. */
private const val DaySelectionMs = 160

/**
 * Gün hücresi. Antrenmanlı gün vurgu zemininde ve dokunulabilir; seçili gün dolu vurgu rengi;
 * bugün ince halka; gelecek günler soluk.
 */
@Composable
private fun DayCell(
    date: LocalDate,
    hasWorkout: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    isFuture: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    // Seçim bir hücreden ötekine geçerken renk akar: hangi günün bırakılıp hangisinin seçildiği
    // iki ayrı yerde aynı anda yanıp sönmek yerine takip edilebilir oluyor.
    val background by animateColorAsState(
        targetValue = when {
            isSelected -> colors.primary
            hasWorkout -> colors.primaryContainer
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = DaySelectionMs),
        label = "dayBackground",
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isSelected -> colors.onPrimary
            hasWorkout -> colors.onPrimaryContainer
            isFuture -> GrandLiftTheme.colors.textTertiary
            else -> colors.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = DaySelectionMs),
        label = "dayText",
    )

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(background)
            .then(if (isToday && !isSelected) Modifier.border(1.5.dp, colors.primary, CircleShape) else Modifier)
            .then(if (hasWorkout) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium.tabular,
            color = textColor,
        )
    }
}

@Composable
private fun MonthArrow(contentDescription: String, enabled: Boolean, pointsLeft: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = contentDescription,
            tint = if (enabled) MaterialTheme.colorScheme.onSurface else GrandLiftTheme.colors.divider,
            modifier = Modifier
                .size(22.dp)
                .rotate(if (pointsLeft) 180f else 0f),
        )
    }
}

/** Listenin başlığı: ayın antrenman sayısı ya da seçili gün + "Tüm ay" butonu. */
@Composable
private fun ListHeader(state: CalendarUiState, onClearSelection: () -> Unit, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val selected = state.selectedDate
        val title = if (selected != null) {
            DateTimeFormatter.ofPattern("EEEE, d MMMM", locale).format(selected)
        } else {
            pluralStringResource(R.plurals.calendar_month_workouts, state.monthWorkoutCount, state.monthWorkoutCount)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = Spacing.m),
        )
        if (selected != null) {
            TextButton(onClick = onClearSelection) {
                Text(stringResource(R.string.calendar_show_month))
            }
        }
    }
}

/** "Aralık 2026" / "December 2026". */
private fun formatMonth(month: YearMonth, locale: Locale): String =
    DateTimeFormatter.ofPattern("MMMM yyyy", locale).format(month)
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }

@Preview(showBackground = true, backgroundColor = 0xFF0B111E, heightDp = 900)
@Composable
private fun CalendarScreenPreview() {
    val zone = ZoneId.systemDefault()
    val workouts = PreviewData.workouts
    val month = YearMonth.now(zone)
    GrandLiftBarbellTheme {
        CalendarScreen(
            state = CalendarUiState(
                isLoading = false,
                month = month,
                minMonth = month.minusMonths(1),
                workoutDays = workouts
                    .map { it.startedAt.atZone(zone).toLocalDate() }
                    .filter { YearMonth.from(it) == month }
                    .associateWith { 1 },
                workouts = workouts,
                monthWorkoutCount = workouts.size,
            ),
            onBack = {},
            onPreviousMonth = {},
            onNextMonth = {},
            onDayClick = {},
            onClearSelection = {},
            onWorkoutClick = {},
        )
    }
}
