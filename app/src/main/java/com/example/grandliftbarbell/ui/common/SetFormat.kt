package com.example.grandliftbarbell.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.SetEntry
import com.example.grandliftbarbell.domain.model.WeightUnit

/** "60 kg × 10"; vücut ağırlığı hareketlerinde "+10 kg × 8" ya da "8 tekrar". */
@Composable
fun formatSet(set: SetEntry, exercise: Exercise, unit: WeightUnit): String {
    val weight = stringResource(R.string.weight_with_unit, formatWeight(set.weightKg, unit), unitLabel(unit))
    return when {
        !exercise.isBodyweight -> stringResource(R.string.set_weight_reps, weight, set.reps)
        set.weightKg > 0 -> stringResource(R.string.set_added_weight_reps, weight, set.reps)
        else -> pluralStringResource(R.plurals.reps_count, set.reps, set.reps)
    }
}
