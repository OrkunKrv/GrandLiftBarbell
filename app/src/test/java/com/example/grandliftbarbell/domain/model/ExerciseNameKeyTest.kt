package com.example.grandliftbarbell.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.util.Locale

/** Ad benzersizliğinin dayandığı anahtar. Hem fake hem Room implementasyonu bunu kullanır. */
class ExerciseNameKeyTest {

    @Test
    fun ignoresCaseAndExtraWhitespace_evenInTurkishLocale() {
        val default = Locale.getDefault()
        try {
            // Türkçe locale'de "I".lowercase() "ı" olur; anahtar Locale.ROOT kullanmalı.
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            assertEquals(exerciseNameKey("INCLINE  Bench "), exerciseNameKey("incline bench"))
        } finally {
            Locale.setDefault(default)
        }
    }

    @Test
    fun keepsDifferentNamesApart() {
        assertNotEquals(exerciseNameKey("Bench Press"), exerciseNameKey("Benchpress"))
    }
}
