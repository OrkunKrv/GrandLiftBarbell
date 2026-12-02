package com.example.grandliftbarbell.data.local

import com.example.grandliftbarbell.domain.model.ExerciseDraft
import com.example.grandliftbarbell.domain.model.RoutineDraft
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

@RunWith(RobolectricTestRunner::class)
class RoomRoutineRepositoryTest {

    private val db = createTestDatabase()
    private val exercises = RoomExerciseRepository(db)
    private val routines = RoomRoutineRepository(db)

    @After
    fun closeDatabase() = db.close()

    private suspend fun addExercise(name: String): Long =
        (exercises.addExercise(ExerciseDraft(name)) as AddExerciseResult.Created).id

    @Test
    fun create_keepsExerciseOrderAndTrimsName() = runTest {
        val bench = addExercise("Bench Press")
        val press = addExercise("Overhead Press")
        val fly = addExercise("Cable Fly")

        // Sıra ada göre değil, verildiği gibi korunur.
        val id = routines.createRoutine(RoutineDraft("  Push Day  ", exerciseIds = listOf(press, fly, bench)))

        val routine = routines.observeRoutine(id).first()!!
        assertEquals("Push Day", routine.name)
        assertEquals(listOf(press, fly, bench), routine.exercises.map { it.id })
    }

    @Test
    fun create_ignoresRepeatedExercise() = runTest {
        val bench = addExercise("Bench Press")
        val fly = addExercise("Cable Fly")

        val id = routines.createRoutine(RoutineDraft("Push Day", exerciseIds = listOf(bench, fly, bench)))

        assertEquals(listOf(bench, fly), routines.observeRoutine(id).first()!!.exercises.map { it.id })
    }

    @Test
    fun create_skipsUnknownExercise() = runTest {
        val bench = addExercise("Bench Press")

        val id = routines.createRoutine(RoutineDraft("Push Day", exerciseIds = listOf(bench, 404)))

        assertEquals(listOf(bench), routines.observeRoutine(id).first()!!.exercises.map { it.id })
    }

    @Test
    fun routine_keepsDeletedExerciseAndShowsItAsDeleted() = runTest {
        val bench = addExercise("Bench Press")
        val fly = addExercise("Cable Fly")
        val id = routines.createRoutine(RoutineDraft("Push Day", exerciseIds = listOf(bench, fly)))

        exercises.deleteExercise(fly)

        val routine = routines.observeRoutine(id).first()!!
        assertEquals(listOf(bench, fly), routine.exercises.map { it.id })
        assertEquals(listOf(false, true), routine.exercises.map { it.isDeleted })
    }

    @Test
    fun routine_reflectsExerciseEdits() = runTest {
        val bench = addExercise("Bench Press")
        val id = routines.createRoutine(RoutineDraft("Push Day", exerciseIds = listOf(bench)))

        exercises.updateExercise(bench, ExerciseDraft("Barbell Bench Press", description = "flat"))

        val exercise = routines.observeRoutine(id).first()!!.exercises.single()
        assertEquals("Barbell Bench Press", exercise.name)
        assertEquals("flat", exercise.description)
    }

    @Test
    fun update_replacesNameNoteAndExercises() = runTest {
        val bench = addExercise("Bench Press")
        val row = addExercise("Barbell Row")
        val id = routines.createRoutine(RoutineDraft("Push Day", note = "old", exerciseIds = listOf(bench)))

        routines.updateRoutine(id, RoutineDraft("Pull Day", note = "new", exerciseIds = listOf(row)))

        val routine = routines.observeRoutine(id).first()!!
        assertEquals("Pull Day", routine.name)
        assertEquals("new", routine.note)
        assertEquals(listOf(row), routine.exercises.map { it.id })
    }

    @Test
    fun update_unknownId_doesNothing() = runTest {
        routines.updateRoutine(404, RoutineDraft("Ghost Day"))
        assertTrue(routines.observeRoutines().first().isEmpty())
    }

    @Test
    fun observeRoutines_isInCreationOrder() = runTest {
        val push = routines.createRoutine(RoutineDraft("Push Day"))
        val pull = routines.createRoutine(RoutineDraft("Pull Day"))
        val legs = routines.createRoutine(RoutineDraft("Leg Day"))

        assertEquals(listOf(push, pull, legs), routines.observeRoutines().first().map { it.id })
    }

    @Test
    fun delete_removesRoutineAndItsExerciseRows() = runTest {
        val bench = addExercise("Bench Press")
        val id = routines.createRoutine(RoutineDraft("Push Day", exerciseIds = listOf(bench)))

        routines.deleteRoutine(id)

        assertNull(routines.observeRoutine(id).first())
        assertTrue(routines.observeRoutines().first().isEmpty())
        // Hareket kütüphanesi etkilenmez.
        assertEquals(listOf(bench), exercises.observeActiveExercises().first().map { it.id })
    }
}
