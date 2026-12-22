package com.cordless.mappoint.platform

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.cordless.mappoint.ui.theme.MapPointColors

data class DesktopWindowChrome(
    val isFullscreen: Boolean,
    val onMinimize: () -> Unit,
    val onToggleFullscreen: () -> Unit,
    val onClose: () -> Unit,
    val dragArea: @Composable (Modifier, @Composable () -> Unit) -> Unit
)

val LocalDesktopWindowChrome = staticCompositionLocalOf<DesktopWindowChrome?> { null }

/**
 * Compact, sleek inline Windows controls (Minimize | Fullscreen <-> Windowed | Close)
 * embedded directly inside the single top bar or floating top-right map pill — zero extra bars!
 */
@Composable
fun DesktopWindowControlButtons(
    chrome: DesktopWindowChrome,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ChromeActionIcon(
            icon = Icons.Rounded.Minimize,
            contentDescription = "Minimize",
            onClick = chrome.onMinimize
        )
        ChromeActionIcon(
            icon = if (chrome.isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
            contentDescription = if (chrome.isFullscreen) "Windowed" else "Fullscreen",
            onClick = chrome.onToggleFullscreen
        )
        ChromeActionIcon(
            icon = Icons.Rounded.Close,
            contentDescription = "Close",
            isClose = true,
            onClick = chrome.onClose
        )
    }
}

@Composable
private fun ChromeActionIcon(
    icon: ImageVector,
    contentDescription: String,
    isClose: Boolean = false,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val bg = when {
        isClose && isHovered -> MapPointColors.ErrorRed
        isHovered -> Color.White.copy(alpha = 0.12f)
        else -> Color.Transparent
    }
    val tint = when {
        isClose && isHovered -> Color.White
        isHovered -> Color.White
        else -> MapPointColors.InkSecondary
    }
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }
}
