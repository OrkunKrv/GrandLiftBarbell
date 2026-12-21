package com.example.grandliftbarbell.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuiltInExercisesTest {

    @Test
    fun draftsAreValid() {
        val keys = BUILT_IN_EXERCISES.map { exerciseNameKey(it.name) }
        assertEquals("aynı hareket iki kez olmamalı", keys.size, keys.distinct().size)

        BUILT_IN_EXERCISES.forEach { draft ->
            // Form kaydederken birincil kas zorunlu; katalog da aynı kurala uymalı.
            assertTrue("${draft.name}: birincil kas olmalı", draft.primaryMuscles.isNotEmpty())
            assertTrue(
                "${draft.name}: bir kas hem birincil hem ikincil olamaz",
                (draft.primaryMuscles intersect draft.secondaryMuscles).isEmpty(),
            )
            assertEquals("${draft.name}: ad trim'li olmalı", draft.name.trim(), draft.name)
        }
    }

    @Test
    fun bodyweightExercisesCarryNoEquipment() {
        BUILT_IN_EXERCISES.filter { it.isBodyweight }.forEach { draft ->
            assertEquals("${draft.name}: vücut ağırlığı hareketinde ekipman yok", Equipment.NONE, draft.equipment)
        }
        assertTrue(
            "katalogda en az bir vücut ağırlığı hareketi olmalı",
            BUILT_IN_EXERCISES.any { it.isBodyweight },
        )
    }

    /**
     * Karar 54: her kas grubunun en çok kullanılan beş hareketi kütüphanede. Sayım **birincil**
     * kasa göre, çünkü listedeki grup filtresi (`filterBy`) öyle çalışıyor: "Omuz"a dokunan
     * kullanıcının beş hareket görmesi bu testin konusu.
     */
    @Test
    fun everyMuscleGroupHasFiveExercises() {
        val byGroup = MuscleGroup.entries.associateWith { group ->
            BUILT_IN_EXERCISES.filter { draft -> draft.primaryMuscles.any { it.group == group } }
        }

        byGroup.forEach { (group, exercises) ->
            assertTrue(
                "$group: beş hareket olmalı, ${exercises.size} var ${exercises.map { it.name }}",
                exercises.size >= 5,
            )
        }
    }

    /** Birincil kası hiçbir hareketin çalıştırmadığı grup, filtrede boş liste demek. */
    @Test
    fun noMuscleGroupIsLeftWithoutAnExercise() {
        val covered = BUILT_IN_EXERCISES.flatMapTo(mutableSetOf()) { draft ->
            (draft.primaryMuscles + draft.secondaryMuscles).map { it.group }
        }

        assertEquals(MuscleGroup.entries.toSet(), covered)
    }

    @Test
    fun builtInNamesAreAlsoSuggested() {
        // İki liste ayrı yerlerde duruyor; yazımları ayrışırsa yerleşik hareket kütüphanede
        // dururken ad önerisi olarak bir daha çıkar.
        val suggested = STANDARD_EXERCISE_NAMES.map(::exerciseNameKey).toSet()

        BUILT_IN_EXERCISES.forEach { draft ->
            assertTrue("${draft.name} öneri listesinde de olmalı", exerciseNameKey(draft.name) in suggested)
        }
    }

    @Test
    fun missingSkipsWhatTheDatabaseAlreadyHas() {
        val missing = builtInExercisesMissingFrom(setOf("bench press", "squat"))

        assertEquals(BUILT_IN_EXERCISES.size - 2, missing.size)
        assertTrue(missing.none { exerciseNameKey(it.name) == "bench press" })
        assertTrue(missing.none { exerciseNameKey(it.name) == "squat" })
    }

    @Test
    fun missingReturnsEverythingForAnEmptyDatabase() {
        assertEquals(BUILT_IN_EXERCISES, builtInExercisesMissingFrom(emptySet()))
    }
}
