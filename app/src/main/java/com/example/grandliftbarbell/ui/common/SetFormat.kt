package com.example.grandliftbarbell.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.SetEntry
import com.example.grandliftbarbell.domain.model.WeightUnit

/**
 * "60 kg × 10"; vücut ağırlığı hareketlerinde "+10 kg × 8" ya da "8 tekrar".
 * [withUnit] `false` ise birim yazılmaz ("60 × 10"); birimin sütun başlığında olduğu dar yerler için.
 */
@Composable
fun formatSet(set: SetEntry, exercise: Exercise, unit: WeightUnit, withUnit: Boolean = true): String {
    val number = formatWeight(set.weightKg, unit)
    val weight = if (withUnit) stringResource(R.string.weight_with_unit, number, unitLabel(unit)) else number
    return when {
        !exercise.isBodyweight -> stringResource(R.string.set_weight_reps, weight, set.reps)
        set.weightKg > 0 -> stringResource(R.string.set_added_weight_reps, weight, set.reps)
        else -> pluralStringResource(R.plurals.reps_count, set.reps, set.reps)
    }
}
