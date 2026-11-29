package com.example.grandliftbarbell.ui.exercise.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.data.fake.SampleData
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.MuscleGroup
import com.example.grandliftbarbell.ui.common.EmptyState
import com.example.grandliftbarbell.ui.common.GrandLiftTopBar
import com.example.grandliftbarbell.ui.common.TopBarIconButton
import com.example.grandliftbarbell.ui.common.label
import com.example.grandliftbarbell.ui.exercise.exerciseSubtitle
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing
import java.util.Locale

@Composable
fun ExerciseListRoute(
    onBack: () -> Unit,
    onExerciseClick: (exerciseId: Long) -> Unit,
    onAddExercise: () -> Unit,
    onOpenDeleted: () -> Unit,
    viewModel: ExerciseListViewModel = viewModel(factory = ExerciseListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ExerciseListScreen(
        state = state,
        query = viewModel.query,
        onQueryChange = viewModel::onQueryChange,
        onGroupClick = viewModel::onGroupClick,
        onBack = onBack,
        onExerciseClick = onExerciseClick,
        onAddExercise = onAddExercise,
        onOpenDeleted = onOpenDeleted,
    )
}

@Composable
fun ExerciseListScreen(
    state: ExerciseListUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onGroupClick: (MuscleGroup?) -> Unit,
    onBack: () -> Unit,
    onExerciseClick: (exerciseId: Long) -> Unit,
    onAddExercise: () -> Unit,
    onOpenDeleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            GrandLiftTopBar(
                title = stringResource(R.string.exercises_title),
                onBack = onBack,
                actions = {
                    TopBarIconButton(
                        icon = R.drawable.ic_add,
                        contentDescription = stringResource(R.string.action_add_exercise),
                        onClick = onAddExercise,
                    )
                },
            )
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
                DeletedFooter(count = state.deletedCount, onClick = onOpenDeleted)
                return@Column
            }

            SearchField(
                query = query,
                onQueryChange = onQueryChange,
                modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs),
            )
            GroupFilter(selected = state.selectedGroup, onClick = onGroupClick)

            if (state.exercises.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.exercises_no_results),
                    modifier = Modifier.fillMaxWidth(),
                )
                // Aranan hareket silinmiş olabilir; Silinenler'e buradan da ulaşılsın.
                DeletedFooter(count = state.deletedCount, onClick = onOpenDeleted)
            } else {
                ExerciseList(
                    exercises = state.exercises,
                    onExerciseClick = onExerciseClick,
                    footer = { DeletedFooter(count = state.deletedCount, onClick = onOpenDeleted) },
                )
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.exercises_search)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.action_clear))
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        shape = MaterialTheme.shapes.medium,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

@Composable
private fun GroupFilter(selected: MuscleGroup?, onClick: (MuscleGroup?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Spacing.screen),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        item {
            GroupChip(stringResource(R.string.exercises_filter_all), selected == null) { onClick(null) }
        }
        items(MuscleGroup.entries) { group ->
            GroupChip(stringResource(group.label), selected == group) { onClick(group) }
        }
    }
}

@Composable
private fun GroupChip(text: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text) },
        shape = MaterialTheme.shapes.small,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline,
            selectedBorderColor = Color.Transparent,
        ),
    )
}

/** Alfabetik liste; her baş harf için küçük bir başlık. */
@Composable
private fun ExerciseList(
    exercises: List<Exercise>,
    onExerciseClick: (Long) -> Unit,
    footer: @Composable () -> Unit,
) {
    val sections = exercises.groupBy { it.name.first().uppercase(Locale.ROOT) }
    LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xl)) {
        sections.forEach { (letter, items) ->
            stickyHeader(key = "header-$letter") {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelMedium,
                    color = GrandLiftTheme.colors.textTertiary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = Spacing.screen, vertical = Spacing.xs + Spacing.xs),
                )
            }
            items.forEachIndexed { index, exercise ->
                item(key = exercise.id) {
                    ExerciseRow(exercise = exercise, onClick = { onExerciseClick(exercise.id) })
                    if (index < items.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = Spacing.screen),
                            color = GrandLiftTheme.colors.divider,
                        )
                    }
                }
            }
        }
        item(key = "footer") { footer() }
    }
}

/** Listenin en altında, silinmiş hareket varsa görünen küçük satır. */
@Composable
private fun DeletedFooter(count: Int, onClick: () -> Unit) {
    if (count == 0) return
    TextButton(
        onClick = onClick,
        modifier = Modifier.padding(horizontal = Spacing.s, vertical = Spacing.m),
    ) {
        Text(
            text = stringResource(R.string.exercises_deleted_footer, count),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ExerciseRow(exercise: Exercise, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.screen, vertical = Spacing.m),
    ) {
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
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun ExerciseListScreenPreview() {
    GrandLiftBarbellTheme {
        ExerciseListScreen(
            state = ExerciseListUiState(
                isLoading = false,
                exercises = SampleData.exercises.sortedBy { it.name },
                totalCount = SampleData.exercises.size,
            ),
            query = "",
            onQueryChange = {},
            onGroupClick = {},
            onBack = {},
            onExerciseClick = {},
            onAddExercise = {},
            onOpenDeleted = {},
        )
    }
}
