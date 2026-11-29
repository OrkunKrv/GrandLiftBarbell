package com.example.grandliftbarbell.ui.exercise.detail

import com.example.grandliftbarbell.domain.model.Equipment
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.Muscle
import com.example.grandliftbarbell.domain.model.SessionExercise
import com.example.grandliftbarbell.domain.model.SetEntry
import com.example.grandliftbarbell.domain.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class ExerciseStatsTest {

    private val bench = Exercise(
        id = 1, name = "Bench Press", description = "", equipment = Equipment.BARBELL, isBodyweight = false,
        primaryMuscles = setOf(Muscle.CHEST), secondaryMuscles = emptySet(),
    )
    private val pullUp = Exercise(
        id = 2, name = "Pull-Up", description = "", equipment = Equipment.NONE, isBodyweight = true,
        primaryMuscles = setOf(Muscle.LATS), secondaryMuscles = emptySet(),
    )

    private fun day(n: Long) = Instant.parse("2026-11-01T10:00:00Z").plusSeconds(n * 86_400)

    private fun workout(id: Long, date: Instant, bodyWeightKg: Double = 80.0, vararg items: Pair<Exercise, List<SetEntry>>) =
        WorkoutSession(
            id = id, routineId = null, name = "W$id", startedAt = date, durationMinutes = 60, note = "",
            bodyWeightKg = bodyWeightKg,
            exercises = items.map { (e, sets) -> SessionExercise(e, sets) },
        )

    private fun sets(vararg pairs: Pair<Double, Int>) = pairs.map { (kg, reps) -> SetEntry(kg, reps) }

    @Test
    fun `sessions are newest first and only include the exercise`() {
        val workouts = listOf(
            workout(1, day(1), items = arrayOf(bench to sets(60.0 to 10))),
            workout(2, day(3), items = arrayOf(pullUp to sets(0.0 to 8))),
            workout(3, day(5), items = arrayOf(bench to sets(70.0 to 8))),
        )
        val sessions = exerciseSessions(bench.id, workouts)
        assertEquals(listOf(3L, 1L), sessions.map { it.workoutId })
    }

    @Test
    fun `same exercise twice in one workout is merged`() {
        val workouts = listOf(
            workout(1, day(1), items = arrayOf(bench to sets(60.0 to 10), bench to sets(50.0 to 12))),
        )
        assertEquals(2, exerciseSessions(bench.id, workouts).single().sets.size)
    }

    @Test
    fun `metric values for a weighted exercise`() {
        val session = ExerciseSession(1, "W", day(1), 80.0, sets(60.0 to 10, 70.0 to 8, 72.5 to 6))
        assertEquals(72.5, session.value(ExerciseMetric.HEAVIEST_WEIGHT, bench)!!, 0.001)
        assertEquals(60.0 * 10 + 70.0 * 8 + 72.5 * 6, session.value(ExerciseMetric.SESSION_VOLUME, bench)!!, 0.001)
        assertEquals(600.0, session.value(ExerciseMetric.BEST_SET_VOLUME, bench)!!, 0.001)
        // 60×10 → 80, 70×8 → 88.67, 72.5×6 → 87
        assertEquals(70.0 * (1 + 8 / 30.0), session.value(ExerciseMetric.ONE_REP_MAX, bench)!!, 0.001)
    }

    @Test
    fun `bodyweight volume uses the body weight snapshot of that workout`() {
        val session = ExerciseSession(1, "W", day(1), 80.0, sets(0.0 to 10, 10.0 to 5))
        assertEquals(80.0 * 10 + 90.0 * 5, session.value(ExerciseMetric.SESSION_VOLUME, pullUp)!!, 0.001)
        assertEquals(10.0, session.value(ExerciseMetric.MOST_REPS, pullUp)!!, 0.001)
        assertEquals(15.0, session.value(ExerciseMetric.TOTAL_REPS, pullUp)!!, 0.001)
    }

    @Test
    fun `sets with zero reps are ignored`() {
        val session = ExerciseSession(1, "W", day(1), 80.0, sets(100.0 to 0))
        assertNull(session.value(ExerciseMetric.HEAVIEST_WEIGHT, bench))
    }

    @Test
    fun `one rep max of a single rep is the load itself`() {
        assertEquals(100.0, estimatedOneRepMax(100.0, 1), 0.001)
    }

    @Test
    fun `records keep the first date a best was reached and the best set`() {
        val sessions = listOf(
            ExerciseSession(2, "W2", day(5), 80.0, sets(72.5 to 6)),
            ExerciseSession(1, "W1", day(1), 80.0, sets(72.5 to 5, 60.0 to 10)),
        )
        val records = personalRecords(bench, sessions).associateBy { it.metric }

        val heaviest = records.getValue(ExerciseMetric.HEAVIEST_WEIGHT)
        assertEquals(72.5, heaviest.value, 0.001)
        assertEquals(day(1), heaviest.date)

        val bestSet = records.getValue(ExerciseMetric.BEST_SET_VOLUME)
        assertEquals(600.0, bestSet.value, 0.001)
        assertEquals(SetEntry(60.0, 10), bestSet.set)
    }

    @Test
    fun `chart points are oldest first`() {
        val sessions = listOf(
            ExerciseSession(2, "W2", day(5), 80.0, sets(70.0 to 8)),
            ExerciseSession(1, "W1", day(1), 80.0, sets(60.0 to 10)),
        )
        val points = chartPoints(ExerciseMetric.HEAVIEST_WEIGHT, bench, sessions)
        assertEquals(listOf(60.0, 70.0), points.map { it.value })
    }
}
