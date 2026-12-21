package com.example.grandliftbarbell.ui.exercise.detail

import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.data.fake.SampleData
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.ui.common.ChoiceChip
import com.example.grandliftbarbell.ui.common.GrandLiftTopBar
import com.example.grandliftbarbell.ui.common.LineChart
import com.example.grandliftbarbell.ui.common.TopBarIconButton
import com.example.grandliftbarbell.ui.common.formatShortDate
import com.example.grandliftbarbell.ui.common.formatVolume
import com.example.grandliftbarbell.ui.common.formatSet
import com.example.grandliftbarbell.ui.common.formatWeight
import com.example.grandliftbarbell.ui.common.formatWorkoutDate
import com.example.grandliftbarbell.ui.common.label
import com.example.grandliftbarbell.ui.common.unitLabel
import com.example.grandliftbarbell.ui.exercise.ExerciseVideo
import com.example.grandliftbarbell.ui.exercise.ExerciseVideoDialog
import com.example.grandliftbarbell.ui.exercise.MuscleRole
import com.example.grandliftbarbell.ui.exercise.MuscleTagRow
import com.example.grandliftbarbell.ui.exercise.anatomy.ExerciseFormDemo
import com.example.grandliftbarbell.ui.exercise.anatomy.MuscleMap
import com.example.grandliftbarbell.ui.exercise.anatomy.formDemoFor
import com.example.grandliftbarbell.ui.exercise.exerciseSubtitle
import com.example.grandliftbarbell.ui.preview.PreviewData
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing
import com.example.grandliftbarbell.ui.theme.tabular
import java.time.Instant
import kotlin.math.roundToInt

@Composable
fun ExerciseDetailRoute(
    onBack: () -> Unit,
    onEdit: (exerciseId: Long) -> Unit,
    onOpenWorkout: (workoutId: Long) -> Unit,
    onAnalyzeForm: (exerciseId: Long) -> Unit,
    viewModel: ExerciseDetailViewModel = viewModel(factory = ExerciseDetailViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Hareket bulunamadıysa (örn. geçersiz id) gösterilecek bir şey yok.
    LaunchedEffect(state) { if (!state.isLoading && state.exercise == null) onBack() }

    ExerciseDetailScreen(
        state = state,
        onBack = onBack,
        onEdit = onEdit,
        onOpenWorkout = onOpenWorkout,
        onAnalyzeForm = onAnalyzeForm,
        onMetricSelect = viewModel::onMetricSelect,
        onRestore = viewModel::restore,
    )
}

/**
 * Hareket detayı: kişinin bu hareketteki gelişimi (grafik), rekorları ve geçmiş setleri.
 * Kaslar ve açıklama en altta. Silme bu ekranda değil, düzenleme formunun altında.
 */
@Composable
fun ExerciseDetailScreen(
    state: ExerciseDetailUiState,
    onBack: () -> Unit,
    onEdit: (exerciseId: Long) -> Unit,
    onOpenWorkout: (workoutId: Long) -> Unit,
    onAnalyzeForm: (exerciseId: Long) -> Unit,
    onMetricSelect: (ExerciseMetric) -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val exercise = state.exercise

    Scaffold(
        modifier = modifier,
        topBar = {
            GrandLiftTopBar(
                title = "",
                onBack = onBack,
                actions = {
                    if (exercise != null && !exercise.isDeleted) {
                        TopBarIconButton(R.drawable.ic_edit, stringResource(R.string.action_edit)) { onEdit(exercise.id) }
                    }
                },
            )
        },
    ) { padding ->
        if (exercise == null) return@Scaffold
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            if (exercise.isDeleted) item { DeletedBanner(onRestore = onRestore) }

            item { Header(exercise) }

            if (state.sessions.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.exercise_no_history),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                item {
                    ProgressCard(state = state, onMetricSelect = onMetricSelect)
                }
                item {
                    Section(title = stringResource(R.string.exercise_records)) {
                        RecordsCard(records = state.records, exercise = exercise, unit = state.weightUnit)
                    }
                }
                item {
                    SectionTitle(stringResource(R.string.exercise_history))
                }
                items(state.sessions, key = { it.workoutId }) { session ->
                    SessionCard(
                        session = session,
                        exercise = exercise,
                        unit = state.weightUnit,
                        onClick = { onOpenWorkout(session.workoutId) },
                    )
                }
            }

            item {
                Section(title = stringResource(R.string.exercise_about)) {
                    About(
                        exercise = exercise,
                        videoUri = state.videoUri,
                        onAnalyzeForm = { onAnalyzeForm(exercise.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(exercise: Exercise) {
    Column {
        Text(text = exercise.name, style = MaterialTheme.typography.headlineSmall)
        val subtitle = exerciseSubtitle(exercise)
        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------- Grafik ----------

@Composable
private fun ProgressCard(state: ExerciseDetailUiState, onMetricSelect: (ExerciseMetric) -> Unit) {
    val metric = state.selectedMetric ?: return
    val points = state.chart
    // Varsayılan olarak son antrenman seçili; ölçü değişince sıfırlanır.
    var selected by remember(points) { mutableIntStateOf(points.lastIndex) }
    val unit = state.weightUnit

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(vertical = Spacing.l)) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = Spacing.l),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                items(state.metrics) { m ->
                    ChoiceChip(text = stringResource(m.label), selected = m == metric) { onMetricSelect(m) }
                }
            }

            points.getOrNull(selected)?.let { point ->
                Column(modifier = Modifier.padding(start = Spacing.l, end = Spacing.l, top = Spacing.l)) {
                    Text(
                        text = formatMetricValue(point.value, metric, unit),
                        style = MaterialTheme.typography.headlineSmall.tabular,
                    )
                    Text(
                        text = formatWorkoutDate(point.date),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            LineChart(
                values = points.map { it.value },
                selectedIndex = selected,
                onSelect = { selected = it },
                formatAxis = { formatAxisValue(it, metric, unit) },
                modifier = Modifier.padding(start = Spacing.l, end = Spacing.m, top = Spacing.m),
            )

            if (points.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = Spacing.l, end = Spacing.l + 44.dp),
                ) {
                    val style = MaterialTheme.typography.labelSmall.tabular
                    val color = GrandLiftTheme.colors.textTertiary
                    Text(formatShortDate(points.first().date), style = style, color = color, modifier = Modifier.weight(1f))
                    Text(formatShortDate(points.last().date), style = style, color = color, textAlign = TextAlign.End)
                }
            }
        }
    }
}

// ---------- Rekorlar ----------

@Composable
private fun RecordsCard(records: List<PersonalRecord>, exercise: Exercise, unit: WeightUnit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            records.forEachIndexed { index, record ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.l, vertical = Spacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = stringResource(record.metric.label), style = MaterialTheme.typography.bodyMedium)
                        val detail = listOfNotNull(
                            record.set?.let { formatSet(it, exercise, unit) },
                            formatWorkoutDate(record.date),
                        ).joinToString(" · ")
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = GrandLiftTheme.colors.textTertiary,
                        )
                    }
                    Text(
                        text = formatMetricValue(record.value, record.metric, unit),
                        style = MaterialTheme.typography.titleMedium.tabular,
                    )
                }
                if (index < records.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = Spacing.l),
                        color = GrandLiftTheme.colors.divider,
                    )
                }
            }
        }
    }
}

// ---------- Geçmiş ----------

@Composable
private fun SessionCard(session: ExerciseSession, exercise: Exercise, unit: WeightUnit, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.l)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = session.workoutName,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatWorkoutDate(session.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(
                modifier = Modifier.padding(top = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                session.sets.forEachIndexed { i, set ->
                    Row {
                        Text(
                            text = "${i + 1}",
                            style = MaterialTheme.typography.bodyMedium.tabular,
                            color = GrandLiftTheme.colors.textTertiary,
                            modifier = Modifier.width(28.dp),
                        )
                        Text(
                            text = formatSet(set, exercise, unit),
                            style = MaterialTheme.typography.bodyMedium.tabular,
                        )
                    }
                }
            }
        }
    }
}

// ---------- Hakkında ----------

@Composable
private fun About(exercise: Exercise, videoUri: Uri?, onAnalyzeForm: () -> Unit) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        // Önce kullanıcının kendi videosu; yoksa hareketin adına karşılık gelen yerleşik animasyon.
        val formDemo = if (videoUri == null) remember(exercise.name) { formDemoFor(exercise.name) } else null
        if (videoUri != null) {
            var fullscreen by rememberSaveable { mutableStateOf(false) }
            ExerciseVideo(uri = videoUri, onClick = { fullscreen = true }, playing = !fullscreen)
            if (fullscreen) {
                ExerciseVideoDialog(uri = videoUri, onDismiss = { fullscreen = false })
            }
        } else if (formDemo != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                ExerciseFormDemo(demo = formDemo, modifier = Modifier.padding(Spacing.m))
            }
        }

        // Form analizi (Faz 7). Videonun ve yerleşik animasyonun hemen altında: ikisi de "nasıl
        // görünmeli" sorusunu yanıtlıyor, bu düğme "seninki nasıl görünüyor" tarafı.
        // Kamerası olmayan cihazda çizilmiyor, tıpkı düzenleme formundaki çekim düğmesi gibi.
        // Silinmiş harekette de yok: düzenleme gibi analiz de geri getirilmesini bekliyor.
        val hasCamera = remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
        if (hasCamera && !exercise.isDeleted) {
            OutlinedButton(
                onClick = onAnalyzeForm,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_camera),
                    contentDescription = null,
                    modifier = Modifier.size(Spacing.l),
                )
                Spacer(Modifier.width(Spacing.s))
                Text(stringResource(R.string.form_analysis_open))
            }
        }
        if (exercise.primaryMuscles.isNotEmpty() || exercise.secondaryMuscles.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                MuscleMap(
                    primary = exercise.primaryMuscles,
                    secondary = exercise.secondaryMuscles,
                    modifier = Modifier.padding(horizontal = Spacing.xxl + Spacing.l, vertical = Spacing.l),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                MuscleTagRow(exercise.primaryMuscles, MuscleRole.PRIMARY)
                if (exercise.secondaryMuscles.isNotEmpty()) {
                    MuscleTagRow(exercise.secondaryMuscles, MuscleRole.SECONDARY)
                }
            }
        }
        if (exercise.description.isBlank()) {
            Text(
                text = stringResource(R.string.exercise_no_description),
                style = MaterialTheme.typography.bodyMedium,
                color = GrandLiftTheme.colors.textTertiary,
            )
        } else {
            Text(text = exercise.description, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun DeletedBanner(onRestore: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Text(text = stringResource(R.string.exercise_deleted_banner), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onRestore, shape = MaterialTheme.shapes.small) {
                Text(stringResource(R.string.action_restore))
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        SectionTitle(title)
        content()
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

// ---------- Biçimlendirme ----------

private val ExerciseMetric.label: Int
    get() = when (this) {
        ExerciseMetric.HEAVIEST_WEIGHT -> R.string.metric_heaviest_weight
        ExerciseMetric.ONE_REP_MAX -> R.string.metric_one_rep_max
        ExerciseMetric.BEST_SET_VOLUME -> R.string.metric_best_set_volume
        ExerciseMetric.SESSION_VOLUME -> R.string.metric_session_volume
        ExerciseMetric.MOST_REPS -> R.string.metric_most_reps
        ExerciseMetric.TOTAL_REPS -> R.string.metric_total_reps
    }

private val ExerciseMetric.isVolume: Boolean
    get() = this == ExerciseMetric.BEST_SET_VOLUME || this == ExerciseMetric.SESSION_VOLUME

/** "72.5 kg", "5,402 kg", "12 tekrar" */
@Composable
private fun formatMetricValue(value: Double, metric: ExerciseMetric, unit: WeightUnit): String = when {
    !metric.isWeight -> value.roundToInt().let { pluralStringResource(R.plurals.reps_count, it, it) }
    metric.isVolume -> stringResource(R.string.weight_with_unit, formatVolume(value, unit), unitLabel(unit))
    else -> stringResource(R.string.weight_with_unit, formatWeight(value, unit), unitLabel(unit))
}

/** Eksen etiketi: birimsiz, kısa. */
private fun formatAxisValue(value: Double, metric: ExerciseMetric, unit: WeightUnit): String = when {
    !metric.isWeight -> value.roundToInt().toString()
    metric.isVolume -> formatVolume(value, unit)
    else -> formatWeight(value, unit)
}

// ---------- Önizleme ----------

@Preview(showBackground = true, backgroundColor = 0xFF0B111E, heightDp = 1400)
@Composable
private fun ExerciseDetailScreenPreview() {
    val exercise = SampleData.exercises.first()
    val sessions = exerciseSessions(exercise.id, PreviewData.workouts)
    val metric = metricsFor(exercise).first()
    GrandLiftBarbellTheme {
        ExerciseDetailScreen(
            state = ExerciseDetailUiState(
                isLoading = false,
                exercise = exercise,
                sessions = sessions,
                records = personalRecords(exercise, sessions),
                metrics = metricsFor(exercise),
                selectedMetric = metric,
                chart = chartPoints(metric, exercise, sessions),
            ),
            onBack = {}, onEdit = {}, onOpenWorkout = {}, onAnalyzeForm = {}, onMetricSelect = {}, onRestore = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun ExerciseDetailNoHistoryPreview() {
    GrandLiftBarbellTheme {
        ExerciseDetailScreen(
            state = ExerciseDetailUiState(
                isLoading = false,
                exercise = SampleData.exercises.first().copy(deletedAt = Instant.now()),
            ),
            onBack = {}, onEdit = {}, onOpenWorkout = {}, onAnalyzeForm = {}, onMetricSelect = {}, onRestore = {},
        )
    }
}
