package com.example.grandliftbarbell.data.local

import androidx.room.Room
import org.robolectric.RuntimeEnvironment

/**
 * Testler için bellekte açılan veritabanı. Robolectric altında çalışır, her test kendi örneğini
 * açıp kapatır. Foreign key'ler Room'un varsayılanı olarak açıktır; `ON DELETE` davranışları
 * (cascade, set null) burada da gerçek uygulamadaki gibi işler.
 */
internal fun createTestDatabase(): AppDatabase =
    Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
