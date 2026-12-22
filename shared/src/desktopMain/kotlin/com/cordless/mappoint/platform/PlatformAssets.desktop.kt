package com.cordless.mappoint.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import org.jetbrains.skia.Image
import java.awt.Desktop
import java.io.File
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.pow

private val desktopBitmapCache = ConcurrentHashMap<String, ImageBitmap>()

private fun loadDesktopDrawable(assetName: String): ImageBitmap? {
    desktopBitmapCache[assetName]?.let { return it }
    val cl = Thread.currentThread().contextClassLoader ?: PlatformAssetLoaderAnchor::class.java.classLoader
    val candidates = listOf("$assetName.png", "$assetName.webp", "$assetName.jpg", "$assetName.jpeg", assetName)
    for (candidate in candidates) {
        val stream = cl.getResourceAsStream(candidate) ?: continue
        val bytes = stream.use { it.readBytes() }
        val bmp = decodeImageBitmap(bytes)
        if (bmp != null) {
            desktopBitmapCache[assetName] = bmp
            return bmp
        }
    }
    return null
}

private object PlatformAssetLoaderAnchor

@Composable
actual fun rememberBrandFontFamily(): FontFamily {
    return remember {
        runCatching {
            FontFamily(Font(resource = "fredoka_bold.ttf", weight = FontWeight.Bold))
        }.getOrDefault(FontFamily.SansSerif)
    }
}

@Composable
actual fun rememberAppPainter(assetName: String): Painter {
    return remember(assetName) {
        loadDesktopDrawable(assetName)?.let { BitmapPainter(it) }
            ?: ColorPainter(Color(0xFF121419))
    }
}

@Composable
actual fun rememberAppImageBitmap(assetName: String): ImageBitmap? {
    return remember(assetName) {
        loadDesktopDrawable(assetName)
    }
}

actual fun decodeImageBitmap(bytes: ByteArray): ImageBitmap? {
    return runCatching {
        Image.makeFromEncoded(bytes).toComposeImageBitmap()
    }.getOrNull()
}

actual fun defaultTileCacheDir(): File {
    val localAppData = System.getenv("LOCALAPPDATA")
        ?: System.getProperty("user.home")
        ?: "."
    val base = File(localAppData, "MapPoint")
    // Clean up legacy v1 cache (used row_col ordering) so transposed tiles can never load
    runCatching { File(base, "map_tiles_v1").takeIf { it.exists() }?.deleteRecursively() }
    return File(base, "map_tiles_v2").apply { mkdirs() }
}

actual fun loadRawTextAsset(name: String): String? {
    return runCatching {
        val cl = Thread.currentThread().contextClassLoader ?: PlatformAssetLoaderAnchor::class.java.classLoader
        val stream = cl.getResourceAsStream("$name.json") ?: cl.getResourceAsStream(name) ?: return null
        stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrNull()
}

actual fun openUrlInBrowser(url: String) {
    runCatching {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(URI(url))
        }
    }
}

actual fun isDesktopPlatform(): Boolean = true

@OptIn(ExperimentalComposeUiApi::class)
actual fun Modifier.desktopMouseWheelZoom(
    onWheelZoom: (zoomFactor: Float, pointerPosition: Offset) -> Unit
): Modifier = this.onPointerEvent(PointerEventType.Scroll) { event ->
    val change = event.changes.firstOrNull() ?: return@onPointerEvent
    val deltaY = change.scrollDelta.y
    if (deltaY != 0f) {
        // Scroll up (negative deltaY) zooms in, scroll down zooms out smoothly
        val zoomFactor = 1.18f.pow(-deltaY)
        onWheelZoom(zoomFactor, change.position)
        change.consume()
    }
}
