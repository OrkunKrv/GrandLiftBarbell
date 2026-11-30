package com.example.grandliftbarbell.ui.common

/**
 * Sayı kutularının ortak filtreleri. Kurala uymayan karakter atılır; kullanıcı hata mesajı görmez,
 * sadece yazamaz. Ondalık ayracı nokta ya da virgül olabilir (TR klavyede virgül çıkar).
 */
object NumberInput {

    /** Sadece rakam, en fazla [maxDigits] hane. */
    fun filterInt(text: String, maxDigits: Int): String = text.filter { it in '0'..'9' }.take(maxDigits)

    /** En fazla [maxIntDigits] tam hane, tek ayraç ve ayraçtan sonra en fazla [maxDecimals] hane. */
    fun filterDecimal(text: String, maxIntDigits: Int, maxDecimals: Int): String {
        val out = StringBuilder()
        var intDigits = 0
        var separatorSeen = false
        var decimals = 0
        for (c in text) {
            when {
                c in '0'..'9' && !separatorSeen -> if (intDigits < maxIntDigits) {
                    out.append(c)
                    intDigits++
                }
                c in '0'..'9' -> if (decimals < maxDecimals) {
                    out.append(c)
                    decimals++
                }
                (c == '.' || c == ',') && !separatorSeen && intDigits > 0 && maxDecimals > 0 -> {
                    out.append(c)
                    separatorSeen = true
                }
            }
        }
        return out.toString()
    }

    fun parseDecimal(text: String): Double? = text.replace(',', '.').toDoubleOrNull()
}
