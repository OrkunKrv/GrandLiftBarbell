package com.example.grandliftbarbell.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Ayarlar DataStore Preferences'ta tutulur (bkz. PROJECT_SPEC.md, bölüm 4).
 *
 * Birim sadece gösterim/girişi etkiler; ağırlıklar veritabanında her zaman kg'dır, bu yüzden
 * ayarın bozulması veya okunamaması veri kaybına yol açmaz: [WeightUnit.KG]'a düşülür.
 */
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override fun observeWeightUnit(): Flow<WeightUnit> = dataStore.data
        // Dosya okunamazsa (ilk açılış yarıda kaldı, disk hatası) uygulama çökmesin.
        .catch { cause -> if (cause is IOException) emit(emptyPreferences()) else throw cause }
        .map { prefs -> prefs[WEIGHT_UNIT]?.let(::weightUnitOrNull) ?: WeightUnit.KG }
        .distinctUntilChanged()

    override suspend fun setWeightUnit(unit: WeightUnit) {
        dataStore.edit { prefs -> prefs[WEIGHT_UNIT] = unit.name }
    }

    private companion object {
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")

        /** Tanınmayan değer (eski/ileri sürüm, elle bozulmuş dosya) varsayılana düşer. */
        fun weightUnitOrNull(name: String): WeightUnit? = WeightUnit.entries.find { it.name == name }
    }
}
