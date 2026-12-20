package com.example.grandliftbarbell.data.media

import android.content.ContentResolver
import android.net.Uri
import android.content.Context
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Hareket videolarının dosya deposu: seçilen video uygulamanın kendi alanına kopyalanır ve
 * veritabanına `local:<dosyaAdı>` biçiminde bir jeton yazılır.
 *
 * Neden kopyalıyoruz: galeri ya da doküman seçicisinden dönen `content://` URI'sinin okuma izni
 * kalıcı değildir; process yeniden başlayınca ya da cihaz kapanıp açılınca düşer. O URI'yi
 * veritabanında saklasaydık video bir süre sonra sessizce açılmaz olurdu.
 *
 * Jeton `local:` ile başlamıyorsa olduğu gibi URI kabul edilir; ileride uzak bir adres (http) ya da
 * başka bir kaynak eklenirse depoyu değiştirmeden çalışır.
 */
class ExerciseVideoStore(
    context: Context,
    /**
     * Videoları hangi hesabın klasörüne koyacağı. Hareketler hesap başına ayrı veritabanında
     * (karar 52), videolar da öyle olmak zorunda: tek klasör olsaydı [pruneOrphans] bir hesabın
     * hareketlerine bakıp öteki hesabın videolarını silerdi. `null` ise eski ortak klasör
     * kullanılır (testler ve önizleme).
     */
    userId: String? = null,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    /** Testler büyük dosya üretmek zorunda kalmasın diye sınır parametre. */
    private val maxBytes: Long = MAX_BYTES,
) {

    private val appContext = context.applicationContext

    /** Kimlik klasör adına girdiği için dosya adında yeri olmayan karakterler eleniyor. */
    private val relativePath = when (userId) {
        null -> DIRECTORY
        else -> "$DIRECTORY/" + userId.map { if (it.isLetterOrDigit()) it else '_' }.joinToString("")
    }

    private val directory: File get() = File(appContext.filesDir, relativePath)

    /**
     * [source] videosunu depoya kopyalar. Çağıranın [source] için okuma izni olmalıdır.
     * Hareket henüz kaydedilmemiş olabileceği için dosya adı hareket id'sine bağlı değildir.
     */
    suspend fun save(source: Uri): SaveVideoResult = withContext(io) {
        val resolver = appContext.contentResolver
        val directory = directory
        if (!directory.isDirectory && !directory.mkdirs()) return@withContext SaveVideoResult.Failed

        val target = File(directory, newFileName(source, resolver))
        var tooLarge = false
        val copied = runCatching {
            // openInputStream null dönebilir (kaynak kaybolmuşsa); NPE'yi runCatching yakalar.
            checkNotNull(resolver.openInputStream(source)).use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(COPY_BUFFER)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > maxBytes) {
                            tooLarge = true
                            break
                        }
                        output.write(buffer, 0, read)
                    }
                }
            }
        }.isSuccess

        when {
            tooLarge -> {
                target.delete()
                SaveVideoResult.TooLarge
            }
            !copied -> {
                target.delete()
                SaveVideoResult.Failed
            }
            else -> SaveVideoResult.Saved(LOCAL_PREFIX + target.name)
        }
    }

    /**
     * Jetonu oynatılabilir bir URI'ye çevirir. Depodaki dosya silinmişse `null` döner;
     * arayüz bu durumda video bölümünü hiç göstermez.
     */
    fun resolve(token: String?): Uri? {
        if (token.isNullOrBlank()) return null
        if (!token.startsWith(LOCAL_PREFIX)) return token.toUri()
        val file = localFile(token) ?: return null
        return if (file.isFile) Uri.fromFile(file) else null
    }

    /** Depodaki dosyayı siler. Depoya ait olmayan jetonlarda bir şey yapmaz. */
    suspend fun delete(token: String?) {
        if (token == null || !token.startsWith(LOCAL_PREFIX)) return
        withContext(io) { localFile(token)?.delete() }
    }

    /**
     * Hiçbir harekete bağlı olmayan dosyaları siler. Form açıkken uygulama öldürülürse kopyalanmış
     * ama kaydedilmemiş video diskte kalır; açılışta temizlenir.
     *
     * @param keep veritabanındaki bütün `videoUri` değerleri (silinmiş hareketlerinkiler dahil).
     */
    suspend fun pruneOrphans(keep: Collection<String?>) {
        val keepNames = keep.asSequence()
            .filterNotNull()
            .filter { it.startsWith(LOCAL_PREFIX) }
            .map { it.removePrefix(LOCAL_PREFIX) }
            .toSet()
        withContext(io) {
            directory.listFiles()?.forEach { file ->
                // Sadece dosyalar: ortak klasörün altında hesapların kendi klasörleri duruyor.
                if (file.isFile && file.name !in keepNames) file.delete()
            }
        }
    }

    /**
     * Depodaki her şeyi klasörüyle birlikte siler. Hesap silmede kullanılıyor (karar 53): hesabın
     * veritabanı gidince videoları da gitmeli, yoksa kimsenin açamayacağı dosyalar diskte kalır.
     */
    suspend fun deleteAll() {
        withContext(io) { directory.deleteRecursively() }
    }

    private fun localFile(token: String): File? {
        val name = token.removePrefix(LOCAL_PREFIX)
        if (name.isEmpty()) return null
        val directory = directory
        // Jeton veritabanından geliyor; dosyanın gerçekten depo klasörünün içinde kaldığına bakıyoruz
        // ("..", alt klasör, mutlak yol hepsi elenir).
        return runCatching {
            File(directory, name).takeIf { it.canonicalFile.parentFile == directory.canonicalFile }
        }.getOrNull()
    }

    private fun newFileName(source: Uri, resolver: ContentResolver): String {
        val mimeType = runCatching { resolver.getType(source) }.getOrNull()
        return "${UUID.randomUUID()}.${videoExtension(mimeType, source.lastPathSegment)}"
    }

    companion object {
        /** Bu boyutu aşan video kopyalanmaz: tek bir hareket uygulamanın tüm alanını yemesin. */
        const val MAX_BYTES: Long = 200L * 1024 * 1024
    }
}

sealed interface SaveVideoResult {
    /** @property token veritabanına yazılacak değer (`local:...`). */
    data class Saved(val token: String) : SaveVideoResult
    data object TooLarge : SaveVideoResult
    data object Failed : SaveVideoResult
}

/**
 * Kopyalanan dosyanın uzantısı. Oynatıcı içeriği zaten kendisi tanıdığı için uzantı sadece
 * dosyaya bakınca ne olduğu anlaşılsın diye; bilinmeyen türde `mp4`'e düşer.
 */
internal fun videoExtension(mimeType: String?, fileName: String?): String {
    MIME_EXTENSIONS[mimeType?.lowercase()]?.let { return it }
    val suffix = fileName?.substringAfterLast('.', "").orEmpty()
    return if (suffix.length in 1..5 && suffix.all { it.isLetterOrDigit() }) suffix.lowercase() else "mp4"
}

private val MIME_EXTENSIONS = mapOf(
    "video/mp4" to "mp4",
    "video/quicktime" to "mov",
    "video/webm" to "webm",
    "video/3gpp" to "3gp",
    "video/x-matroska" to "mkv",
)

private const val LOCAL_PREFIX = "local:"
private const val DIRECTORY = "exercise_videos"
private const val COPY_BUFFER = 64 * 1024
