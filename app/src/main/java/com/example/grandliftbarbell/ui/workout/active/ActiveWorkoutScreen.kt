package com.example.grandliftbarbell.ui.workout.active

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.data.fake.SampleData
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.SetEntry
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.ui.common.EmptyState
import com.example.grandliftbarbell.ui.common.GrandLiftTopBar
import com.example.grandliftbarbell.ui.common.StatBlock
import com.example.grandliftbarbell.ui.common.formatDuration
import com.example.grandliftbarbell.ui.common.formatElapsed
import com.example.grandliftbarbell.ui.common.formatSet
import com.example.grandliftbarbell.ui.common.formatVolume
import com.example.grandliftbarbell.ui.common.unitLabel
import com.example.grandliftbarbell.ui.exercise.picker.PickedExercisesEffect
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing
import com.example.grandliftbarbell.ui.theme.tabular
import java.time.Duration
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun ActiveWorkoutRoute(
    onClosed: (saved: Boolean) -> Unit,
    onAddExercises: () -> Unit,
    resultHandle: SavedStateHandle,
    viewModel: ActiveWorkoutViewModel = viewModel(factory = ActiveWorkoutViewModel.Factory),
) {
    PickedExercisesEffect(resultHandle, viewModel::addExercises)
    val state = viewModel.uiState
    LaunchedEffect(state.closed) { state.closed?.let { onClosed(it == WorkoutClosed.SAVED) } }

    val defaultName = stringResource(R.string.active_default_name)
    ActiveWorkoutScreen(
        state = state,
        onFinish = { viewModel.finish(defaultName) },
        onDiscard = viewModel::discard,
        onAddExercises = onAddExercises,
        onRemoveExercise = viewModel::removeExercise,
        onAddSet = viewModel::addSet,
        onRemoveSet = viewModel::removeSet,
        onWeightChange = viewModel::onWeightChange,
        onRepsChange = viewModel::onRepsChange,
        onToggleDone = viewModel::toggleDone,
        onFillFromPrevious = viewModel::fillFromPrevious,
    )
}

private enum class WorkoutDialog { DISCARD, FINISH, NOTHING_DONE }

@Composable
fun ActiveWorkoutScreen(
    state: ActiveWorkoutUiState,
    onFinish: () -> Unit,
    onDiscard: () -> Unit,
    onAddExercises: () -> Unit,
    onRemoveExercise: (exerciseId: Long) -> Unit,
    onAddSet: (exerciseId: Long) -> Unit,
    onRemoveSet: (exerciseId: Long, setId: Long) -> Unit,
    onWeightChange: (exerciseId: Long, setId: Long, value: String) -> Unit,
    onRepsChange: (exerciseId: Long, setId: Long, value: String) -> Unit,
    onToggleDone: (exerciseId: Long, setId: Long) -> Unit,
    onFillFromPrevious: (exerciseId: Long, setId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dialog by rememberSaveable { mutableStateOf<WorkoutDialog?>(null) }
    // Geri tuşu antrenmanı sessizce kaybetmesin.
    BackHandler { dialog = WorkoutDialog.DISCARD }

    val requestFinish = {
        dialog = when {
            state.completedSets == 0 -> WorkoutDialog.NOTHING_DONE
            state.pendingSets > 0 -> WorkoutDialog.FINISH
            else -> null
        }
        if (dialog == null) onFinish()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            GrandLiftTopBar(
                title = when {
                    state.isEdit -> stringResource(R.string.active_edit_title)
                    else -> state.routineName ?: stringResource(R.string.active_default_name)
                },
                onBack = { dialog = WorkoutDialog.DISCARD },
                backIcon = R.drawable.ic_close,
                actions = {
                    Button(
                        onClick = requestFinish,
                        enabled = !state.isLoading && !state.isSaving,
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = Spacing.l),
                        modifier = Modifier
                            .padding(end = Spacing.s)
                            .height(36.dp),
                    ) { Text(stringResource(if (state.isEdit) R.string.action_save else R.string.active_finish)) }
                },
            )
        },
    ) { padding ->
        if (state.isLoading) return@Scaffold

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(bottom = Spacing.xxl),
        ) {
            item(key = "stats") {
                StatsBar(state = state)
                HorizontalDivider(color = GrandLiftTheme.colors.divider)
            }

            if (state.exercises.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        title = stringResource(R.string.active_empty_title),
                        body = stringResource(R.string.active_empty_body),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            items(state.exercises, key = { it.id }) { item ->
                ExerciseBlock(
                    item = item,
                    previous = state.previous[item.exercise.id].orEmpty(),
                    unit = state.weightUnit,
                    invalidSetIds = state.invalidSetIds,
                    onRemoveExercise = { onRemoveExercise(item.id) },
                    onAddSet = { onAddSet(item.id) },
                    onRemoveSet = { onRemoveSet(item.id, it) },
                    onWeightChange = { setId, value -> onWeightChange(item.id, setId, value) },
                    onRepsChange = { setId, value -> onRepsChange(item.id, setId, value) },
                    onToggleDone = { onToggleDone(item.id, it) },
                    onFillFromPrevious = { onFillFromPrevious(item.id, it) },
                )
            }

            item(key = "actions") {
                Column(
                    modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.l),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    Button(
                        onClick = onAddExercises,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(painterResource(R.drawable.ic_add), contentDescription = null, Modifier.size(18.dp))
                        Spacer(Modifier.width(Spacing.s))
                        Text(stringResource(R.string.active_add_exercise))
                    }
                    TextButton(
                        onClick = { dialog = WorkoutDialog.DISCARD },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(if (state.isEdit) R.string.active_discard_changes else R.string.active_discard),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }

    when (dialog) {
        WorkoutDialog.DISCARD -> ConfirmDialog(
            title = stringResource(if (state.isEdit) R.string.active_discard_changes_title else R.string.active_discard_title),
            body = stringResource(if (state.isEdit) R.string.active_discard_changes_body else R.string.active_discard_body),
            confirm = stringResource(R.string.active_discard_confirm),
            destructive = true,
            onConfirm = {
                dialog = null
                onDiscard()
            },
            onDismiss = { dialog = null },
        )
        WorkoutDialog.FINISH -> ConfirmDialog(
            title = stringResource(if (state.isEdit) R.string.active_save_title else R.string.active_finish_title),
            body = pluralStringResource(R.plurals.active_pending_sets, state.pendingSets, state.pendingSets),
            confirm = stringResource(if (state.isEdit) R.string.action_save else R.string.active_finish),
            onConfirm = {
                dialog = null
                onFinish()
            },
            onDismiss = { dialog = null },
        )
        WorkoutDialog.NOTHING_DONE -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.active_nothing_done_title)) },
            text = {
                Text(
                    stringResource(
                        if (state.isEdit) R.string.active_nothing_done_edit_body else R.string.active_nothing_done_body,
                    ),
                )
            },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.action_ok)) } },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
        null -> Unit
    }
}

/** Süre (canlı), hacim ve tamamlanan set sayısı. Hacim sadece ✓'lenmiş setlerden hesaplanır. */
@Composable
private fun StatsBar(state: ActiveWorkoutUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screen, vertical = Spacing.m),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
    ) {
        if (state.isEdit) {
            // Düzenlemede süre değişmez; kayıttaki değer gösterilir.
            state.durationMinutes?.let {
                StatBlock(label = stringResource(R.string.stat_duration), value = formatDuration(it))
            }
        } else {
            StatBlock(
                label = stringResource(R.string.stat_duration),
                value = elapsedText(state.startedAt),
                highlight = true,
            )
        }
        StatBlock(
            label = stringResource(R.string.stat_volume),
            value = "${formatVolume(state.volumeKg, state.weightUnit)} ${unitLabel(state.weightUnit)}",
        )
        StatBlock(label = stringResource(R.string.stat_sets), value = state.completedSets.toString())
    }
}

/** Her saniye güncellenir; sadece bu metni yeniden çizer. */
@Composable
private fun elapsedText(startedAt: Instant): String {
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(startedAt) {
        while (true) {
            now = Instant.now()
            delay(1_000)
        }
    }
    return formatElapsed(Duration.between(startedAt, now).seconds)
}


private val SetColumnWidth = 36.dp
private val DoneColumnWidth = 40.dp

/** "Önceki" sütunu, ağırlık ve tekrar kutularından biraz geniş: "72.5 × 10" sığsın. */
private const val PreviousColumnWeight = 1.3f

@Composable
private fun ExerciseBlock(
    item: ActiveExercise,
    previous: List<SetEntry>,
    unit: WeightUnit,
    invalidSetIds: Set<Long>,
    onRemoveExercise: () -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: (setId: Long) -> Unit,
    onWeightChange: (setId: Long, value: String) -> Unit,
    onRepsChange: (setId: Long, value: String) -> Unit,
    onToggleDone: (setId: Long) -> Unit,
    onFillFromPrevious: (setId: Long) -> Unit,
) {
    Column(modifier = Modifier.padding(top = Spacing.l)) {
        Row(
            modifier = Modifier.padding(start = Spacing.screen, end = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.exercise.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            ExerciseMenu(onRemove = onRemoveExercise)
        }

        // Sütun başlıkları: SET · ÖNCEKİ · KG · TEKRAR · ✓
        Row(
            modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ColumnLabel(stringResource(R.string.active_col_set), Modifier.width(SetColumnWidth))
            ColumnLabel(stringResource(R.string.active_col_previous), Modifier.weight(PreviousColumnWeight))
            // Birim etiketi her dilde "kg"/"lb"; ROOT ile büyütmek Türkçe "i" sorununa da takılmaz.
            val weightLabel = unitLabel(unit).uppercase(Locale.ROOT)
            ColumnLabel(
                text = if (item.exercise.isBodyweight) "+$weightLabel" else weightLabel,
                modifier = Modifier.weight(1f),
            )
            ColumnLabel(stringResource(R.string.active_col_reps), Modifier.weight(1f))
            Box(Modifier.width(DoneColumnWidth), contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = GrandLiftTheme.colors.textTertiary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        item.sets.forEachIndexed { index, set ->
            key(set.id) {
                SwipeToDeleteSet(onDelete = { onRemoveSet(set.id) }) {
                    SetRow(
                        number = index + 1,
                        set = set,
                        previous = previous.getOrNull(index),
                        exercise = item.exercise,
                        unit = unit,
                        isInvalid = set.id in invalidSetIds || set.isDoneButInvalid,
                        onWeightChange = { onWeightChange(set.id, it) },
                        onRepsChange = { onRepsChange(set.id, it) },
                        onToggleDone = { onToggleDone(set.id) },
                        onFillFromPrevious = { onFillFromPrevious(set.id) },
                    )
                }
            }
        }

        TextButton(
            onClick = onAddSet,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screen, vertical = Spacing.xs),
            colors = ButtonDefaults.textButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null, Modifier.size(16.dp))
            Spacer(Modifier.width(Spacing.xs))
            Text(stringResource(R.string.active_add_set))
        }
    }
}

@Composable
private fun ExerciseMenu(onRemove: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_more),
                contentDescription = stringResource(R.string.active_exercise_options),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.active_remove_exercise), color = MaterialTheme.colorScheme.error) },
                onClick = {
                    expanded = false
                    onRemove()
                },
            )
        }
    }
}

@Composable
private fun ColumnLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = GrandLiftTheme.colors.textTertiary,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

/** Seti sola kaydırınca siler. */
@Composable
private fun SwipeToDeleteSet(onDelete: () -> Unit, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        onDismiss = { if (it == SwipeToDismissBoxValue.EndToStart) onDelete() },
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = Spacing.xl),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.active_delete_set),
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
    ) { content() }
}

@Composable
private fun SetRow(
    number: Int,
    set: ActiveSet,
    previous: SetEntry?,
    exercise: Exercise,
    unit: WeightUnit,
    isInvalid: Boolean,
    onWeightChange: (String) -> Unit,
    onRepsChange: (String) -> Unit,
    onToggleDone: () -> Unit,
    onFillFromPrevious: () -> Unit,
) {
    val colors = GrandLiftTheme.colors
    // Satırın yeşile dönüşü anlık değil: ✓'e basınca rengin akması, hangi satırın tamamlandığını
    // göz takip edebilsin diye.
    val rowColor by animateColorAsState(
        targetValue = if (set.isDone) colors.successContainer else MaterialTheme.colorScheme.background,
        animationSpec = tween(durationMillis = SetFeedbackMs),
        label = "setRowBackground",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowColor)
            .padding(horizontal = Spacing.screen, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.titleSmall.tabular,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(SetColumnWidth),
        )
        PreviousCell(
            previous = previous,
            exercise = exercise,
            unit = unit,
            onClick = onFillFromPrevious,
            modifier = Modifier.weight(PreviousColumnWeight),
        )
        SetInput(
            value = set.weight,
            onValueChange = onWeightChange,
            placeholder = "0",
            keyboardType = KeyboardType.Decimal,
            isDone = set.isDone,
            isError = false,
            modifier = Modifier.weight(1f),
        )
        SetInput(
            value = set.reps,
            onValueChange = onRepsChange,
            placeholder = "",
            keyboardType = KeyboardType.Number,
            isDone = set.isDone,
            isError = isInvalid,
            modifier = Modifier.weight(1f),
        )
        DoneButton(done = set.isDone, onClick = onToggleDone)
    }
}

/**
 * Geçen seferki aynı sıradaki set, soluk renkte. Dokununca değerleri bu setin kutularına yazılır.
 * Geçen sefer bu kadar set yapılmadıysa (ya da hareket ilk kez yapılıyorsa) "—".
 */
@Composable
private fun PreviousCell(
    previous: SetEntry?,
    exercise: Exercise,
    unit: WeightUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = MaterialTheme.typography.bodyMedium.tabular
    val color = GrandLiftTheme.colors.textTertiary
    if (previous == null) {
        Text("—", style = style, color = color, textAlign = TextAlign.Center, modifier = modifier)
        return
    }
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = stringResource(R.string.active_use_previous), onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = formatSet(previous, exercise, unit, withUnit = false),
            style = style,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Set satırındaki küçük sayı kutusu. Tamamlanan sette zemini kaybolur, satırın yeşili görünür. */
@Composable
private fun SetInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    isDone: Boolean,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small
    val textStyle = MaterialTheme.typography.titleSmall.tabular.copy(
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
        modifier = modifier
            .height(34.dp)
            .clip(shape)
            .background(if (isDone) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, if (isError) MaterialTheme.colorScheme.error else Color.Transparent, shape),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(placeholder, style = textStyle.copy(color = GrandLiftTheme.colors.textTertiary))
                }
                inner()
            }
        },
    )
}

/** Set tamamlama geri bildiriminin süresi (satır rengi ve ✓ kutusu aynı ritimde döner). */
private const val SetFeedbackMs = 160

/**
 * Setin ✓ kutusu. Renk geçişinin yanında **titreşim** de verir: antrenman sırasında telefona
 * bakmadan, parmağın altından setin sayıldığı anlaşılsın diye.
 */
@Composable
private fun DoneButton(done: Boolean, onClick: () -> Unit) {
    val colors = GrandLiftTheme.colors
    val haptics = LocalHapticFeedback.current
    val container by animateColorAsState(
        targetValue = if (done) colors.success else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(durationMillis = SetFeedbackMs),
        label = "doneContainer",
    )
    val tint by animateColorAsState(
        targetValue = if (done) Color.White else colors.textTertiary,
        animationSpec = tween(durationMillis = SetFeedbackMs),
        label = "doneTint",
    )
    Box(
        modifier = Modifier.width(DoneColumnWidth),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(MaterialTheme.shapes.small)
                .background(container)
                .clickable {
                    haptics.performHapticFeedback(
                        if (done) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn,
                    )
                    onClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = stringResource(if (done) R.string.active_set_undo else R.string.active_set_done),
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirm, color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E, heightDp = 900)
@Composable
private fun ActiveWorkoutScreenPreview() {
    val bench = SampleData.exercises.first()
    val pullUp = SampleData.exercises.first { it.isBodyweight }
    GrandLiftBarbellTheme {
        ActiveWorkoutScreen(
            state = ActiveWorkoutUiState(
                isLoading = false,
                routineName = "Push Day",
                startedAt = Instant.now().minusSeconds(1_465),
                bodyWeightKg = 80.0,
                exercises = listOf(
                    ActiveExercise(
                        id = 1,
                        exercise = bench,
                        sets = listOf(
                            ActiveSet(10, "60", "10", isDone = true),
                            ActiveSet(11, "60", "8", isDone = true),
                            ActiveSet(12, "60", "8"),
                        ),
                    ),
                    ActiveExercise(id = 2, exercise = pullUp, sets = listOf(ActiveSet(20, "", ""))),
                ),
                invalidSetIds = setOf(20),
                previous = mapOf(
                    bench.id to listOf(SetEntry(57.5, 10), SetEntry(57.5, 8)),
                    pullUp.id to listOf(SetEntry(0.0, 9)),
                ),
            ),
            onFinish = {}, onDiscard = {}, onAddExercises = {}, onRemoveExercise = {}, onAddSet = {},
            onRemoveSet = { _, _ -> }, onWeightChange = { _, _, _ -> }, onRepsChange = { _, _, _ -> },
            onToggleDone = { _, _ -> }, onFillFromPrevious = { _, _ -> },
        )
    }
}
