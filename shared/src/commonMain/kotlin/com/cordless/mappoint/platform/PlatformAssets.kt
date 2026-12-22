package com.cordless.mappoint.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontFamily
import java.io.File

@Composable
expect fun rememberBrandFontFamily(): FontFamily

/**
 * Cross-platform image & utility bridge implemented for Android (R.drawable + BitmapFactory)
 * and Windows Desktop (shared classpath resources + Skia Image decoding).
 */
@Composable
expect fun rememberAppPainter(assetName: String): Painter

@Composable
expect fun rememberAppImageBitmap(assetName: String): ImageBitmap?

expect fun decodeImageBitmap(bytes: ByteArray): ImageBitmap?

expect fun defaultTileCacheDir(): File

expect fun loadRawTextAsset(name: String): String?

expect fun openUrlInBrowser(url: String)

expect fun isDesktopPlatform(): Boolean

/**
 * Adds smooth cursor-centered mouse wheel zoom on Windows Desktop (no-op on Android).
 * [onWheelZoom] receives (zoomFactor, pointerPositionPx).
 */
expect fun Modifier.desktopMouseWheelZoom(
    onWheelZoom: (zoomFactor: Float, pointerPosition: Offset) -> Unit
): Modifier
