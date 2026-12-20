package com.example.grandliftbarbell.di

import android.net.Uri
import com.example.grandliftbarbell.data.local.AppDatabase
import com.example.grandliftbarbell.data.media.SaveVideoResult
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

    @Test
    fun `the same account gets the same instance`() {
        val container = container()

        assertSame(container.userData("same-a"), container.userData("same-a"))
    }

    @Test
    fun `database names are distinct and safe to use as file names`() {
        assertEquals("grandlift-abc123.db", AppDatabase.nameFor("abc123"))
        // Kimlik dosya adına giriyor; yol ayıracı ya da üst klasör kaçışı bırakılmamalı.
        assertEquals("grandlift-a_b.db", AppDatabase.nameFor("a/b"))
        assertEquals("grandlift-______etc.db", AppDatabase.nameFor("../../etc"))
    }
}
