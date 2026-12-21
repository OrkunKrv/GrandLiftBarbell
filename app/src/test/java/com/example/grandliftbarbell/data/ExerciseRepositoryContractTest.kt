package com.example.grandliftbarbell.data

import com.example.grandliftbarbell.domain.model.BUILT_IN_EXERCISES
import com.example.grandliftbarbell.domain.model.Equipment
import com.example.grandliftbarbell.domain.model.ExerciseDraft
import com.example.grandliftbarbell.domain.model.Muscle
import com.example.grandliftbarbell.domain.model.exerciseNameKey
import com.example.grandliftbarbell.domain.repository.AddExerciseResult
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.domain.repository.UpdateExerciseResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/**
 * [ExerciseRepository] sözleşmesinin davranış testleri.
 *
 * Hem bellekteki fake hem Room implementasyonu bu sınıftan türetilir ve aynı testleri geçer;
 * biri değişirse diğerinin de değişmesi gerektiği buradan görünür. Arayüzün KDoc'undaki kurallar
 * burada teste dönüşmüştür.
 */
abstract class ExerciseRepositoryContractTest {

    /**
     * Test edilecek implementasyonu üretir.
     *
     * @param clock Soft delete zamanı; sıralama testlerinin zamanı kontrol edebilmesi için.
     */
    protected abstract fun createRepository(clock: () -> Instant): ExerciseRepository

    /**
     * Uygulamayla gelen hareketleri ([BUILT_IN_EXERCISES]) depoya yazar.
     *
     * Depo arayüzünde karşılığı yok — yerleşik kayıt kullanıcı verisi değil, uygulamanın kendi
     * içeriği — ama iki implementasyon da onu yazmanın bir yoluna sahip: Room'da veritabanının
     * tohumlaması, fake'te kendi `seedBuiltInExercises()` fonksiyonu. Buradaki testler o iki yolun
     * aynı sonucu vermesini zorluyor.
     *
     * @param repository [createRepository]'nin döndürdüğü depo. Parametre olmasının sebebi sıra:
     * böyle çağrılınca depo (Room tarafında veritabanı) tohumlamadan önce kurulmuş oluyor.
     */
    protected abstract suspend fun seedBuiltInExercises(repository: ExerciseRepository)

    /** Testler bunu ileri alarak farklı silme zamanları üretir. */
    private var now: Instant = Instant.parse("2026-01-01T09:00:00Z")

    private val repo: ExerciseRepository by lazy { createRepository { now } }

    private suspend fun add(draft: ExerciseDraft): Long =
        (repo.addExercise(draft) as AddExerciseResult.Created).id

    // --- Ekleme ---------------------------------------------------------------------------------

    @Test
    fun add_storesTrimmedName() = runTest {
        val id = add(ExerciseDraft("  Bench Press  "))
        assertEquals("Bench Press", repo.observeExercise(id).first()!!.name)
    }

    @Test
    fun add_sameNameWhileActive_returnsAlreadyExists() = runTest {
        val id = add(ExerciseDraft("Bench Press"))
        assertEquals(AddExerciseResult.AlreadyExists(id), repo.addExercise(ExerciseDraft("  bench press ")))
        assertEquals(1, repo.observeActiveExercises().first().size)
    }

    @Test
    fun add_sameNameAfterDelete_restoresOriginalRecord() = runTest {
        val id = add(ExerciseDraft("Pull-Up", description = "original", isBodyweight = true))
        repo.deleteExercise(id)
        assertEquals(1, repo.observeDeletedExercises().first().size)

        assertEquals(AddExerciseResult.Restored(id), repo.addExercise(ExerciseDraft("pull-up", description = "new")))

        val restored = repo.observeExercise(id).first()!!
        assertEquals(false, restored.isDeleted)
        // Kayıt olduğu gibi geri gelir, yeni draft uygulanmaz.
        assertEquals("original", restored.description)
        assertEquals(true, restored.isBodyweight)
        assertTrue(repo.observeDeletedExercises().first().isEmpty())
    }

    @Test
    fun add_muscleInBothRoles_isTreatedAsPrimary() = runTest {
        val id = add(
            ExerciseDraft(
                "Dips",
                primaryMuscles = setOf(Muscle.TRICEPS),
                secondaryMuscles = setOf(Muscle.TRICEPS, Muscle.CHEST),
            ),
        )
        val exercise = repo.observeExercise(id).first()!!
        assertEquals(setOf(Muscle.TRICEPS), exercise.primaryMuscles)
        assertEquals(setOf(Muscle.CHEST), exercise.secondaryMuscles)
    }

    @Test
    fun add_roundTripsAllFields() = runTest {
        val draft = ExerciseDraft(
            name = "Barbell Row",
            description = "Hinge at the hips, pull to the lower chest.",
            equipment = Equipment.BARBELL,
            isBodyweight = false,
            primaryMuscles = setOf(Muscle.UPPER_BACK, Muscle.LATS),
            secondaryMuscles = setOf(Muscle.BICEPS, Muscle.REAR_DELTS),
            videoUri = "content://video/1",
        )
        val id = add(draft)

        val exercise = repo.observeExercise(id).first()!!
        assertEquals(draft.name, exercise.name)
        assertEquals(draft.description, exercise.description)
        assertEquals(draft.equipment, exercise.equipment)
        assertEquals(draft.primaryMuscles, exercise.primaryMuscles)
        assertEquals(draft.secondaryMuscles, exercise.secondaryMuscles)
        assertEquals(draft.videoUri, exercise.videoUri)
        assertNull(exercise.deletedAt)
    }

    // --- Güncelleme -----------------------------------------------------------------------------

    @Test
    fun update_keepsOwnNameWithDifferentCase() = runTest {
        val id = add(ExerciseDraft("bench press"))
        assertEquals(UpdateExerciseResult.Updated, repo.updateExercise(id, ExerciseDraft("Bench Press")))
        assertEquals("Bench Press", repo.observeExercise(id).first()!!.name)
    }

    @Test
    fun update_toNameOfDeletedExercise_returnsNameTaken() = runTest {
        val squat = add(ExerciseDraft("Squat"))
        val legPress = add(ExerciseDraft("Leg Press"))
        repo.deleteExercise(squat)

        val result = repo.updateExercise(legPress, ExerciseDraft("SQUAT"))

        assertEquals(UpdateExerciseResult.NameTaken(existingId = squat, isDeleted = true), result)
        assertEquals("Leg Press", repo.observeExercise(legPress).first()!!.name)
    }

    @Test
    fun update_toNameOfActiveExercise_returnsNameTaken() = runTest {
        val squat = add(ExerciseDraft("Squat"))
        val legPress = add(ExerciseDraft("Leg Press"))

        val result = repo.updateExercise(legPress, ExerciseDraft("squat"))

        assertEquals(UpdateExerciseResult.NameTaken(existingId = squat, isDeleted = false), result)
    }

    @Test
    fun update_unknownId_returnsNotFound() = runTest {
        assertEquals(UpdateExerciseResult.NotFound, repo.updateExercise(404, ExerciseDraft("Squat")))
    }

    @Test
    fun update_replacesMusclesInsteadOfAddingToThem() = runTest {
        val id = add(ExerciseDraft("Lat Pulldown", primaryMuscles = setOf(Muscle.LATS), secondaryMuscles = setOf(Muscle.BICEPS)))

        repo.updateExercise(id, ExerciseDraft("Lat Pulldown", primaryMuscles = setOf(Muscle.UPPER_BACK)))

        val exercise = repo.observeExercise(id).first()!!
        assertEquals(setOf(Muscle.UPPER_BACK), exercise.primaryMuscles)
        assertTrue(exercise.secondaryMuscles.isEmpty())
    }

    @Test
    fun update_keepsDeletedState() = runTest {
        val id = add(ExerciseDraft("Smith Machine Squat"))
        repo.deleteExercise(id)

        repo.updateExercise(id, ExerciseDraft("Smith Machine Squat", description = "edited"))

        val exercise = repo.observeExercise(id).first()!!
        assertEquals(true, exercise.isDeleted)
        assertEquals("edited", exercise.description)
    }

    // --- Silme ve geri getirme ------------------------------------------------------------------

    @Test
    fun delete_removesFromActiveAndKeepsRecord() = runTest {
        val id = add(ExerciseDraft("Squat"))
        repo.deleteExercise(id)

        assertTrue(repo.observeActiveExercises().first().isEmpty())
        assertEquals(listOf(id), repo.observeDeletedExercises().first().map { it.id })
        assertEquals(now, repo.observeExercise(id).first()!!.deletedAt)
    }

    @Test
    fun delete_alreadyDeleted_keepsFirstTimestamp() = runTest {
        val id = add(ExerciseDraft("Squat"))
        repo.deleteExercise(id)
        val firstDeletedAt = repo.observeExercise(id).first()!!.deletedAt

        now = now.plusSeconds(3600)
        repo.deleteExercise(id)

        assertEquals(firstDeletedAt, repo.observeExercise(id).first()!!.deletedAt)
    }

    @Test
    fun delete_unknownId_doesNothing() = runTest {
        repo.deleteExercise(404)
        assertTrue(repo.observeDeletedExercises().first().isEmpty())
    }

    @Test
    fun restore_bringsExerciseBackToActive() = runTest {
        val id = add(ExerciseDraft("Squat"))
        repo.deleteExercise(id)

        repo.restoreExercise(id)

        assertEquals(listOf(id), repo.observeActiveExercises().first().map { it.id })
        assertNull(repo.observeExercise(id).first()!!.deletedAt)
    }

    @Test
    fun restore_activeExercise_doesNothing() = runTest {
        val id = add(ExerciseDraft("Squat"))
        repo.restoreExercise(id)
        assertEquals(listOf(id), repo.observeActiveExercises().first().map { it.id })
    }

    // --- Yerleşik hareketler (karar 4) ----------------------------------------------------------

    @Test
    fun seed_fillsTheLibraryAndMarksTheExercisesAsBuiltIn() = runTest {
        seedBuiltInExercises(repo)

        val active = repo.observeActiveExercises().first()
        assertEquals(BUILT_IN_EXERCISES.size, active.size)
        assertTrue("hepsi yerleşik olmalı: $active", active.all { it.isBuiltIn })
        assertEquals(
            BUILT_IN_EXERCISES.map { exerciseNameKey(it.name) }.sorted(),
            active.map { exerciseNameKey(it.name) }.sorted(),
        )
    }

    /** Tohumlama her açılışta koşuyor; ikinci kez yazsaydı kütüphane kendi kendine şişerdi. */
    @Test
    fun seed_runTwice_addsNothingTheSecondTime() = runTest {
        seedBuiltInExercises(repo)
        seedBuiltInExercises(repo)

        assertEquals(BUILT_IN_EXERCISES.size, repo.observeActiveExercises().first().size)
    }

    @Test
    fun builtIn_cannotBeDeleted() = runTest {
        seedBuiltInExercises(repo)
        val builtIn = firstBuiltIn()

        repo.deleteExercise(builtIn.id)

        assertNull(repo.observeExercise(builtIn.id).first()!!.deletedAt)
        assertTrue(repo.observeDeletedExercises().first().isEmpty())
    }

    /** Ad tohumlamanın dayanağı: değişseydi aynı hareket bir sonraki açılışta ikinci kez eklenirdi. */
    @Test
    fun builtIn_keepsItsNameButTakesOtherEdits() = runTest {
        seedBuiltInExercises(repo)
        val builtIn = firstBuiltIn()

        val result = repo.updateExercise(
            builtIn.id,
            ExerciseDraft(
                name = "Something Else",
                description = "kendi notum",
                primaryMuscles = setOf(Muscle.CHEST),
            ),
        )

        assertEquals(UpdateExerciseResult.Updated, result)
        val edited = repo.observeExercise(builtIn.id).first()!!
        assertEquals(builtIn.name, edited.name)
        assertEquals("kendi notum", edited.description)
        assertEquals(setOf(Muscle.CHEST), edited.primaryMuscles)
        assertTrue("düzenleme yerleşikliği düşürmemeli", edited.isBuiltIn)
    }

    @Test
    fun builtIn_blocksTheSameNameFromBeingAddedAgain() = runTest {
        seedBuiltInExercises(repo)
        val builtIn = firstBuiltIn()

        val result = repo.addExercise(ExerciseDraft(builtIn.name.lowercase()))

        assertEquals(AddExerciseResult.AlreadyExists(builtIn.id), result)
    }

    @Test
    fun userAddedExercise_isNotBuiltIn() = runTest {
        val id = add(ExerciseDraft("Cable Crossover"))
        assertEquals(false, repo.observeExercise(id).first()!!.isBuiltIn)
    }

    private suspend fun firstBuiltIn() =
        repo.observeActiveExercises().first().first { it.isBuiltIn }

    // --- Sıralama -------------------------------------------------------------------------------

    @Test
    fun activeList_isSortedByNameIgnoringCase() = runTest {
        add(ExerciseDraft("zebra press"))
        add(ExerciseDraft("Arnold Press"))
        add(ExerciseDraft("bench press"))

        val names = repo.observeActiveExercises().first().map { it.name }

        assertEquals(listOf("Arnold Press", "bench press", "zebra press"), names)
    }

    @Test
    fun deletedList_hasMostRecentlyDeletedFirst() = runTest {
        val squat = add(ExerciseDraft("Squat"))
        val dips = add(ExerciseDraft("Dips"))

        repo.deleteExercise(squat)
        now = now.plusSeconds(60)
        repo.deleteExercise(dips)

        assertEquals(listOf(dips, squat), repo.observeDeletedExercises().first().map { it.id })
    }

    @Test
    fun observeExercise_unknownId_emitsNull() = runTest {
        assertNull(repo.observeExercise(404).first())
    }
}
