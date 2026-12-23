package com.cordless.mappoint.data.model

import androidx.compose.ui.graphics.Color
import com.cordless.mappoint.platform.loadRawTextAsset
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

@Serializable
private data class MgRawCategory(
    val id: String,
    val label: String,
    val group: String,
    val section: String = "Locations",
    val iconKey: String = "collectible",
    val color: String = "FFFAFA",
    val sx: Int = -1,
    val sy: Int = -1,
    val sw: Int = 0,
    val sh: Int = 0,
    // Legacy grid fields from gta6_dataset.json
    val col: Int = -1,
    val row: Int = -1
)

@Serializable
private data class MgRawLocation(
    val i: String,
    val c: String,
    val t: String,
    val r: String = "",
    val d: String = "",
    val x: Float,
    val y: Float,
    val m: List<String> = emptyList(),
    val s: List<List<String>> = emptyList()
)

@Serializable
private data class MgRawLabel(
    val t: String,
    val x: Float,
    val y: Float,
    val z: Int = 1
)

@Serializable
private data class MgRawDataset(
    val tilePattern: String = "",
    val baseZ: Int = 11,
    val originX: Int = 1018,
    val originY: Int = 1018,
    val gridCols: Int = 4,
    val gridRows: Int = 4,
    val maxZ: Int = 16,
    val categories: List<MgRawCategory> = emptyList(),
    val locations: List<MgRawLocation> = emptyList(),
    val labels: List<MgRawLabel> = emptyList()
)

data class MapRegionLabel(
    val title: String,
    val x: Float,
    val y: Float,
    val tier: Int
)

data class LoadedMapDataset(
    val tilePattern: String?,
    val baseZ: Int,
    val originX: Int,
    val originY: Int,
    val gridCols: Int,
    val gridRows: Int,
    val maxZ: Int,
    val categories: List<MapCategoryPreset>,
    val pins: List<NativeMapPin>,
    val labels: List<MapRegionLabel> = emptyList()
)

/**
 * Universal MapGenie dataset loader shared across Android & Windows.
 * Loads any bundled `dataset_<key>.json` (or `gta6_dataset.json`) lazily and caches it in memory
 * so EVERY current game and EVERY future game gets 100% real locations, categories, sprite rects,
 * and exact tile grid calibration with zero manual pin typing.
 */
object MapGenieDatasetLoader {
    private val json = Json { ignoreUnknownKeys = true }
    private val cache = ConcurrentHashMap<String, LoadedMapDataset>()

    fun load(datasetKey: String): LoadedMapDataset? {
        if (datasetKey.isBlank()) return null
        cache[datasetKey]?.let { return it }

        val raw = loadRawTextAsset(datasetKey) ?: return null
        val parsed = runCatching { json.decodeFromString<MgRawDataset>(raw) }.getOrNull() ?: return null

        val cats = parsed.categories.map { c ->
            val argb = runCatching {
                val clean = c.color.trim().removePrefix("#")
                0xFF000000L or clean.toLong(16)
            }.getOrDefault(0xFFFFFAFAL)

            val resolvedSx = if (c.sx >= 0) c.sx else if (c.col >= 0) c.col * 96 else -1
            val resolvedSy = if (c.sy >= 0) c.sy else if (c.row >= 0) c.row * 96 else -1
            val resolvedSw = if (c.sw > 0) c.sw else if (c.col >= 0) 96 else 0
            val resolvedSh = if (c.sh > 0) c.sh else if (c.row >= 0) 96 else 0

            MapCategoryPreset(
                id = c.id,
                label = c.label,
                group = c.group,
                section = c.section,
                iconKey = c.iconKey,
                color = Color(argb),
                matchTerms = listOf(c.label.lowercase()),
                spriteCol = c.col,
                spriteRow = c.row,
                spriteX = resolvedSx,
                spriteY = resolvedSy,
                spriteW = resolvedSw,
                spriteH = resolvedSh
            )
        }

        val mediaPrefix = "https://media.mapgenie.io/storage/media/"
        val pins = parsed.locations.map { l ->
            NativeMapPin(
                id = l.i,
                title = l.t,
                categoryLabel = l.c,
                region = l.r,
                description = l.d,
                x = l.x,
                y = l.y,
                mediaUrls = l.m.map { rawUrl ->
                    if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) rawUrl
                    else mediaPrefix + rawUrl
                },
                specs = l.s.mapNotNull { pair ->
                    if (pair.size >= 2 && pair[0].isNotBlank() && pair[1].isNotBlank()) {
                        pair[0] to pair[1]
                    } else null
                }
            )
        }

        val labels = parsed.labels.map { lbl ->
            MapRegionLabel(title = lbl.t, x = lbl.x, y = lbl.y, tier = lbl.z)
        }

        val loaded = LoadedMapDataset(
            tilePattern = parsed.tilePattern.takeIf { it.isNotBlank() },
            baseZ = parsed.baseZ,
            originX = parsed.originX,
            originY = parsed.originY,
            gridCols = parsed.gridCols.coerceAtLeast(1),
            gridRows = parsed.gridRows.coerceAtLeast(1),
            maxZ = parsed.maxZ,
            categories = cats,
            pins = pins,
            labels = labels
        )
        cache[datasetKey] = loaded
        return loaded
    }
}
