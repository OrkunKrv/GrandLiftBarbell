package com.example.grandliftbarbell.domain.repository

import com.example.grandliftbarbell.domain.model.AuthResult
import com.example.grandliftbarbell.domain.model.AuthUser
import kotlinx.coroutines.flow.Flow

/**
 * Hesap ve oturum. Uygulama hesapsız kullanılamaz (karar 45): oturum yoksa arayüz giriş ekranında kalır.
 *
 * Şu an bellekte çalışan `FakeAuthRepository` ile karşılanıyor; gerçek implementasyon bu sözleşmeye
 * uymak zorunda. Uyulması gereken kurallar:
 * - E-posta **büyük/küçük harf duyarsızdır**; karşılaştırma ve saklama küçük harfe çevrilerek yapılır.
 * - Parola hiçbir katmanda düz metin saklanmaz ve [observeSession] ile dışarı verilmez.
 * - Başarılı [signUp] ve [signIn] oturumu da açar; çağıran ayrıca bir şey yapmaz.
 */
interface AuthRepository {

    /**
     * Giriş yapılmamışsa `null`. İlk değer okunana kadar yayın yapmaz; uygulama kökü bu yüzden
     * açılışta bir an boş zemin gösterir (giriş ekranı görünüp kaybolmasın diye).
     *
     * Oturum **diske yazılmalı**: uygulama kapanıp açılınca kullanıcı tekrar giriş yapmak zorunda kalmaz.
     */
    fun observeSession(): Flow<AuthUser?>

    /**
     * Oturumdaki kullanıcının kimliği, oturum yoksa `null`. [observeSession]'ın o anki değerinin
     * kimliğiyle aynı olmak zorunda.
     *
     * Akışı beklemeden, **senkron** okunur: hangi kullanıcının verisinin açılacağına karar veren
     * yer (`di/AppContainer`) bir ViewModel kurulurken buna bakıyor ve orada askıya alınamıyor.
     */
    val currentUserId: String?

    /**
     * Yeni hesap açar ve oturumu başlatır.
     *
     * Aynı e-posta kayıtlıysa [com.example.grandliftbarbell.domain.model.AuthError.EMAIL_IN_USE] döner;
     * var olan hesabın parolası **değişmez**.
     */
    suspend fun signUp(email: String, password: String): AuthResult

    /** Var olan hesaba girer. Hesap yoksa da parola yanlışsa da `INVALID_CREDENTIALS` döner (karar 47). */
    suspend fun signIn(email: String, password: String): AuthResult

    /**
     * Parola sıfırlama bağlantısı gönderir.
     *
     * Hesap **yoksa da** [AuthResult.Success] döner: "böyle bir hesap yok" demek hangi e-postaların
     * kayıtlı olduğunu sızdırır (karar 47). Hata sadece gerçekten gönderilemediğinde (ağ vb.) döner.
     */
    suspend fun sendPasswordReset(email: String): AuthResult

    /** Oturumu kapatır. Cihazdaki antrenman verisine dokunulmaz (karar 46). */
    suspend fun signOut()

    /**
     * Hesabı kalıcı olarak siler ve oturumu kapatır. **Geri alınamaz.**
     *
     * [password] her seferinde isteniyor (karar 53): sunucu, hesap silme gibi hassas işlemler için
     * oturumun yakın zamanda doğrulanmış olmasını şart koşuyor. Parola işlemden hemen önce yeniden
     * doğrulandığı için bu şart her zaman sağlanıyor ve kullanıcı "önce çıkıp tekrar girin" gibi bir
     * duvara çarpmıyor. Yanlış parola
     * [com.example.grandliftbarbell.domain.model.AuthError.INVALID_CREDENTIALS] döndürür.
     *
     * Bu çağrı **yalnız hesabı** siler; cihazdaki veriyi silmek çağıranın işi
     * ([com.example.grandliftbarbell.di.AppContainer.deleteAccount] ikisini sırayla yapar).
     */
    suspend fun deleteAccount(password: String): AuthResult
}
