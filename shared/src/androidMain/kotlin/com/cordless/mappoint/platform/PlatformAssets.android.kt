package com.cordless.mappoint.platform

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

object AndroidPlatformContext {
    @SuppressLint("StaticFieldLeak")
    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun requireContext(): Context =
        checkNotNull(appContext) { "AndroidPlatformContext.init(context) must be called in Application.onCreate" }
}

private val androidBitmapCache = ConcurrentHashMap<String, ImageBitmap>()

@SuppressLint("DiscouragedApi")
private fun decodeAndroidDrawable(context: Context, assetName: String): ImageBitmap? {
    androidBitmapCache[assetName]?.let { return it }
    val resId = context.resources.getIdentifier(assetName, "drawable", context.packageName)
    if (resId == 0) return null
    val opts = BitmapFactory.Options().apply {
        inPreferredConfig = if (assetName.startsWith("atlas_") || assetName.startsWith("logo_")) {
            Bitmap.Config.ARGB_8888
        } else {
            Bitmap.Config.RGB_565
        }
    }
    val bmp = BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()
    if (bmp != null) {
        androidBitmapCache[assetName] = bmp
    }
    return bmp
}

@Composable
actual fun rememberAppPainter(assetName: String): Painter {
    val context = LocalContext.current
    return remember(assetName) {
        decodeAndroidDrawable(context, assetName)?.let { BitmapPainter(it) }
            ?: ColorPainter(Color(0xFF121419))
    }
}

@Composable
actual fun rememberAppImageBitmap(assetName: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(assetName) {
        decodeAndroidDrawable(context, assetName)
    }
}

actual fun decodeImageBitmap(bytes: ByteArray): ImageBitmap? {
    val opts = BitmapFactory.Options().apply {
        inPreferredConfig = Bitmap.Config.RGB_565
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
}

actual fun defaultTileCacheDir(): File {
    return File(AndroidPlatformContext.requireContext().cacheDir, "map_tiles_v1").apply { mkdirs() }
}

@SuppressLint("DiscouragedApi")
actual fun loadRawTextAsset(name: String): String? {
    return runCatching {
        val ctx = AndroidPlatformContext.requireContext()
        val id = ctx.resources.getIdentifier(name, "raw", ctx.packageName)
        if (id == 0) return null
        ctx.resources.openRawResource(id).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrNull()
}

actual fun openUrlInBrowser(url: String) {
    val ctx = AndroidPlatformContext.requireContext()
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { ctx.startActivity(intent) }
}

actual fun isDesktopPlatform(): Boolean = false

actual fun Modifier.desktopMouseWheelZoom(
    onWheelZoom: (zoomFactor: Float, pointerPosition: Offset) -> Unit
): Modifier = this
