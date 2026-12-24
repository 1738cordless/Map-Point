package com.cordless.mappoint.ui.map

import com.cordless.mappoint.platform.defaultTileCacheDir
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Computes and clears Map Point's on-disk slippy tile & reference photo caches cleanly.
 */
object CacheStorageManager {
    private val clearListeners = CopyOnWriteArrayList<() -> Unit>()

    fun onClearRequested(listener: () -> Unit): () -> Unit {
        clearListeners.add(listener)
        return { clearListeners.remove(listener) }
    }

    private fun directorySizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        var total = 0L
        dir.listFiles()?.forEach { file ->
            total += if (file.isDirectory) directorySizeBytes(file) else file.length()
        }
        return total
    }

    suspend fun computeCacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        val tiles = directorySizeBytes(defaultTileCacheDir())
        val photos = directorySizeBytes(RemotePhotoCache.diskCacheDir())
        tiles + photos
    }

    suspend fun clearAllCaches() = withContext(Dispatchers.IO) {
        runCatching {
            defaultTileCacheDir().listFiles()?.forEach { it.deleteRecursively() }
        }
        RemotePhotoCache.clearCache()
        clearListeners.forEach { runCatching { it() } }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "0.0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 100.0) {
            "${mb.toInt()} MB"
        } else {
            String.format("%.1f MB", mb)
        }
    }
}
