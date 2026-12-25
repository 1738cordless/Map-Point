package com.cordless.mappoint.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class AspectRatioMode(
    val label: String,
    val subtitle: String,
    val ratio: Float?,
    val desktopWidthDp: Int,
    val desktopHeightDp: Int
) {
    AUTO("Auto", "Fill screen natively", null, 1320, 840),
    RATIO_4_3("4:3", "Classic handheld & CRT", 4f / 3f, 1024, 768),
    RATIO_3_2("3:2", "Compact portable", 3f / 2f, 1080, 720),
    RATIO_16_10("16:10", "Handheld & laptop wide", 16f / 10f, 1280, 800),
    RATIO_16_9("16:9", "Standard widescreen", 16f / 9f, 1280, 720)
}

@Serializable
enum class UiScaleMode(val label: String, val scaleFactor: Float) {
    COMPACT("Compact", 0.88f),
    STANDARD("Standard", 1.0f),
    LARGE("Large", 1.12f)
}

@Serializable
enum class OrientationMode(val label: String) {
    AUTO("Auto"),
    LANDSCAPE("Landscape"),
    PORTRAIT("Portrait")
}

@Serializable
enum class MarkerSizeMode(val label: String, val scaleFactor: Float) {
    SMALL("Small", 0.82f),
    NORMAL("Normal", 1.0f),
    LARGE("Large", 1.22f)
}

@Serializable
data class AppSettings(
    val aspectRatio: AspectRatioMode = AspectRatioMode.AUTO,
    val uiScale: UiScaleMode = UiScaleMode.STANDARD,
    val orientation: OrientationMode = OrientationMode.AUTO,
    val markerSize: MarkerSizeMode = MarkerSizeMode.NORMAL,
    val showRegionLabels: Boolean = true,
    val showControllerHints: Boolean = true,
    val panSensitivity: Float = 1.0f,
    val zoomSensitivity: Float = 1.0f,
    val stickDeadzone: Float = 0.16f,
    val invertRightStickZoom: Boolean = false,
    val keepScreenOn: Boolean = true,
    val immersiveFullscreen: Boolean = true,
    val rememberMapCamera: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoCheckUpdates: Boolean = true
)
