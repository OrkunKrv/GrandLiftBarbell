package com.example.grandliftbarbell.di

import android.net.Uri
import com.example.grandliftbarbell.data.fake.FakeAuthRepository
import com.example.grandliftbarbell.data.local.AppDatabase
import com.example.grandliftbarbell.data.media.SaveVideoResult
import com.example.grandliftbarbell.domain.model.AuthError
import com.example.grandliftbarbell.domain.model.AuthResult
import com.example.grandliftbarbell.domain.model.AuthUser
import com.example.grandliftbarbell.domain.model.BUILT_IN_EXERCISES
import com.example.grandliftbarbell.domain.model.ExerciseDraft
import com.example.grandliftbarbell.domain.model.UserProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * Hesap başına ayrı veritabanı (karar 52). Asıl mesele: aynı cihazda çıkış yapıp başka bir hesapla
 * girildiğinde öncekinin verisi görünmemeli, ama geri dönüldüğünde yerinde durmalı.
 *
 * Her test kendi kimliklerini kullanıyor: veritabanları gerçek dosya ve testler arasında kalabilir.
 */
@RunWith(RobolectricTestRunner::class)
class RoomAppContainerTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val context = RuntimeEnvironment.getApplication()

    private fun container() = RoomAppContainer(context)

    /**
     * Oturumu açık, tek hesaplı container. Sahte depo kimlik olarak e-postayı kullanıyor, yani
     * hesabın verisi de o kimliğin dosyasında.
     */
    private fun containerWithAccount(email: String, password: String) = RoomAppContainer(context) {
        FakeAuthRepository(
            latencyMs = 0,
            seedAccounts = mapOf(email to password),
            initialUser = AuthUser(id = email, email = email),
        )
    }

    /**
     * Uygulamayla gelen hareketler her hesapta var (karar 4), o yüzden testler "kütüphane boş mu"
     * diye bakamıyor; kullanıcının kendi eklediklerine bakıyorlar.
     */
    private suspend fun UserData.userAddedExercises(): List<String> =
        exerciseRepository.observeActiveExercises().first().filterNot { it.isBuiltIn }.map { it.name }

    @Test
    fun `a new account opens with the built-in exercises already in place`() = runTest {
        val exercises = container().userData("seed-a").exerciseRepository.observeActiveExercises().first()

        assertEquals(BUILT_IN_EXERCISES.size, exercises.size)
        assertTrue("hepsi yerleşik olmalı: $exercises", exercises.all { it.isBuiltIn })
    }

    @Test
    fun `one account does not see another account's exercises`() = runTest {
        val container = container()

        container.userData("ex-a").exerciseRepository.addExercise(ExerciseDraft(name = "Cable Crossover"))

        assertEquals(emptyList<String>(), container.userData("ex-b").userAddedExercises())
    }

    @Test
    fun `an account finds its data again after switching away and back`() = runTest {
        val container = container()

        container.userData("back-a").exerciseRepository.addExercise(ExerciseDraft(name = "Cable Crossover"))
        // Araya başka bir hesap giriyor: ilkinin veritabanı kapatılıyor, sonra yeniden açılıyor.
        container.userData("back-b").exerciseRepository.addExercise(ExerciseDraft(name = "Leg Press"))

        assertEquals(listOf("Cable Crossover"), container.userData("back-a").userAddedExercises())
    }

    /** Onboarding'in her hesaba ayrı sorulmasının dayanağı: profil de ayrı dosyada. */
    @Test
    fun `profiles do not leak between accounts`() = runTest {
        val container = container()

        container.userData("profile-a").userProfileRepository.saveProfile(UserProfile(180, 80.0))

        assertNull(container.userData("profile-b").userProfileRepository.observeProfile().first())
    }

    /**
     * Videolar da hesap başına ayrı klasörde olmasa, bir hesabın açılışındaki "sahipsiz videoyu sil"
     * temizliği ötekinin videolarını silerdi.
     */
    @Test
    fun `pruning one account's videos leaves another account's videos alone`() = runTest {
        val container = container()
        val source = folder.newFile("clip.mp4").apply { writeBytes(byteArrayOf(1, 2, 3)) }

        val saved = container.userData("vid-a").exerciseVideoStore.save(Uri.fromFile(source))
        val token = (saved as SaveVideoResult.Saved).token

        // Öteki hesabın hiç hareketi yok: kendi klasöründeki her şeyi siler.
        container.userData("vid-b").exerciseVideoStore.pruneOrphans(emptyList())

        assertNotNull(
            "Temizlik öteki hesabın videosunu silmiş",
            container.userData("vid-a").exerciseVideoStore.resolve(token),
        )
    }

    /** Hesap silmenin yerel yarısı (karar 53): veritabanı dosyası da videolar da gitmeli. */
    @Test
    fun `deleting an account's data clears its exercises and videos`() = runTest {
        val container = container()
        val source = folder.newFile("clip.mp4").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val data = container.userData("del-a")
        data.exerciseRepository.addExercise(ExerciseDraft(name = "Cable Crossover"))
        val token = (data.exerciseVideoStore.save(Uri.fromFile(source)) as SaveVideoResult.Saved).token

        container.deleteUserData("del-a")

        // Dosya silindi; aynı kimlik yeniden istenince sıfırdan, yalnız yerleşik hareketlerle açılıyor.
        val after = container.userData("del-a")
        assertEquals(emptyList<String>(), after.userAddedExercises())
        assertNull(after.exerciseVideoStore.resolve(token))
    }

    @Test
    fun `deleting one account's data leaves the other account alone`() = runTest {
        val container = container()
        container.userData("keep-a").exerciseRepository.addExercise(ExerciseDraft(name = "Cable Crossover"))
        container.userData("keep-b").exerciseRepository.addExercise(ExerciseDraft(name = "Leg Press"))

        container.deleteUserData("keep-b")

        assertEquals(listOf("Cable Crossover"), container.userData("keep-a").userAddedExercises())
    }

    @Test
    fun `the same account gets the same instance`() {
        val container = container()

        assertSame(container.userData("same-a"), container.userData("same-a"))
    }

    /**
     * Hesap silmenin iki yarısı doğru sırada (karar 53). Yanlış parolada **hiçbir şey** silinmemeli:
     * ters sırada yapılsaydı kullanıcı hem verisini kaybeder hem hesabı yerinde kalırdı.
     */
    @Test
    fun `a wrong password deletes neither the account nor the data`() = runTest {
        val container = containerWithAccount(EMAIL, PASSWORD)
        container.userData(EMAIL).exerciseRepository.addExercise(ExerciseDraft(name = "Cable Crossover"))

        val result = container.deleteAccount("wrong-password")

        assertEquals(AuthResult.Failure(AuthError.INVALID_CREDENTIALS), result)
        assertEquals(EMAIL, container.authRepository.currentUserId)
        assertEquals(listOf("Cable Crossover"), container.userData(EMAIL).userAddedExercises())
    }

    @Test
    fun `the right password deletes the account and its data`() = runTest {
        val container = containerWithAccount(EMAIL_OK, PASSWORD)
        container.userData(EMAIL_OK).exerciseRepository.addExercise(ExerciseDraft(name = "Cable Crossover"))

        val result = container.deleteAccount(PASSWORD)

        assertEquals(AuthResult.Success, result)
        assertNull(container.authRepository.currentUserId)
        val mine = container.userData(EMAIL_OK).userAddedExercises()
        assertTrue("Hesabın verisi silinmemiş: $mine", mine.isEmpty())
    }

    @Test
    fun `database names are distinct and safe to use as file names`() {
        assertEquals("grandlift-abc123.db", AppDatabase.nameFor("abc123"))
        // Kimlik dosya adına giriyor; yol ayıracı ya da üst klasör kaçışı bırakılmamalı.
        assertEquals("grandlift-a_b.db", AppDatabase.nameFor("a/b"))
        assertEquals("grandlift-______etc.db", AppDatabase.nameFor("../../etc"))
    }

    private companion object {
        const val EMAIL = "wrong-pass@grandlift.app"
        const val EMAIL_OK = "right-pass@grandlift.app"
        const val PASSWORD = "lifter1234"
    }
}
