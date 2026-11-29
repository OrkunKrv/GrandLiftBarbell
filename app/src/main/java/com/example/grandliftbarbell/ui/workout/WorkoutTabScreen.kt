package com.example.grandliftbarbell.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.Routine
import com.example.grandliftbarbell.ui.common.SectionTitle
import com.example.grandliftbarbell.ui.common.TabHeader
import com.example.grandliftbarbell.ui.preview.PreviewData
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.Spacing

@Composable
fun WorkoutTabRoute(
    onStartEmptyWorkout: () -> Unit,
    onNewRoutine: () -> Unit,
    onStartRoutine: (routineId: Long) -> Unit,
    viewModel: WorkoutTabViewModel = viewModel(factory = WorkoutTabViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WorkoutTabScreen(
        state = state,
        onStartEmptyWorkout = onStartEmptyWorkout,
        onNewRoutine = onNewRoutine,
        onStartRoutine = onStartRoutine,
    )
}

@Composable
fun WorkoutTabScreen(
    state: WorkoutTabUiState,
    onStartEmptyWorkout: () -> Unit,
    onNewRoutine: () -> Unit,
    onStartRoutine: (routineId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = Spacing.l),
    ) {
        item { TabHeader(title = stringResource(R.string.workout_title)) }

        item {
            Column(modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.s)) {
                SectionTitle(text = stringResource(R.string.workout_quick_start))
                Spacer(Modifier.height(Spacing.s))
                SecondaryButton(
                    text = stringResource(R.string.workout_start_empty),
                    onClick = onStartEmptyWorkout,
                )
            }
        }

        item {
            SectionTitle(
                text = stringResource(R.string.workout_routines),
                modifier = Modifier.padding(start = Spacing.screen, end = Spacing.xs, top = Spacing.l),
                action = {
                    TextButton(onClick = onNewRoutine) {
                        Icon(painterResource(R.drawable.ic_add), contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.width(Spacing.xs))
                        Text(stringResource(R.string.workout_new_routine))
                    }
                },
            )
        }

        if (!state.isLoading && state.routines.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.workout_routines_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.s),
                )
            }
        }

        items(state.routines, key = { it.id }) { routine ->
            RoutineCard(
                routine = routine,
                onStart = { onStartRoutine(routine.id) },
                modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs + 2.dp),
            )
        }
    }
}

@Composable
private fun RoutineCard(routine: Routine, onStart: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(Spacing.l)) {
            Text(
                text = routine.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (routine.exercises.isNotEmpty()) {
                Text(
                    text = routine.exercises.joinToString { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
            }
            Button(
                onClick = onStart,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.m),
            ) {
                Text(stringResource(R.string.workout_start_routine))
            }
        }
    }
}

/** Gri zeminli, tam genişlik buton. Vurgu rengi asıl aksiyona ("Rutini başlat") ayrıldığı için. */
@Composable
private fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Icon(painterResource(R.drawable.ic_add), contentDescription = null, Modifier.size(18.dp))
        Spacer(Modifier.width(Spacing.s))
        Text(text)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun WorkoutTabScreenPreview() {
    GrandLiftBarbellTheme {
        WorkoutTabScreen(
            state = WorkoutTabUiState(isLoading = false, routines = PreviewData.routines),
            onStartEmptyWorkout = {},
            onNewRoutine = {},
            onStartRoutine = {},
        )
    }
}
