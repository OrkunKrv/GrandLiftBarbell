package com.example.grandliftbarbell.data.firebase

import com.example.grandliftbarbell.domain.model.AuthError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Firebase hata kodlarının eşlemesi. Kod dizgesi üzerinden çalıştığı için SDK'sız, JVM'de koşar. */
class FirebaseAuthErrorsTest {

    @Test
    fun `maps the codes the user can act on`() {
        assertEquals(AuthError.INVALID_EMAIL, authErrorFor("ERROR_INVALID_EMAIL"))
        assertEquals(AuthError.WEAK_PASSWORD, authErrorFor("ERROR_WEAK_PASSWORD"))
        assertEquals(AuthError.EMAIL_IN_USE, authErrorFor("ERROR_EMAIL_ALREADY_IN_USE"))
        assertEquals(AuthError.NETWORK, authErrorFor("ERROR_NETWORK_REQUEST_FAILED"))
    }

    /** Karar 47: hesabın var olup olmadığı tek bir cevabın arkasında kalır. */
    @Test
    fun `failed sign in never says whether the account exists`() {
        listOf(
            "ERROR_WRONG_PASSWORD",
            "ERROR_USER_NOT_FOUND",
            "ERROR_INVALID_CREDENTIAL",
            "INVALID_LOGIN_CREDENTIALS",
            "ERROR_USER_DISABLED",
        ).forEach { assertEquals(it, AuthError.INVALID_CREDENTIALS, authErrorFor(it)) }
    }

    @Test
    fun `unknown and missing codes fall back`() {
        assertEquals(AuthError.UNKNOWN, authErrorFor(null))
        assertEquals(AuthError.UNKNOWN, authErrorFor(""))
        assertEquals(AuthError.UNKNOWN, authErrorFor("ERROR_TOO_MANY_REQUESTS"))
        assertEquals(AuthError.UNKNOWN, authErrorFor("ERROR_OPERATION_NOT_ALLOWED"))
    }

    /** Parola sıfırlamada sadece "hesap yok" başarı sayılır; başka hiçbir kod sayılmaz (karar 47). */
    @Test
    fun `only a missing account is treated as a sent reset link`() {
        assertTrue(isMissingAccount("ERROR_USER_NOT_FOUND"))
        assertFalse(isMissingAccount("ERROR_INVALID_EMAIL"))
        assertFalse(isMissingAccount("ERROR_NETWORK_REQUEST_FAILED"))
        assertFalse(isMissingAccount(null))
    }
}
