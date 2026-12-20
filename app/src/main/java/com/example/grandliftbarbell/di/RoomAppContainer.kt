package com.example.grandliftbarbell.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.example.grandliftbarbell.data.firebase.FirebaseAuthRepository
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
 * Gerçek (kalıcı) container: Room + DataStore + Firebase Auth. Uygulama
 * [com.example.grandliftbarbell.GrandLiftApplication] içinde bunu kullanır; [FakeAppContainer]
 * geliştirme, önizleme ve testler için durur.
 *
 * Hesap başına ayrı veritabanı dosyası (karar 52): `grandlift-<uid>.db`. Tablolar ve sorgular hesap
 * kimliği taşımıyor, ayrım dosya seviyesinde. Ayarlar (ağırlık birimi) cihaza ait, tek DataStore'da.
 *
 * @param context Application context verilmeli; veritabanı ve DataStore uygulama ömrü boyunca açıktır.
 */
class RoomAppContainer(context: Context) : AppContainer {

    private val appContext = context.applicationContext

    /**
     * Hesaplar Firebase Auth'ta; oturum SDK'nın kendi deposunda kalıcı. Bellekte çalışan
     * `FakeAuthRepository` yalnız [FakeAppContainer] içinde (önizleme, test, elle deneme) duruyor.
     *
     * `by lazy`: container kurulmak için Firebase'e muhtaç olmasın. Firebase SDK'sı manifestteki
     * `ContentProvider`'ı ile kuruluyor ve bu Robolectric altında hiç olmuyor; `RoomAppContainerTest`
     * container'ı doğrudan kurup yalnız veritabanı tarafını sınayabiliyor. Uygulamada depo zaten ilk
     * giriş ekranında isteniyor.
     */
    override val authRepository: AuthRepository by lazy { FirebaseAuthRepository() }

    override val settingsRepository: SettingsRepository =
        DataStoreSettingsRepository(appContext.settingsDataStore)

    /**
     * Açık olan hesabın verisi. Aynı anda tek hesap açık: yeni bir kimlik gelince öncekinin
     * veritabanı kapatılıyor, böylece dosya tanıtıcıları ve Room'un sorgu izleyicisi boşa dönmüyor.
     *
     * Çıkış yapıldığında kapatma yapılmıyor, çünkü çıkışı container görmüyor; bir sonraki hesap
     * geldiğinde kapanıyor. Aradaki sürede açık kalan boş bir veritabanı zarar vermiyor.
     */
    private var open: OpenUserData? = null

    @Synchronized
    override fun userData(userId: String): UserData {
        open?.let { if (it.userId == userId) return it }
        open?.close()
        return OpenUserData(appContext, userId).also { open = it }
    }
}

/** Tek bir hesabın açık veritabanı ve onun üstündeki repository'ler. */
private class OpenUserData(context: Context, val userId: String) : UserData {

    private val database = AppDatabase.build(context, AppDatabase.nameFor(userId))

    override val exerciseRepository: ExerciseRepository = RoomExerciseRepository(database)
    override val routineRepository: RoutineRepository = RoomRoutineRepository(database)
    override val workoutRepository: WorkoutRepository = RoomWorkoutRepository(database)
    override val userProfileRepository: UserProfileRepository =
        RoomUserProfileRepository(database.userProfileDao())
    override val exerciseVideoStore: ExerciseVideoStore = ExerciseVideoStore(context, userId = userId)

    fun close() = database.close()
}
