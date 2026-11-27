package com.example.grandliftbarbell.data.fake

import com.example.grandliftbarbell.domain.model.UserProfile
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import com.example.grandliftbarbell.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeUserProfileRepository(initial: UserProfile? = null) : UserProfileRepository {
    private val state = MutableStateFlow(initial)
    override fun observeProfile(): Flow<UserProfile?> = state.asStateFlow()
    override suspend fun saveProfile(profile: UserProfile) {
        state.value = profile
    }
}

class FakeSettingsRepository(initial: WeightUnit = WeightUnit.KG) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    override fun observeWeightUnit(): Flow<WeightUnit> = state.asStateFlow()
    override suspend fun setWeightUnit(unit: WeightUnit) {
        state.value = unit
    }
}
