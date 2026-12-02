package com.example.grandliftbarbell.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.example.grandliftbarbell.domain.model.WeightUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreSettingsRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun dataStore(scope: TestScope): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = scope) {
            folder.newFile("settings.preferences_pb").also { it.delete() }
        }

    @Test
    fun weightUnit_defaultsToKg() = runTest {
        val repo = DataStoreSettingsRepository(dataStore(this))
        assertEquals(WeightUnit.KG, repo.observeWeightUnit().first())
    }

    @Test
    fun weightUnit_isPersisted() = runTest {
        val store = dataStore(this)

        DataStoreSettingsRepository(store).setWeightUnit(WeightUnit.LB)

        // Aynı dosyayı okuyan yeni bir repository de değeri görmeli.
        assertEquals(WeightUnit.LB, DataStoreSettingsRepository(store).observeWeightUnit().first())
    }
}
