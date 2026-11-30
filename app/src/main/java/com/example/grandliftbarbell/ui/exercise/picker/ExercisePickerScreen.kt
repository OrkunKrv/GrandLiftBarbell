package com.example.grandliftbarbell.ui.exercise.picker

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.data.fake.SampleData
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.MuscleGroup
import com.example.grandliftbarbell.ui.common.EmptyState
import com.example.grandliftbarbell.ui.common.GrandLiftTopBar
import com.example.grandliftbarbell.ui.common.TopBarIconButton
import com.example.grandliftbarbell.ui.exercise.ExerciseSearchField
import com.example.grandliftbarbell.ui.exercise.MuscleGroupFilter
import com.example.grandliftbarbell.ui.exercise.exerciseSubtitle
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing

@Composable
fun ExercisePickerRoute(
    onClose: () -> Unit,
    onDone: (exerciseIds: List<Long>) -> Unit,
    onCreateExercise: () -> Unit,
    viewModel: ExercisePickerViewModel = viewModel(factory = ExercisePickerViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ExercisePickerScreen(
        state = state,
        query = viewModel.query,
        selectedIds = viewModel.selectedIds,
        onQueryChange = viewModel::onQueryChange,
        onGroupClick = viewModel::onGroupClick,
        onToggle = viewModel::toggle,
        onClose = onClose,
        onDone = { onDone(viewModel.selectedIds.toList()) },
        onCreateExercise = onCreateExercise,
    )
}

@Composable
fun ExercisePickerScreen(
    state: ExercisePickerUiState,
    query: String,
    selectedIds: List<Long>,
    onQueryChange: (String) -> Unit,
    onGroupClick: (MuscleGroup?) -> Unit,
    onToggle: (Long) -> Unit,
    onClose: () -> Unit,
    onDone: () -> Unit,
    onCreateExercise: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            GrandLiftTopBar(
                title = stringResource(R.string.picker_title),
                onBack = onClose,
                backIcon = R.drawable.ic_close,
                actions = {
                    TopBarIconButton(
                        icon = R.drawable.ic_add,
                        contentDescription = stringResource(R.string.exercise_new_title),
                        onClick = onCreateExercise,
                    )
                },
            )
        },
        bottomBar = {
            if (selectedIds.isNotEmpty()) {
                Column(Modifier.background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
                    HorizontalDivider(color = GrandLiftTheme.colors.divider)
                    Button(
                        onClick = onDone,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.screen, vertical = Spacing.m)
                            .height(48.dp),
                    ) {
                        Text(pluralStringResource(R.plurals.picker_add, selectedIds.size, selectedIds.size))
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (state.isLoading) return@Column

            if (state.totalCount == 0) {
                EmptyState(
                    title = stringResource(R.string.exercises_empty_title),
                    body = stringResource(R.string.exercises_empty_body),
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = onCreateExercise, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(stringResource(R.string.exercise_new_title))
                }
                return@Column
            }

            ExerciseSearchField(
                query = query,
                onQueryChange = onQueryChange,
                modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs),
            )
            MuscleGroupFilter(selected = state.selectedGroup, onClick = onGroupClick)

            if (state.exercises.isEmpty()) {
                EmptyState(title = stringResource(R.string.exercises_no_results), modifier = Modifier.fillMaxWidth())
                return@Column
            }

            LazyColumn(contentPadding = PaddingValues(top = Spacing.xs, bottom = Spacing.xl)) {
                items(state.exercises, key = { it.id }) { exercise ->
                    PickerRow(
                        exercise = exercise,
                        selected = exercise.id in selectedIds,
                        onClick = { onToggle(exercise.id) },
                    )
                    HorizontalDivider(modifier = Modifier.padding(start = Spacing.screen), color = GrandLiftTheme.colors.divider)
                }
            }
        }
    }
}

@Composable
private fun PickerRow(exercise: Exercise, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Checkbox, onClick = onClick)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else Color.Transparent)
            .padding(horizontal = Spacing.screen, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = Spacing.m)) {
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = exerciseSubtitle(exercise),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        CheckMark(checked = selected)
    }
}

/** Seçim kutusu: seçiliyken vurgu renginde dolu, değilken sadece çerçeve. */
@Composable
private fun CheckMark(checked: Boolean, modifier: Modifier = Modifier) {
    val shape = MaterialTheme.shapes.extraSmall
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(shape)
            .background(if (checked) MaterialTheme.colorScheme.primary else Color.Transparent)
            .border(1.5.dp, if (checked) Color.Transparent else MaterialTheme.colorScheme.outline, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun ExercisePickerScreenPreview() {
    GrandLiftBarbellTheme {
        ExercisePickerScreen(
            state = ExercisePickerUiState(
                isLoading = false,
                exercises = SampleData.exercises.sortedBy { it.name },
                totalCount = SampleData.exercises.size,
            ),
            query = "",
            selectedIds = listOf(SampleData.exercises[0].id, SampleData.exercises[3].id),
            onQueryChange = {}, onGroupClick = {}, onToggle = {}, onClose = {}, onDone = {}, onCreateExercise = {},
        )
    }
}
