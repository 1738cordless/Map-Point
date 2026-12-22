package com.cordless.mappoint.data.model

import androidx.compose.ui.graphics.Color
import com.cordless.mappoint.platform.loadRawTextAsset
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class Gta6RawCategory(
    val id: String,
    val label: String,
    val group: String,
    val section: String,
    val iconKey: String = "collectible",
    val color: String = "FFFAFA",
    val col: Int = -1,
    val row: Int = -1
)

@Serializable
private data class Gta6RawLocation(
    val i: String,
    val c: String,
    val t: String,
    val r: String = "Leonida",
    val d: String = "",
    val x: Float,
    val y: Float
)

@Serializable
private data class Gta6RawDataset(
    val categories: List<Gta6RawCategory> = emptyList(),
    val locations: List<Gta6RawLocation> = emptyList()
)

/**
 * Loads the complete genuine MapGenie GTA VI Leonida dataset (149 categories across 16 groups
 * & 3 sections, 4,275 real locations with exact Web Mercator coordinates & atlas sprite cells).
 */
object Gta6DatasetLoader {
    private val json = Json { ignoreUnknownKeys = true }

    private val parsed: Gta6RawDataset by lazy {
        val raw = loadRawTextAsset("gta6_dataset") ?: return@lazy Gta6RawDataset()
        runCatching { json.decodeFromString<Gta6RawDataset>(raw) }.getOrDefault(Gta6RawDataset())
    }

    val categories: List<MapCategoryPreset> by lazy {
        parsed.categories.map { c ->
            val argb = runCatching {
                val clean = c.color.trim().removePrefix("#")
                val rgb = clean.toLong(16)
                0xFF000000L or rgb
            }.getOrDefault(0xFFFFFAFAL)
            MapCategoryPreset(
                id = c.id,
                label = c.label,
                group = c.group,
                section = c.section,
                iconKey = c.iconKey,
                color = Color(argb),
                matchTerms = listOf(c.label.lowercase()),
                spriteCol = c.col,
                spriteRow = c.row
            )
        }
    }

    val pins: List<NativeMapPin> by lazy {
        parsed.locations.map { l ->
            NativeMapPin(
                id = l.i,
                title = l.t,
                categoryLabel = l.c,
                region = l.r,
                description = l.d,
                x = l.x,
                y = l.y
            )
        }
    }
}
