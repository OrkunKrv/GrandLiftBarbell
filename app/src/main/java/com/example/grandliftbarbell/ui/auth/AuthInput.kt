package com.example.grandliftbarbell.ui.auth

/**
 * Giriş ve kayıt kutularının kuralları. Üç ekran (giriş, kayıt, parola sıfırlama) aynı kuralları kullanır.
 * Compose'a bağımlı değil; birim testleri `AuthInputTest` içinde.
 *
 * Buradaki kontroller sunucuya gitmeden önce elemek için; son söz sunucunun
 * ([com.example.grandliftbarbell.domain.model.AuthError]).
 */
object AuthInput {

    /** RFC 5321'in adres sınırı. Kutuya daha uzunu yazılamaz. */
    const val MAX_EMAIL_LENGTH = 254

    /** Tek sert parola kuralı. Büyük harf/rakam/simge zorunlu değil, güç göstergesi sadece yol gösterir. */
    const val MIN_PASSWORD_LENGTH = 8

    /** Üstü kesilmesin diye kutuda sınır. Çoğu sunucu zaten bu civarında keser. */
    const val MAX_PASSWORD_LENGTH = 64

    /** Güç göstergesinde fazladan puan kazandıran uzunluk. */
    const val LONG_PASSWORD_LENGTH = 12

    /**
     * Kasten gevşek: `a@b.co` geçer, `a@b` geçmez. Amaç yazım hatasını ("gmail,com", boşluk) yakalamak,
     * adresin gerçekten var olduğuna karar vermek değil — onu ancak gönderilen e-posta kanıtlar.
     */
    private val EMAIL = Regex("""[^\s@]+@[^\s@.]+(\.[^\s@.]+)+""")

    /** E-posta kutusu: boşluk kabul edilmez, en fazla [MAX_EMAIL_LENGTH] karakter. */
    fun filterEmail(text: String): String = text.filterNot { it.isWhitespace() }.take(MAX_EMAIL_LENGTH)

    /** Parola kutusu: sadece uzunluk sınırı. Karakter atmak kullanıcının parolasını sessizce bozardı. */
    fun filterPassword(text: String): String = text.take(MAX_PASSWORD_LENGTH)

    /** Depolama ve karşılaştırma biçimi: kırpılmış ve küçük harf (e-posta harfe duyarsızdır). */
    fun normalizeEmail(text: String): String = text.trim().lowercase()

    fun isValidEmail(text: String): Boolean = EMAIL.matches(normalizeEmail(text))

    /** Yeni parola için. Girişte kullanılmaz: var olan hesabın parolası bu kuraldan kısa olabilir. */
    fun isValidNewPassword(text: String): Boolean = text.length in MIN_PASSWORD_LENGTH..MAX_PASSWORD_LENGTH

    /**
     * Parolanın kabaca ne kadar sağlam olduğu. Kaydı **engellemez**, sadece kutunun altında gösterilir.
     * Uzunluk ve karakter çeşitliliği puanlanır; [MIN_PASSWORD_LENGTH] altındaki her parola [PasswordStrength.WEAK].
     */
    fun strength(password: String): PasswordStrength {
        if (password.isEmpty()) return PasswordStrength.NONE
        if (password.length < MIN_PASSWORD_LENGTH) return PasswordStrength.WEAK

        var score = 1 // uzunluk kuralını geçti
        if (password.length >= LONG_PASSWORD_LENGTH) score++
        if (password.any { it.isDigit() } && password.any { it.isLetter() }) score++
        if (password.any { !it.isLetterOrDigit() }) score++

        // Üç puan "güçlü" için yetiyor: simge zorunlu değil, uzunluk da tek başına puan kazandırıyor.
        // Dört puan şartı koşmak uzun ve iyi bir parolayı "orta" göstererek simge dayatırdı.
        return when {
            score >= 3 -> PasswordStrength.STRONG
            score == 2 -> PasswordStrength.FAIR
            else -> PasswordStrength.WEAK
        }
    }
}

/** Parola güç göstergesinin kademeleri. [NONE] = kutu boş, gösterge çizilmez. */
enum class PasswordStrength {
    NONE,
    WEAK,
    FAIR,
    STRONG;

    /** Göstergede dolan çubuk sayısı (toplam [BARS]). */
    val filledBars: Int
        get() = when (this) {
            NONE -> 0
            WEAK -> 1
            FAIR -> 2
            STRONG -> 3
        }

    companion object {
        const val BARS = 3
    }
}
