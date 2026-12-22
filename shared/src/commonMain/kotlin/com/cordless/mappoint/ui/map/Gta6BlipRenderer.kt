package com.cordless.mappoint.ui.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * High-performance 1:1 GTA VI & game-specific filled vector blip renderer.
 * Draws directly in DrawScope (zero Compose allocation per frame on the GPU map Canvas)
 * and renders the exact same icon next to category names in the native MapGenie pull-out sidebar.
 */
object GameBlipRenderer {

    private val OutlineDark = Color(0xFF0A0B0E)

    fun DrawScope.drawMapBlip(
        iconKey: String,
        tint: Color,
        center: Offset,
        radius: Float,
        isFound: Boolean = false,
        isSelected: Boolean = false
    ) {
        val alpha = if (isFound) 0.42f else 1f
        val bgColor = if (isSelected) Color(0xFF202530) else Color(0xEE13161C)
        val borderCol = when {
            isSelected -> Color.White
            isFound -> Color(0xFF38C172)
            else -> Color(0x55FFFFFF)
        }
        val boxSize = radius * 2f
        val topLeft = Offset(center.x - radius, center.y - radius)
        val corner = CornerRadius(radius * 0.42f, radius * 0.42f)

        // Subtle shadow
        drawRoundRect(
            color = Color(0x88000000),
            topLeft = Offset(topLeft.x, topLeft.y + radius * 0.14f),
            size = Size(boxSize, boxSize),
            cornerRadius = corner
        )

        // Crisp matte badge
        drawRoundRect(
            color = bgColor.copy(alpha = alpha),
            topLeft = topLeft,
            size = Size(boxSize, boxSize),
            cornerRadius = corner
        )
        drawRoundRect(
            color = borderCol.copy(alpha = if (isSelected) 1f else alpha),
            topLeft = topLeft,
            size = Size(boxSize, boxSize),
            cornerRadius = corner,
            style = Stroke(width = if (isSelected) radius * 0.16f else radius * 0.09f)
        )

        // Draw exact 1:1 filled icon glyph inside
        drawBlipGlyph(
            iconKey = iconKey,
            color = (if (isFound) Color(0xFF38C172) else tint).copy(alpha = alpha),
            center = center,
            size = radius * 1.28f
        )

        // Green found dot badge in bottom-right corner
        if (isFound) {
            val dotR = radius * 0.30f
            val dotCenter = Offset(center.x + radius * 0.72f, center.y + radius * 0.72f)
            drawCircle(color = OutlineDark, radius = dotR * 1.35f, center = dotCenter)
            drawCircle(color = Color(0xFF38C172), radius = dotR, center = dotCenter)
        }
    }

    fun DrawScope.drawBlipGlyph(
        iconKey: String,
        color: Color,
        center: Offset,
        size: Float
    ) {
        val r = size / 2f
        val cx = center.x
        val cy = center.y
        val strokeThin = (size * 0.085f).coerceAtLeast(1f)

        when (iconKey.lowercase()) {
            // GTA VI Gold Collectible Cards (overlapping playing cards with diamond pip)
            "card" -> {
                drawRoundRect(
                    color = color.copy(alpha = color.alpha * 0.85f),
                    topLeft = Offset(cx - r * 0.78f, cy - r * 0.85f),
                    size = Size(r * 1.05f, r * 1.48f),
                    cornerRadius = CornerRadius(r * 0.18f)
                )
                drawRoundRect(
                    color = OutlineDark,
                    topLeft = Offset(cx - r * 0.78f, cy - r * 0.85f),
                    size = Size(r * 1.05f, r * 1.48f),
                    cornerRadius = CornerRadius(r * 0.18f),
                    style = Stroke(strokeThin)
                )
                drawRoundRect(
                    color = color,
                    topLeft = Offset(cx - r * 0.28f, cy - r * 0.62f),
                    size = Size(r * 1.08f, r * 1.50f),
                    cornerRadius = CornerRadius(r * 0.18f)
                )
                drawRoundRect(
                    color = OutlineDark,
                    topLeft = Offset(cx - r * 0.28f, cy - r * 0.62f),
                    size = Size(r * 1.08f, r * 1.50f),
                    cornerRadius = CornerRadius(r * 0.18f),
                    style = Stroke(strokeThin)
                )
                val pip = Path().apply {
                    moveTo(cx + r * 0.26f, cy - r * 0.16f)
                    lineTo(cx + r * 0.48f, cy + r * 0.14f)
                    lineTo(cx + r * 0.26f, cy + r * 0.44f)
                    lineTo(cx + r * 0.04f, cy + r * 0.14f)
                    close()
                }
                drawPath(pip, color = OutlineDark)
            }

            // GTA VI Standout / Special Gold Sports Car silhouette
            "cargold", "vehicle" -> {
                val car = Path().apply {
                    moveTo(cx - r * 0.86f, cy + r * 0.15f)
                    lineTo(cx - r * 0.64f, cy - r * 0.48f)
                    lineTo(cx + r * 0.64f, cy - r * 0.48f)
                    lineTo(cx + r * 0.86f, cy + r * 0.15f)
                    lineTo(cx + r * 0.86f, cy + r * 0.58f)
                    lineTo(cx - r * 0.86f, cy + r * 0.58f)
                    close()
                }
                drawPath(car, color = color)
                drawPath(car, color = OutlineDark, style = Stroke(strokeThin, join = StrokeJoin.Round))
                // Windshield
                val glass = Path().apply {
                    moveTo(cx - r * 0.50f, cy - r * 0.34f)
                    lineTo(cx + r * 0.50f, cy - r * 0.34f)
                    lineTo(cx + r * 0.62f, cy - r * 0.02f)
                    lineTo(cx - r * 0.62f, cy - r * 0.02f)
                    close()
                }
                drawPath(glass, color = OutlineDark)
                // Headlights
                drawCircle(OutlineDark, radius = r * 0.14f, center = Offset(cx - r * 0.50f, cy + r * 0.28f))
                drawCircle(OutlineDark, radius = r * 0.14f, center = Offset(cx + r * 0.50f, cy + r * 0.28f))
            }

            // GTA VI Stunt Jump white ramp triangle
            "ramp", "jump" -> {
                val ramp = Path().apply {
                    moveTo(cx - r * 0.86f, cy + r * 0.68f)
                    quadraticTo(cx + r * 0.10f, cy + r * 0.40f, cx + r * 0.86f, cy - r * 0.65f)
                    lineTo(cx + r * 0.86f, cy + r * 0.68f)
                    close()
                }
                drawPath(ramp, color = color)
                drawPath(ramp, color = OutlineDark, style = Stroke(strokeThin, join = StrokeJoin.Round))
            }

            // GTA VI Banks (classical bank pediment + 3 columns)
            "bank" -> {
                val roof = Path().apply {
                    moveTo(cx, cy - r * 0.84f)
                    lineTo(cx + r * 0.88f, cy - r * 0.30f)
                    lineTo(cx - r * 0.88f, cy - r * 0.30f)
                    close()
                }
                drawPath(roof, color = color)
                val colW = r * 0.26f
                val colH = r * 0.72f
                drawRect(color, topLeft = Offset(cx - r * 0.66f, cy - r * 0.18f), size = Size(colW, colH))
                drawRect(color, topLeft = Offset(cx - colW / 2f, cy - r * 0.18f), size = Size(colW, colH))
                drawRect(color, topLeft = Offset(cx + r * 0.40f, cy - r * 0.18f), size = Size(colW, colH))
                drawRoundRect(
                    color = color,
                    topLeft = Offset(cx - r * 0.88f, cy + r * 0.60f),
                    size = Size(r * 1.76f, r * 0.24f),
                    cornerRadius = CornerRadius(r * 0.08f)
                )
            }

            // Unique Weapon Variant / Pistol silhouette
            "weapon" -> {
                val gun = Path().apply {
                    moveTo(cx - r * 0.86f, cy - r * 0.34f)
                    lineTo(cx + r * 0.72f, cy - r * 0.34f)
                    lineTo(cx + r * 0.88f, cy - r * 0.10f)
                    lineTo(cx + r * 0.72f, cy + r * 0.10f)
                    lineTo(cx + r * 0.06f, cy + r * 0.10f)
                    lineTo(cx - r * 0.16f, cy + r * 0.72f)
                    lineTo(cx - r * 0.50f, cy + r * 0.72f)
                    lineTo(cx - r * 0.32f, cy + r * 0.10f)
                    lineTo(cx - r * 0.86f, cy + r * 0.10f)
                    close()
                }
                drawPath(gun, color = color)
                drawPath(gun, color = OutlineDark, style = Stroke(strokeThin, join = StrokeJoin.Round))
            }

            // Ammu-Nation crosshair target
            "gun" -> {
                drawCircle(color = color, radius = r * 0.66f, center = center, style = Stroke(r * 0.20f))
                drawCircle(color = color, radius = r * 0.20f, center = center)
                drawLine(color, Offset(cx, cy - r * 0.92f), Offset(cx, cy - r * 0.42f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
                drawLine(color, Offset(cx, cy + r * 0.42f), Offset(cx, cy + r * 0.92f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
                drawLine(color, Offset(cx - r * 0.92f, cy), Offset(cx - r * 0.42f, cy), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
                drawLine(color, Offset(cx + r * 0.42f, cy), Offset(cx + r * 0.92f, cy), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
            }

            // ATMs
            "atm" -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(cx - r * 0.84f, cy - r * 0.56f),
                    size = Size(r * 1.68f, r * 1.12f),
                    cornerRadius = CornerRadius(r * 0.18f)
                )
                drawRect(OutlineDark, topLeft = Offset(cx - r * 0.84f, cy - r * 0.24f), size = Size(r * 1.68f, r * 0.24f))
                drawRect(OutlineDark, topLeft = Offset(cx + r * 0.18f, cy + r * 0.22f), size = Size(r * 0.46f, r * 0.18f))
            }

            // Cocaine Flamingos
            "flamingo" -> {
                drawCircle(color, radius = r * 0.46f, center = Offset(cx + r * 0.14f, cy + r * 0.08f))
                drawLine(color, Offset(cx - r * 0.12f, cy - r * 0.08f), Offset(cx - r * 0.12f, cy - r * 0.62f), strokeWidth = r * 0.22f, cap = StrokeCap.Round)
                drawCircle(color, radius = r * 0.22f, center = Offset(cx - r * 0.24f, cy - r * 0.64f))
                drawLine(color, Offset(cx + r * 0.14f, cy + r * 0.44f), Offset(cx + r * 0.14f, cy + r * 0.86f), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
            }

            // Safehouse / Home
            "safehouse" -> {
                val house = Path().apply {
                    moveTo(cx, cy - r * 0.82f)
                    lineTo(cx + r * 0.84f, cy - r * 0.08f)
                    lineTo(cx + r * 0.62f, cy - r * 0.08f)
                    lineTo(cx + r * 0.62f, cy + r * 0.78f)
                    lineTo(cx - r * 0.62f, cy + r * 0.78f)
                    lineTo(cx - r * 0.62f, cy - r * 0.08f)
                    lineTo(cx - r * 0.84f, cy - r * 0.08f)
                    close()
                }
                drawPath(house, color = color)
                drawRect(OutlineDark, topLeft = Offset(cx - r * 0.18f, cy + r * 0.18f), size = Size(r * 0.36f, r * 0.60f))
            }

            // Bars & Clubs (Martini glass)
            "bar" -> {
                val glass = Path().apply {
                    moveTo(cx - r * 0.74f, cy - r * 0.66f)
                    lineTo(cx + r * 0.74f, cy - r * 0.66f)
                    lineTo(cx, cy + r * 0.14f)
                    close()
                }
                drawPath(glass, color = color)
                drawLine(color, Offset(cx, cy + r * 0.08f), Offset(cx, cy + r * 0.74f), strokeWidth = r * 0.18f)
                drawLine(color, Offset(cx - r * 0.42f, cy + r * 0.74f), Offset(cx + r * 0.42f, cy + r * 0.74f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
            }

            // Chest / Loot / Red Chest / 3D Printer
            "chest", "jewelry" -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(cx - r * 0.80f, cy - r * 0.56f),
                    size = Size(r * 1.60f, r * 1.24f),
                    cornerRadius = CornerRadius(r * 0.18f)
                )
                drawRect(OutlineDark, topLeft = Offset(cx - r * 0.80f, cy - r * 0.10f), size = Size(r * 1.60f, r * 0.18f))
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(cx - r * 0.18f, cy - r * 0.22f),
                    size = Size(r * 0.36f, r * 0.42f),
                    cornerRadius = CornerRadius(r * 0.08f)
                )
            }

            // Vault / Typhon Log / Rift
            "vault" -> {
                drawCircle(color, radius = r * 0.78f, center = center, style = Stroke(r * 0.20f))
                val v = Path().apply {
                    moveTo(cx - r * 0.44f, cy + r * 0.46f)
                    lineTo(cx, cy - r * 0.54f)
                    lineTo(cx + r * 0.44f, cy + r * 0.46f)
                }
                drawPath(v, color = color, style = Stroke(r * 0.20f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            // Boss / Skull / Random Event
            "boss", "event" -> {
                drawCircle(color, radius = r * 0.68f, center = Offset(cx, cy - r * 0.10f))
                drawRoundRect(color, topLeft = Offset(cx - r * 0.36f, cy + r * 0.36f), size = Size(r * 0.72f, r * 0.44f), cornerRadius = CornerRadius(r * 0.12f))
                drawCircle(OutlineDark, radius = r * 0.16f, center = Offset(cx - r * 0.26f, cy - r * 0.12f))
                drawCircle(OutlineDark, radius = r * 0.16f, center = Offset(cx + r * 0.26f, cy - r * 0.12f))
            }

            // Dungeon / Cave / Quarantine
            "dungeon" -> {
                val arch = Path().apply {
                    moveTo(cx - r * 0.74f, cy + r * 0.78f)
                    lineTo(cx - r * 0.74f, cy - r * 0.05f)
                    quadraticTo(cx - r * 0.74f, cy - r * 0.84f, cx, cy - r * 0.84f)
                    quadraticTo(cx + r * 0.74f, cy - r * 0.84f, cx + r * 0.74f, cy - r * 0.05f)
                    lineTo(cx + r * 0.74f, cy + r * 0.78f)
                    close()
                }
                drawPath(arch, color = color)
                val inner = Path().apply {
                    moveTo(cx - r * 0.34f, cy + r * 0.78f)
                    lineTo(cx - r * 0.34f, cy + r * 0.10f)
                    quadraticTo(cx, cy - r * 0.34f, cx + r * 0.34f, cy + r * 0.10f)
                    lineTo(cx + r * 0.34f, cy + r * 0.78f)
                    close()
                }
                drawPath(inner, color = OutlineDark)
            }

            // Fast Travel / Metro
            "fasttravel" -> {
                val arrow = Path().apply {
                    moveTo(cx - r * 0.78f, cy - r * 0.05f)
                    lineTo(cx + r * 0.80f, cy - r * 0.78f)
                    lineTo(cx + r * 0.08f, cy + r * 0.80f)
                    lineTo(cx - r * 0.10f, cy + r * 0.14f)
                    close()
                }
                drawPath(arrow, color = color)
            }

            // Shrine / Flame / Inhibitor
            "shrine" -> {
                val flame = Path().apply {
                    moveTo(cx, cy - r * 0.86f)
                    quadraticTo(cx + r * 0.78f, cy - r * 0.06f, cx + r * 0.58f, cy + r * 0.50f)
                    quadraticTo(cx, cy + r * 0.94f, cx - r * 0.58f, cy + r * 0.50f)
                    quadraticTo(cx - r * 0.78f, cy - r * 0.06f, cx, cy - r * 0.86f)
                    close()
                }
                drawPath(flame, color = color)
            }

            // Default crisp star / diamond collectible
            else -> {
                val diamond = Path().apply {
                    moveTo(cx, cy - r * 0.82f)
                    lineTo(cx + r * 0.72f, cy)
                    lineTo(cx, cy + r * 0.82f)
                    lineTo(cx - r * 0.72f, cy)
                    close()
                }
                drawPath(diamond, color = color)
                drawPath(diamond, color = OutlineDark, style = Stroke(strokeThin, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
fun BlipLegendIcon(
    iconKey: String,
    tint: Color,
    size: Dp = 18.dp,
    alpha: Float = 1f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        with(GameBlipRenderer) {
            drawBlipGlyph(
                iconKey = iconKey,
                color = tint.copy(alpha = alpha),
                center = Offset(this@Canvas.size.width / 2f, this@Canvas.size.height / 2f),
                size = this@Canvas.size.minDimension * 0.92f
            )
        }
    }
}
