package com.example.grandliftbarbell.ui.workout.active

import com.example.grandliftbarbell.data.fake.SampleData
import com.example.grandliftbarbell.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ActiveWorkoutTest {

    private val bench = SampleData.exercises.first { !it.isBodyweight }
    private val pullUp = SampleData.exercises.first { it.isBodyweight }

    @Test
    fun `set needs reps, empty weight counts as zero`() {
        assertFalse(SetRules.canComplete(ActiveSet(1, weight = "60", reps = "")))
        assertFalse(SetRules.canComplete(ActiveSet(1, weight = "60", reps = "0")))
        assertTrue(SetRules.canComplete(ActiveSet(1, weight = "", reps = "8")))
        assertEquals(0.0, SetRules.toEntry(ActiveSet(1, reps = "8"), WeightUnit.KG)!!.weightKg, 0.0)
    }

    @Test
    fun `weight is stored in kg whatever the unit`() {
        val entry = SetRules.toEntry(ActiveSet(1, weight = "135", reps = "5"), WeightUnit.LB)!!
        assertEquals(61.235, entry.weightKg, 0.001)
        assertEquals(60.5, SetRules.toEntry(ActiveSet(1, weight = "60,5", reps = "5"), WeightUnit.KG)!!.weightKg, 0.0)
    }

    @Test
    fun `weight box allows four digits and two decimals`() {
        assertEquals("1000", SetRules.filterWeight("10000"))
        assertEquals("61.25", SetRules.filterWeight("61.255"))
        assertEquals("12", SetRules.filterReps("12a"))
    }

    @Test
    fun `only done sets are saved and empty exercises are dropped`() {
        val exercises = listOf(
            ActiveExercise(
                1, bench,
                listOf(
                    ActiveSet(10, "60", "10", isDone = true),
                    ActiveSet(11, "60", "8", isDone = false),
                ),
            ),
            ActiveExercise(2, pullUp, listOf(ActiveSet(20, "", "", isDone = false))),
        )
        val start = Instant.parse("2026-11-30T10:00:00Z")
        val draft = buildWorkoutDraft(
            exercises = exercises,
            routineId = 7,
            name = "Push Day",
            startedAt = start,
            finishedAt = start.plusSeconds(62 * 60 + 40),
            bodyWeightKg = 80.0,
            unit = WeightUnit.KG,
        )
        assertEquals(1, draft.exercises.size)
        assertEquals(bench.id, draft.exercises[0].exerciseId)
        assertEquals(1, draft.exercises[0].sets.size)
        assertEquals(62, draft.durationMinutes)
        assertEquals(7L, draft.routineId)
        assertEquals(80.0, draft.bodyWeightKg, 0.0)
    }

    @Test
    fun `very short workout lasts at least a minute`() {
        val start = Instant.parse("2026-11-30T10:00:00Z")
        val draft = buildWorkoutDraft(
            exercises = listOf(ActiveExercise(1, bench, listOf(ActiveSet(1, "20", "5", isDone = true)))),
            routineId = null, name = "Workout", startedAt = start, finishedAt = start.plusSeconds(20),
            bodyWeightKg = 80.0, unit = WeightUnit.KG,
        )
        assertEquals(1, draft.durationMinutes)
        assertNull(draft.routineId)
    }

    @Test
    fun `volume counts done sets and adds body weight to bodyweight exercises`() {
        val exercises = listOf(
            ActiveExercise(1, bench, listOf(ActiveSet(1, "100", "5", isDone = true), ActiveSet(2, "100", "5"))),
            // Ek 10 kg ile barfiks: (80 + 10) × 6
            ActiveExercise(2, pullUp, listOf(ActiveSet(3, "10", "6", isDone = true))),
        )
        assertEquals(500.0 + 540.0, exercises.completedVolumeKg(WeightUnit.KG, bodyWeightKg = 80.0), 0.001)
        assertEquals(2, exercises.completedSetCount())
        assertEquals(1, exercises.pendingSetCount())
    }
}
