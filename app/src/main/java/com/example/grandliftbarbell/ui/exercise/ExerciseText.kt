package com.example.grandliftbarbell.ui.exercise

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.Equipment
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.ui.common.label

/** Listede ve detay başlığında hareketin altındaki satır: "Göğüs, Triceps · Halter". */
@Composable
fun exerciseSubtitle(exercise: Exercise): String {
    val muscles = exercise.primaryMuscles.sortedBy { it.ordinal }.map { stringResource(it.label) }
    val equipment = when {
        exercise.isBodyweight -> stringResource(R.string.exercise_bodyweight_label)
        exercise.equipment != Equipment.NONE -> stringResource(exercise.equipment.label)
        else -> null
    }
    return listOfNotNull(muscles.joinToString(", ").takeIf { it.isNotEmpty() }, equipment).joinToString(" · ")
}
