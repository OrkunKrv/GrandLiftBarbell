package com.example.grandliftbarbell.ui.workout

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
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
import com.example.grandliftbarbell.ui.common.GlCard
import com.example.grandliftbarbell.ui.common.SectionTitle
import com.example.grandliftbarbell.ui.common.TabHeader
import com.example.grandliftbarbell.ui.preview.PreviewData
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.Spacing

@Composable
fun WorkoutTabRoute(
    onStartEmptyWorkout: () -> Unit,
    onNewRoutine: () -> Unit,
    onEditRoutine: (routineId: Long) -> Unit,
    onStartRoutine: (routineId: Long) -> Unit,
    viewModel: WorkoutTabViewModel = viewModel(factory = WorkoutTabViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WorkoutTabScreen(
        state = state,
        onStartEmptyWorkout = onStartEmptyWorkout,
        onNewRoutine = onNewRoutine,
        onEditRoutine = onEditRoutine,
        onStartRoutine = onStartRoutine,
    )
}

@Composable
fun WorkoutTabScreen(
    state: WorkoutTabUiState,
    onStartEmptyWorkout: () -> Unit,
    onNewRoutine: () -> Unit,
    onEditRoutine: (routineId: Long) -> Unit,
    onStartRoutine: (routineId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val scrolled by remember { derivedStateOf { listState.canScrollBackward } }

    Column(modifier = modifier.fillMaxSize()) {
        TabHeader(title = stringResource(R.string.workout_title), scrolled = scrolled)
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = Spacing.l),
        ) {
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
                    onEdit = { onEditRoutine(routine.id) },
                    modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs + 2.dp),
                )
            }
        }
    }
}

@Composable
private fun RoutineCard(routine: Routine, onStart: () -> Unit, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    GlCard(modifier = modifier.fillMaxWidth()) {
        // Sağ kenar boşluğu dar tutuldu: düzenle ikonunun dokunma alanı (48 dp) kendi boşluğunu
        // zaten taşıyor, üstüne kart boşluğu da eklenince ikon kenardan kopuyordu.
        Column(
            modifier = Modifier.padding(
                start = Spacing.l,
                end = Spacing.s,
                top = Spacing.l,
                bottom = Spacing.l,
            ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onEdit) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit),
                        contentDescription = stringResource(R.string.routine_edit_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (routine.exercises.isNotEmpty()) {
                Text(
                    text = routine.exercises.joinToString { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = Spacing.s),
                )
            }
            Button(
                onClick = onStart,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.m, end = Spacing.s)
                    .height(ActionButtonHeight),
            ) {
                Text(stringResource(R.string.workout_start_routine))
            }
        }
    }
}

/**
 * Tam genişlikteki asıl aksiyonların ortak yüksekliği. Material'in varsayılanı (40 dp) bu kadar
 * geniş bir butonda ince kalıyor.
 */
private val ActionButtonHeight = 46.dp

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
        modifier = modifier
            .fillMaxWidth()
            .height(ActionButtonHeight),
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
            onEditRoutine = {},
            onStartRoutine = {},
        )
    }
}
