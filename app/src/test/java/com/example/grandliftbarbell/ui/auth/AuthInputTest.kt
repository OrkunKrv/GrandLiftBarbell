package com.example.grandliftbarbell.ui.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Giriş/kayıt kutularının kuralları. Compose'a bağımlı değil, JVM'de koşar. */
class AuthInputTest {

    @Test
    fun `accepts ordinary addresses`() {
        listOf(
            "demo@grandlift.app",
            "orkun.karavelioglu@example.com",
            "a@b.co",
            "lifter+push-day@mail.example.co.uk",
        ).forEach { assertTrue(it, AuthInput.isValidEmail(it)) }
    }

    @Test
    fun `rejects addresses without a dotted domain`() {
        listOf(
            "",
            "demo",
            "demo@",
            "@grandlift.app",
            "demo@grandlift",
            "demo@grandlift.",
            "demo grandlift@mail.com",
            "demo@@grandlift.app",
            "demo@grandlift..app",
        ).forEach { assertFalse(it, AuthInput.isValidEmail(it)) }
    }

    @Test
    fun `email check ignores case and surrounding space`() {
        assertTrue(AuthInput.isValidEmail("  DEMO@GrandLift.App  "))
        assertEquals("demo@grandlift.app", AuthInput.normalizeEmail("  DEMO@GrandLift.App  "))
    }

    @Test
    fun `email box drops whitespace and caps the length`() {
        assertEquals("demo@grandlift.app", AuthInput.filterEmail("demo @grand lift.app"))
        assertEquals(AuthInput.MAX_EMAIL_LENGTH, AuthInput.filterEmail("a".repeat(400)).length)
    }

    @Test
    fun `password box only caps the length`() {
        // Parolanın içindeki boşluk ve simgeler korunur; eleme yapmak parolayı sessizce bozardı.
        assertEquals("pull up! 42", AuthInput.filterPassword("pull up! 42"))
        assertEquals(AuthInput.MAX_PASSWORD_LENGTH, AuthInput.filterPassword("x".repeat(200)).length)
    }

    @Test
    fun `new password must be at least the minimum length`() {
        assertFalse(AuthInput.isValidNewPassword(""))
        assertFalse(AuthInput.isValidNewPassword("x".repeat(AuthInput.MIN_PASSWORD_LENGTH - 1)))
        assertTrue(AuthInput.isValidNewPassword("x".repeat(AuthInput.MIN_PASSWORD_LENGTH)))
        assertTrue(AuthInput.isValidNewPassword("x".repeat(AuthInput.MAX_PASSWORD_LENGTH)))
        assertFalse(AuthInput.isValidNewPassword("x".repeat(AuthInput.MAX_PASSWORD_LENGTH + 1)))
    }

    @Test
    fun `strength is empty only for an empty box`() {
        assertEquals(PasswordStrength.NONE, AuthInput.strength(""))
        assertEquals(0, PasswordStrength.NONE.filledBars)
    }

    @Test
    fun `anything shorter than the minimum is weak`() {
        // Simge ve rakam karışık olsa da uzunluk kuralını geçmeyen parola güçlü sayılmaz.
        assertEquals(PasswordStrength.WEAK, AuthInput.strength("A1!"))
        assertEquals(PasswordStrength.WEAK, AuthInput.strength("Aa1!Bb2"))
    }

    @Test
    fun `length and variety raise the strength`() {
        // Sadece uzunluk kuralını geçen, tek çeşit karakterli parola hâlâ zayıf.
        assertEquals(PasswordStrength.WEAK, AuthInput.strength("aaaaaaaa"))
        assertEquals(PasswordStrength.FAIR, AuthInput.strength("barbell1"))
        assertEquals(PasswordStrength.FAIR, AuthInput.strength("aaaaaaaaaaaa"))
        // Uzunluk tek başına yeter; simge şart değil.
        assertEquals(PasswordStrength.STRONG, AuthInput.strength("barbellpress1"))
        assertEquals(PasswordStrength.STRONG, AuthInput.strength("barbell1!"))
    }

    @Test
    fun `filled bars never exceed the meter`() {
        PasswordStrength.entries.forEach {
            assertTrue(it.name, it.filledBars in 0..PasswordStrength.BARS)
        }
        assertEquals(PasswordStrength.BARS, PasswordStrength.STRONG.filledBars)
    }
}
