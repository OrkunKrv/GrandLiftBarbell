package com.example.grandliftbarbell.data.firebase

import com.example.grandliftbarbell.domain.model.AuthError

/**
 * Firebase'in hata kodlarını uygulamanın [AuthError] listesine çevirir.
 *
 * Kod dizgesi üzerinden çalışıyor (istisna sınıfı üzerinden değil): tek sebebi testlerin Firebase
 * SDK'sına dokunmadan yazılabilmesi. Eşleme kuralları:
 * - **Hesabın var olup olmadığı sızdırılmaz** (karar 47): "parola yanlış", "kullanıcı yok" ve
 *   "hesap devre dışı" aynı [AuthError.INVALID_CREDENTIALS] cevabını alır.
 * - Tanınmayan kod [AuthError.UNKNOWN] olur; kullanıcıya "bir şeyler ters gitti" denir. Listeye
 *   her kodu eklemek yerine kullanıcının yapabileceği bir şey olanları eklemek yeterli.
 *
 * @param errorCode `FirebaseAuthException.errorCode`. `null` ise [AuthError.UNKNOWN].
 */
internal fun authErrorFor(errorCode: String?): AuthError = when (errorCode) {
    "ERROR_INVALID_EMAIL" -> AuthError.INVALID_EMAIL
    "ERROR_WEAK_PASSWORD" -> AuthError.WEAK_PASSWORD
    "ERROR_EMAIL_ALREADY_IN_USE" -> AuthError.EMAIL_IN_USE

    // Dördü de aynı cevabı alır (karar 47). ERROR_INVALID_CREDENTIAL ve INVALID_LOGIN_CREDENTIALS,
    // Firebase'in "e-posta sayımı koruması" (email enumeration protection) açıkken döndürdüğü
    // birleşik kodlar; proje bu koruma kapatılsa da çalışsın diye eski kodlar da listede.
    "ERROR_WRONG_PASSWORD",
    "ERROR_USER_NOT_FOUND",
    "ERROR_INVALID_CREDENTIAL",
    "INVALID_LOGIN_CREDENTIALS",
    "ERROR_USER_DISABLED",
    -> AuthError.INVALID_CREDENTIALS

    // Ağ hatası normalde FirebaseNetworkException olarak geliyor; bu kod yine de karşılığa bağlı
    // çünkü bazı çağrılar onu FirebaseAuthException içine sarıyor.
    "ERROR_NETWORK_REQUEST_FAILED" -> AuthError.NETWORK

    else -> AuthError.UNKNOWN
}

/**
 * Parola sıfırlamada "böyle bir hesap yok" cevabı başarı sayılır mı.
 *
 * Sayılır (karar 47): hangi e-postaların kayıtlı olduğunu sızdırmamak için ekran hesap olsa da
 * olmasa da aynı onay metnini gösterir. Firebase'in e-posta sayımı koruması açıkken zaten başarı
 * dönüyor; bu kontrol koruma kapalı olan projelerde de sözleşmeyi ayakta tutuyor.
 */
internal fun isMissingAccount(errorCode: String?): Boolean = errorCode == "ERROR_USER_NOT_FOUND"
