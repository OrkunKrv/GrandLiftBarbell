package com.example.grandliftbarbell.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.example.grandliftbarbell.data.fake.FakeAuthRepository
import com.example.grandliftbarbell.data.local.AppDatabase
import com.example.grandliftbarbell.data.local.RoomExerciseRepository
import com.example.grandliftbarbell.data.local.RoomRoutineRepository
import com.example.grandliftbarbell.data.local.RoomUserProfileRepository
import com.example.grandliftbarbell.data.local.RoomWorkoutRepository
import com.example.grandliftbarbell.data.media.ExerciseVideoStore
import com.example.grandliftbarbell.data.prefs.DataStoreSettingsRepository
import com.example.grandliftbarbell.domain.repository.AuthRepository
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.domain.repository.RoutineRepository
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import com.example.grandliftbarbell.domain.repository.UserProfileRepository
import com.example.grandliftbarbell.domain.repository.WorkoutRepository

/** DataStore dosyası; `Context` başına tek örnek olması için üst seviye delege. */
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Gerçek (kalıcı) container: Room + DataStore. Uygulama [com.example.grandliftbarbell.GrandLiftApplication]
 * içinde bunu kullanır; [FakeAppContainer] geliştirme, önizleme ve testler için durur.
 *
 * @param context Application context verilmeli; veritabanı ve DataStore uygulama ömrü boyunca açıktır.
 */
class RoomAppContainer(context: Context) : AppContainer {

    private val database = AppDatabase.build(context)

    /**
     * Hesapların backend'i henüz yok; giriş ekranları şimdilik bellekte çalışan sahte depoyla duruyor.
     * Yani oturum uygulama kapanınca düşer ve açılan hesap kaybolur — hazır gelen demo hesabıyla
     * girilebilir (bkz. `FakeAuthRepository`). Gerçek implementasyon yazılınca burada o verilir,
     * arayüzde hiçbir şey değişmez.
     */
    override val authRepository: AuthRepository = FakeAuthRepository()

    override val exerciseRepository: ExerciseRepository = RoomExerciseRepository(database)
    override val routineRepository: RoutineRepository = RoomRoutineRepository(database)
    override val workoutRepository: WorkoutRepository = RoomWorkoutRepository(database)
    override val userProfileRepository: UserProfileRepository =
        RoomUserProfileRepository(database.userProfileDao())
    override val settingsRepository: SettingsRepository =
        DataStoreSettingsRepository(context.settingsDataStore)
    override val exerciseVideoStore: ExerciseVideoStore = ExerciseVideoStore(context)
}
