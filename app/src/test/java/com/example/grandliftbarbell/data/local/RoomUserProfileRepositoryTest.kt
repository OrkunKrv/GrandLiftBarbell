package com.example.grandliftbarbell.data.local

import com.example.grandliftbarbell.domain.model.UserProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RoomUserProfileRepositoryTest {

    private val db = createTestDatabase()
    private val profiles = RoomUserProfileRepository(db.userProfileDao())

    @After
    fun closeDatabase() = db.close()

    @Test
    fun profile_isNullBeforeOnboarding() = runTest {
        assertNull(profiles.observeProfile().first())
    }

    @Test
    fun save_createsThenUpdatesTheSameSingleRow() = runTest {
        profiles.saveProfile(UserProfile(heightCm = 180, bodyWeightKg = 80.4))
        assertEquals(UserProfile(180, 80.4), profiles.observeProfile().first())

        // Ayarlardan kilo güncellemesi; ikinci bir profil satırı oluşmamalı.
        profiles.saveProfile(UserProfile(heightCm = 180, bodyWeightKg = 79.8))

        assertEquals(UserProfile(180, 79.8), profiles.observeProfile().first())
        assertEquals(1, rowCount())
    }

    private fun rowCount(): Int =
        db.query("SELECT COUNT(*) FROM user_profile", emptyArray()).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
}
