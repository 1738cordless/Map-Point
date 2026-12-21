package com.cordless.mappoint.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object MapPointColors {
    val Obsidian = Color(0xFF0A0B0E)
    val SurfaceDark = Color(0xFF121419)
    val SurfaceElevated = Color(0xFF1A1D24)
    val SurfaceInteractive = Color(0xFF20242D)
    val BorderSubtle = Color(0xFF232730)
    val BorderStrong = Color(0xFF323846)

    val InkPrimary = Color(0xFFEEF1F6)
    val InkSecondary = Color(0xFF8D95A5)
    val InkMuted = Color(0xFF565E6E)

    val AmberAccent = Color(0xFFE2B44D)
    val AmberDim = Color(0x28E2B44D)
    val SuccessGreen = Color(0xFF38C172)
    val ErrorRed = Color(0xFFE05252)
}

private val MapPointColorScheme = darkColorScheme(
    primary = MapPointColors.AmberAccent,
    onPrimary = Color(0xFF130E05),
    secondary = Color(0xFF5C8CE6),
    onSecondary = Color(0xFF071124),
    background = MapPointColors.Obsidian,
    onBackground = MapPointColors.InkPrimary,
    surface = MapPointColors.SurfaceDark,
    onSurface = MapPointColors.InkPrimary,
    surfaceVariant = MapPointColors.SurfaceElevated,
    onSurfaceVariant = MapPointColors.InkSecondary,
    outline = MapPointColors.BorderSubtle,
    error = MapPointColors.ErrorRed,
    onError = Color.White
)

private val MapPointTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.8.sp
    )
)

private val MapPointShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun MapPointTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MapPointColorScheme,
        typography = MapPointTypography,
        shapes = MapPointShapes,
        content = content
    )
}
