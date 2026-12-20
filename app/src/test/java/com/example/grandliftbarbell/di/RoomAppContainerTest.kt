package com.example.grandliftbarbell.di

import android.net.Uri
import com.example.grandliftbarbell.data.fake.FakeAuthRepository
import com.example.grandliftbarbell.data.local.AppDatabase
import com.example.grandliftbarbell.data.media.SaveVideoResult
import com.example.grandliftbarbell.domain.model.AuthError
import com.example.grandliftbarbell.domain.model.AuthResult
import com.example.grandliftbarbell.domain.model.AuthUser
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

    @Test
    fun `one account does not see another account's exercises`() = runTest {
        val container = container()

        container.userData("ex-a").exerciseRepository.addExercise(ExerciseDraft(name = "Bench Press"))

        val other = container.userData("ex-b").exerciseRepository.observeActiveExercises().first()
        assertTrue("Öteki hesap bunu görmemeli: $other", other.isEmpty())
    }

    @Test
    fun `an account finds its data again after switching away and back`() = runTest {
        val container = container()

        container.userData("back-a").exerciseRepository.addExercise(ExerciseDraft(name = "Deadlift"))
        // Araya başka bir hesap giriyor: ilkinin veritabanı kapatılıyor, sonra yeniden açılıyor.
        container.userData("back-b").exerciseRepository.addExercise(ExerciseDraft(name = "Squat"))

        val mine = container.userData("back-a").exerciseRepository.observeActiveExercises().first()
        assertEquals(listOf("Deadlift"), mine.map { it.name })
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
        data.exerciseRepository.addExercise(ExerciseDraft(name = "Bench Press"))
        val token = (data.exerciseVideoStore.save(Uri.fromFile(source)) as SaveVideoResult.Saved).token

        container.deleteUserData("del-a")

        val after = container.userData("del-a")
        assertTrue(after.exerciseRepository.observeActiveExercises().first().isEmpty())
        assertNull(after.exerciseVideoStore.resolve(token))
    }

    @Test
    fun `deleting one account's data leaves the other account alone`() = runTest {
        val container = container()
        container.userData("keep-a").exerciseRepository.addExercise(ExerciseDraft(name = "Squat"))
        container.userData("keep-b").exerciseRepository.addExercise(ExerciseDraft(name = "Deadlift"))

        container.deleteUserData("keep-b")

        val survivors = container.userData("keep-a").exerciseRepository.observeActiveExercises().first()
        assertEquals(listOf("Squat"), survivors.map { it.name })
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
        container.userData(EMAIL).exerciseRepository.addExercise(ExerciseDraft(name = "Bench Press"))

        val result = container.deleteAccount("wrong-password")

        assertEquals(AuthResult.Failure(AuthError.INVALID_CREDENTIALS), result)
        assertEquals(EMAIL, container.authRepository.currentUserId)
        val exercises = container.userData(EMAIL).exerciseRepository.observeActiveExercises().first()
        assertEquals(listOf("Bench Press"), exercises.map { it.name })
    }

    @Test
    fun `the right password deletes the account and its data`() = runTest {
        val container = containerWithAccount(EMAIL_OK, PASSWORD)
        container.userData(EMAIL_OK).exerciseRepository.addExercise(ExerciseDraft(name = "Squat"))

        val result = container.deleteAccount(PASSWORD)

        assertEquals(AuthResult.Success, result)
        assertNull(container.authRepository.currentUserId)
        val exercises = container.userData(EMAIL_OK).exerciseRepository.observeActiveExercises().first()
        assertTrue("Hesabın verisi silinmemiş: $exercises", exercises.isEmpty())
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
