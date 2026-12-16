package com.example.grandliftbarbell.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StarterExercisesTest {

    @Test
    fun draftsAreValid() {
        val keys = STARTER_EXERCISES.map { exerciseNameKey(it.name) }
        assertEquals("aynı hareket iki kez olmamalı", keys.size, keys.distinct().size)

        STARTER_EXERCISES.forEach { draft ->
            // Form kaydederken birincil kas zorunlu; paket de aynı kurala uymalı.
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
        STARTER_EXERCISES.filter { it.isBodyweight }.forEach { draft ->
            assertEquals("${draft.name}: vücut ağırlığı hareketinde ekipman yok", Equipment.NONE, draft.equipment)
        }
        assertTrue(
            "pakette en az bir vücut ağırlığı hareketi olmalı",
            STARTER_EXERCISES.any { it.isBodyweight },
        )
    }

    @Test
    fun starterNamesAreAlsoSuggested() {
        // İki liste ayrı yerlerde duruyor; yazımları ayrışırsa paket "eksik" görünmeye devam eder.
        val suggested = STANDARD_EXERCISE_NAMES.map(::exerciseNameKey).toSet()

        STARTER_EXERCISES.forEach { draft ->
            assertTrue("${draft.name} öneri listesinde de olmalı", exerciseNameKey(draft.name) in suggested)
        }
    }

    @Test
    fun missingSkipsWhatTheLibraryAlreadyHas() {
        val missing = missingStarterExercises(listOf("bench press", "  SQUAT  "))

        assertEquals(STARTER_EXERCISES.size - 2, missing.size)
        assertTrue(missing.none { exerciseNameKey(it.name) == "bench press" })
        assertTrue(missing.none { exerciseNameKey(it.name) == "squat" })
    }

    @Test
    fun missingReturnsEverythingForAnEmptyLibrary() {
        assertEquals(STARTER_EXERCISES, missingStarterExercises(emptyList()))
    }
}
