package com.example.grandliftbarbell.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Uygulamanın yerel veritabanı. Hesap/bulut senkronizasyonu kapsam dışıdır
 * (bkz. PROJECT_SPEC.md, karar 8), tek kaynak budur.
 *
 * Şema değiştiğinde [VERSION] artırılır ve bir `Migration` yazılır. Üretilen şema dosyaları
 * `app/schemas/` altındadır; sürüm artırmadan tablo değiştirmek kurulu uygulamalarda çökmeye yol açar.
 */
@Database(
    entities = [
        ExerciseEntity::class,
        ExerciseMuscleEntity::class,
        RoutineEntity::class,
        RoutineExerciseEntity::class,
        WorkoutEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutSetEntity::class,
        UserProfileEntity::class,
    ],
    version = AppDatabase.VERSION,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun exerciseDao(): ExerciseDao
    abstract fun routineDao(): RoutineDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun userProfileDao(): UserProfileDao

    companion object {
        const val VERSION = 2

        /**
         * Yerleşik hareket sütunu (karar 4). `DEFAULT 0` şart: sütun `NOT NULL` ve mevcut satırlara
         * bir değer gerekiyor — kullanıcının kendi eklediği hareketler yerleşik sayılmamalı.
         *
         * Satırların kendisi burada eklenmiyor: onu [BuiltInExerciseSeedCallback] bir sonraki açılışta
         * yapıyor, böylece katalog ileride büyüdüğünde yeni bir migration gerekmiyor.
         */
        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN isBuiltIn INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Her hesabın kendi dosyası (karar 52). Kimlik dosya adına giriyor, o yüzden dosya adında
         * yeri olmayan karakterler eleniyor: Firebase kimliği zaten harf ve rakamdan oluşuyor ama
         * dosya adını dışarıdan gelen bir dizgeye emanet etmemek gerekiyor.
         */
        fun nameFor(userId: String): String {
            val safe = userId.map { if (it.isLetterOrDigit()) it else '_' }.joinToString("")
            return "grandlift-$safe.db"
        }

        /**
         * Hesabın veritabanını açar. Uygulamayla gelen hareketler her açılışta kontrol edilir
         * (bkz. [BuiltInExerciseSeedCallback]), dolayısıyla kütüphane hiçbir zaman boş dönmez.
         *
         * Testler veritabanını `createTestDatabase()` ile kurar ve tohumlama **olmadan** çalışır:
         * sözleşme testleri boş bir kütüphane üzerinden gidiyor.
         */
        fun build(context: Context, name: String): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(MIGRATION_1_2)
                .addCallback(BuiltInExerciseSeedCallback)
                .build()
    }
}
