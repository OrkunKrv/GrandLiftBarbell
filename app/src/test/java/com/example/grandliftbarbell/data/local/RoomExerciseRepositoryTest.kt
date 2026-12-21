package com.example.grandliftbarbell.data.local

import com.example.grandliftbarbell.data.ExerciseRepositoryContractTest
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import org.junit.After
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

/** Room implementasyonu sözleşmeyi karşılıyor mu. Testler [ExerciseRepositoryContractTest]'te. */
@RunWith(RobolectricTestRunner::class)
class RoomExerciseRepositoryTest : ExerciseRepositoryContractTest() {

    private var db: AppDatabase? = null

    override fun createRepository(clock: () -> Instant): ExerciseRepository {
        val database = createTestDatabase()
        db = database
        return RoomExerciseRepository(database, clock)
    }

    /** Uygulamadaki yolun kendisi: `AppDatabase.build` bunu her açılışta `onOpen` içinde çağırıyor. */
    override suspend fun seedBuiltInExercises(repository: ExerciseRepository) {
        seedBuiltInExercises(checkNotNull(db).openHelper.writableDatabase)
    }

    @After
    fun closeDatabase() {
        db?.close()
    }
}
