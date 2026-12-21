package com.example.grandliftbarbell.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.grandliftbarbell.domain.model.ExerciseDraft
import com.example.grandliftbarbell.domain.model.builtInExercisesMissingFrom
import com.example.grandliftbarbell.domain.model.exerciseNameKey

/**
 * Uygulamayla gelen hareketleri veritabanına yazar (karar 4).
 *
 * Veritabanı her açıldığında koşar ([AppDatabase.build] içindeki `onOpen`), çünkü iki işi birden
 * görmesi gerekiyor: yeni kurulumda kütüphaneyi dolu açmak ve katalog sonradan büyüdüğünde eksik
 * kalanları mevcut kurulumlara da indirmek. İkincisi olmasaydı her yeni hareket için bir migration
 * yazmak gerekirdi.
 *
 * Her açılışta çalışmasının maliyeti tek bir `nameKey` taraması; eklenecek bir şey yoksa yazma da
 * olmuyor. Room'un verdiği ham `SupportSQLiteDatabase` üzerinden gidiyor, DAO üzerinden değil:
 * `onOpen` sırasında veritabanı henüz dönülmemiş durumda, DAO çağrısı açılış yoluna geri girerdi.
 *
 * Sütun adları [ExerciseEntity] ve [ExerciseMuscleEntity] ile elle eşleşiyor — şemadaki bir ad
 * değişirse burası sessizce bozulmasın diye `BuiltInExerciseSeedTest` tohumlanan satırları DAO
 * üzerinden okuyup kontrol ediyor.
 */
internal object BuiltInExerciseSeedCallback : RoomDatabase.Callback() {
    override fun onOpen(db: SupportSQLiteDatabase) = seedBuiltInExercises(db)
}

internal fun seedBuiltInExercises(db: SupportSQLiteDatabase) {
    val missing = builtInExercisesMissingFrom(existingNameKeys(db))
    if (missing.isEmpty()) return

    db.beginTransaction()
    try {
        missing.forEach { draft -> db.insertBuiltIn(draft) }
        db.setTransactionSuccessful()
    } finally {
        db.endTransaction()
    }
}

/**
 * Silinmişler dahil bütün hareketlerin anahtarları: ad benzersizliği silinmiş kayıtları da kapsıyor,
 * yani adı tutulmuş bir hareketi ikinci kez eklemek unique index'e çarpardı (karar 10).
 *
 * Kullanıcının kendi eklediği bir hareket yerleşik hareketle aynı adı taşıyorsa (uygulamanın bu
 * kararı taşımadığı sürümünden gelen kurulumlar) o satıra dokunulmuyor: kullanıcının yazdığı
 * açıklamayı ve videoyu korumak, kaydı silinemez yapmaktan önce geliyor.
 */
private fun existingNameKeys(db: SupportSQLiteDatabase): Set<String> =
    db.query("SELECT nameKey FROM exercises").use { cursor ->
        buildSet {
            while (cursor.moveToNext()) add(cursor.getString(0))
        }
    }

private fun SupportSQLiteDatabase.insertBuiltIn(draft: ExerciseDraft) {
    val values = ContentValues().apply {
        put("name", draft.name.trim())
        put("nameKey", exerciseNameKey(draft.name))
        put("description", draft.description)
        put("equipment", draft.equipment.name)
        put("isBodyweight", draft.isBodyweight)
        putNull("videoUri")
        put("isBuiltIn", true)
        putNull("deletedAt")
    }
    val exerciseId = insert("exercises", SQLiteDatabase.CONFLICT_ABORT, values)

    draft.muscleRows(exerciseId).forEach { row ->
        val muscle = ContentValues().apply {
            put("exerciseId", row.exerciseId)
            put("muscle", row.muscle)
            put("role", row.role)
        }
        insert("exercise_muscles", SQLiteDatabase.CONFLICT_ABORT, muscle)
    }
}
