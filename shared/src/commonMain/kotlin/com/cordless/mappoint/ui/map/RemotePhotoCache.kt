package com.cordless.mappoint.ui.map

import androidx.compose.ui.graphics.ImageBitmap
import com.cordless.mappoint.platform.decodeImageBitmap
import com.cordless.mappoint.platform.defaultTileCacheDir
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Lightweight 2-tier (RAM LRU + Disk) async image loader for MapGenie marker reference photos
 * (weapons, standout vehicles, collectibles, locations) shared across Android & Windows.
 */
object RemotePhotoCache {
    private val diskDir: File by lazy {
        File(defaultTileCacheDir().parentFile ?: defaultTileCacheDir(), "pin_photos_v1").apply { mkdirs() }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val lock = Any()
    private val memory = object : LinkedHashMap<String, ImageBitmap>(48, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean = size > 48
    }

    fun clearCache() {
        synchronized(lock) {
            memory.clear()
        }
        runCatching {
            diskDir.listFiles()?.forEach { it.delete() }
        }
    }

    fun diskCacheDir(): File = diskDir

    suspend fun loadPhoto(url: String): ImageBitmap? {
        synchronized(lock) {
            memory[url]?.let { return it }
        }
        return withContext(Dispatchers.IO) {
            try {
                val safeName = url.hashCode().toUInt().toString(16) + "_" + url.substringAfterLast('/').takeLast(32).replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val diskFile = File(diskDir, safeName)
                var bytes: ByteArray? = if (diskFile.exists() && diskFile.length() > 128L) {
                    runCatching { diskFile.readBytes() }.getOrNull()
                } else null

                if (bytes == null) {
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", "MapPoint/1.5")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            bytes = resp.body?.bytes()
                            if (bytes != null && bytes!!.size > 128) {
                                runCatching { diskFile.writeBytes(bytes!!) }
                            }
                        }
                    }
                }

                val bmp = bytes?.let { decodeImageBitmap(it) }
                if (bmp != null) {
                    synchronized(lock) { memory[url] = bmp }
                }
                bmp
            } catch (_: Throwable) {
                null
            }
        }
    }
}
