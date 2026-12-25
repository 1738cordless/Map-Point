package com.cordless.mappoint.data.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

data class MapSubRegion(
    val id: String,
    val name: String,
    val subtitle: String = "",
    val url: String,
    val mapPreviewRes: String = "",
    val mapBorderColor: Color = Color(0xFF0A0B0E),
    val tileBaseUrl: String? = null,
    val datasetKey: String = ""
)

data class MapCategoryPreset(
    val id: String,
    val label: String,
    val group: String,
    val section: String = "Locations",
    val iconKey: String,
    val color: Color,
    val matchTerms: List<String>,
    /** Optional exact 96x96 grid cell or pixel rect inside the game's genuine MapGenie atlas.png */
    val spriteCol: Int = -1,
    val spriteRow: Int = -1,
    val spriteX: Int = if (spriteCol >= 0) spriteCol * 96 else -1,
    val spriteY: Int = if (spriteRow >= 0) spriteRow * 96 else -1,
    val spriteW: Int = if (spriteCol >= 0) 96 else 0,
    val spriteH: Int = if (spriteRow >= 0) 96 else 0
)

data class GameMapEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val regionName: String,
    val studio: String,
    val releaseYear: String,
    val mapGenieUrl: String,
    val mapGenieSlug: String,
    val accentColor: Color,
    /** Exact edge/ocean color so the map blends infinitely past borders instead of showing harsh black */
    val mapBorderColor: Color,
    val nightBorderColor: Color? = null,
    /** Optional live MapGenie XYZ slippy-tile base URLs (e.g. day-v2 & night-v3) */
    val tileBaseUrl: String? = null,
    val nightTileBaseUrl: String? = null,
    val maxTileZoom: Int = 14,
    /** Optional MapGenie Pull-Out Sidebar theme color, palm-tree art, and sidebar logo */
    val sidebarTint: Color? = null,
    val sidebarBgRes: String? = null,
    val sidebarLogoRes: String? = null,
    val keyArtRes: String,
    val logoRes: String,
    val mapPreviewRes: String,
    val atlasRes: String? = null,
    val datasetKey: String = "",
    val subRegions: List<MapSubRegion> = emptyList(),
    val categories: List<MapCategoryPreset>
)

@Serializable
data class SavedGameFilterState(
    val gameId: String,
    val filterMode: String = "ALL",
    val enabledItems: List<String> = emptyList(),
    val disabledItems: List<String> = emptyList(),
    val searchQuery: String = "",
    val hideFound: Boolean = false,
    val foundMarkers: List<String> = emptyList(),
    val nightMode: Boolean = false,
    val activeSubRegionId: String = "",
    val savedCenterX: Float = 0.5f,
    val savedCenterY: Float = 0.5f,
    val savedZoom: Float = 0f,
    val savedCameraRegionId: String = "",
    val savedWebStorageJson: String = "",
    val lastUrl: String = "",
    val lastOpenedEpochMs: Long = 0L
) {
    val isHideAllBase: Boolean
        get() = filterMode == "NONE"

    val hasActiveFilter: Boolean
        get() = isHideAllBase || disabledItems.isNotEmpty() || searchQuery.isNotBlank() || hideFound

    val foundCount: Int
        get() = foundMarkers.size

    fun isItemVisible(label: String): Boolean {
        return if (isHideAllBase) {
            enabledItems.any { it.equals(label, ignoreCase = true) }
        } else {
            disabledItems.none { it.equals(label, ignoreCase = true) }
        }
    }

    fun toggleItem(label: String): SavedGameFilterState {
        return if (isHideAllBase) {
            val exists = enabledItems.any { it.equals(label, ignoreCase = true) }
            val next = if (exists) {
                enabledItems.filterNot { it.equals(label, ignoreCase = true) }
            } else {
                enabledItems + label
            }
            copy(enabledItems = next)
        } else {
            val isHidden = disabledItems.any { it.equals(label, ignoreCase = true) }
            val next = if (isHidden) {
                disabledItems.filterNot { it.equals(label, ignoreCase = true) }
            } else {
                disabledItems + label
            }
            copy(disabledItems = next)
        }
    }

    fun toggleGroup(itemLabels: List<String>): SavedGameFilterState {
        val anyVisible = itemLabels.any { isItemVisible(it) }
        return if (anyVisible) {
            if (isHideAllBase) {
                copy(
                    enabledItems = enabledItems.filterNot { existing ->
                        itemLabels.any { it.equals(existing, ignoreCase = true) }
                    }
                )
            } else {
                val merged = disabledItems.toMutableList()
                for (lbl in itemLabels) {
                    if (merged.none { it.equals(lbl, ignoreCase = true) }) {
                        merged.add(lbl)
                    }
                }
                copy(disabledItems = merged)
            }
        } else {
            if (isHideAllBase) {
                val merged = enabledItems.toMutableList()
                for (lbl in itemLabels) {
                    if (merged.none { it.equals(lbl, ignoreCase = true) }) {
                        merged.add(lbl)
                    }
                }
                copy(enabledItems = merged)
            } else {
                copy(
                    disabledItems = disabledItems.filterNot { existing ->
                        itemLabels.any { it.equals(existing, ignoreCase = true) }
                    }
                )
            }
        }
    }

    fun setMarkerFound(markerKey: String, isFound: Boolean): SavedGameFilterState {
        val trimmed = markerKey.trim()
        if (trimmed.isEmpty()) return this
        val next = if (isFound) {
            if (foundMarkers.any { it.equals(trimmed, ignoreCase = true) }) foundMarkers else foundMarkers + trimmed
        } else {
            foundMarkers.filterNot { it.equals(trimmed, ignoreCase = true) }
        }
        return copy(foundMarkers = next)
    }

    fun hideAll(): SavedGameFilterState = copy(
        filterMode = "NONE",
        enabledItems = emptyList(),
        disabledItems = emptyList()
    )

    fun showAll(): SavedGameFilterState = copy(
        filterMode = "ALL",
        enabledItems = emptyList(),
        disabledItems = emptyList(),
        searchQuery = "",
        hideFound = false
    )

    fun soloItem(label: String): SavedGameFilterState = copy(
        filterMode = "NONE",
        enabledItems = listOf(label),
        disabledItems = emptyList()
    )

    fun summaryLabel(): String? = when {
        isHideAllBase && enabledItems.isEmpty() -> "All hidden"
        isHideAllBase && enabledItems.size == 1 -> "Only: ${enabledItems.first()}"
        isHideAllBase && enabledItems.size > 1 -> "${enabledItems.size} highlighted"
        searchQuery.isNotBlank() -> "Search: \"$searchQuery\""
        disabledItems.isNotEmpty() -> "${disabledItems.size} hidden"
        hideFound -> "Hiding found"
        else -> null
    }
}

object CuratedGameCatalog {
    val games: List<GameMapEntry> by lazy {
        listOf(
        GameMapEntry(
            id = "gta-6",
            title = "Grand Theft Auto VI",
            subtitle = "State of Leonida · Street-Level Interactive Atlas",
            regionName = "Leonida & Vice City",
            studio = "Rockstar Games",
            releaseYear = "2026",
            mapGenieUrl = "https://mapgenie.io/grand-theft-auto-6/maps/leonida",
            mapGenieSlug = "grand-theft-auto-6",
            accentColor = Color(0xFFF3B7C8),
            mapBorderColor = Color(0xFF2F90B0),
            nightBorderColor = Color(0xFF272963),
            tileBaseUrl = "https://tiles.mapgenie.io/games/grand-theft-auto-6/leonida/day-v2",
            nightTileBaseUrl = "https://tiles.mapgenie.io/games/grand-theft-auto-6/leonida/night-v3",
            maxTileZoom = 16,
            sidebarTint = Color(0xFF855381),
            sidebarBgRes = "sidebar_palms_gta6",
            sidebarLogoRes = "logo_gta6_vi",
            keyArtRes = "art_gta6",
            logoRes = "logo_gta6",
            mapPreviewRes = "map_preview_gta6",
            atlasRes = "atlas_gta6",
            datasetKey = "gta6_dataset",
            categories = MapGenieDatasetLoader.load("gta6_dataset")?.categories?.ifEmpty { null } ?: listOf(
                // Locations -> Points of Interest (exact atlas_gta6.png 96x96 grid coordinates!)
                MapCategoryPreset("atm", "ATM", "Points of Interest", "Locations", "atm", Color(0xFFF1F5F9), listOf("atm"), spriteCol = 7, spriteRow = 0),
                MapCategoryPreset("gym", "Gym", "Points of Interest", "Locations", "activity", Color(0xFF93C5FD), listOf("gym"), spriteCol = 9, spriteRow = 4),
                MapCategoryPreset("club", "Club", "Points of Interest", "Locations", "bar", Color(0xFF93C5FD), listOf("club"), spriteCol = 0, spriteRow = 8),
                MapCategoryPreset("ammunation", "Ammu-Nation", "Points of Interest", "Locations", "gun", Color(0xFFFCA5A5), listOf("ammu-nation", "gun"), spriteCol = 4, spriteRow = 0),
                // Locations -> Robberies
                MapCategoryPreset("bank", "Bank", "Robberies", "Locations", "bank", Color(0xFF4ADE80), listOf("bank"), spriteCol = 9, spriteRow = 0),
                MapCategoryPreset("big-bank", "Big Bank", "Robberies", "Locations", "bank", Color(0xFF4ADE80), listOf("big bank"), spriteCol = 1, spriteRow = 1),
                MapCategoryPreset("payday-loans", "Payday Loans", "Robberies", "Locations", "atm", Color(0xFF4ADE80), listOf("payday"), spriteCol = 3, spriteRow = 8),
                MapCategoryPreset("low-jewelry", "Low-End Jewelry Store", "Robberies", "Locations", "jewelry", Color(0xFF4ADE80), listOf("jewelry"), spriteCol = 13, spriteRow = 5),
                MapCategoryPreset("high-jewelry", "High-End Jewelry Store", "Robberies", "Locations", "jewelry", Color(0xFF4ADE80), listOf("jewelry"), spriteCol = 11, spriteRow = 4),
                MapCategoryPreset("pawn-shop", "Pawn Shop", "Robberies", "Locations", "shop", Color(0xFF4ADE80), listOf("pawn"), spriteCol = 1, spriteRow = 8),
                MapCategoryPreset("atm-towable", "ATM (Towable)", "Robberies", "Locations", "atm", Color(0xFF4ADE80), listOf("towable"), spriteCol = 8, spriteRow = 0),
                MapCategoryPreset("convenience", "Convenience Store", "Robberies", "Locations", "shop", Color(0xFFDBEAFE), listOf("convenience"), spriteCol = 10, spriteRow = 2),
                MapCategoryPreset("safe", "Safe", "Robberies", "Locations", "chest", Color(0xFFE2E8F0), listOf("safe"), spriteCol = 12, spriteRow = 8),
                // Locations -> Vehicles
                MapCategoryPreset("pay-n-spray", "Pay 'N' Spray", "Vehicles", "Locations", "garage", Color(0xFF2DD4BF), listOf("pay n spray"), spriteCol = 2, spriteRow = 8),
                MapCategoryPreset("mod-shop", "Mod Shop", "Vehicles", "Locations", "garage", Color(0xFF2DD4BF), listOf("mod shop"), spriteCol = 9, spriteRow = 6),
                MapCategoryPreset("gas-station", "Gas Station", "Vehicles", "Locations", "gas", Color(0xFFE2E8F0), listOf("gas"), spriteCol = 7, spriteRow = 4),
                MapCategoryPreset("electric-charger", "Electric Charger", "Vehicles", "Locations", "activity", Color(0xFFE2E8F0), listOf("charger"), spriteCol = 1, spriteRow = 3),
                MapCategoryPreset("bus-stop", "Bus Stop", "Vehicles", "Locations", "vehicle", Color(0xFFE2E8F0), listOf("bus"), spriteCol = 4, spriteRow = 1),
                MapCategoryPreset("purchasable-garage", "Purchasable Garage", "Vehicles", "Locations", "safehouse", Color(0xFF2DD4BF), listOf("garage"), spriteCol = 10, spriteRow = 1),
                MapCategoryPreset("rare-vehicle", "Rare Vehicle", "Vehicles", "Locations", "carGold", Color(0xFF4ADE80), listOf("rare vehicle"), spriteCol = 0, spriteRow = 10),
                MapCategoryPreset("randy-vehicle", "Randy Vehicle", "Vehicles", "Locations", "carGold", Color(0xFF38BDF8), listOf("randy"), spriteCol = 8, spriteRow = 8),
                MapCategoryPreset("moses-vehicle", "Moses Vehicle", "Vehicles", "Locations", "carGold", Color(0xFFF472B6), listOf("moses"), spriteCol = 11, spriteRow = 7),
                MapCategoryPreset("wyman-untowables", "Wyman's Untowables", "Vehicles", "Locations", "carGold", Color(0xFFC084FC), listOf("wyman"), spriteCol = 0, spriteRow = 11),
                // Locations -> Standout Vehicles & Food
                MapCategoryPreset("standout-vehicles", "Standout Vehicles", "Standout Vehicles", "Locations", "carGold", Color(0xFFF5C42F), listOf("standout"), spriteCol = 7, spriteRow = 10),
                MapCategoryPreset("bar", "Bar", "Food & Drink", "Locations", "bar", Color(0xFFDBEAFE), listOf("bar"), spriteCol = 10, spriteRow = 0),
                MapCategoryPreset("fast-food", "Fast Food", "Food & Drink", "Locations", "diner", Color(0xFFDBEAFE), listOf("fast food"), spriteCol = 4, spriteRow = 3),
                MapCategoryPreset("cafes", "Cafes & Takeout", "Food & Drink", "Locations", "diner", Color(0xFFDBEAFE), listOf("cafe"), spriteCol = 5, spriteRow = 1),
                // Collections
                MapCategoryPreset("collectible-cards", "Collectible Cards", "Collectible Cards", "Collections", "card", Color(0xFFFACC15), listOf("card"), spriteCol = 5, spriteRow = 2),
                MapCategoryPreset("unique-weapons", "Unique Weapon Variant", "Exploration", "Collections", "weapon", Color(0xFFF5C42F), listOf("weapon"), spriteCol = 8, spriteRow = 10),
                MapCategoryPreset("cocaine-flamingo", "Cocaine Flamingo", "Exploration", "Collections", "flamingo", Color(0xFFC084FC), listOf("flamingo"), spriteCol = 4, spriteRow = 2),
                MapCategoryPreset("meteorite", "Meteorite", "Exploration", "Collections", "collectible", Color(0xFFF5C42F), listOf("meteorite"), spriteCol = 6, spriteRow = 2),
                MapCategoryPreset("book-swap", "Book Swap", "Exploration", "Collections", "book", Color(0xFFE2E8F0), listOf("book"), spriteCol = 1, spriteRow = 6),
                MapCategoryPreset("unique-playlist", "Unique Playlist", "Exploration", "Collections", "music", Color(0xFFE2E8F0), listOf("playlist"), spriteCol = 5, spriteRow = 8),
                MapCategoryPreset("1010-mural", "1010 Mural", "Exploration", "Collections", "mural", Color(0xFFE2E8F0), listOf("mural"), spriteCol = 6, spriteRow = 1),
                MapCategoryPreset("kenton-treasure", "Kenton's Treasure", "Kenton's Treasures", "Collections", "chest", Color(0xFFF5C42F), listOf("treasure"), spriteCol = 7, spriteRow = 2),
                // Activities -> Stunts & Sports
                MapCategoryPreset("stunt-jump", "Stunt Jump", "Stunts", "Activities", "ramp", Color(0xFFFFFFFF), listOf("stunt"), spriteCol = 2, spriteRow = 9),
                MapCategoryPreset("base-jump", "Base Jump", "Stunts", "Activities", "aircraft", Color(0xFFFFFFFF), listOf("base jump"), spriteCol = 12, spriteRow = 0),
                MapCategoryPreset("knife-flight", "Knife Flight", "Stunts", "Activities", "aircraft", Color(0xFFFFFFFF), listOf("knife"), spriteCol = 11, spriteRow = 5),
                MapCategoryPreset("under-bridge", "Under the Bridge", "Stunts", "Activities", "ramp", Color(0xFFFFFFFF), listOf("bridge"), spriteCol = 1, spriteRow = 10),
                MapCategoryPreset("shooting-range", "Shooting Range", "Activities", "Activities", "gun", Color(0xFF93C5FD), listOf("shooting"), spriteCol = 13, spriteRow = 8),
                MapCategoryPreset("arcade", "Arcade Machine", "Activities", "Activities", "activity", Color(0xFFFFFFFF), listOf("arcade"), spriteCol = 6, spriteRow = 0),
                MapCategoryPreset("golf", "Golf Course", "Sports", "Activities", "landmark", Color(0xFF93C5FD), listOf("golf"), spriteCol = 8, spriteRow = 4)
            )
        ),
        GameMapEntry(
            id = "borderlands-3",
            title = "Borderlands 3",
            subtitle = "Pandora, Promethea, Eden-6 & Vaults",
            regionName = "Pandora & Galaxy",
            studio = "Gearbox Software",
            releaseYear = "2019",
            mapGenieUrl = "https://mapgenie.io/borderlands-3/maps/pandora",
            mapGenieSlug = "borderlands-3",
            accentColor = Color(0xFFF5C42F),
            mapBorderColor = Color(0xFF1A1624),
            keyArtRes = "art_borderlands_3",
            logoRes = "logo_borderlands_3",
            mapPreviewRes = "map_preview_borderlands_3",
            atlasRes = "atlas_bl3",
            datasetKey = "dataset_bl3_pandora",
            subRegions = listOf(
                MapSubRegion(
                    id = "pandora",
                    name = "Pandora",
                    subtitle = "The Droughts · Ascension Bluff · Devil's Razor",
                    url = "https://mapgenie.io/borderlands-3/maps/pandora",
                    mapPreviewRes = "map_preview_borderlands_3",
                    mapBorderColor = Color(0xFF1A1624),
                    datasetKey = "dataset_bl3_pandora"
                ),
                MapSubRegion(
                    id = "promethea",
                    name = "Promethea",
                    subtitle = "Meridian Metroplex · Lectra City · Atlas HQ",
                    url = "https://mapgenie.io/borderlands-3/maps/promethea",
                    mapPreviewRes = "map_preview_bl3_promethea",
                    mapBorderColor = Color(0xFF0E1116),
                    datasetKey = "dataset_bl3_promethea"
                ),
                MapSubRegion(
                    id = "athenas",
                    name = "Athenas",
                    subtitle = "Stormhaven Square · Anchorhold · Courtyard",
                    url = "https://mapgenie.io/borderlands-3/maps/athenas",
                    mapPreviewRes = "map_preview_bl3_athenas",
                    mapBorderColor = Color(0xFF0E1116),
                    datasetKey = "dataset_bl3_athenas"
                ),
                MapSubRegion(
                    id = "eden-6",
                    name = "Eden-6",
                    subtitle = "Floodmoor Basin · Jakobs Estate · Ambermire",
                    url = "https://mapgenie.io/borderlands-3/maps/eden-6",
                    mapPreviewRes = "map_preview_bl3_eden6",
                    mapBorderColor = Color(0xFF0E1116),
                    datasetKey = "dataset_bl3_eden6"
                ),
                MapSubRegion(
                    id = "nekrotafeyo",
                    name = "Nekrotafeyo",
                    subtitle = "Desolation's Edge · Tazendeer Ruins · Pyre of Stars",
                    url = "https://mapgenie.io/borderlands-3/maps/nekrotafeyo",
                    mapPreviewRes = "map_preview_bl3_nekrotafeyo",
                    mapBorderColor = Color(0xFF0E1116),
                    datasetKey = "dataset_bl3_nekrotafeyo"
                )
            ),
            categories = MapGenieDatasetLoader.load("dataset_bl3_pandora")?.categories?.ifEmpty { null } ?: listOf(
                MapCategoryPreset("typhon-logs", "Typhon Logs", "Collectibles", "Collections", "vault", Color(0xFFF5C42F), listOf("typhon")),
                MapCategoryPreset("typhon-drops", "Typhon Dead Drops", "Collectibles", "Collections", "chest", Color(0xFFFB923C), listOf("dead drop")),
                MapCategoryPreset("eridian", "Eridian Writings", "Collectibles", "Collections", "shrine", Color(0xFFA855F7), listOf("eridian")),
                MapCategoryPreset("echo-logs", "ECHO Logs", "Collectibles", "Collections", "phone", Color(0xFF38BDF8), listOf("echo")),
                MapCategoryPreset("crimson-radio", "Crimson Radio", "Crew Challenges", "Activities", "radio", Color(0xFFEF4444), listOf("radio")),
                MapCategoryPreset("claptraps", "Dead Claptraps", "Crew Challenges", "Activities", "npc", Color(0xFFFACC15), listOf("claptrap")),
                MapCategoryPreset("hunts", "Legendary Hunts", "Crew Challenges", "Activities", "boss", Color(0xFFF97316), listOf("hunt")),
                MapCategoryPreset("hijack", "Hijack Targets", "Crew Challenges", "Activities", "vehicle", Color(0xFF22D3EE), listOf("hijack")),
                MapCategoryPreset("red-chests", "Red Chests", "Loot & Combat", "Locations", "chest", Color(0xFFF43F5E), listOf("chest")),
                MapCategoryPreset("bl3-bosses", "Bosses", "Loot & Combat", "Locations", "boss", Color(0xFFDC2626), listOf("boss")),
                MapCategoryPreset("bl3-ft", "Fast Travel", "Loot & Combat", "Locations", "fasttravel", Color(0xFF4ADE80), listOf("fast travel"))
            )
        ),
        GameMapEntry(
            id = "sunset-overdrive",
            title = "Sunset Overdrive",
            subtitle = "Sunset City · Interactive Atlas",
            regionName = "Sunset City",
            studio = "Insomniac Games",
            releaseYear = "2014",
            mapGenieUrl = "https://mapgenie.io/sunset-overdrive/maps/sunset-city",
            mapGenieSlug = "sunset-overdrive",
            accentColor = Color(0xFFFF7A1A),
            mapBorderColor = Color(0xFF523053),
            tileBaseUrl = "https://tiles.mapgenie.io/games/sunset-overdrive/sunset-city/v1",
            maxTileZoom = 14,
            keyArtRes = "art_sunset_overdrive",
            logoRes = "logo_sunset_overdrive",
            mapPreviewRes = "map_preview_sunset_overdrive",
            atlasRes = "atlas_sunset",
            datasetKey = "dataset_sunset_overdrive",
            categories = MapGenieDatasetLoader.load("dataset_sunset_overdrive")?.categories?.ifEmpty { null } ?: listOf(
                MapCategoryPreset("toilet-paper", "Toilet Paper", "Collectibles", "Collections", "collectible", Color(0xFFF8FAFC), listOf("toilet paper")),
                MapCategoryPreset("shoes", "Shoes", "Collectibles", "Collections", "collectible", Color(0xFF38BDF8), listOf("shoe")),
                MapCategoryPreset("cameras", "Security Cameras", "Collectibles", "Collections", "camera", Color(0xFFF87171), listOf("camera")),
                MapCategoryPreset("balloons", "Fizzie Balloons", "Collectibles", "Collections", "landmark", Color(0xFFFF7A1A), listOf("balloon")),
                MapCategoryPreset("overcharge", "Overcharge Signs", "Collectibles", "Collections", "activity", Color(0xFFFACC15), listOf("overcharge")),
                MapCategoryPreset("phones", "Smartphones", "Collectibles", "Collections", "phone", Color(0xFFA78BFA), listOf("phone")),
                MapCategoryPreset("vats", "Chaos & Vats", "Activities & Bases", "Activities", "activity", Color(0xFFFB923C), listOf("vat")),
                MapCategoryPreset("fast-travel", "Fast Travel", "Activities & Bases", "Locations", "fasttravel", Color(0xFF4ADE80), listOf("fast travel"))
            )
        ),
        GameMapEntry(
            id = "minecraft-dungeons-2",
            title = "Minecraft Dungeons II",
            subtitle = "Overworld Realms · Interactive Atlas",
            regionName = "The Overworld",
            studio = "Mojang Studios",
            releaseYear = "2026",
            mapGenieUrl = "https://mapgenie.io/minecraft-dungeons-ii/maps/world",
            mapGenieSlug = "minecraft-dungeons-ii",
            accentColor = Color(0xFFF2C14E),
            mapBorderColor = Color(0xFF010F29),
            tileBaseUrl = "https://tiles.mapgenie.io/games/minecraft-dungeons-ii/world/main-v4",
            maxTileZoom = 14,
            keyArtRes = "art_minecraft_dungeons_2",
            logoRes = "logo_minecraft_dungeons_2",
            mapPreviewRes = "map_preview_minecraft_dungeons_2",
            atlasRes = "atlas_mcd2",
            datasetKey = "dataset_minecraft_dungeons_2",
            categories = MapGenieDatasetLoader.load("dataset_minecraft_dungeons_2")?.categories?.ifEmpty { null } ?: listOf(
                MapCategoryPreset("chests", "Chests & Loot", "Loot & Gear", "Locations", "chest", Color(0xFFF2C14E), listOf("chest")),
                MapCategoryPreset("runes", "Runes & Artifacts", "Loot & Gear", "Collections", "shrine", Color(0xFFA855F7), listOf("rune")),
                MapCategoryPreset("dungeons", "Dungeons & Trials", "Locations & Combat", "Locations", "dungeon", Color(0xFF38BDF8), listOf("dungeon")),
                MapCategoryPreset("rifts", "Rifts & Portals", "Locations & Combat", "Locations", "vault", Color(0xFFC084FC), listOf("rift")),
                MapCategoryPreset("bosses", "Bosses", "Locations & Combat", "Activities", "boss", Color(0xFFEF4444), listOf("boss")),
                MapCategoryPreset("merchants", "Merchants", "Locations & Combat", "Locations", "npc", Color(0xFF4ADE80), listOf("merchant")),
                MapCategoryPreset("waypoints", "Waypoints", "Locations & Combat", "Locations", "fasttravel", Color(0xFF22D3EE), listOf("waypoint"))
            )
        ),
        GameMapEntry(
            id = "mortal-shell-2",
            title = "Mortal Shell II",
            subtitle = "Fallgrim · Interactive Atlas",
            regionName = "Fallgrim",
            studio = "Cold Symmetry",
            releaseYear = "2026",
            mapGenieUrl = "https://mapgenie.io/mortal-shell-ii/maps/fallgrim",
            mapGenieSlug = "mortal-shell-ii",
            accentColor = Color(0xFFD63B3B),
            mapBorderColor = Color(0xFF201F1B),
            tileBaseUrl = "https://tiles.mapgenie.io/games/mortal-shell-ii/fallgrim/default-v1",
            maxTileZoom = 14,
            keyArtRes = "art_mortal_shell_2",
            logoRes = "logo_mortal_shell_2",
            mapPreviewRes = "map_preview_mortal_shell_2",
            atlasRes = "atlas_ms2",
            datasetKey = "dataset_mortal_shell_2",
            categories = MapGenieDatasetLoader.load("dataset_mortal_shell_2")?.categories?.ifEmpty { null } ?: listOf(
                MapCategoryPreset("shells", "Shells", "Builds & Gear", "Collections", "npc", Color(0xFFE2E8F0), listOf("shell")),
                MapCategoryPreset("weapons", "Weapons & Upgrades", "Builds & Gear", "Collections", "gun", Color(0xFFF59E0B), listOf("weapon")),
                MapCategoryPreset("items", "Permanent Pickups", "Builds & Gear", "Collections", "collectible", Color(0xFF38BDF8), listOf("pickup")),
                MapCategoryPreset("bosses", "Bosses", "Combat & World", "Activities", "boss", Color(0xFFEF4444), listOf("boss")),
                MapCategoryPreset("dungeons", "Dungeons & Sanctums", "Combat & World", "Locations", "dungeon", Color(0xFFA855F7), listOf("dungeon")),
                MapCategoryPreset("shrines", "Shrines", "Combat & World", "Locations", "shrine", Color(0xFFFB923C), listOf("shrine")),
                MapCategoryPreset("npcs", "NPCs & Merchants", "Combat & World", "Locations", "npc", Color(0xFF4ADE80), listOf("npc"))
            )
        ),
        GameMapEntry(
            id = "skull-and-bones",
            title = "Skull and Bones",
            subtitle = "Indian Ocean Outposts, Shipwrecks & Manufactories",
            regionName = "Indian Ocean",
            studio = "Ubisoft Singapore",
            releaseYear = "2024",
            mapGenieUrl = "https://mapgenie.io/skull-and-bones/maps/indian-ocean",
            mapGenieSlug = "skull-and-bones",
            accentColor = Color(0xFFE5A93C),
            mapBorderColor = Color(0xFFB1C1C0),
            keyArtRes = "art_skull_and_bones",
            logoRes = "logo_skull_and_bones",
            mapPreviewRes = "map_preview_skull_and_bones",
            atlasRes = "atlas_skull_and_bones",
            datasetKey = "dataset_skull_and_bones",
            categories = MapGenieDatasetLoader.load("dataset_skull_and_bones")?.categories?.ifEmpty { null } ?: listOf(
                MapCategoryPreset("sb-dens", "Pirate Dens & Outposts", "Locations", "Locations", "safehouse", Color(0xFF4ADE80), listOf("den")),
                MapCategoryPreset("sb-forts", "Forts & Settlements", "Locations", "Locations", "landmark", Color(0xFFF87171), listOf("fort")),
                MapCategoryPreset("sb-manufactories", "Manufactories", "Empire & Trade", "Locations", "bank", Color(0xFFFACC15), listOf("manufactory")),
                MapCategoryPreset("sb-shipwrecks", "Shipwrecks & Treasures", "Loot & Plunder", "Collections", "chest", Color(0xFFFB923C), listOf("shipwreck")),
                MapCategoryPreset("sb-bosses", "Sea Monsters & Bosses", "Combat", "Activities", "boss", Color(0xFFEF4444), listOf("boss")),
                MapCategoryPreset("sb-merchants", "Vendors & Helm", "Empire & Trade", "Locations", "shop", Color(0xFF38BDF8), listOf("vendor"))
            )
        ),
        GameMapEntry(
            id = "gotham-knights",
            title = "Gotham Knights",
            subtitle = "Batarangs, Landmarks, Street Art & Hidden Caches",
            regionName = "Gotham City",
            studio = "WB Games Montréal",
            releaseYear = "2022",
            mapGenieUrl = "https://mapgenie.io/gotham-knights/maps/gotham-city",
            mapGenieSlug = "gotham-knights",
            accentColor = Color(0xFF60A5FA),
            mapBorderColor = Color(0xFF010204),
            keyArtRes = "art_gotham_knights",
            logoRes = "logo_gotham_knights",
            mapPreviewRes = "map_preview_gotham_knights",
            atlasRes = "atlas_gotham_knights",
            datasetKey = "dataset_gotham_knights",
            categories = MapGenieDatasetLoader.load("dataset_gotham_knights")?.categories?.ifEmpty { null } ?: listOf(
                MapCategoryPreset("gk-batarangs", "Batarangs", "Collectibles", "Collections", "collectible", Color(0xFFFACC15), listOf("batarang")),
                MapCategoryPreset("gk-landmarks", "Landmarks", "Collectibles", "Collections", "landmark", Color(0xFF60A5FA), listOf("landmark")),
                MapCategoryPreset("gk-streetart", "Street Art", "Collectibles", "Collections", "mural", Color(0xFFC084FC), listOf("street art")),
                MapCategoryPreset("gk-historia", "Historia Strigidae", "Collectibles", "Collections", "book", Color(0xFFF472B6), listOf("historia")),
                MapCategoryPreset("gk-caches", "Batman Caches", "Gear & Missions", "Locations", "chest", Color(0xFF4ADE80), listOf("cache")),
                MapCategoryPreset("gk-fasttravel", "Fast Travel Points", "Locations", "Locations", "fasttravel", Color(0xFF38BDF8), listOf("fast travel"))
            )
        ),
        GameMapEntry(
            id = "dying-light",
            title = "Dying Light",
            subtitle = "Harran Safe Zones, Blueprints, Flags & Quarantine Zones",
            regionName = "Harran (Slums & Old Town)",
            studio = "Techland",
            releaseYear = "2015",
            mapGenieUrl = "https://mapgenie.io/dying-light/maps/slums",
            mapGenieSlug = "dying-light",
            accentColor = Color(0xFFF59E0B),
            mapBorderColor = Color(0xFF111111),
            keyArtRes = "art_dying_light",
            logoRes = "logo_dying_light",
            mapPreviewRes = "map_preview_dying_light",
            atlasRes = "atlas_dying_light",
            datasetKey = "dataset_dying_light_slums",
            subRegions = listOf(
                MapSubRegion(
                    id = "slums",
                    name = "The Slums",
                    subtitle = "Tower · Infamy Bridge · Stuffed Turtle",
                    url = "https://mapgenie.io/dying-light/maps/slums",
                    mapPreviewRes = "map_preview_dying_light",
                    mapBorderColor = Color(0xFF111111),
                    datasetKey = "dataset_dying_light_slums"
                ),
                MapSubRegion(
                    id = "old-town",
                    name = "Old Town",
                    subtitle = "Sector 0 · Museum · University",
                    url = "https://mapgenie.io/dying-light/maps/old-town",
                    mapPreviewRes = "map_preview_dying_light_old_town",
                    mapBorderColor = Color(0xFF111111),
                    datasetKey = "dataset_dying_light_old_town"
                )
            ),
            categories = MapGenieDatasetLoader.load("dataset_dying_light_slums")?.categories?.ifEmpty { null } ?: listOf(
                MapCategoryPreset("dl1-safezones", "Safe Zones", "Locations", "Locations", "safehouse", Color(0xFF4ADE80), listOf("safe zone")),
                MapCategoryPreset("dl1-quarantine", "Quarantine Zones", "Locations", "Locations", "dungeon", Color(0xFFEF4444), listOf("quarantine")),
                MapCategoryPreset("dl1-blueprints", "Blueprints", "Gear & Loot", "Collections", "card", Color(0xFF38BDF8), listOf("blueprint")),
                MapCategoryPreset("dl1-statues", "Zombie Statues", "Collectibles", "Collections", "collectible", Color(0xFFFACC15), listOf("statue")),
                MapCategoryPreset("dl1-flags", "Flags", "Collectibles", "Collections", "landmark", Color(0xFFFB923C), listOf("flag")),
                MapCategoryPreset("dl1-notes", "Notes & Voice Mails", "Collectibles", "Collections", "book", Color(0xFFE2E8F0), listOf("note"))
            )
        ),
        GameMapEntry(
            id = "dying-light-2",
            title = "Dying Light 2 Stay Human",
            subtitle = "Villedor Inhibitors, Windmills, GRE Anomalies & Metro",
            regionName = "Villedor",
            studio = "Techland",
            releaseYear = "2022",
            mapGenieUrl = "https://mapgenie.io/dying-light-2/maps/villedor",
            mapGenieSlug = "dying-light-2",
            accentColor = Color(0xFFEF4444),
            mapBorderColor = Color(0xFF000000),
            keyArtRes = "art_dying_light_2",
            logoRes = "logo_dying_light_2",
            mapPreviewRes = "map_preview_dying_light_2",
            atlasRes = "atlas_dying_light_2",
            datasetKey = "dataset_dying_light_2",
            categories = MapGenieDatasetLoader.load("dataset_dying_light_2")?.categories?.ifEmpty { null } ?: listOf(
                MapCategoryPreset("dl2-inhibitors", "Inhibitors", "Upgrades", "Collections", "shrine", Color(0xFF38BDF8), listOf("inhibitor")),
                MapCategoryPreset("dl2-windmills", "Windmills & Safe Zones", "Locations", "Locations", "safehouse", Color(0xFF4ADE80), listOf("windmill")),
                MapCategoryPreset("dl2-metro", "Metro Stations", "Locations", "Locations", "fasttravel", Color(0xFFFACC15), listOf("metro")),
                MapCategoryPreset("dl2-gre", "GRE Anomalies & Labs", "Combat", "Activities", "boss", Color(0xFFEF4444), listOf("gre")),
                MapCategoryPreset("dl2-airdrops", "Military Airdrops", "Loot & Gear", "Locations", "chest", Color(0xFFFB923C), listOf("airdrop")),
                MapCategoryPreset("dl2-mementos", "Mementos & Tapes", "Collectibles", "Collections", "book", Color(0xFFC084FC), listOf("memento"))
            )
        ),
        GameMapEntry(
            id = "sons-of-the-forest",
            title = "Sons of the Forest",
            subtitle = "Caves, Maintenance Bunkers, Keycards & Weapons",
            regionName = "The Island",
            studio = "Endnight Games",
            releaseYear = "2024",
            mapGenieUrl = "https://mapgenie.io/sons-of-the-forest/maps/world",
            mapGenieSlug = "sons-of-the-forest",
            accentColor = Color(0xFF34D399),
            mapBorderColor = Color(0xFF9EB5D5),
            keyArtRes = "art_sons_of_the_forest",
            logoRes = "logo_sons_of_the_forest",
            mapPreviewRes = "map_preview_sons_of_the_forest",
            atlasRes = "atlas_sons_of_the_forest",
            datasetKey = "dataset_sons_of_the_forest",
            categories = MapGenieDatasetLoader.load("dataset_sons_of_the_forest")?.categories?.ifEmpty { null } ?: listOf(
                MapCategoryPreset("sotf-caves", "Caves", "Locations", "Locations", "dungeon", Color(0xFFFB923C), listOf("cave")),
                MapCategoryPreset("sotf-bunkers", "Bunkers & Hatches", "Locations", "Locations", "safehouse", Color(0xFF60A5FA), listOf("bunker")),
                MapCategoryPreset("sotf-weapons", "Weapons & Tools", "Equipment", "Collections", "weapon", Color(0xFFF87171), listOf("weapon")),
                MapCategoryPreset("sotf-keycards", "Keycards & GPS", "Key Items", "Collections", "card", Color(0xFFFACC15), listOf("keycard")),
                MapCategoryPreset("sotf-camps", "Abandoned Camps & Villages", "Locations", "Locations", "landmark", Color(0xFF4ADE80), listOf("camp")),
                MapCategoryPreset("sotf-printers", "3D Printers", "Equipment", "Locations", "chest", Color(0xFFC084FC), listOf("printer"))
            )
        )
    )
    }

    fun findById(id: String): GameMapEntry? = games.find { it.id == id }
}
