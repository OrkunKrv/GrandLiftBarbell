package com.example.grandliftbarbell.data.local

import com.example.grandliftbarbell.domain.model.ExerciseDraft
import com.example.grandliftbarbell.domain.model.RoutineDraft
import com.example.grandliftbarbell.domain.model.SessionExerciseDraft
import com.example.grandliftbarbell.domain.model.SetEntry
import com.example.grandliftbarbell.domain.model.WorkoutDraft
import com.example.grandliftbarbell.domain.repository.AddExerciseResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class RoomWorkoutRepositoryTest {

    private val db = createTestDatabase()
    private val exercises = RoomExerciseRepository(db)
    private val routines = RoomRoutineRepository(db)
    private val workouts = RoomWorkoutRepository(db)

    private val day = Instant.parse("2026-11-20T18:00:00Z")

    @After
    fun closeDatabase() = db.close()

    private suspend fun addExercise(name: String, bodyweight: Boolean = false): Long =
        (exercises.addExercise(ExerciseDraft(name, isBodyweight = bodyweight)) as AddExerciseResult.Created).id

    private fun draft(
        startedAt: Instant = day,
        routineId: Long? = null,
        name: String = "Push Day",
        exercises: List<SessionExerciseDraft> = emptyList(),
    ) = WorkoutDraft(
        routineId = routineId,
        name = name,
        startedAt = startedAt,
        durationMinutes = 64,
        note = "felt strong",
        bodyWeightKg = 80.4,
        exercises = exercises,
    )

    @Test
    fun save_roundTripsEveryField() = runTest {
        val bench = addExercise("Bench Press")
        val press = addExercise("Overhead Press")

        val id = workouts.saveWorkout(
            draft(
                exercises = listOf(
                    SessionExerciseDraft(press, listOf(SetEntry(40.0, 8), SetEntry(40.0, 7))),
                    SessionExerciseDraft(bench, listOf(SetEntry(60.0, 10))),
                ),
            ),
        )

        val workout = workouts.observeWorkout(id).first()!!
        assertEquals("Push Day", workout.name)
        assertEquals(day, workout.startedAt)
        assertEquals(64, workout.durationMinutes)
        assertEquals("felt strong", workout.note)
        assertEquals(80.4, workout.bodyWeightKg, 0.0)
        assertNull(workout.routineId)
        // Antrenmandaki sıra verildiği gibi korunur.
        assertEquals(listOf(press, bench), workout.exercises.map { it.exercise.id })
        assertEquals(listOf(SetEntry(40.0, 8), SetEntry(40.0, 7)), workout.exercises[0].sets)
        assertEquals(listOf(SetEntry(60.0, 10)), workout.exercises[1].sets)
    }

    @Test
    fun save_allowsSameExerciseTwiceInOneWorkout() = runTest {
        val bench = addExercise("Bench Press")

        val id = workouts.saveWorkout(
            draft(
                exercises = listOf(
                    SessionExerciseDraft(bench, listOf(SetEntry(60.0, 10))),
                    SessionExerciseDraft(bench, listOf(SetEntry(40.0, 15))),
                ),
            ),
        )

        val workout = workouts.observeWorkout(id).first()!!
        assertEquals(listOf(bench, bench), workout.exercises.map { it.exercise.id })
        assertEquals(listOf(SetEntry(40.0, 15)), workout.exercises[1].sets)
    }

    @Test
    fun save_skipsUnknownExercise() = runTest {
        val bench = addExercise("Bench Press")

        val id = workouts.saveWorkout(
            draft(
                exercises = listOf(
                    SessionExerciseDraft(404, listOf(SetEntry(10.0, 10))),
                    SessionExerciseDraft(bench, listOf(SetEntry(60.0, 10))),
                ),
            ),
        )

        assertEquals(listOf(bench), workouts.observeWorkout(id).first()!!.exercises.map { it.exercise.id })
    }

    @Test
    fun workout_keepsDeletedExercise() = runTest {
        val dips = addExercise("Dips", bodyweight = true)
        val id = workouts.saveWorkout(
            draft(exercises = listOf(SessionExerciseDraft(dips, listOf(SetEntry(0.0, 12))))),
        )

        exercises.deleteExercise(dips)

        val exercise = workouts.observeWorkout(id).first()!!.exercises.single().exercise
        assertEquals("Dips", exercise.name)
        assertEquals(true, exercise.isDeleted)
        assertEquals(true, exercise.isBodyweight)
    }

    @Test
    fun observeWorkouts_hasNewestFirst() = runTest {
        val old = workouts.saveWorkout(draft(startedAt = day.minusSeconds(86_400)))
        val new = workouts.saveWorkout(draft(startedAt = day))

        assertEquals(listOf(new, old), workouts.observeWorkouts().first().map { it.id })
    }

    @Test
    fun observeWorkoutsBetween_includesFromAndExcludesTo() = runTest {
        val before = day.minusSeconds(1)
        val atFrom = workouts.saveWorkout(draft(startedAt = day))
        val inRange = workouts.saveWorkout(draft(startedAt = day.plusSeconds(3600)))
        workouts.saveWorkout(draft(startedAt = before))
        val to = day.plusSeconds(7200)
        workouts.saveWorkout(draft(startedAt = to))

        val found = workouts.observeWorkoutsBetween(day, to).first().map { it.id }

        assertEquals(setOf(atFrom, inRange), found.toSet())
    }

    @Test
    fun update_replacesExercisesAndSets() = runTest {
        val bench = addExercise("Bench Press")
        val row = addExercise("Barbell Row")
        val id = workouts.saveWorkout(
            draft(exercises = listOf(SessionExerciseDraft(bench, listOf(SetEntry(60.0, 10), SetEntry(60.0, 8))))),
        )

        workouts.updateWorkout(
            id,
            draft(exercises = listOf(SessionExerciseDraft(row, listOf(SetEntry(70.0, 6))))),
        )

        val workout = workouts.observeWorkout(id).first()!!
        assertEquals(listOf(row), workout.exercises.map { it.exercise.id })
        assertEquals(listOf(SetEntry(70.0, 6)), workout.exercises.single().sets)
    }

    @Test
    fun update_unknownId_doesNothing() = runTest {
        workouts.updateWorkout(404, draft())
        assertTrue(workouts.observeWorkouts().first().isEmpty())
    }

    @Test
    fun delete_removesWorkoutButKeepsExerciseLibrary() = runTest {
        val bench = addExercise("Bench Press")
        val id = workouts.saveWorkout(
            draft(exercises = listOf(SessionExerciseDraft(bench, listOf(SetEntry(60.0, 10))))),
        )

        workouts.deleteWorkout(id)

        assertNull(workouts.observeWorkout(id).first())
        assertEquals(listOf(bench), exercises.observeActiveExercises().first().map { it.id })
    }

    /** PROJECT_SPEC.md, karar 17: rutin silinince antrenman kalır, sadece bağı kopar. */
    @Test
    fun deletingRoutine_keepsWorkoutAndClearsRoutineId() = runTest {
        val bench = addExercise("Bench Press")
        val routineId = routines.createRoutine(RoutineDraft("Push Day", exerciseIds = listOf(bench)))
        val id = workouts.saveWorkout(
            draft(routineId = routineId, exercises = listOf(SessionExerciseDraft(bench, listOf(SetEntry(60.0, 10))))),
        )
        assertEquals(routineId, workouts.observeWorkout(id).first()!!.routineId)

        routines.deleteRoutine(routineId)

        val workout = workouts.observeWorkout(id).first()!!
        assertNull(workout.routineId)
        assertEquals("Push Day", workout.name)
        assertEquals(listOf(SetEntry(60.0, 10)), workout.exercises.single().sets)
    }
}
