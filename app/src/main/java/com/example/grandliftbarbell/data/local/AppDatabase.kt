package com.example.grandliftbarbell.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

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
        const val VERSION = 1

        /**
         * Her hesabın kendi dosyası (karar 52). Kimlik dosya adına giriyor, o yüzden dosya adında
         * yeri olmayan karakterler eleniyor: Firebase kimliği zaten harf ve rakamdan oluşuyor ama
         * dosya adını dışarıdan gelen bir dizgeye emanet etmemek gerekiyor.
         */
        fun nameFor(userId: String): String {
            val safe = userId.map { if (it.isLetterOrDigit()) it else '_' }.joinToString("")
            return "grandlift-$safe.db"
        }

        fun build(context: Context, name: String): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, name).build()
    }
}
