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
import com.example.grandliftbarbell.domain.model.AuthResult
import com.example.grandliftbarbell.domain.repository.AuthRepository
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.domain.repository.RoutineRepository
import com.example.grandliftbarbell.domain.repository.SettingsRepository
import com.example.grandliftbarbell.domain.repository.UserProfileRepository
import com.example.grandliftbarbell.domain.repository.WorkoutRepository

/**
 * Manuel DI. Uygulama genelinde tek örnek ([com.example.grandliftbarbell.GrandLiftApplication.container]).
 *
 * İki katman var: cihaza ait olanlar (oturum, ayarlar) doğrudan burada; hesaba ait olan her şey
 * [UserData] içinde, hesap başına ayrı veritabanı dosyasında (karar 52).
 *
 * Çağıranların çoğu (ViewModel factory'leri) oturumdaki hesabı istiyor ve [exerciseRepository] gibi
 * kısayolları kullanıyor; bunlar her okunduğunda o anki oturumun verisine çözülür, yani çıkış yapıp
 * başka bir hesapla girildikten sonra kurulan ViewModel doğru veriyi alır. Oturum yokken okunurlarsa
 * hata verirler — zaten hepsi giriş kapısının arkasındaki ekranlarda kuruluyor (karar 45).
 */
interface AppContainer {
    val authRepository: AuthRepository
    val settingsRepository: SettingsRepository

    /** [userId] hesabının verisi. Aynı kimlik için aynı örneği döndürür. */
    fun userData(userId: String): UserData

    /**
     * Oturumdaki hesabı kalıcı olarak siler: önce sunucudaki hesap, sonra cihazdaki verisi.
     * **Geri alınamaz.** Parola için bkz. [AuthRepository.deleteAccount].
     *
     * Sıra bilerek böyle: önce yerel veri silinseydi ve sunucudaki silme başarısız olsaydı (yanlış
     * parola, ağ) kullanıcı hem verisini kaybeder hem hesabı yerinde kalırdı.
     *
     * Çağıranın iptal edilmesi temizliği yarıda bırakmaz: hesap silinir silinmez oturum düşüyor,
     * uygulama hesap ekranlarına dönüyor ve bu işi başlatan ViewModel yok ediliyor. İşlem bu yüzden
     * container'ın kendi ömrüne bağlı bir scope'ta koşar; çağıran yalnız sonucu bekler.
     */
    suspend fun deleteAccount(password: String): AuthResult

    /** Oturumdaki hesabın verisi. Oturum yoksa hata verir. */
    fun currentUserData(): UserData {
        val userId = checkNotNull(authRepository.currentUserId) {
            "Oturum yokken hesap verisi istendi. Uygulama hesapsız kullanılamaz (karar 45)."
        }
        return userData(userId)
    }

    val exerciseRepository: ExerciseRepository get() = currentUserData().exerciseRepository
    val routineRepository: RoutineRepository get() = currentUserData().routineRepository
    val workoutRepository: WorkoutRepository get() = currentUserData().workoutRepository
    val userProfileRepository: UserProfileRepository get() = currentUserData().userProfileRepository

    /** Hareket videolarının dosya deposu; repository'ler sadece jetonu saklar. */
    val exerciseVideoStore: ExerciseVideoStore get() = currentUserData().exerciseVideoStore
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
    override val settingsRepository: SettingsRepository = FakeSettingsRepository()

    /**
     * Hesap ayrımı **yok**: hangi kimlik sorulursa sorulsun aynı örnek veri dönüyor. Sahte container
     * önizleme ve elle deneme için; hesap başına ayrılma gerçek implementasyonun işi (karar 52) ve
     * `RoomAppContainerTest` onu sınıyor.
     */
    private val sharedUserData = object : UserData {
        override val exerciseRepository: ExerciseRepository = fakeExercises
        override val workoutRepository: WorkoutRepository = fakeWorkouts
        override val routineRepository: RoutineRepository = FakeRoutineRepository(
            exercises = fakeExercises,
            initial = if (withSampleData) SampleData.routines else emptyList(),
            onRoutineDeleted = fakeWorkouts::detachRoutine,
        )
        override val userProfileRepository: UserProfileRepository =
            FakeUserProfileRepository(initial = if (skipOnboarding) SampleData.profile else null)
        override val exerciseVideoStore: ExerciseVideoStore = ExerciseVideoStore(context)
    }

    override fun userData(userId: String): UserData = sharedUserData

    /**
     * Hesabı siler ama cihazdaki veriye dokunmaz: sahte container'da hesap ayrımı zaten yok, silinecek
     * ayrı bir dosya da yok. Gerçek davranış [RoomAppContainer] tarafında.
     */
    override suspend fun deleteAccount(password: String): AuthResult =
        authRepository.deleteAccount(password)
}
