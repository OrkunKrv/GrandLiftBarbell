package com.example.grandliftbarbell.ui.common

import com.example.grandliftbarbell.domain.model.WeightUnit
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Boy/kilo girişinin kuralları. Onboarding ve Ayarlar aynı kuralları kullanır.
 * Compose'a bağımlı değil; birim testleri `BodyInputTest` içinde.
 */
object BodyInput {

    val HEIGHT_CM_RANGE = 100..250

    /** Kabul edilen vücut ağırlığı, girilen birim cinsinden. Uçlar yuvarlak sayı olsun diye birim başına ayrı. */
    fun weightRange(unit: WeightUnit): IntRange = when (unit) {
        WeightUnit.KG -> 30..300
        WeightUnit.LB -> 66..660
    }

    /** Boy kutusu: sadece rakam, en fazla 3 hane. */
    fun filterHeight(text: String): String = text.filter { it in '0'..'9' }.take(3)

    /**
     * Kilo kutusu: en fazla 3 hane, tek ondalık ayracı (nokta ya da virgül; TR klavyede virgül çıkar)
     * ve ayraçtan sonra en fazla 1 hane. Kurala uymayan karakterler atılır.
     */
    fun filterWeight(text: String): String {
        val out = StringBuilder()
        var intDigits = 0
        var separatorSeen = false
        var decimals = 0
        for (c in text) {
            when {
                c in '0'..'9' && !separatorSeen -> if (intDigits < 3) {
                    out.append(c)
                    intDigits++
                }
                c in '0'..'9' -> if (decimals < 1) {
                    out.append(c)
                    decimals++
                }
                (c == '.' || c == ',') && !separatorSeen && intDigits > 0 -> {
                    out.append(c)
                    separatorSeen = true
                }
            }
        }
        return out.toString()
    }

    fun parseHeight(text: String): Int? = text.toIntOrNull()

    fun parseWeight(text: String): Double? = text.replace(',', '.').toDoubleOrNull()

    fun isValidHeight(text: String): Boolean = parseHeight(text)?.let { it in HEIGHT_CM_RANGE } == true

    fun isValidWeight(text: String, unit: WeightUnit): Boolean {
        val value = parseWeight(text) ?: return false
        val range = weightRange(unit)
        return value >= range.first && value <= range.last
    }

    /** Kayıtlı kg değerini düzenleme kutusuna yazılacak metne çevirir: 80.0 kg -> "80", lb'de -> "176,4" (TR). */
    fun weightText(kg: Double, unit: WeightUnit, locale: Locale = Locale.getDefault()): String {
        val tenths = (unit.fromKg(kg) * 10).roundToLong()
        if (tenths % 10 == 0L) return (tenths / 10).toString()
        val separator = DecimalFormatSymbols.getInstance(locale).decimalSeparator
        return "${tenths / 10}$separator${tenths % 10}"
    }

    /** Birim değişince kutudaki değeri yeni birime çevirir. Sayı değilse (boş, yarım) olduğu gibi bırakır. */
    fun convertWeightText(text: String, from: WeightUnit, to: WeightUnit, locale: Locale = Locale.getDefault()): String {
        if (from == to) return text
        val value = parseWeight(text) ?: return text
        return weightText(from.toKg(value), to, locale)
    }

    /** İlk açılışta seçili gelen birim: lb kullanan ülkelerde lb, diğerlerinde kg. */
    fun defaultUnit(locale: Locale = Locale.getDefault()): WeightUnit =
        if (locale.country in setOf("US", "LR", "MM")) WeightUnit.LB else WeightUnit.KG
}
