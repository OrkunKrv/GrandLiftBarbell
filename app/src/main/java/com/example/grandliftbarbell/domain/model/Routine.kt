package com.example.grandliftbarbell.domain.model

/**
 * Antrenman şablonu, örn. "Push Day". Sadece hangi hareketlerin hangi sırayla yapılacağını tutar.
 *
 * @property exercises Sıralı liste. Sonradan soft delete edilmiş hareketler de listede kalır
 *   ([Exercise.isDeleted] ile ayırt edilir); arayüz bunları işaretleyebilir.
 */
data class Routine(
    val id: Long,
    val name: String,
    val note: String,
    val exercises: List<Exercise>,
)

/** Rutin oluşturma / düzenleme verisi. [exerciseIds] sırası rutindeki sıradır. */
data class RoutineDraft(
    val name: String,
    val note: String = "",
    val exerciseIds: List<Long> = emptyList(),
)
