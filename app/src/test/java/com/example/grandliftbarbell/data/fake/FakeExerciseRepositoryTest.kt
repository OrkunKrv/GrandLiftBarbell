package com.example.grandliftbarbell.data.fake

import com.example.grandliftbarbell.domain.model.ExerciseDraft
import com.example.grandliftbarbell.domain.model.Muscle
import com.example.grandliftbarbell.domain.model.exerciseNameKey
import com.example.grandliftbarbell.domain.repository.AddExerciseResult
import com.example.grandliftbarbell.domain.repository.UpdateExerciseResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** ExerciseRepository sözleşmesindeki kuralları belgeler; Room implementasyonu da aynı davranmalı. */
class FakeExerciseRepositoryTest {

    private val repo = FakeExerciseRepository()

    @Test
    fun nameKey_ignoresCaseAndExtraWhitespace_evenInTurkishLocale() {
        val default = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            assertEquals(exerciseNameKey("INCLINE  Bench "), exerciseNameKey("incline bench"))
        } finally {
            Locale.setDefault(default)
        }
    }

    @Test
    fun add_sameNameWhileActive_returnsAlreadyExists() = runTest {
        val created = repo.addExercise(ExerciseDraft("Bench Press")) as AddExerciseResult.Created
        val again = repo.addExercise(ExerciseDraft("  bench press "))
        assertEquals(AddExerciseResult.AlreadyExists(created.id), again)
        assertEquals(1, repo.observeActiveExercises().first().size)
    }

    @Test
    fun add_sameNameAfterDelete_restoresOriginalRecord() = runTest {
        val created = repo.addExercise(
            ExerciseDraft("Pull-Up", description = "original", isBodyweight = true),
        ) as AddExerciseResult.Created
        repo.deleteExercise(created.id)
        assertEquals(1, repo.observeDeletedExercises().first().size)

        val result = repo.addExercise(ExerciseDraft("pull-up", description = "new"))

        assertEquals(AddExerciseResult.Restored(created.id), result)
        val restored = repo.observeExercise(created.id).first()!!
        assertEquals(false, restored.isDeleted)
        assertEquals("original", restored.description)
        assertTrue(repo.observeDeletedExercises().first().isEmpty())
    }

    @Test
    fun update_toNameOfDeletedExercise_returnsNameTaken() = runTest {
        val a = (repo.addExercise(ExerciseDraft("Squat")) as AddExerciseResult.Created).id
        val b = (repo.addExercise(ExerciseDraft("Leg Press")) as AddExerciseResult.Created).id
        repo.deleteExercise(a)

        val result = repo.updateExercise(b, ExerciseDraft("SQUAT"))

        assertEquals(UpdateExerciseResult.NameTaken(existingId = a, isDeleted = true), result)
        assertEquals("Leg Press", repo.observeExercise(b).first()!!.name)
    }

    @Test
    fun update_keepsOwnNameWithDifferentCase() = runTest {
        val id = (repo.addExercise(ExerciseDraft("bench press")) as AddExerciseResult.Created).id
        assertEquals(UpdateExerciseResult.Updated, repo.updateExercise(id, ExerciseDraft("Bench Press")))
        assertEquals("Bench Press", repo.observeExercise(id).first()!!.name)
    }

    @Test
    fun muscleInBothRoles_isTreatedAsPrimary() = runTest {
        val id = (repo.addExercise(
            ExerciseDraft(
                "Dips",
                primaryMuscles = setOf(Muscle.TRICEPS),
                secondaryMuscles = setOf(Muscle.TRICEPS, Muscle.CHEST),
            ),
        ) as AddExerciseResult.Created).id
        assertEquals(setOf(Muscle.CHEST), repo.observeExercise(id).first()!!.secondaryMuscles)
    }
}
