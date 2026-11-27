package com.example.grandliftbarbell.domain.repository

import com.example.grandliftbarbell.domain.model.UserProfile
import com.example.grandliftbarbell.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow

/** Onboarding'de girilen profil (boy/kilo). */
interface UserProfileRepository {

    /** Onboarding tamamlanmadıysa `null`. */
    fun observeProfile(): Flow<UserProfile?>

    /** Profili oluşturur veya günceller. İlk çağrı onboarding'i tamamlar. */
    suspend fun saveProfile(profile: UserProfile)
}

/** Uygulama ayarları (DataStore ile tutulması öneriliyor). */
interface SettingsRepository {

    /** Varsayılan: [WeightUnit.KG]. */
    fun observeWeightUnit(): Flow<WeightUnit>

    suspend fun setWeightUnit(unit: WeightUnit)
}
