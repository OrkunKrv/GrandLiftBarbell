package com.example.grandliftbarbell.di

import android.content.Context
import com.example.grandliftbarbell.data.fake.FakeAuthRepository
import com.example.grandliftbarbell.data.fake.FakeExerciseRepository
import com.example.grandliftbarbell.data.fake.FakeRoutineRepository
import com.example.grandliftbarbell.data.fake.FakeSettingsRepository
import com.example.grandliftbarbell.data.fake.FakeUserProfileRepository
import com.example.grandliftbarbell.data.fake.FakeWorkoutRepository
import com.example.grandliftbarbell.data.fake.SampleData
import com.example.grandliftbarbell.data.media.ExerciseVideoStore
import com.example.grandliftbarbell.domain.repository.AuthRepository
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.domain.repository.RoutineRepository
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import com.example.grandliftbarbell.domain.repository.UserProfileRepository
import com.example.grandliftbarbell.domain.repository.WorkoutRepository

/**
 * Manuel DI. Uygulama genelinde tek örnek ([com.example.grandliftbarbell.GrandLiftApplication.container]).
 *
 * Backend hazır olduğunda Room tabanlı bir implementasyon (örn. `RoomAppContainer(context)`) yazılıp
 * Application'da [FakeAppContainer] yerine o verilir; UI tarafında başka bir şey değişmez.
 */
interface AppContainer {
    val authRepository: AuthRepository
    val exerciseRepository: ExerciseRepository
    val routineRepository: RoutineRepository
    val workoutRepository: WorkoutRepository
    val userProfileRepository: UserProfileRepository
    val settingsRepository: SettingsRepository

    /** Hareket videolarının dosya deposu; repository'ler sadece jetonu saklar. */
    val exerciseVideoStore: ExerciseVideoStore
}

/**
 * Bellekte çalışan sahte repository'ler. Uygulama kapanınca veri kaybolur.
 *
 * Videolar burada da gerçek dosya deposunu kullanır: dosya işlemlerinin sahtesini yazmak yerine
 * uygulamanın kendi alanına yazmak daha az sürpriz üretiyor.
 *
 * @param withSampleData `true` ise örnek hareket/rutin/antrenman ile açılır.
 * @param skipOnboarding `true` ise onboarding'i tamamlanmış örnek profille açılır. Onboarding ekranını
 * denemek için `FakeAppContainer(context, skipOnboarding = false)` verin.
 * @param skipAuth `true` ise oturum açılmış başlar. Giriş ekranlarını denemek için
 * `FakeAppContainer(context, skipAuth = false)` verin.
 */
class FakeAppContainer(
    context: Context,
    withSampleData: Boolean = true,
    skipOnboarding: Boolean = withSampleData,
    skipAuth: Boolean = skipOnboarding,
) : AppContainer {

    private val fakeExercises = FakeExerciseRepository(
        initial = if (withSampleData) SampleData.exercises else emptyList(),
    )
    private val fakeWorkouts = FakeWorkoutRepository(
        exercises = fakeExercises,
        initial = if (withSampleData) SampleData.workouts() else emptyList(),
    )

    override val authRepository: AuthRepository = FakeAuthRepository(
        initialUser = if (skipAuth) FakeAuthRepository.DEMO_USER else null,
    )
    override val exerciseRepository: ExerciseRepository = fakeExercises
    override val workoutRepository: WorkoutRepository = fakeWorkouts
    override val routineRepository: RoutineRepository = FakeRoutineRepository(
        exercises = fakeExercises,
        initial = if (withSampleData) SampleData.routines else emptyList(),
        onRoutineDeleted = fakeWorkouts::detachRoutine,
    )
    override val userProfileRepository: UserProfileRepository =
        FakeUserProfileRepository(initial = if (skipOnboarding) SampleData.profile else null)
    override val settingsRepository: SettingsRepository = FakeSettingsRepository()
    override val exerciseVideoStore: ExerciseVideoStore = ExerciseVideoStore(context)
}
