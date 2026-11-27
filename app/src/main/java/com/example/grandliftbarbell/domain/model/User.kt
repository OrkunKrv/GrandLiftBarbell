package com.example.grandliftbarbell.domain.model

/** Onboarding'de girilen bilgiler. Profil yoksa onboarding tamamlanmamış demektir. */
data class UserProfile(
    val heightCm: Int,
    val bodyWeightKg: Double,
)

/** Kullanıcının ağırlık birimi tercihi. Depolama her zaman kg'dır. */
enum class WeightUnit {
    KG,
    LB;

    /** kg cinsinden değeri bu birime çevirir (gösterim için). */
    fun fromKg(kg: Double): Double = if (this == KG) kg else kg / KG_PER_LB

    /** Bu birimde girilen değeri kg'a çevirir (kaydetmek için). */
    fun toKg(value: Double): Double = if (this == KG) value else value * KG_PER_LB

    companion object {
        const val KG_PER_LB = 0.45359237
    }
}
