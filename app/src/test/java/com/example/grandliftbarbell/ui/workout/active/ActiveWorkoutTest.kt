package com.example.grandliftbarbell.ui.workout.active

import com.example.grandliftbarbell.data.fake.SampleData
import com.example.grandliftbarbell.domain.model.SessionExercise
import com.example.grandliftbarbell.domain.model.SetEntry
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.util.Locale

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

    private fun savedWorkout() = WorkoutSession(
        id = 42,
        routineId = 3,
        name = "Push Day",
        startedAt = Instant.parse("2026-11-20T17:00:00Z"),
        durationMinutes = 58,
        note = "Felt strong",
        bodyWeightKg = 81.5,
        exercises = listOf(
            SessionExercise(bench, listOf(SetEntry(61.235, 5), SetEntry(60.0, 8))),
            SessionExercise(pullUp, listOf(SetEntry(0.0, 10))),
        ),
    )

    @Test
    fun `editing without changes keeps every value exactly, even in lb`() {
        var id = 0L
        val workout = savedWorkout()
        val active = workout.toActiveExercises(WeightUnit.LB, newId = { ++id }, locale = Locale.US)
        assertTrue(active.all { e -> e.sets.all { it.isDone } })
        assertEquals("", active[1].sets[0].weight) // eklenen ağırlık yok -> boş kutu

        val draft = buildEditedDraft(workout, active, WeightUnit.LB)
        assertEquals(workout.exercises.map { it.sets }, draft.exercises.map { it.sets })
        assertEquals(workout.startedAt, draft.startedAt)
        assertEquals(58, draft.durationMinutes)
        assertEquals("Felt strong", draft.note)
        assertEquals(81.5, draft.bodyWeightKg, 0.0)
        assertEquals(3L, draft.routineId)
    }

    @Test
    fun `edited weight is converted, untouched sets are not`() {
        var id = 0L
        val workout = savedWorkout()
        val active = workout.toActiveExercises(WeightUnit.KG, newId = { ++id }, locale = Locale.US)
        val firstSet = active[0].sets[0]
        assertEquals("61.23", firstSet.weight) // 61.235 double olarak 61.2349... saklanır
        val changed = active.map { e ->
            if (e.id != active[0].id) e else e.copy(sets = listOf(firstSet.copy(weight = "62.5")) + e.sets.drop(1))
        }
        val draft = buildEditedDraft(workout, changed, WeightUnit.KG)
        assertEquals(62.5, draft.exercises[0].sets[0].weightKg, 0.0)
        assertEquals(60.0, draft.exercises[0].sets[1].weightKg, 0.0)
    }

    @Test
    fun `undone sets drop out of an edited workout`() {
        var id = 0L
        val workout = savedWorkout()
        val active = workout.toActiveExercises(WeightUnit.KG, newId = { ++id }, locale = Locale.US)
        val withoutPullUps = active.map { e ->
            if (e.exercise.id == pullUp.id) e.copy(sets = e.sets.map { it.copy(isDone = false) }) else e
        }
        val draft = buildEditedDraft(workout, withoutPullUps, WeightUnit.KG)
        assertEquals(listOf(bench.id), draft.exercises.map { it.exerciseId })
    }

    @Test
    fun `done set with emptied reps stays done but is not counted`() {
        val exercises = listOf(
            ActiveExercise(1, bench, listOf(ActiveSet(1, "60", "", isDone = true), ActiveSet(2, "60", "8", isDone = true))),
        )
        assertTrue(exercises[0].sets[0].isDoneButInvalid)
        assertEquals(1, exercises.completedSetCount())
        assertEquals(1, exercises.pendingSetCount())
        assertEquals(1, exercises.completed(WeightUnit.KG)[0].sets.size)
    }

    // ---------- "Önceki" sütunu ----------

    private fun workoutOn(id: Long, date: String, vararg items: SessionExercise) = WorkoutSession(
        id = id, routineId = null, name = "W$id", startedAt = Instant.parse(date), durationMinutes = 60,
        note = "", bodyWeightKg = 80.0, exercises = items.toList(),
    )

    @Test
    fun `previous sets come from the latest earlier workout with the exercise`() {
        val workouts = listOf(
            workoutOn(3, "2026-11-28T10:00:00Z", SessionExercise(pullUp, listOf(SetEntry(0.0, 9)))),
            workoutOn(2, "2026-11-25T10:00:00Z", SessionExercise(bench, listOf(SetEntry(70.0, 8), SetEntry(72.5, 6)))),
            workoutOn(1, "2026-11-20T10:00:00Z", SessionExercise(bench, listOf(SetEntry(60.0, 10)))),
        )
        val previous = previousSets(listOf(bench.id, pullUp.id, 999L), workouts, before = Instant.parse("2026-12-01T10:00:00Z"))
        assertEquals(listOf(SetEntry(70.0, 8), SetEntry(72.5, 6)), previous[bench.id])
        assertEquals(listOf(SetEntry(0.0, 9)), previous[pullUp.id])
        assertFalse(previous.containsKey(999L)) // hiç yapılmamış hareket
    }

    @Test
    fun `editing a workout looks at the one before it, not at itself or later ones`() {
        val edited = workoutOn(2, "2026-11-25T10:00:00Z", SessionExercise(bench, listOf(SetEntry(70.0, 8))))
        val workouts = listOf(
            workoutOn(3, "2026-11-28T10:00:00Z", SessionExercise(bench, listOf(SetEntry(80.0, 3)))),
            edited,
            workoutOn(1, "2026-11-20T10:00:00Z", SessionExercise(bench, listOf(SetEntry(60.0, 10)))),
        )
        val previous = previousSets(listOf(bench.id), workouts, before = edited.startedAt, excludeWorkoutId = edited.id)
        assertEquals(listOf(SetEntry(60.0, 10)), previous[bench.id])
    }

    @Test
    fun `same exercise twice in the previous workout is merged in order`() {
        val workouts = listOf(
            workoutOn(
                1, "2026-11-20T10:00:00Z",
                SessionExercise(bench, listOf(SetEntry(60.0, 10))),
                SessionExercise(bench, listOf(SetEntry(50.0, 12))),
            ),
        )
        val previous = previousSets(listOf(bench.id), workouts, before = Instant.parse("2026-12-01T10:00:00Z"))
        assertEquals(listOf(SetEntry(60.0, 10), SetEntry(50.0, 12)), previous[bench.id])
    }

    @Test
    fun `filling from previous keeps the exact kg even in lb`() {
        val filled = ActiveSet(1, isDone = false).filledFrom(SetEntry(61.235, 5), WeightUnit.LB, Locale.US)
        assertEquals("135", filled.weight)
        assertEquals("5", filled.reps)
        assertFalse(filled.isDone)
        assertEquals(61.235, SetRules.toEntry(filled, WeightUnit.LB)!!.weightKg, 0.0)
    }

    @Test
    fun `filling a bodyweight set without added weight leaves the box empty`() {
        val filled = ActiveSet(1).filledFrom(SetEntry(0.0, 9), WeightUnit.KG, Locale.US)
        assertEquals("", filled.weight)
        assertEquals(0.0, SetRules.toEntry(filled, WeightUnit.KG)!!.weightKg, 0.0)
    }
}
