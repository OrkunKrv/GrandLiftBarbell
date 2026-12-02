package com.example.grandliftbarbell.data.local

import com.example.grandliftbarbell.domain.model.UserProfile
import com.example.grandliftbarbell.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Tek satırlık profil tablosu. Satır yoksa onboarding tamamlanmamıştır ve `null` döner. */
class RoomUserProfileRepository(private val dao: UserProfileDao) : UserProfileRepository {

    override fun observeProfile(): Flow<UserProfile?> =
        dao.observe().map { it?.toDomain() }.distinctUntilChanged()

    override suspend fun saveProfile(profile: UserProfile) {
        dao.upsert(profile.toEntity())
    }
}
