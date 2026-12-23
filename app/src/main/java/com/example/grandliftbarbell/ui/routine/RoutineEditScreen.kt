package com.example.grandliftbarbell.ui.routine

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.data.fake.SampleData
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.ui.common.GrandLiftTopBar
import com.example.grandliftbarbell.ui.common.ReorderableColumn
import com.example.grandliftbarbell.ui.exercise.exerciseSubtitle
import com.example.grandliftbarbell.ui.exercise.picker.PickedExercisesEffect
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing

@Composable
fun RoutineEditRoute(
    onDone: () -> Unit,
    onAddExercises: () -> Unit,
    resultHandle: SavedStateHandle,
    viewModel: RoutineEditViewModel = viewModel(factory = RoutineEditViewModel.Factory),
) {
    PickedExercisesEffect(resultHandle, viewModel::addExercises)
    val state = viewModel.uiState
    LaunchedEffect(state.isDone) { if (state.isDone) onDone() }

    RoutineEditScreen(
        state = state,
        onClose = onDone,
        onSave = viewModel::save,
        onNameChange = viewModel::onNameChange,
        onNoteChange = viewModel::onNoteChange,
        onMove = viewModel::move,
        onRemove = viewModel::remove,
        onAddExercises = onAddExercises,
        onDelete = viewModel::delete,
    )
}

@Composable
fun RoutineEditScreen(
    state: RoutineEditUiState,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onNameChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onRemove: (exerciseId: Long) -> Unit,
    onAddExercises: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            GrandLiftTopBar(
                title = stringResource(if (state.isNew) R.string.routine_new_title else R.string.routine_edit_title),
                onBack = onClose,
                backIcon = R.drawable.ic_close,
                actions = {
                    TextButton(onClick = onSave, enabled = !state.isLoading && !state.isSaving) {
                        Text(stringResource(R.string.action_save))
                    }
                },
            )
        },
    ) { padding ->
        if (state.isLoading) return@Scaffold

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.routine_name)) },
                placeholder = { Text(stringResource(R.string.routine_name_hint)) },
                singleLine = true,
                isError = state.nameMissing,
                supportingText = if (state.nameMissing) {
                    { Text(stringResource(R.string.error_name_required)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = MaterialTheme.shapes.small,
            )
            OutlinedTextField(
                value = state.note,
                onValueChange = onNoteChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.routine_note)) },
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.small,
            )

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Column {
                    Text(
                        text = stringResource(R.string.routine_exercises, state.exercises.size),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    val hint = when {
                        state.exercisesMissing -> stringResource(R.string.error_routine_exercises_required)
                        state.exercises.size > 1 -> stringResource(R.string.routine_reorder_hint)
                        else -> null
                    }
                    if (hint != null) {
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.exercisesMissing) {
                                MaterialTheme.colorScheme.error
                            } else {
                                GrandLiftTheme.colors.textTertiary
                            },
                        )
                    }
                }

                ReorderableColumn(
                    items = state.exercises,
                    keyOf = { it.id },
                    onMove = onMove,
                    spacing = Spacing.s,
                ) { exercise, isDragging, handle ->
                    RoutineExerciseRow(
                        exercise = exercise,
                        isDragging = isDragging,
                        handle = handle,
                        onRemove = { onRemove(exercise.id) },
                    )
                }

                Button(
                    onClick = onAddExercises,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(Spacing.s))
                    Text(stringResource(R.string.routine_add_exercises))
                }
            }

            if (!state.isNew) {
                TextButton(
                    onClick = { confirmDelete = true },
                    enabled = !state.isSaving,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(stringResource(R.string.routine_delete_action), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.routine_delete_title)) },
            text = { Text(stringResource(R.string.routine_delete_body)) },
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
private fun RoutineExerciseRow(
    exercise: Exercise,
    isDragging: Boolean,
    handle: Modifier,
    onRemove: () -> Unit,
) {
    // Sürüklenen satır kendi rengini ve gölgesini taşıdığı için ortak [GlCard] yerine kendi
    // Surface'ı duruyor; kenarlık öteki kartlarla aynı olsun diye elle veriliyor.
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, GrandLiftTheme.colors.divider),
        shadowElevation = if (isDragging) 6.dp else 0.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_drag_handle),
                contentDescription = stringResource(R.string.routine_drag),
                tint = GrandLiftTheme.colors.textTertiary,
                modifier = handle
                    .padding(start = Spacing.xs)
                    .padding(Spacing.m)
                    .size(20.dp),
            )
            Column(modifier = Modifier.weight(1f).padding(vertical = Spacing.m)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (exercise.isDeleted) {
                        stringResource(R.string.routine_exercise_deleted)
                    } else {
                        exerciseSubtitle(exercise)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (exercise.isDeleted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.action_remove),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E, heightDp = 900)
@Composable
private fun RoutineEditScreenPreview() {
    GrandLiftBarbellTheme {
        RoutineEditScreen(
            state = RoutineEditUiState(
                isNew = false,
                isLoading = false,
                name = "Push Day",
                exercises = SampleData.exercises.take(5),
            ),
            onClose = {}, onSave = {}, onNameChange = {}, onNoteChange = {}, onMove = { _, _ -> },
            onRemove = {}, onAddExercises = {}, onDelete = {},
        )
    }
}
