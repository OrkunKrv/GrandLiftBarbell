package com.example.grandliftbarbell.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StandardExerciseNamesTest {

    @Test
    fun namesAreUniqueAndTrimmed() {
        val keys = STANDARD_EXERCISE_NAMES.map(::exerciseNameKey)

        assertEquals("aynı ad iki kez olmamalı", keys.size, keys.distinct().size)
        STANDARD_EXERCISE_NAMES.forEach { name ->
            assertEquals("ad kendi anahtarıyla aynı yazımda olmalı", name.trim(), name)
            assertFalse("ad boş olmamalı", name.isBlank())
        }
    }

    @Test
    fun emptyQuerySuggestsTheStartOfTheList() {
        // Liste animasyonu olan hareketlerle başlıyor: alan boşken onlar görünsün.
        val suggestions = suggestExerciseNames("")

        assertEquals(EXERCISE_NAME_SUGGESTION_LIMIT, suggestions.size)
        assertEquals(STANDARD_EXERCISE_NAMES.take(EXERCISE_NAME_SUGGESTION_LIMIT), suggestions)
    }

    @Test
    fun prefixMatchesComeFirst() {
        val suggestions = suggestExerciseNames("squ")

        assertEquals("Squat", suggestions.first())
        // "Front Squat" ve "Bulgarian Split Squat" kelime başı eşleşmesi, sonra gelirler.
        assertTrue(suggestions.containsAll(listOf("Front Squat", "Bulgarian Split Squat")))
    }

    @Test
    fun matchingIgnoresCaseAndSpacing() {
        assertEquals(suggestExerciseNames("bench"), suggestExerciseNames("  BENCH  "))
        assertTrue(suggestExerciseNames("ben").contains("Bench Press"))
    }

    @Test
    fun exactMatchIsNotSuggestedBack() {
        // Kullanıcı adı zaten tam yazmışsa öneri çıkmasın; "Bench Press" yazarken diğerleri kalır.
        assertFalse(suggestExerciseNames("Bench Press").contains("Bench Press"))
        assertTrue(suggestExerciseNames("Bench Press").contains("Incline Bench Press"))
    }

    @Test
    fun takenNamesAreNotSuggested() {
        val taken = setOf(exerciseNameKey("Squat"), exerciseNameKey("Deadlift"))

        val suggestions = suggestExerciseNames("", taken = taken)

        assertFalse(suggestions.contains("Squat"))
        assertFalse(suggestions.contains("Deadlift"))
        assertEquals(EXERCISE_NAME_SUGGESTION_LIMIT, suggestions.size)
    }

    @Test
    fun unknownQueryHasNoSuggestions() {
        assertTrue(suggestExerciseNames("zzzz").isEmpty())
    }

    @Test
    fun limitIsRespected() {
        assertEquals(3, suggestExerciseNames("press", limit = 3).size)
    }
}
