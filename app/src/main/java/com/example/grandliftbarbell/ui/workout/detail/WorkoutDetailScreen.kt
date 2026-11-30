package com.example.grandliftbarbell.ui.workout.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.SessionExercise
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.model.WorkoutSession
import com.example.grandliftbarbell.domain.model.volumeKg
import com.example.grandliftbarbell.ui.common.GrandLiftTopBar
import com.example.grandliftbarbell.ui.common.TopBarIconButton
import com.example.grandliftbarbell.ui.common.formatDuration
import com.example.grandliftbarbell.ui.common.formatSet
import com.example.grandliftbarbell.ui.common.formatVolume
import com.example.grandliftbarbell.ui.common.formatWeight
import com.example.grandliftbarbell.ui.common.formatWorkoutDateTime
import com.example.grandliftbarbell.ui.common.unitLabel
import com.example.grandliftbarbell.ui.preview.PreviewData
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing
import com.example.grandliftbarbell.ui.theme.tabular

@Composable
fun WorkoutDetailRoute(
    onBack: () -> Unit,
    onEdit: (workoutId: Long) -> Unit,
    onExerciseClick: (exerciseId: Long) -> Unit,
    viewModel: WorkoutDetailViewModel = viewModel(factory = WorkoutDetailViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Silindiyse ya da hiç yoksa gösterilecek bir şey kalmadı.
    LaunchedEffect(state) { if (!state.isLoading && state.workout == null) onBack() }

    WorkoutDetailScreen(
        state = state,
        onBack = onBack,
        onEdit = onEdit,
        onDelete = viewModel::delete,
        onExerciseClick = onExerciseClick,
    )
}

/** Kaydedilmiş bir antrenman: özet, her hareketin setleri. Düzenleme aktif antrenman ekranında yapılır. */
@Composable
fun WorkoutDetailScreen(
    state: WorkoutDetailUiState,
    onBack: () -> Unit,
    onEdit: (workoutId: Long) -> Unit,
    onDelete: () -> Unit,
    onExerciseClick: (exerciseId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val workout = state.workout
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            GrandLiftTopBar(
                title = "",
                onBack = onBack,
                actions = {
                    if (workout != null) {
                        TopBarIconButton(R.drawable.ic_edit, stringResource(R.string.action_edit)) { onEdit(workout.id) }
                        TopBarIconButton(R.drawable.ic_delete, stringResource(R.string.action_delete)) {
                            confirmDelete = true
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (workout == null) return@Scaffold
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            item(key = "header") { Header(workout = workout, unit = state.weightUnit) }

            itemsIndexed(workout.exercises, key = { index, item -> "$index-${item.exercise.id}" }) { _, item ->
                ExerciseCard(
                    item = item,
                    bodyWeightKg = workout.bodyWeightKg,
                    unit = state.weightUnit,
                    onNameClick = { onExerciseClick(item.exercise.id) },
                )
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.workout_delete_title)) },
            text = { Text(stringResource(R.string.workout_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                ) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}

@Composable
private fun Header(workout: WorkoutSession, unit: WeightUnit) {
    Column(modifier = Modifier.padding(bottom = Spacing.s)) {
        Text(text = workout.name, style = MaterialTheme.typography.headlineSmall)
        Text(
            text = formatWorkoutDateTime(workout.startedAt),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier = Modifier.padding(top = Spacing.l),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            workout.durationMinutes?.let { Stat(stringResource(R.string.stat_duration), formatDuration(it)) }
            Stat(
                label = stringResource(R.string.stat_volume),
                value = stringResource(R.string.weight_with_unit, formatVolume(workout.volumeKg, unit), unitLabel(unit)),
            )
            Stat(stringResource(R.string.stat_sets), workout.exercises.sumOf { it.sets.size }.toString())
        }

        // Vücut ağırlığı hareketi varsa hacmin hangi kiloyla hesaplandığı görünsün (o günkü snapshot).
        if (workout.exercises.any { it.exercise.isBodyweight }) {
            Text(
                text = stringResource(
                    R.string.workout_body_weight,
                    stringResource(R.string.weight_with_unit, formatWeight(workout.bodyWeightKg, unit), unitLabel(unit)),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = GrandLiftTheme.colors.textTertiary,
                modifier = Modifier.padding(top = Spacing.m),
            )
        }

        if (workout.note.isNotBlank()) {
            Text(
                text = workout.note,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = Spacing.m),
            )
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.titleMedium.tabular)
    }
}

@Composable
private fun ExerciseCard(
    item: SessionExercise,
    bodyWeightKg: Double,
    unit: WeightUnit,
    onNameClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNameClick)
                    .padding(horizontal = Spacing.l, vertical = Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = Spacing.m)) {
                    Text(
                        text = item.exercise.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.exercise.isDeleted) {
                        Text(
                            text = stringResource(R.string.workout_exercise_deleted),
                            style = MaterialTheme.typography.bodySmall,
                            color = GrandLiftTheme.colors.textTertiary,
                        )
                    }
                }
                Text(
                    text = stringResource(
                        R.string.weight_with_unit,
                        formatVolume(item.volumeKg(bodyWeightKg), unit),
                        unitLabel(unit),
                    ),
                    style = MaterialTheme.typography.bodySmall.tabular,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HorizontalDivider(color = GrandLiftTheme.colors.divider)
            Column(
                modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m),
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                item.sets.forEachIndexed { index, set ->
                    Row {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.bodyMedium.tabular,
                            color = GrandLiftTheme.colors.textTertiary,
                            modifier = Modifier.width(28.dp),
                        )
                        Text(
                            text = formatSet(set, item.exercise, unit),
                            style = MaterialTheme.typography.bodyMedium.tabular,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E, heightDp = 1200)
@Composable
private fun WorkoutDetailScreenPreview() {
    GrandLiftBarbellTheme {
        WorkoutDetailScreen(
            state = WorkoutDetailUiState(isLoading = false, workout = PreviewData.workouts.first()),
            onBack = {}, onEdit = {}, onDelete = {}, onExerciseClick = {},
        )
    }
}
