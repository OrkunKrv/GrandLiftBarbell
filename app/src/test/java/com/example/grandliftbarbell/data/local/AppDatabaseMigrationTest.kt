package com.example.grandliftbarbell.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Şema geçişleri. Buradaki testlerin derdi kurulu uygulamalar: sürüm artıp migration yanlış
 * yazılırsa uygulama açılışta çöker ve kullanıcının verisi erişilemez hale gelir.
 *
 * `runMigrationsAndValidate` geçişten sonra tabloyu `app/schemas/<sürüm>.json` ile karşılaştırır,
 * yani sütun adı/tipi/varsayılanı tutmuyorsa test düşer.
 */
@RunWith(RobolectricTestRunner::class)
class AppDatabaseMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    /**
     * Sürüm 2 yerleşik hareket sütununu ekliyor (karar 4). Kullanıcının elindeki hareketler hem
     * yerinde kalmalı hem de **yerleşik sayılmamalı**: aksi halde kendi eklediği hareket bir
     * güncellemeden sonra silinemez olurdu.
     */
    @Test
    fun `migrating to 2 keeps user exercises and leaves them editable`() {
        helper.createDatabase(DB_NAME, 1).use { v1 ->
            v1.execSQL(
                "INSERT INTO exercises (name, nameKey, description, equipment, isBodyweight, videoUri, deletedAt) " +
                    "VALUES ('Cable Crossover', 'cable crossover', 'kendi notum', 'CABLE', 0, NULL, NULL)",
            )
        }

        val v2 = helper.runMigrationsAndValidate(DB_NAME, 2, true, AppDatabase.MIGRATION_1_2)

        v2.query("SELECT name, description, isBuiltIn FROM exercises").use { row ->
            assertTrue("hareket kaybolmuş", row.moveToFirst())
            assertEquals("Cable Crossover", row.getString(0))
            assertEquals("kendi notum", row.getString(1))
            assertEquals("kullanıcının hareketi yerleşik sayılmamalı", 0, row.getInt(2))
            assertEquals("tek satır beklenirdi", 1, row.count)
        }
    }

    /**
     * Sürüm 3 form videosu sütununu düşürüyor. Tablo yeniden kurulduğu için asıl risk burada:
     * satırların kendisi (ve `id`'leri, dolayısıyla kas satırlarıyla bağı) yerinde kalmalı.
     */
    @Test
    fun `migrating to 3 drops the video column and keeps the exercises`() {
        helper.createDatabase(DB_NAME, 2).use { v2 ->
            v2.execSQL(
                "INSERT INTO exercises (id, name, nameKey, description, equipment, isBodyweight, videoUri, isBuiltIn, deletedAt) " +
                    "VALUES (7, 'Cable Crossover', 'cable crossover', 'kendi notum', 'CABLE', 0, 'local:clip.mp4', 0, NULL)",
            )
            v2.execSQL("INSERT INTO exercise_muscles (exerciseId, muscle, role) VALUES (7, 'CHEST', 'PRIMARY')")
        }

        val v3 = helper.runMigrationsAndValidate(DB_NAME, 3, true, AppDatabase.MIGRATION_2_3)

        v3.query("SELECT id, name, description, isBuiltIn FROM exercises").use { row ->
            assertTrue("hareket kaybolmuş", row.moveToFirst())
            assertEquals("id değişirse kas satırları başka bir harekete bağlanır", 7, row.getInt(0))
            assertEquals("Cable Crossover", row.getString(1))
            assertEquals("kendi notum", row.getString(2))
            assertEquals(0, row.getInt(3))
            assertEquals("tek satır beklenirdi", 1, row.count)
        }
        v3.query("SELECT muscle FROM exercise_muscles WHERE exerciseId = 7").use { row ->
            assertTrue("kas satırı kaybolmuş", row.moveToFirst())
            assertEquals("CHEST", row.getString(0))
        }
    }

    private companion object {
        /**
         * Tam yol veriliyor, çıplak dosya adı değil: yardımcı sınıf veritabanını verilen adla
         * açıyor ama Room onu `databases/` altındaki tam yola çeviriyor ve iki ad tutmayınca
         * "bu sürücü başka bir veritabanı için kurulmuştu" hatası veriyor.
         */
        val DB_NAME: String = InstrumentationRegistry.getInstrumentation()
            .targetContext.getDatabasePath("migration-test.db").absolutePath
    }
}
