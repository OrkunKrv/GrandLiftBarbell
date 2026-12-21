package com.example.grandliftbarbell.domain.model

import java.time.Instant
import java.util.Locale

/** Veritabanında enum adı olarak saklanır; mevcut sabitlerin adı değiştirilmemeli. */
enum class Equipment {
    NONE,
    BARBELL,
    DUMBBELL,
    KETTLEBELL,
    MACHINE,
    CABLE,
    PLATE,
    RESISTANCE_BAND,
    SUSPENSION,
    OTHER,
}

/**
 * Hareket kütüphanesindeki bir hareket.
 *
 * @property isBodyweight Şınav, barfiks, dips gibi hareketler. Bu hareketlerde
 *   [SetEntry.weightKg] *eklenen* ağırlıktır; efektif yük = vücut ağırlığı + eklenen ağırlık.
 * @property primaryMuscles Ana çalışan kaslar.
 * @property secondaryMuscles Yardımcı kaslar. [primaryMuscles] ile kesişmez.
 * @property isBuiltIn Uygulamayla gelen hareket (karar 4, [BUILT_IN_EXERCISES]). Silinemez ve adı
 *   değiştirilemez; öteki alanları kullanıcıya açıktır.
 * @property deletedAt Soft delete zamanı. `null` ise hareket aktiftir. Yerleşik harekette hep `null`.
 */
data class Exercise(
    val id: Long,
    val name: String,
    val description: String,
    val equipment: Equipment,
    val isBodyweight: Boolean,
    val primaryMuscles: Set<Muscle>,
    val secondaryMuscles: Set<Muscle>,
    val videoUri: String? = null,
    val isBuiltIn: Boolean = false,
    val deletedAt: Instant? = null,
) {
    val isDeleted: Boolean get() = deletedAt != null
}

/**
 * Hareket oluşturma / düzenleme formunun verisi.
 *
 * `isBuiltIn` burada bilerek **yok**: yerleşiklik kullanıcının yazabileceği bir alan değil, kaydın
 * kendi özelliği. Tohumlama onu doğrudan yazar, düzenleme kayıttakini olduğu gibi korur.
 */
data class ExerciseDraft(
    val name: String,
    val description: String = "",
    val equipment: Equipment = Equipment.NONE,
    val isBodyweight: Boolean = false,
    val primaryMuscles: Set<Muscle> = emptySet(),
    val secondaryMuscles: Set<Muscle> = emptySet(),
    val videoUri: String? = null,
)

/**
 * Ad benzersizliği bu anahtar üzerinden kontrol edilir (silinmiş hareketler dahil).
 * Baştaki/sondaki boşluklar atılır, aradaki boşluklar teke indirilir, büyük/küçük harf farkı yok sayılır.
 *
 * [Locale.ROOT] bilerek kullanılıyor: Türkçe locale'de "I".lowercase() "ı" olur ve
 * "INCLINE" ile "incline" farklı anahtar üretirdi.
 */
fun exerciseNameKey(name: String): String =
    name.trim().replace(WHITESPACE, " ").lowercase(Locale.ROOT)

private val WHITESPACE = Regex("\\s+")
