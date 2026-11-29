package com.example.grandliftbarbell.ui.common

import androidx.annotation.StringRes
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.Equipment
import com.example.grandliftbarbell.domain.model.Muscle
import com.example.grandliftbarbell.domain.model.MuscleGroup

// Domain enum'larının ekranda görünen adları. Enum'a yeni sabit eklenirse `when` derlenmez, buraya da eklenmeli.

@get:StringRes
val Muscle.label: Int
    get() = when (this) {
        Muscle.CHEST -> R.string.muscle_chest
        Muscle.TRAPS -> R.string.muscle_traps
        Muscle.UPPER_BACK -> R.string.muscle_upper_back
        Muscle.LATS -> R.string.muscle_lats
        Muscle.LOWER_BACK -> R.string.muscle_lower_back
        Muscle.FRONT_DELTS -> R.string.muscle_front_delts
        Muscle.SIDE_DELTS -> R.string.muscle_side_delts
        Muscle.REAR_DELTS -> R.string.muscle_rear_delts
        Muscle.BICEPS -> R.string.muscle_biceps
        Muscle.TRICEPS -> R.string.muscle_triceps
        Muscle.FOREARMS -> R.string.muscle_forearms
        Muscle.QUADRICEPS -> R.string.muscle_quadriceps
        Muscle.HAMSTRINGS -> R.string.muscle_hamstrings
        Muscle.GLUTES -> R.string.muscle_glutes
        Muscle.ADDUCTORS -> R.string.muscle_adductors
        Muscle.CALVES -> R.string.muscle_calves
        Muscle.ABS -> R.string.muscle_abs
        Muscle.OBLIQUES -> R.string.muscle_obliques
    }

@get:StringRes
val MuscleGroup.label: Int
    get() = when (this) {
        MuscleGroup.CHEST -> R.string.group_chest
        MuscleGroup.BACK -> R.string.group_back
        MuscleGroup.SHOULDERS -> R.string.group_shoulders
        MuscleGroup.ARMS -> R.string.group_arms
        MuscleGroup.LEGS -> R.string.group_legs
        MuscleGroup.CORE -> R.string.group_core
    }

@get:StringRes
val Equipment.label: Int
    get() = when (this) {
        Equipment.NONE -> R.string.equipment_none
        Equipment.BARBELL -> R.string.equipment_barbell
        Equipment.DUMBBELL -> R.string.equipment_dumbbell
        Equipment.KETTLEBELL -> R.string.equipment_kettlebell
        Equipment.MACHINE -> R.string.equipment_machine
        Equipment.CABLE -> R.string.equipment_cable
        Equipment.PLATE -> R.string.equipment_plate
        Equipment.RESISTANCE_BAND -> R.string.equipment_resistance_band
        Equipment.SUSPENSION -> R.string.equipment_suspension
        Equipment.OTHER -> R.string.equipment_other
    }
