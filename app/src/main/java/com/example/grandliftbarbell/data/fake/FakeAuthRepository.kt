package com.example.grandliftbarbell.data.fake

import com.example.grandliftbarbell.domain.model.AuthError
import com.example.grandliftbarbell.domain.model.AuthResult
import com.example.grandliftbarbell.domain.model.AuthUser
import com.example.grandliftbarbell.domain.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Bellekte çalışan hesap deposu. Backend hazır olana kadar giriş ekranları bununla çalışır.
 *
 * Uygulama kapanınca hem hesaplar hem oturum kaybolur — sözleşmenin "oturum diske yazılmalı" kuralını
 * **karşılamaz**, gerçek implementasyon karşılayacak. Her açılışta elden bir hesap açmak zorunda
 * kalınmasın diye [DEMO_EMAIL] / [DEMO_PASSWORD] hesabı hazır geliyor.
 *
 * @param latencyMs Her çağrıdan önce beklenen süre. Yükleniyor göstergesi ve butonların kilitlenmesi
 * ancak işlem bir an sürerse denenebiliyor; 0 verilirse anında döner (testler için).
 * @param initialUser Oturum açılmış başlasın diye. `null` ise giriş ekranı gelir.
 */
class FakeAuthRepository(
    private val latencyMs: Long = 700,
    seedAccounts: Map<String, String> = mapOf(DEMO_EMAIL to DEMO_PASSWORD),
    initialUser: AuthUser? = null,
) : AuthRepository {

    /** Küçük harfe çevrilmiş e-posta -> parola. Gerçek depo parolayı böyle tutmaz, bu bir sahte. */
    private val accounts = seedAccounts.mapKeys { normalize(it.key) }.toMutableMap()
    private val session = MutableStateFlow(initialUser)
    private val lock = Mutex()

    override fun observeSession(): Flow<AuthUser?> = session.asStateFlow()

    override val currentUserId: String? get() = session.value?.id

    override suspend fun signUp(email: String, password: String): AuthResult = call {
        val key = normalize(email)
        if (key in accounts) return@call AuthResult.Failure(AuthError.EMAIL_IN_USE)
        accounts[key] = password
        session.value = userOf(key)
        AuthResult.Success
    }

    override suspend fun signIn(email: String, password: String): AuthResult = call {
        val key = normalize(email)
        // Hesabın olmaması ile parolanın yanlış olması aynı cevabı verir (karar 47).
        if (accounts[key] != password) return@call AuthResult.Failure(AuthError.INVALID_CREDENTIALS)
        session.value = userOf(key)
        AuthResult.Success
    }

    /** Gönderecek bir e-posta yok; hesap olsun olmasın başarı döner (karar 47). */
    override suspend fun sendPasswordReset(email: String): AuthResult = call { AuthResult.Success }

    override suspend fun signOut() {
        session.value = null
    }

    /** Parola yanlışsa hesap durur (karar 53); doğruysa hesap listeden düşer ve oturum kapanır. */
    override suspend fun deleteAccount(password: String): AuthResult = call {
        val key = session.value?.id ?: return@call AuthResult.Failure(AuthError.UNKNOWN)
        if (accounts[key] != password) return@call AuthResult.Failure(AuthError.INVALID_CREDENTIALS)
        accounts.remove(key)
        session.value = null
        AuthResult.Success
    }

    private suspend fun call(block: () -> AuthResult): AuthResult {
        delay(latencyMs)
        return lock.withLock(action = block)
    }

    /** Sahte kimlik: e-postanın kendisi. Gerçek implementasyonda sunucunun verdiği kimlik olur. */
    private fun userOf(normalizedEmail: String) = AuthUser(id = normalizedEmail, email = normalizedEmail)

    private fun normalize(email: String) = email.trim().lowercase()

    companion object {
        const val DEMO_EMAIL = "demo@grandlift.app"
        const val DEMO_PASSWORD = "demo1234"

        /** Oturum açılmış başlayan sahte depo için hazır kullanıcı. */
        val DEMO_USER = AuthUser(id = DEMO_EMAIL, email = DEMO_EMAIL)
    }
}
