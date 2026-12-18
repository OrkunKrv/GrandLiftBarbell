package com.example.grandliftbarbell.domain.model

/**
 * Giriş yapmış kullanıcı. Parola burada hiçbir zaman tutulmaz; arayüz sadece [email] gösterir.
 *
 * [id] sunucunun verdiği kimlik. Yerel veri (hareketler, antrenmanlar) şimdilik hesaba bağlı değil,
 * tek cihazda tek kullanıcı varsayılıyor (bkz. PROJECT_SPEC bölüm 9).
 */
data class AuthUser(
    val id: String,
    val email: String,
)

/**
 * Hesap işlemlerinin başarısızlık nedenleri. Her biri kullanıcıya ayrı bir cümle olarak gösterilir
 * (`ui/auth/authErrorMessage`), o yüzden liste bilerek kısa: kullanıcının yapabileceği bir şey yoksa
 * [UNKNOWN] yeterli.
 */
enum class AuthError {
    /** E-posta biçimi sunucuya göre geçersiz. İstemci tarafındaki kontrol bunu zaten eler. */
    INVALID_EMAIL,

    /** Parola sunucunun kurallarına takıldı. İstemcinin uzunluk kuralı geçse bile gelebilir. */
    WEAK_PASSWORD,

    EMAIL_IN_USE,

    /** Giriş başarısız. "Hesap yok" ile "parola yanlış" ayrımı bilerek yapılmaz (karar 47). */
    INVALID_CREDENTIALS,

    NETWORK,
    UNKNOWN,
}

/** Hesap işlemlerinin sonucu. Başarıda dönecek veri yok: oturum `observeSession()` üzerinden akar. */
sealed interface AuthResult {
    data object Success : AuthResult
    data class Failure(val error: AuthError) : AuthResult
}
