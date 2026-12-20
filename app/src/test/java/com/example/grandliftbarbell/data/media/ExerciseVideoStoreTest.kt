package com.example.grandliftbarbell.data.media

import android.net.Uri
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * Düz [android.app.Application] ile koşuyor, `GrandLiftApplication` ile değil: gerçek Application
 * açılışta sahipsiz videoları silen bir arka plan işi başlatıyor (`pruneOrphanVideos`) ve bu iş tam
 * da buradaki testlerin yazdığı dizine bakıyor. Testin kaydettiği videonun hiçbir harekete bağlı
 * olmaması normal, ama temizlikçi onu "sahipsiz" sayıp silebiliyor ve test rastgele düşüyordu.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class ExerciseVideoStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val context = RuntimeEnvironment.getApplication()

    private fun store(maxBytes: Long = ExerciseVideoStore.MAX_BYTES) =
        ExerciseVideoStore(context, maxBytes = maxBytes)

    private fun sourceVideo(name: String = "clip.mp4", bytes: ByteArray = BYTES): Uri =
        Uri.fromFile(folder.newFile(name).apply { writeBytes(bytes) })

    private fun storedFiles(): List<File> =
        File(context.filesDir, "exercise_videos").listFiles()?.sortedBy { it.name }.orEmpty()

    @Test
    fun save_copiesContentAndReturnsLocalToken() = runTest {
        val store = store()

        val result = store.save(sourceVideo())

        val token = (result as SaveVideoResult.Saved).token
        assertTrue(token.startsWith("local:"))
        assertEquals(1, storedFiles().size)
        assertArrayEquals(BYTES, storedFiles().single().readBytes())
    }

    @Test
    fun save_keepsWorkingAfterSourceIsGone() = runTest {
        val store = store()
        val source = folder.newFile("gone.mp4").apply { writeBytes(BYTES) }

        val token = (store.save(Uri.fromFile(source)) as SaveVideoResult.Saved).token
        // Asıl mesele bu: kaynak kaybolsa da (galeriden silinse, izin düşse) video açılmaya devam etmeli.
        assertTrue(source.delete())

        assertNotNull(store.resolve(token))
    }

    @Test
    fun save_rejectsTooLargeFileAndLeavesNothingBehind() = runTest {
        val store = store(maxBytes = 8)

        val result = store.save(sourceVideo(bytes = ByteArray(64)))

        assertEquals(SaveVideoResult.TooLarge, result)
        assertTrue(storedFiles().isEmpty())
    }

    @Test
    fun save_failsWhenSourceCannotBeRead() = runTest {
        val result = store().save(Uri.fromFile(File(folder.root, "yok.mp4")))

        assertEquals(SaveVideoResult.Failed, result)
        assertTrue(storedFiles().isEmpty())
    }

    @Test
    fun save_usesExtensionFromSource() = runTest {
        val token = (store().save(sourceVideo(name = "clip.webm")) as SaveVideoResult.Saved).token

        assertTrue(token.endsWith(".webm"))
    }

    @Test
    fun resolve_returnsNullWhenStoredFileIsMissing() = runTest {
        val store = store()
        val token = (store.save(sourceVideo()) as SaveVideoResult.Saved).token

        assertTrue(storedFiles().single().delete())

        // Dosya gitmişse arayüz video bölümünü hiç göstermemeli; çökmek ya da boş oynatıcı değil.
        assertNull(store.resolve(token))
    }

    @Test
    fun resolve_handlesEmptyAndForeignTokens() {
        val store = store()

        assertNull(store.resolve(null))
        assertNull(store.resolve("  "))
        // `local:` ile başlamayan jeton olduğu gibi URI sayılır (ileride uzak adres eklenebilsin diye).
        assertEquals("content://video/1", store.resolve("content://video/1").toString())
    }

    @Test
    fun resolve_rejectsTokensPointingOutsideTheStore() {
        val store = store()

        assertNull(store.resolve("local:../databases/grandlift.db"))
        assertNull(store.resolve("local:"))
    }

    @Test
    fun delete_removesStoredFileOnly() = runTest {
        val store = store()
        val token = (store.save(sourceVideo()) as SaveVideoResult.Saved).token
        val other = folder.newFile("baska.mp4")

        store.delete(token)
        store.delete(Uri.fromFile(other).toString())

        assertTrue(storedFiles().isEmpty())
        assertTrue("depo dışındaki dosyaya dokunulmamalı", other.exists())
    }

    @Test
    fun pruneOrphans_deletesOnlyUnreferencedFiles() = runTest {
        val store = store()
        val kept = (store.save(sourceVideo("bir.mp4")) as SaveVideoResult.Saved).token
        val orphan = (store.save(sourceVideo("iki.mp4")) as SaveVideoResult.Saved).token

        store.pruneOrphans(listOf(kept, null, "content://video/1"))

        assertNotNull(store.resolve(kept))
        assertNull(store.resolve(orphan))
    }

    @Test
    fun videoExtension_prefersMimeTypeThenFileName() {
        assertEquals("mp4", videoExtension("video/mp4", "clip.weird"))
        assertEquals("mov", videoExtension("VIDEO/QUICKTIME", null))
        assertEquals("mkv", videoExtension(null, "clip.mkv"))
        assertEquals("mp4", videoExtension(null, "uzantisiz"))
        assertEquals("mp4", videoExtension(null, "clip.uzunuzanti"))
        assertEquals("mp4", videoExtension(null, null))
    }

    private fun assertArrayEquals(expected: ByteArray, actual: ByteArray) {
        assertEquals(expected.toList(), actual.toList())
    }

    private companion object {
        val BYTES = ByteArray(2048) { (it % 251).toByte() }
    }
}
