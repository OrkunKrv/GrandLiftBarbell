package com.example.grandliftbarbell.ui.stats

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.MuscleGroup
import com.example.grandliftbarbell.domain.model.volumeKg
import com.example.grandliftbarbell.ui.common.ChoiceChip
import com.example.grandliftbarbell.ui.common.GrandLiftTopBar
import com.example.grandliftbarbell.ui.common.RadarChart
import com.example.grandliftbarbell.ui.common.formatVolume
import com.example.grandliftbarbell.ui.common.label
import com.example.grandliftbarbell.ui.common.unitLabel
import com.example.grandliftbarbell.ui.preview.PreviewData
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing
import com.example.grandliftbarbell.ui.theme.tabular
import kotlin.math.roundToInt

@Composable
fun StatsRoute(
    onBack: () -> Unit,
    viewModel: StatsViewModel = viewModel(factory = StatsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StatsScreen(state = state, onBack = onBack, onPeriodSelect = viewModel::onPeriodSelect)
}

/**
 * İstatistik: seçilen dönemde hangi kas grubunun ne kadar çalıştığı (altıgen grafik) ve
 * grup başına hacim. Yoğunluk hacimden hesaplanır, en çok çalışan grup = 100.
 */
@Composable
fun StatsScreen(
    state: StatsUiState,
    onBack: () -> Unit,
    onPeriodSelect: (StatsPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { GrandLiftTopBar(title = stringResource(R.string.stats_title), onBack = onBack) },
    ) { padding ->
        if (state.isLoading) return@Scaffold
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    StatsPeriod.entries.forEach { p ->
                        ChoiceChip(text = stringResource(p.label), selected = p == state.period) { onPeriodSelect(p) }
                    }
                }
            }

            item { Summary(state) }

            item { BalanceCard(state) }

            if (state.hasVolume) {
                item { Breakdown(state) }
            }
        }
    }
}

@Composable
private fun Summary(state: StatsUiState) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(Spacing.l)) {
            SummaryStat(
                label = stringResource(R.string.stats_workouts),
                value = state.workoutCount.toString(),
                modifier = Modifier.weight(1f),
            )
            SummaryStat(
                label = stringResource(R.string.stat_volume),
                value = "${formatVolume(state.totalVolumeKg, state.weightUnit)} ${unitLabel(state.weightUnit)}",
                modifier = Modifier.weight(1.4f),
            )
            SummaryStat(
                label = stringResource(R.string.stat_sets),
                value = state.totalSets.toString(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.titleMedium.tabular)
    }
}

/** Altıgen grafik. Dönemde hacim yoksa boş kılavuz ve kısa bir açıklama gösterilir. */
@Composable
private fun BalanceCard(state: StatsUiState) {
    val labels = state.groups.map { stringResource(it.group.label) }
    val description = stringResource(
        R.string.stats_chart_description,
        state.groups.zip(labels).joinToString { (g, name) -> "$name ${g.relative.roundToInt()}" },
    )

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.l)) {
            RadarChart(
                values = state.groups.map { it.relative },
                labels = labels,
                description = description,
            )
            if (!state.hasVolume) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.s),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Text(
                        text = stringResource(R.string.stats_empty_title),
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.stats_empty_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** Grup başına hacim, çoktan aza. Çubuk, en çok çalışan gruba göre oran. */
@Composable
private fun Breakdown(state: StatsUiState) {
    val rows = state.groups.sortedByDescending { it.volumeKg }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(
            text = stringResource(R.string.stats_muscle_groups),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                rows.forEachIndexed { index, row ->
                    GroupRow(row, state)
                    if (index < rows.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = Spacing.l),
                            color = GrandLiftTheme.colors.divider,
                        )
                    }
                }
            }
        }
        Text(
            text = stringResource(R.string.stats_secondary_hint),
            style = MaterialTheme.typography.bodySmall,
            color = GrandLiftTheme.colors.textTertiary,
        )
    }
}

@Composable
private fun GroupRow(row: GroupVolume, state: StatsUiState) {
    val fraction by animateFloatAsState((row.relative / 100.0).toFloat(), tween(450), label = "bar")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(row.group.label),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(84.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(6.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
        Text(
            text = "${formatVolume(row.volumeKg, state.weightUnit)} ${unitLabel(state.weightUnit)}",
            style = MaterialTheme.typography.bodyMedium.tabular,
            color = if (row.volumeKg > 0) MaterialTheme.colorScheme.onSurface else GrandLiftTheme.colors.textTertiary,
            textAlign = TextAlign.End,
            modifier = Modifier.width(96.dp),
        )
    }
}

private val StatsPeriod.label: Int
    get() = when (this) {
        StatsPeriod.WEEK -> R.string.stats_period_week
        StatsPeriod.MONTH -> R.string.stats_period_month
        StatsPeriod.ALL -> R.string.stats_period_all
    }

@Preview(showBackground = true, backgroundColor = 0xFF0B111E, heightDp = 1100)
@Composable
private fun StatsScreenPreview() {
    val workouts = PreviewData.workouts
    val volumes = muscleGroupVolumes(workouts)
    val relative = normalize(volumes)
    GrandLiftBarbellTheme {
        StatsScreen(
            state = StatsUiState(
                isLoading = false,
                workoutCount = workouts.size,
                totalVolumeKg = workouts.sumOf { it.volumeKg },
                totalSets = workouts.sumOf { w -> w.exercises.sumOf { it.sets.size } },
                groups = MuscleGroup.entries.mapIndexed { i, g -> GroupVolume(g, volumes.getValue(g), relative[i]) },
            ),
            onBack = {},
            onPeriodSelect = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun StatsScreenEmptyPreview() {
    GrandLiftBarbellTheme {
        StatsScreen(state = StatsUiState(isLoading = false), onBack = {}, onPeriodSelect = {})
    }
}
