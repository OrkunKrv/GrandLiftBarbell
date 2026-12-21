package com.example.grandliftbarbell.data.fake

import com.example.grandliftbarbell.data.ExerciseRepositoryContractTest
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import java.time.Instant

/** Bellekteki implementasyon sözleşmeyi karşılıyor mu. Testler [ExerciseRepositoryContractTest]'te. */
class FakeExerciseRepositoryTest : ExerciseRepositoryContractTest() {

    override fun createRepository(clock: () -> Instant): ExerciseRepository =
        FakeExerciseRepository(clock = clock)

    override suspend fun seedBuiltInExercises(repository: ExerciseRepository) {
        (repository as FakeExerciseRepository).seedBuiltInExercises()
    }
}
