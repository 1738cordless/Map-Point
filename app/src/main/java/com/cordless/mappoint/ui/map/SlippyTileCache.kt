package com.cordless.mappoint.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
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
 * High-performance asynchronous slippy-tile streamer & 2-tier (RAM LRU + Disk) cache
 * for genuine MapGenie XYZ map tiles (`/{z}/{row_y}/{col_x}.jpg`).
 *
 * Verified MapGenie coordinate layout:
 * - At z = 11, the core full-map grid is 4x4 tiles: rows 1018..1021, cols 1018..1021.
 * - At any zoom z >= 11, scale = 2^(z - 11), total grid = (4 * scale) x (4 * scale),
 *   row = 1018 * scale + localRow, col = 1018 * scale + localCol.
 */
class SlippyTileCache(context: Context) {

    private val diskDir = File(context.cacheDir, "map_tiles_v1").apply { mkdirs() }

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    // In-memory LRU holding up to 160 decoded 256x256 RGB_565 tiles (~20 MB RAM max)
    private val memoryCache = object : LruCache<String, ImageBitmap>(160) {}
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
        memoryCache.get(key)?.let { return it }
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
                        .header("User-Agent", "MapPoint-Android/1.1")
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
                    val opts = BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes!!.size, opts)?.asImageBitmap()
                    if (bmp != null) {
                        memoryCache.put(key, bmp)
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
