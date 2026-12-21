package com.example.grandliftbarbell.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.time.Instant

/**
 * Room tabloları.
 *
 * Enum'lar sütunlarda **ad (`name`) olarak** saklanır ve [Mappers] içinde çözülür; böylece
 * ileride eklenen yeni bir sabit eski sürümü çökertmez (bilinmeyen değer güvenli bir
 * varsayılana düşer). `Instant` alanları epoch milisaniye olarak tutulur (bkz. [Converters]).
 */

/** [ExerciseMuscleEntity.role] için; veritabanında adıyla saklanır. */
enum class MuscleRole {
    PRIMARY,
    SECONDARY,
}

/**
 * Hareket kütüphanesi kaydı.
 *
 * @property nameKey `exerciseNameKey(name)`. Ad benzersizliği bu sütundaki **unique index** ile
 *   garanti edilir; index silinmiş kayıtları da kapsar, yani aynı anahtar hiçbir zaman iki kez olmaz.
 * @property isBuiltIn Uygulamayla gelen hareket (karar 4). Satırı `BuiltInExerciseSeed` yazar;
 *   silme sorgusu bu sütuna bakıp yerleşik kaydı atlar, yani koruma iş mantığında değil sorguda.
 * @property deletedAt Soft delete zamanı; `null` ise hareket aktiftir. Kayıt asla gerçekten silinmez,
 *   böylece geçmiş antrenmanlar hareketi görmeye devam eder.
 */
@Entity(
    tableName = "exercises",
    indices = [Index(value = ["nameKey"], unique = true)],
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val nameKey: String,
    val description: String,
    val equipment: String,
    val isBodyweight: Boolean,
    val videoUri: String?,
    // Varsayılan şemada da yazılı: sütun sürüm 2'de ALTER ile eklendi, mevcut satırlar 0 oldu.
    @ColumnInfo(defaultValue = "0") val isBuiltIn: Boolean = false,
    val deletedAt: Instant?,
)

/** Hareket–kas ilişkisi. Bir kas aynı harekette iki rolde bulunamaz (birincil anahtar engeller). */
@Entity(
    tableName = "exercise_muscles",
    primaryKeys = ["exerciseId", "muscle"],
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ExerciseMuscleEntity(
    val exerciseId: Long,
    val muscle: String,
    val role: String,
)

/** Rutin (şablon). Liste sırası oluşturulma sırasıdır, yani `id`. */
@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val note: String,
)

/**
 * Rutindeki bir hareket. Birincil anahtar aynı hareketin rutine iki kez girmesini engeller
 * (bkz. PROJECT_SPEC.md, karar 28). [position] rutindeki sırayı verir.
 */
@Entity(
    tableName = "routine_exercises",
    primaryKeys = ["routineId", "exerciseId"],
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("exerciseId")],
)
data class RoutineExerciseEntity(
    val routineId: Long,
    val exerciseId: Long,
    val position: Int,
)

/**
 * Tamamlanmış antrenman kaydı.
 *
 * [routineId] üzerindeki foreign key `ON DELETE SET NULL`: rutin silinince kayıt korunur,
 * sadece bağı kopar (bkz. PROJECT_SPEC.md, karar 17).
 */
@Entity(
    tableName = "workouts",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("routineId"), Index("startedAt")],
)
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long?,
    val name: String,
    val startedAt: Instant,
    val durationMinutes: Int?,
    val note: String,
    val bodyWeightKg: Double,
)

/** Antrenmanda yapılan bir hareket. [position] antrenmandaki sırayı verir. */
@Entity(
    tableName = "workout_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workoutId"), Index("exerciseId")],
)
data class WorkoutExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val exerciseId: Long,
    val position: Int,
)

/** Tek set. Ağırlık her zaman kg saklanır (bkz. PROJECT_SPEC.md, karar 6). */
@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutExerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workoutExerciseId")],
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutExerciseId: Long,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
)

/** Onboarding profili. Tek satırlık tablo; [id] her zaman [SINGLETON_ID]. */
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val heightCm: Int,
    val bodyWeightKg: Double,
) {
    companion object {
        const val SINGLETON_ID = 0
    }
}

// --- İlişkili okumalar (Room @Relation) -------------------------------------------------------

data class ExerciseWithMuscles(
    @Embedded val exercise: ExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "exerciseId")
    val muscles: List<ExerciseMuscleEntity>,
)

data class RoutineWithExercises(
    @Embedded val routine: RoutineEntity,
    @Relation(entity = RoutineExerciseEntity::class, parentColumn = "id", entityColumn = "routineId")
    val exercises: List<RoutineExerciseWithExercise>,
)

data class RoutineExerciseWithExercise(
    @Embedded val ref: RoutineExerciseEntity,
    @Relation(entity = ExerciseEntity::class, parentColumn = "exerciseId", entityColumn = "id")
    val exercise: ExerciseWithMuscles,
)

data class WorkoutWithExercises(
    @Embedded val workout: WorkoutEntity,
    @Relation(entity = WorkoutExerciseEntity::class, parentColumn = "id", entityColumn = "workoutId")
    val exercises: List<WorkoutExerciseWithSets>,
)

data class WorkoutExerciseWithSets(
    @Embedded val ref: WorkoutExerciseEntity,
    @Relation(entity = ExerciseEntity::class, parentColumn = "exerciseId", entityColumn = "id")
    val exercise: ExerciseWithMuscles,
    @Relation(parentColumn = "id", entityColumn = "workoutExerciseId")
    val sets: List<WorkoutSetEntity>,
)
