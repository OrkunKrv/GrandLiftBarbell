package com.example.grandliftbarbell.data.firebase

import com.example.grandliftbarbell.domain.model.AuthError
import com.example.grandliftbarbell.domain.model.AuthResult
import com.example.grandliftbarbell.domain.model.AuthUser
import com.example.grandliftbarbell.domain.repository.AuthRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await

/**
 * [AuthRepository]'nin Firebase Auth ile gerçek implementasyonu. Yöntem sadece e-posta + parola
 * (karar 45); Firebase konsolunda da yalnız o sağlayıcı açık.
 *
 * Sözleşmenin "oturum diske yazılmalı" maddesini Firebase karşılıyor: giriş yapan kullanıcı SDK'nın
 * kendi deposunda tutuluyor, uygulama kapanıp açılınca geri yükleniyor. Burada ek bir saklama yok.
 *
 * Firebase uygulaması elle başlatılmıyor: `google-services` eklentisinin gömdüğü ayarlarla SDK kendi
 * `ContentProvider`'ı üzerinden açılışta kuruluyor.
 *
 * @param auth Testlerde/önizlemede değiştirilebilsin diye dışarıdan verilebilir. Uygulamada tek örnek.
 */
class FirebaseAuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) : AuthRepository {

    /**
     * Firebase'in oturum dinleyicisi kaydedilir kaydedilmez elindeki değerle bir kez çağrılır, bu
     * yüzden akış "okunmayı bekleyen" bir boşluk bırakmıyor: diske yazılmış kullanıcı SDK kurulurken
     * geri yüklendiği için ilk yayın doğrudan doğru değeri taşır (giriş ekranı bir an görünüp
     * kaybolmaz).
     *
     * Dinleyici jeton yenilenmesinde de tetiklendiğinden [distinctUntilChanged] var: aynı kullanıcı
     * tekrar tekrar yayınlanıp arayüzü boşuna kurmasın.
     */
    override fun observeSession(): Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toAuthUser()) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    /** SDK oturumu kurulurken diskten geri yüklediği için açılışta da doğru değeri verir. */
    override val currentUserId: String? get() = auth.currentUser?.uid

    /** Başarıda oturumu Firebase kendisi açar; [observeSession] yeni kullanıcıyı yayınlar. */
    override suspend fun signUp(email: String, password: String): AuthResult = call {
        auth.createUserWithEmailAndPassword(normalize(email), password).await()
    }

    override suspend fun signIn(email: String, password: String): AuthResult = call {
        auth.signInWithEmailAndPassword(normalize(email), password).await()
    }

    /**
     * Hesap yoksa da başarı döner (karar 47): "böyle bir hesap yok" cevabı hangi e-postaların
     * kayıtlı olduğunu sızdırır. İçteki `catch` sadece o kodu yutar, kalan her hata [call]'a gider.
     */
    override suspend fun sendPasswordReset(email: String): AuthResult = call {
        try {
            auth.sendPasswordResetEmail(normalize(email)).await()
        } catch (e: FirebaseAuthException) {
            if (!isMissingAccount(e.errorCode)) throw e
        }
    }

    /** Cihazdaki antrenman verisine dokunulmaz (karar 46). */
    override suspend fun signOut() {
        auth.signOut()
    }

    /**
     * Önce parolayla yeniden doğrulama, sonra silme (karar 53). Sıra önemli: Firebase silmeyi
     * ancak oturum yakın zamanda doğrulanmışsa kabul ediyor (`ERROR_REQUIRES_RECENT_LOGIN`),
     * doğrulama hemen öncesinde yapıldığı için o hataya hiç düşülmüyor.
     *
     * Silme başarılı olunca Firebase oturumu kendisi kapatıyor; `observeSession` null yayınlıyor ve
     * uygulama kökü hesap ekranlarına dönüyor.
     */
    override suspend fun deleteAccount(password: String): AuthResult {
        val user = auth.currentUser ?: return AuthResult.Failure(AuthError.UNKNOWN)
        val credential = EmailAuthProvider.getCredential(user.email.orEmpty(), password)
        return call {
            user.reauthenticate(credential).await()
            user.delete().await()
        }
    }

    /**
     * Firebase çağrısını çalıştırır, istisnasını [AuthError]'a çevirir.
     *
     * Beklenmedik bir istisna da [AuthError.UNKNOWN] olur: giriş ekranında çökmektense "bir şeyler
     * ters gitti" demek yeğdir. [CancellationException] bunun dışında ve yeniden fırlatılır — yutulursa
     * iptal edilmiş bir coroutine başarısız olmuş gibi görünür.
     */
    private suspend fun call(block: suspend () -> Unit): AuthResult =
        try {
            block()
            AuthResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseNetworkException) {
            AuthResult.Failure(AuthError.NETWORK)
        } catch (e: FirebaseAuthException) {
            AuthResult.Failure(authErrorFor(e.errorCode))
        } catch (e: Exception) {
            AuthResult.Failure(AuthError.UNKNOWN)
        }

    /** Sözleşme gereği e-posta kırpılmış ve küçük harf gider (e-posta harfe duyarsızdır). */
    private fun normalize(email: String) = email.trim().lowercase()
}

/** Firebase kullanıcısının arayüzün gördüğü hâli. Parola hiçbir zaman taşınmaz. */
private fun FirebaseUser.toAuthUser() = AuthUser(id = uid, email = email.orEmpty())
