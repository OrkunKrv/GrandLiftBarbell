package com.example.grandliftbarbell.ui.stats

import com.example.grandliftbarbell.domain.model.Equipment
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.Muscle
import com.example.grandliftbarbell.domain.model.MuscleGroup
import com.example.grandliftbarbell.domain.model.SessionExercise
import com.example.grandliftbarbell.domain.model.SetEntry
import com.example.grandliftbarbell.domain.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class MuscleGroupVolumeTest {

    private fun exercise(
        id: Long,
        primary: Set<Muscle>,
        secondary: Set<Muscle> = emptySet(),
        isBodyweight: Boolean = false,
    ) = Exercise(
        id = id, name = "E$id", description = "", equipment = Equipment.OTHER, isBodyweight = isBodyweight,
        primaryMuscles = primary, secondaryMuscles = secondary,
    )

    private val bench = exercise(1, setOf(Muscle.CHEST), setOf(Muscle.FRONT_DELTS, Muscle.TRICEPS))
    private val squat = exercise(2, setOf(Muscle.QUADRICEPS, Muscle.GLUTES), setOf(Muscle.HAMSTRINGS, Muscle.LOWER_BACK))
    private val pullUp = exercise(3, setOf(Muscle.LATS), setOf(Muscle.BICEPS), isBodyweight = true)

    private fun workout(bodyWeightKg: Double = 80.0, vararg items: Pair<Exercise, List<SetEntry>>) = WorkoutSession(
        id = 1, routineId = null, name = "W", startedAt = Instant.parse("2026-11-01T10:00:00Z"),
        durationMinutes = 60, note = "", bodyWeightKg = bodyWeightKg,
        exercises = items.map { (e, sets) -> SessionExercise(e, sets) },
    )

    private fun sets(vararg pairs: Pair<Double, Int>) = pairs.map { (kg, reps) -> SetEntry(kg, reps) }

    @Test
    fun `primary gets full volume and secondary half`() {
        // 100 × 10 = 1000
        val v = muscleGroupVolumes(listOf(workout(items = arrayOf(bench to sets(100.0 to 10)))))
        assertEquals(1000.0, v.getValue(MuscleGroup.CHEST), 0.001)
        assertEquals(500.0, v.getValue(MuscleGroup.SHOULDERS), 0.001)
        assertEquals(500.0, v.getValue(MuscleGroup.ARMS), 0.001)
        assertEquals(0.0, v.getValue(MuscleGroup.LEGS), 0.001)
    }

    @Test
    fun `several muscles in one group count once`() {
        // Squat: quads + glutes birincil (Bacak), hamstrings ikincil (Bacak), lower back ikincil (Sırt).
        val v = muscleGroupVolumes(listOf(workout(items = arrayOf(squat to sets(100.0 to 5)))))
        assertEquals(500.0, v.getValue(MuscleGroup.LEGS), 0.001)
        assertEquals(250.0, v.getValue(MuscleGroup.BACK), 0.001)
    }

    @Test
    fun `bodyweight exercise uses that day's body weight`() {
        // (80 + 10) × 5 = 450
        val v = muscleGroupVolumes(listOf(workout(80.0, pullUp to sets(10.0 to 5))))
        assertEquals(450.0, v.getValue(MuscleGroup.BACK), 0.001)
        assertEquals(225.0, v.getValue(MuscleGroup.ARMS), 0.001)
    }

    @Test
    fun `volumes add up across workouts`() {
        val v = muscleGroupVolumes(
            listOf(
                workout(items = arrayOf(bench to sets(100.0 to 10))),
                workout(items = arrayOf(bench to sets(50.0 to 10))),
            ),
        )
        assertEquals(1500.0, v.getValue(MuscleGroup.CHEST), 0.001)
    }

    @Test
    fun `every group is present even without workouts`() {
        val v = muscleGroupVolumes(emptyList())
        assertEquals(MuscleGroup.entries.toSet(), v.keys)
        assertEquals(0.0, v.values.sum(), 0.0)
    }

    @Test
    fun `normalize scales the top group to 100 in axis order`() {
        val v = muscleGroupVolumes(listOf(workout(items = arrayOf(bench to sets(100.0 to 10)))))
        assertEquals(listOf(100.0, 0.0, 50.0, 50.0, 0.0, 0.0), normalize(v))
    }

    @Test
    fun `normalize keeps all zeros when there is no volume`() {
        assertEquals(List(6) { 0.0 }, normalize(muscleGroupVolumes(emptyList())))
    }
}
