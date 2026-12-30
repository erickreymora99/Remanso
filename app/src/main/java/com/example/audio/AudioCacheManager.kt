package com.example.audio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

data class AudioCacheState(
    val cachedUrls: Set<String> = emptySet(),
    val downloadingUrls: Set<String> = emptySet(),
    val totalBytes: Long = 0L,
    val lastError: String? = null
) {
    fun isCached(url: String): Boolean = url in cachedUrls
    fun isDownloading(url: String): Boolean = url in downloadingUrls
}

/**
 * Private on-device cache for favorite instrumental pieces (zero storage permissions).
 * Stores verified MP3/OGG recordings inside app-private filesDir/audio_cache so they play
 * reliably offline without falling back to Gymnopédie No. 1.
 */
class AudioCacheManager(context: Context) {
    private val cacheDir = File(context.applicationContext.filesDir, CACHE_DIR_NAME).apply { mkdirs() }
    private val indexFile = File(cacheDir, INDEX_FILE_NAME)
    private val urlToFileName = LinkedHashMap<String, String>()

    private val _state = MutableStateFlow(AudioCacheState())
    val state: StateFlow<AudioCacheState> = _state.asStateFlow()

    init {
        loadIndex()
        refreshState()
    }

    @Synchronized
    fun cachedFileFor(url: String): File? {
        if (url.isBlank()) return null
        val name = urlToFileName[url] ?: return null
        val file = File(cacheDir, name)
        return if (file.exists() && file.length() >= MIN_VALID_AUDIO_BYTES) file else {
            urlToFileName.remove(url)
            persistIndex()
            null
        }
    }

    fun isCached(url: String): Boolean = cachedFileFor(url) != null

    suspend fun download(rawUrl: String): Result<File> = withContext(Dispatchers.IO) {
        if (rawUrl.isBlank()) return@withContext Result.failure(IllegalArgumentException("URL vacía"))
        cachedFileFor(rawUrl)?.let { return@withContext Result.success(it) }

        updateDownloading(rawUrl, add = true)
        clearError()

        try {
            val resolved = AdaptiveMusicCatalog.resolveDirectStreamUrl(rawUrl)
                ?: return@withContext Result.failure(IllegalStateException("No se pudo conectar con la pieza."))

            val conn = (URL(resolved).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 8_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", AdaptiveMusicCatalog.USER_AGENT)
                setRequestProperty("Accept", "*/*")
            }

            try {
                if (conn.responseCode !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("Respuesta ${conn.responseCode}"))
                }
                val contentType = conn.contentType?.lowercase(Locale.ROOT).orEmpty()
                if (contentType.startsWith("text/") || contentType.contains("html")) {
                    return@withContext Result.failure(IllegalStateException("El archivo recibido no es audio."))
                }
                val ext = inferExtension(resolved, contentType)
                val finalName = "${cacheKeyForUrl(rawUrl)}.$ext"
                val partFile = File(cacheDir, "$finalName.part")
                val finalFile = File(cacheDir, finalName)

                var totalWritten = 0L
                conn.inputStream.use { input ->
                    partFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            totalWritten += read
                            if (totalWritten > MAX_SINGLE_FILE_BYTES) {
                                throw IllegalStateException("La pieza supera el límite de caché (25 MB).")
                            }
                            output.write(buffer, 0, read)
                        }
                    }
                }

                if (totalWritten < MIN_VALID_AUDIO_BYTES) {
                    partFile.delete()
                    return@withContext Result.failure(IllegalStateException("Descarga incompleta."))
                }

                if (finalFile.exists()) finalFile.delete()
                if (!partFile.renameTo(finalFile)) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }

                synchronized(this@AudioCacheManager) {
                    urlToFileName.remove(rawUrl)
                    urlToFileName[rawUrl] = finalName
                    evictIfNeeded(protectUrl = rawUrl)
                    persistIndex()
                }
                refreshState()
                Result.success(finalFile)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            val message = e.message?.take(80) ?: "No se pudo guardar sin conexión."
            _state.value = _state.value.copy(lastError = message)
            Result.failure(e)
        } finally {
            updateDownloading(rawUrl, add = false)
        }
    }

    @Synchronized
    fun remove(url: String) {
        val name = urlToFileName.remove(url) ?: return
        File(cacheDir, name).delete()
        persistIndex()
        refreshState()
    }

    @Synchronized
    fun clearAll() {
        urlToFileName.clear()
        cacheDir.listFiles()?.forEach { file ->
            if (file.name != INDEX_FILE_NAME) file.delete()
        }
        persistIndex()
        refreshState()
    }

    fun clearError() {
        if (_state.value.lastError != null) {
            _state.value = _state.value.copy(lastError = null)
        }
    }

    @Synchronized
    private fun evictIfNeeded(protectUrl: String) {
        var total = urlToFileName.values.sumOf { File(cacheDir, it).length() }
        val iterator = urlToFileName.entries.iterator()
        while (total > MAX_CACHE_BYTES && iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.key == protectUrl) continue
            val file = File(cacheDir, entry.value)
            total -= file.length()
            file.delete()
            iterator.remove()
        }
    }

    private fun updateDownloading(url: String, add: Boolean) {
        val current = _state.value.downloadingUrls
        _state.value = _state.value.copy(
            downloadingUrls = if (add) current + url else current - url
        )
    }

    @Synchronized
    private fun loadIndex() {
        urlToFileName.clear()
        if (!indexFile.exists()) return
        try {
            indexFile.readLines(Charsets.UTF_8).forEach { line ->
                val sep = line.indexOf('\t')
                if (sep > 0 && sep < line.lastIndex) {
                    val url = line.substring(0, sep)
                    val fileName = line.substring(sep + 1)
                    if (File(cacheDir, fileName).exists()) {
                        urlToFileName[url] = fileName
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    @Synchronized
    private fun persistIndex() {
        try {
            val tmp = File(cacheDir, "$INDEX_FILE_NAME.tmp")
            tmp.writeText(
                urlToFileName.entries.joinToString("\n") { "${it.key}\t${it.value}" },
                Charsets.UTF_8
            )
            if (!tmp.renameTo(indexFile)) {
                tmp.copyTo(indexFile, overwrite = true)
                tmp.delete()
            }
        } catch (_: Exception) {
        }
    }

    @Synchronized
    private fun refreshState() {
        val valid = LinkedHashMap<String, String>()
        var totalBytes = 0L
        urlToFileName.forEach { (url, fileName) ->
            val f = File(cacheDir, fileName)
            if (f.exists() && f.length() >= MIN_VALID_AUDIO_BYTES) {
                valid[url] = fileName
                totalBytes += f.length()
            }
        }
        urlToFileName.clear()
        urlToFileName.putAll(valid)
        _state.value = _state.value.copy(
            cachedUrls = valid.keys.toSet(),
            totalBytes = totalBytes
        )
    }

    companion object {
        private const val CACHE_DIR_NAME = "audio_cache"
        private const val INDEX_FILE_NAME = "index.tsv"
        private const val MIN_VALID_AUDIO_BYTES = 64L * 1024L
        private const val MAX_SINGLE_FILE_BYTES = 25L * 1024L * 1024L
        private const val MAX_CACHE_BYTES = 80L * 1024L * 1024L

        fun cacheKeyForUrl(url: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(url.trim().toByteArray(Charsets.UTF_8))
            return digest.take(12).joinToString("") { "%02x".format(it) }
        }

        fun inferExtension(url: String, contentType: String = ""): String {
            val clean = url.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
            val ct = contentType.lowercase(Locale.ROOT)
            return when {
                clean.endsWith(".mp3") || ct.contains("mpeg") -> "mp3"
                clean.endsWith(".ogg") || clean.endsWith(".oga") || ct.contains("ogg") -> "ogg"
                clean.endsWith(".m4a") || ct.contains("mp4") -> "m4a"
                clean.endsWith(".wav") || ct.contains("wav") -> "wav"
                else -> "ogg"
            }
        }

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 MB"
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb < 0.1) "<0.1 MB" else String.format(Locale.ROOT, "%.1f MB", mb)
        }
    }
}
