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
 * High-quality, zero-flash asynchronous slippy-tile streamer & 2-tier (420-tile RAM LRU + Disk) cache
 * supporting any MapGenie URL pattern (`{z}/{y}/{x}.jpg` or `{z}/{x}/{y}.png`).
 *
 * Exposes [peekCachedTile] so the GPU Canvas can instantly render cropped parent-zoom tiles
 * while child-zoom tiles stream in — eliminating tile flashing completely during zoom!
 */
class SlippyTileCache(
    private val diskDir: File = defaultTileCacheDir()
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    // Access-ordered LRU holding up to 420 decoded tiles across zoom levels so parent tiles stay warm
    private val memoryLock = Any()
    private val memoryCache = object : LinkedHashMap<String, ImageBitmap>(512, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean {
            return size > 420
        }
    }

    private val inFlight = Collections.synchronizedSet(HashSet<String>())
    private val missing = Collections.synchronizedSet(HashSet<String>())
    private val versionCounter = AtomicInteger(0)

    private fun tileKey(cacheNamespace: String, z: Int, tx: Int, ty: Int): String =
        "${cacheNamespace}_z${z}_x${tx}_y${ty}"

    /** Non-blocking RAM lookup for instant pyramidal parent-tile fallback (zero flashes while zooming!). */
    fun peekCachedTile(cacheNamespace: String, z: Int, tx: Int, ty: Int): ImageBitmap? {
        val key = tileKey(cacheNamespace, z, tx, ty)
        synchronized(memoryLock) {
            return memoryCache[key]
        }
    }

    fun clearMemoryCache() {
        synchronized(memoryLock) {
            memoryCache.clear()
        }
        missing.clear()
    }

    fun getTile(
        cacheNamespace: String,
        tilePattern: String,
        z: Int,
        tx: Int,
        ty: Int,
        scope: CoroutineScope,
        onTileReady: (Int) -> Unit
    ): ImageBitmap? {
        val key = tileKey(cacheNamespace, z, tx, ty)
        synchronized(memoryLock) {
            memoryCache[key]?.let { return it }
        }
        if (key in missing || !inFlight.add(key)) return null

        scope.launch(Dispatchers.IO) {
            try {
                val ext = if (tilePattern.endsWith(".png", ignoreCase = true)) "png" else "jpg"
                val diskFile = File(diskDir, "$key.$ext")
                var bytes: ByteArray? = if (diskFile.exists() && diskFile.length() > 128L) {
                    runCatching { diskFile.readBytes() }.getOrNull()
                } else null

                if (bytes == null) {
                    val url = if (tilePattern.contains("{z}")) {
                        tilePattern
                            .replace("{z}", z.toString())
                            .replace("{x}", tx.toString())
                            .replace("{y}", ty.toString())
                    } else {
                        "$tilePattern/$z/$ty/$tx.jpg"
                    }
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", "MapPoint/1.4")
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
