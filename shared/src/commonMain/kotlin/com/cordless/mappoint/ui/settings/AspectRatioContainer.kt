package com.cordless.mappoint.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.cordless.mappoint.data.model.AppSettings
import kotlin.math.abs

/**
 * Root viewport wrapper that applies the user's [AppSettings.aspectRatio] (including true 4:3,
 * 3:2, 16:10, 16:9, or native Auto fill) and [AppSettings.uiScale] cleanly across both Android
 * and Windows without stretching or clipping any screen.
 */
@Composable
fun AspectRatioViewport(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density * settings.uiScale.scaleFactor,
        fontScale = baseDensity.fontScale
    )
    val targetRatio = settings.aspectRatio.ratio

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06070A)),
        contentAlignment = Alignment.Center
    ) {
        if (targetRatio == null || maxWidth <= 0.dp || maxHeight <= 0.dp) {
            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                Box(modifier = Modifier.fillMaxSize()) {
                    content()
                }
            }
        } else {
            val containerRatio = maxWidth.value / maxHeight.value
            val isLetterboxed = abs(containerRatio - targetRatio) > 0.025f
            val (frameW, frameH) = if (containerRatio > targetRatio) {
                // Container is wider than target (e.g., 16:9 display showing 4:3) -> pillarbox
                val w = maxHeight * targetRatio
                w to maxHeight
            } else {
                // Container is taller than target (e.g., 4:3 display showing 16:9) -> letterbox
                val h = maxWidth / targetRatio
                maxWidth to h
            }

            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                Box(
                    modifier = Modifier
                        .size(width = frameW, height = frameH)
                        .clipToBounds()
                        .then(
                            if (isLetterboxed) {
                                Modifier.border(1.dp, Color(0xFF1F232C))
                            } else {
                                Modifier
                            }
                        )
                ) {
                    content()
                }
            }
        }
    }
}
