package com.cordless.mappoint.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cordless.mappoint.platform.rememberBrandFontFamily

/**
 * Sleek monochrome white teardrop map-pin mark with a clean circular center cutout.
 */
@Composable
fun MapPointDropIcon(
    size: Dp = 22.dp,
    color: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val topR = w * 0.36f
        val cy = h * 0.38f

        val pinPath = Path().apply {
            fillType = PathFillType.EvenOdd
            // Smooth teardrop silhouette
            moveTo(cx, h * 0.94f)
            cubicTo(
                cx - w * 0.14f, h * 0.74f,
                cx - topR, cy + topR * 0.55f,
                cx - topR, cy
            )
            cubicTo(
                cx - topR, cy - topR * 1.02f,
                cx + topR, cy - topR * 1.02f,
                cx + topR, cy
            )
            cubicTo(
                cx + topR, cy + topR * 0.55f,
                cx + w * 0.14f, h * 0.74f,
                cx, h * 0.94f
            )
            close()

            // Crisp hollow circle cutout in the drop center
            val holeR = topR * 0.40f
            addOval(Rect(cx - holeR, cy - holeR, cx + holeR, cy + holeR))
        }

        drawPath(path = pinPath, color = color)
    }
}

/**
 * Sleek monochrome white Map Point brand mark: teardrop drop-pin + plump bubbly marshmallow lettering.
 */
@Composable
fun MapPointLogo(
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp,
    fontSizeSp: Float = 19f
) {
    val brandFont = rememberBrandFontFamily()
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MapPointDropIcon(size = iconSize, color = Color.White)
        Text(
            text = "Map Point",
            fontFamily = brandFont,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeSp.sp,
            letterSpacing = (-0.2).sp,
            color = Color.White
        )
    }
}
