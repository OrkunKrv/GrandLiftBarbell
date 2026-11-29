package com.example.grandliftbarbell.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.model.WorkoutSession
import com.example.grandliftbarbell.domain.model.volumeKg
import com.example.grandliftbarbell.ui.common.formatDuration
import com.example.grandliftbarbell.ui.common.formatVolume
import com.example.grandliftbarbell.ui.common.formatWorkoutDate
import com.example.grandliftbarbell.ui.common.unitLabel
import com.example.grandliftbarbell.ui.preview.PreviewData
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing
import com.example.grandliftbarbell.ui.theme.tabular

private const val MAX_EXERCISE_LINES = 4

/** Bitmiş bir antrenmanın özeti: ad, tarih, süre/hacim/set ve hareket listesi. Geçmiş ekranında da kullanılacak. */
@Composable
fun WorkoutSummaryCard(
    workout: WorkoutSession,
    weightUnit: WeightUnit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(Spacing.l)) {
            Text(
                text = workout.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = formatWorkoutDate(workout.startedAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.padding(top = Spacing.m),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
            ) {
                workout.durationMinutes?.let {
                    Stat(label = stringResource(R.string.stat_duration), value = formatDuration(it))
                }
                Stat(
                    label = stringResource(R.string.stat_volume),
                    value = "${formatVolume(workout.volumeKg, weightUnit)} ${unitLabel(weightUnit)}",
                )
                Stat(
                    label = stringResource(R.string.stat_sets),
                    value = workout.exercises.sumOf { it.sets.size }.toString(),
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = Spacing.m),
                color = GrandLiftTheme.colors.divider,
            )

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                workout.exercises.take(MAX_EXERCISE_LINES).forEach { item ->
                    Text(
                        text = stringResource(R.string.sets_times_exercise, item.sets.size, item.exercise.name),
                        style = MaterialTheme.typography.bodyMedium.tabular,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val hidden = workout.exercises.size - MAX_EXERCISE_LINES
                if (hidden > 0) {
                    Text(
                        text = pluralStringResource(R.plurals.more_exercises, hidden, hidden),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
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
        Text(text = value, style = MaterialTheme.typography.bodyMedium.tabular)
    }
}

@Preview
@Composable
private fun WorkoutSummaryCardPreview() {
    GrandLiftBarbellTheme {
        WorkoutSummaryCard(workout = PreviewData.workouts.first(), weightUnit = WeightUnit.KG)
    }
}
