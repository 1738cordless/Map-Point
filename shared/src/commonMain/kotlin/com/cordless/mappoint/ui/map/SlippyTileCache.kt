package com.cordless.mappoint.ui.map

import androidx.compose.ui.graphics.ImageBitmap
import com.cordless.mappoint.platform.decodeImageBitmap
import com.cordless.mappoint.platform.defaultTileCacheDir
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Collections
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Cross-platform (Android + Windows Desktop) asynchronous slippy-tile streamer & 2-tier
 * (RAM LRU + Disk) cache for genuine MapGenie XYZ map tiles (`/{z}/{row_y}/{col_x}.jpg`).
 */
class SlippyTileCache(
    private val diskDir: File = defaultTileCacheDir()
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    // Thread-safe access-ordered LRU holding up to 180 decoded tiles in RAM
    private val memoryLock = Any()
    private val memoryCache = object : LinkedHashMap<String, ImageBitmap>(200, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean {
            return size > 180
        }
    }

    private val inFlight = Collections.synchronizedSet(HashSet<String>())
    private val missing = Collections.synchronizedSet(HashSet<String>())
    private val versionCounter = AtomicInteger(0)

    fun getTile(
        cacheNamespace: String,
        baseUrl: String,
        z: Int,
        row: Int,
        col: Int,
        scope: CoroutineScope,
        onTileReady: (Int) -> Unit
    ): ImageBitmap? {
        val key = "${cacheNamespace}_${z}_${row}_${col}"
        synchronized(memoryLock) {
            memoryCache[key]?.let { return it }
        }
        if (key in missing || !inFlight.add(key)) return null

        scope.launch(Dispatchers.IO) {
            try {
                val diskFile = File(diskDir, "$key.jpg")
                var bytes: ByteArray? = if (diskFile.exists() && diskFile.length() > 128L) {
                    runCatching { diskFile.readBytes() }.getOrNull()
                } else null

                if (bytes == null) {
                    val url = "$baseUrl/$z/$row/$col.jpg"
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", "MapPoint/1.2")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            bytes = resp.body?.bytes()
                            if (bytes != null && bytes!!.size > 128) {
                                runCatching { diskFile.writeBytes(bytes!!) }
                            }
                        } else if (resp.code == 403 || resp.code == 404) {
                            missing.add(key)
                        }
                    }
                }

                if (bytes != null) {
                    val bmp = decodeImageBitmap(bytes!!)
                    if (bmp != null) {
                        synchronized(memoryLock) {
                            memoryCache[key] = bmp
                        }
                        onTileReady(versionCounter.incrementAndGet())
                    }
                }
            } catch (_: Throwable) {
                // Transient network error — allow retry on next pan
            } finally {
                inFlight.remove(key)
            }
        }
        return null
    }
}
