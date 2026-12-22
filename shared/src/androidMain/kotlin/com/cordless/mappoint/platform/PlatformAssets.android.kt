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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val bmp = BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()
    if (bmp != null) {
        androidBitmapCache[assetName] = bmp
    }
    return bmp
}

@SuppressLint("DiscouragedApi")
@Composable
actual fun rememberBrandFontFamily(): FontFamily {
    val context = LocalContext.current
    return remember {
        val resId = context.resources.getIdentifier("fredoka_bold", "font", context.packageName)
        if (resId != 0) FontFamily(Font(resId, FontWeight.Bold)) else FontFamily.SansSerif
    }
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
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
}

actual fun defaultTileCacheDir(): File {
    val root = AndroidPlatformContext.requireContext().cacheDir
    // Clean up legacy v1 cache (used row_col ordering) so transposed tiles can never load
    runCatching { File(root, "map_tiles_v1").takeIf { it.exists() }?.deleteRecursively() }
    return File(root, "map_tiles_v2").apply { mkdirs() }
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
