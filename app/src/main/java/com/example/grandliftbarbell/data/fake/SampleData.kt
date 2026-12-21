package com.example.grandliftbarbell.data.fake

import com.example.grandliftbarbell.domain.model.BUILT_IN_EXERCISES
import com.example.grandliftbarbell.domain.model.Equipment
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.Muscle
import com.example.grandliftbarbell.domain.model.RoutineDraft
import com.example.grandliftbarbell.domain.model.SessionExerciseDraft
import com.example.grandliftbarbell.domain.model.SetEntry
import com.example.grandliftbarbell.domain.model.UserProfile
import com.example.grandliftbarbell.domain.model.WorkoutDraft
import com.example.grandliftbarbell.domain.model.exerciseNameKey
import java.time.Duration
import java.time.Instant

/**
 * Sadece geliştirme ve Compose önizlemeleri için örnek veri.
 *
 * Gerçek uygulamada hareket kütüphanesinin çekirdeği veritabanıyla birlikte gelir
 * (bkz. PROJECT_SPEC.md, karar 4); buradaki liste onu taklit eder, üstüne de kullanıcının
 * ekleyebileceği türden hareketler koyar.
 */
object SampleData {

    val profile = UserProfile(heightCm = 180, bodyWeightKg = 80.0)

    /** [exercises] içinden önce kurulmalı: aşağıdaki liste bunu okuyarak yerleşikleri işaretliyor. */
    private val builtInNameKeys: Set<String> =
        BUILT_IN_EXERCISES.mapTo(mutableSetOf()) { exerciseNameKey(it.name) }

    private fun exercise(
        id: Long,
        name: String,
        equipment: Equipment,
        primary: Set<Muscle>,
        secondary: Set<Muscle> = emptySet(),
        isBodyweight: Boolean = false,
        description: String = "",
        deletedAt: Instant? = null,
    ) = Exercise(id, name, description, equipment, isBodyweight, primary, secondary, deletedAt = deletedAt)

    val exercises: List<Exercise> = listOf(
        exercise(
            1, "Bench Press", Equipment.BARBELL,
            primary = setOf(Muscle.CHEST),
            secondary = setOf(Muscle.FRONT_DELTS, Muscle.TRICEPS),
            description = "Lie flat on the bench, lower the bar to mid-chest, press back up.",
        ),
        exercise(
            2, "Incline Dumbbell Press", Equipment.DUMBBELL,
            primary = setOf(Muscle.CHEST),
            secondary = setOf(Muscle.FRONT_DELTS, Muscle.TRICEPS),
        ),
        exercise(
            3, "Overhead Press", Equipment.BARBELL,
            primary = setOf(Muscle.FRONT_DELTS),
            secondary = setOf(Muscle.SIDE_DELTS, Muscle.TRICEPS),
        ),
        exercise(4, "Lateral Raise", Equipment.DUMBBELL, primary = setOf(Muscle.SIDE_DELTS)),
        exercise(5, "Triceps Pushdown", Equipment.CABLE, primary = setOf(Muscle.TRICEPS)),
        exercise(
            6, "Dips", Equipment.OTHER,
            primary = setOf(Muscle.TRICEPS, Muscle.CHEST),
            secondary = setOf(Muscle.FRONT_DELTS),
            isBodyweight = true,
        ),
        exercise(
            7, "Pull-Up", Equipment.NONE,
            primary = setOf(Muscle.LATS),
            secondary = setOf(Muscle.BICEPS, Muscle.UPPER_BACK),
            isBodyweight = true,
        ),
        exercise(
            8, "Barbell Row", Equipment.BARBELL,
            primary = setOf(Muscle.UPPER_BACK, Muscle.LATS),
            secondary = setOf(Muscle.BICEPS, Muscle.REAR_DELTS),
        ),
        exercise(
            9, "Lat Pulldown", Equipment.CABLE,
            primary = setOf(Muscle.LATS),
            secondary = setOf(Muscle.BICEPS),
        ),
        exercise(10, "Bicep Curl", Equipment.DUMBBELL, primary = setOf(Muscle.BICEPS), secondary = setOf(Muscle.FOREARMS)),
        exercise(
            11, "Squat", Equipment.BARBELL,
            primary = setOf(Muscle.QUADRICEPS, Muscle.GLUTES),
            secondary = setOf(Muscle.HAMSTRINGS, Muscle.LOWER_BACK),
        ),
        exercise(
            12, "Romanian Deadlift", Equipment.BARBELL,
            primary = setOf(Muscle.HAMSTRINGS, Muscle.GLUTES),
            secondary = setOf(Muscle.LOWER_BACK),
        ),
        exercise(13, "Leg Press", Equipment.MACHINE, primary = setOf(Muscle.QUADRICEPS), secondary = setOf(Muscle.GLUTES)),
        exercise(14, "Standing Calf Raise", Equipment.MACHINE, primary = setOf(Muscle.CALVES)),
        exercise(
            15, "Hanging Leg Raise", Equipment.NONE,
            primary = setOf(Muscle.ABS),
            secondary = setOf(Muscle.OBLIQUES),
            isBodyweight = true,
        ),
        exercise(
            16, "Smith Machine Squat", Equipment.MACHINE,
            primary = setOf(Muscle.QUADRICEPS),
            deletedAt = Instant.parse("2026-11-01T10:00:00Z"),
        ),
        // Yerleşiklik tek tek yazılmıyor: katalogdaki adlar işaretleniyor, böylece örnek veride de
        // gerçek uygulamadaki gibi hem yerleşik hem kullanıcı hareketi bulunuyor (karar 4).
    ).map { it.copy(isBuiltIn = exerciseNameKey(it.name) in builtInNameKeys) }

    val routines: List<FakeRoutineRepository.RoutineRecord> = listOf(
        FakeRoutineRepository.RoutineRecord(1, RoutineDraft("Push Day", exerciseIds = listOf(1, 2, 3, 4, 5, 6))),
        FakeRoutineRepository.RoutineRecord(2, RoutineDraft("Pull Day", exerciseIds = listOf(7, 8, 9, 10))),
        FakeRoutineRepository.RoutineRecord(3, RoutineDraft("Leg Day", exerciseIds = listOf(11, 12, 13, 14, 15))),
    )

    private fun sets(vararg pairs: Pair<Double, Int>) = pairs.map { (kg, reps) -> SetEntry(kg, reps) }

    /** Örnek antrenmanlar, [now] tarihine göre geriye doğru. */
    fun workouts(now: Instant = Instant.now()): List<FakeWorkoutRepository.WorkoutRecord> {
        fun daysAgo(days: Long) = now.minus(Duration.ofDays(days))
        return listOf(
            FakeWorkoutRepository.WorkoutRecord(
                1,
                WorkoutDraft(
                    routineId = 1, name = "Push Day", startedAt = daysAgo(8), durationMinutes = 64,
                    note = "", bodyWeightKg = 80.4,
                    exercises = listOf(
                        SessionExerciseDraft(1, sets(60.0 to 10, 70.0 to 8, 72.5 to 6, 72.5 to 6)),
                        SessionExerciseDraft(3, sets(40.0 to 8, 40.0 to 8, 40.0 to 7)),
                        SessionExerciseDraft(5, sets(25.0 to 12, 25.0 to 12, 27.5 to 10)),
                    ),
                ),
            ),
            FakeWorkoutRepository.WorkoutRecord(
                2,
                WorkoutDraft(
                    routineId = 3, name = "Leg Day", startedAt = daysAgo(5), durationMinutes = 71,
                    note = "Knee felt fine.", bodyWeightKg = 80.1,
                    exercises = listOf(
                        SessionExerciseDraft(11, sets(60.0 to 8, 90.0 to 5, 100.0 to 5, 100.0 to 5)),
                        SessionExerciseDraft(12, sets(80.0 to 8, 80.0 to 8, 80.0 to 8)),
                        SessionExerciseDraft(14, sets(60.0 to 15, 60.0 to 15, 60.0 to 12)),
                    ),
                ),
            ),
            FakeWorkoutRepository.WorkoutRecord(
                3,
                WorkoutDraft(
                    routineId = 2, name = "Pull Day", startedAt = daysAgo(3), durationMinutes = 55,
                    note = "", bodyWeightKg = 80.0,
                    exercises = listOf(
                        SessionExerciseDraft(7, sets(0.0 to 10, 0.0 to 8, 5.0 to 6)),
                        SessionExerciseDraft(8, sets(60.0 to 10, 65.0 to 8, 65.0 to 8)),
                        SessionExerciseDraft(10, sets(14.0 to 12, 14.0 to 10, 12.0 to 12)),
                    ),
                ),
            ),
            FakeWorkoutRepository.WorkoutRecord(
                4,
                WorkoutDraft(
                    routineId = 1, name = "Push Day", startedAt = daysAgo(1), durationMinutes = 68,
                    note = "", bodyWeightKg = 79.8,
                    exercises = listOf(
                        SessionExerciseDraft(1, sets(60.0 to 10, 70.0 to 8, 75.0 to 6, 75.0 to 5)),
                        SessionExerciseDraft(2, sets(26.0 to 10, 26.0 to 9, 26.0 to 8)),
                        SessionExerciseDraft(4, sets(10.0 to 15, 10.0 to 14, 10.0 to 12)),
                        SessionExerciseDraft(6, sets(0.0 to 12, 10.0 to 8, 10.0 to 7)),
                    ),
                ),
            ),
        )
    }
}
