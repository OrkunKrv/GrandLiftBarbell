package com.example.grandliftbarbell.ui.exercise.deleted

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.data.fake.SampleData
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.ui.common.EmptyState
import com.example.grandliftbarbell.ui.common.GrandLiftTopBar
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun DeletedExercisesRoute(
    onBack: () -> Unit,
    onExerciseClick: (exerciseId: Long) -> Unit,
    viewModel: DeletedExercisesViewModel = viewModel(factory = DeletedExercisesViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val restoredName = viewModel.restoredName
    val restoredMessage = restoredName?.let { stringResource(R.string.deleted_restored_message, it) }
    LaunchedEffect(restoredMessage) {
        if (restoredMessage != null) {
            // Önce gösterilir, sonra temizlenir; tersi bu efekti iptal edip mesajı yutardı.
            snackbarHostState.showSnackbar(restoredMessage)
            viewModel.onRestoredMessageShown()
        }
    }

    DeletedExercisesScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onExerciseClick = onExerciseClick,
        onRestore = viewModel::restore,
    )
}

@Composable
fun DeletedExercisesScreen(
    state: DeletedExercisesUiState,
    onBack: () -> Unit,
    onExerciseClick: (exerciseId: Long) -> Unit,
    onRestore: (Exercise) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier,
        topBar = { GrandLiftTopBar(title = stringResource(R.string.deleted_title), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        when {
            state.isLoading -> Unit
            state.exercises.isEmpty() -> EmptyState(
                title = stringResource(R.string.deleted_empty),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(padding),
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = padding,
            ) {
                itemsIndexed(state.exercises, key = { _, it -> it.id }) { index, exercise ->
                    DeletedRow(
                        exercise = exercise,
                        onClick = { onExerciseClick(exercise.id) },
                        onRestore = { onRestore(exercise) },
                    )
                    if (index < state.exercises.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = Spacing.screen),
                            color = GrandLiftTheme.colors.divider,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeletedRow(exercise: Exercise, onClick: () -> Unit, onRestore: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = Spacing.screen, end = Spacing.s, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            exercise.deletedAt?.let {
                Text(
                    text = stringResource(R.string.deleted_on, formatDeletedDate(it)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = onRestore) { Text(stringResource(R.string.action_restore)) }
    }
}

@Composable
private fun formatDeletedDate(instant: Instant): String {
    val locale = LocalConfiguration.current.locales[0]
    return DateTimeFormatter.ofPattern("d MMM yyyy", locale).format(instant.atZone(ZoneId.systemDefault()))
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun DeletedExercisesScreenPreview() {
    val now = Instant.now()
    GrandLiftBarbellTheme {
        DeletedExercisesScreen(
            state = DeletedExercisesUiState(
                isLoading = false,
                exercises = SampleData.exercises.take(3).mapIndexed { i, e ->
                    e.copy(deletedAt = now.minus(i * 3L, ChronoUnit.DAYS))
                },
            ),
            onBack = {}, onExerciseClick = {}, onRestore = {},
        )
    }
}
