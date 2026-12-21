package com.cordless.mappoint.data.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.cordless.mappoint.R
import kotlinx.serialization.Serializable

data class MapCategoryPreset(
    val id: String,
    val label: String,
    val group: String,
    val matchTerms: List<String>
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
    @DrawableRes val keyArtRes: Int,
    @DrawableRes val logoRes: Int,
    @DrawableRes val mapPreviewRes: Int,
    val logoHasLightText: Boolean = true,
    val categories: List<MapCategoryPreset>
)

@Serializable
data class SavedGameFilterState(
    val gameId: String,
    /**
     * When non-empty, ONLY categories matching these labels/ids are shown (e.g. ["Banks"]).
     * When empty, all categories are shown unless [hiddenCategories] excludes some.
     */
    val soloCategories: List<String> = emptyList(),
    val hiddenCategories: List<String> = emptyList(),
    val searchQuery: String = "",
    val hideFound: Boolean = false,
    val lastUrl: String = "",
    val lastOpenedEpochMs: Long = 0L
) {
    val hasActiveFilter: Boolean
        get() = soloCategories.isNotEmpty() || hiddenCategories.isNotEmpty() || searchQuery.isNotBlank() || hideFound

    fun summaryLabel(): String? = when {
        soloCategories.size == 1 -> "Only: ${soloCategories.first()}"
        soloCategories.size > 1 -> "${soloCategories.size} categories active"
        searchQuery.isNotBlank() -> "Search: \"$searchQuery\""
        hiddenCategories.isNotEmpty() -> "${hiddenCategories.size} hidden"
        hideFound -> "Hiding found"
        else -> null
    }
}

object CuratedGameCatalog {
    val games: List<GameMapEntry> = listOf(
        GameMapEntry(
            id = "gta-6",
            title = "Grand Theft Auto VI",
            subtitle = "State of Leonida Interactive Atlas",
            regionName = "Leonida & Vice City",
            studio = "Rockstar Games",
            releaseYear = "2026",
            mapGenieUrl = "https://mapgenie.io/grand-theft-auto-6/maps/leonida",
            mapGenieSlug = "grand-theft-auto-6",
            accentColor = Color(0xFFF47B6A),
            keyArtRes = R.drawable.art_gta6,
            logoRes = R.drawable.logo_gta6,
            mapPreviewRes = R.drawable.map_preview_gta6,
            categories = listOf(
                MapCategoryPreset("banks", "Banks", "Economy & Heists", listOf("bank", "banks", "atm", "vault")),
                MapCategoryPreset("shops", "Shops & Stores", "Economy & Heists", listOf("shop", "store", "ammunation", "gun", "clothing")),
                MapCategoryPreset("collectibles", "Collectibles", "Exploration", listOf("collectible", "letter", "scrap", "figure", "card")),
                MapCategoryPreset("stunt-jumps", "Stunt Jumps", "Exploration", listOf("stunt", "jump", "ramp")),
                MapCategoryPreset("vehicles", "Unique Vehicles", "Vehicles", listOf("vehicle", "car", "boat", "helicopter", "aircraft")),
                MapCategoryPreset("safehouses", "Safehouses", "Locations", listOf("safehouse", "property", "garage", "hideout")),
                MapCategoryPreset("activities", "Side Activities", "Activities", listOf("activity", "mission", "stranger", "event", "race")),
                MapCategoryPreset("weapons", "Weapons & Gear", "Combat", listOf("weapon", "armor", "ammo", "stash"))
            )
        ),
        GameMapEntry(
            id = "sunset-overdrive",
            title = "Sunset Overdrive",
            subtitle = "Sunset City Collectibles & Secrets",
            regionName = "Sunset City",
            studio = "Insomniac Games",
            releaseYear = "2014",
            mapGenieUrl = "https://mapgenie.io/sunset-overdrive/maps/sunset-city",
            mapGenieSlug = "sunset-overdrive",
            accentColor = Color(0xFFFF7A1A),
            keyArtRes = R.drawable.art_sunset_overdrive,
            logoRes = R.drawable.logo_sunset_overdrive,
            mapPreviewRes = R.drawable.map_preview_sunset_overdrive,
            categories = listOf(
                MapCategoryPreset("toilet-paper", "Toilet Paper", "Collectibles", listOf("toilet paper", "tp")),
                MapCategoryPreset("shoes", "Shoes", "Collectibles", listOf("shoe", "shoes")),
                MapCategoryPreset("cameras", "Security Cameras", "Collectibles", listOf("camera", "security")),
                MapCategoryPreset("balloons", "Fizzie Balloons", "Collectibles", listOf("balloon", "fizzie")),
                MapCategoryPreset("overcharge", "Overcharge Signs", "Collectibles", listOf("overcharge", "sign")),
                MapCategoryPreset("phones", "Smartphones", "Collectibles", listOf("phone", "smartphone")),
                MapCategoryPreset("vats", "Chaos & Vats", "Activities", listOf("vat", "challenge", "chaos")),
                MapCategoryPreset("fast-travel", "Fast Travel", "Locations", listOf("fast travel", "base", "fort"))
            )
        ),
        GameMapEntry(
            id = "minecraft-dungeons-2",
            title = "Minecraft Dungeons II",
            subtitle = "Overworld Realms, Chests & Rifts",
            regionName = "The Overworld",
            studio = "Mojang Studios",
            releaseYear = "2026",
            mapGenieUrl = "https://mapgenie.io/minecraft-dungeons-ii/maps/world",
            mapGenieSlug = "minecraft-dungeons-ii",
            accentColor = Color(0xFFF2C14E),
            keyArtRes = R.drawable.art_minecraft_dungeons_2,
            logoRes = R.drawable.logo_minecraft_dungeons_2,
            mapPreviewRes = R.drawable.map_preview_minecraft_dungeons_2,
            categories = listOf(
                MapCategoryPreset("chests", "Chests & Loot", "Loot", listOf("chest", "obsidian", "gold", "loot")),
                MapCategoryPreset("dungeons", "Dungeons & Trials", "Locations", listOf("dungeon", "trial", "crypt", "cave")),
                MapCategoryPreset("rifts", "Rifts & Portals", "Exploration", listOf("rift", "portal", "secret")),
                MapCategoryPreset("bosses", "Bosses", "Combat", listOf("boss", "mini-boss", "champion")),
                MapCategoryPreset("merchants", "Merchants", "Services", listOf("merchant", "blacksmith", "trader", "vendor")),
                MapCategoryPreset("runes", "Runes & Artifacts", "Collectibles", listOf("rune", "artifact", "relic", "scroll")),
                MapCategoryPreset("waypoints", "Waypoints", "Locations", listOf("waypoint", "camp", "fast travel"))
            )
        ),
        GameMapEntry(
            id = "mortal-shell-2",
            title = "Mortal Shell II",
            subtitle = "Fallgrim Shells, Bosses & Sanctums",
            regionName = "Fallgrim",
            studio = "Cold Symmetry",
            releaseYear = "2026",
            mapGenieUrl = "https://mapgenie.io/mortal-shell-ii/maps/fallgrim",
            mapGenieSlug = "mortal-shell-ii",
            accentColor = Color(0xFFD63B3B),
            keyArtRes = R.drawable.art_mortal_shell_2,
            logoRes = R.drawable.logo_mortal_shell_2,
            mapPreviewRes = R.drawable.map_preview_mortal_shell_2,
            categories = listOf(
                MapCategoryPreset("shells", "Shells", "Builds", listOf("shell", "shells")),
                MapCategoryPreset("weapons", "Weapons & Upgrades", "Builds", listOf("weapon", "anvil", "acid", "upgrade")),
                MapCategoryPreset("bosses", "Bosses", "Combat", listOf("boss", "grisha", "mini-boss")),
                MapCategoryPreset("dungeons", "Dungeons & Sanctums", "Locations", listOf("dungeon", "sanctum", "temple", "crypt")),
                MapCategoryPreset("items", "Permanent Pickups", "Loot", listOf("pickup", "item", "etching", "tar", "glimpse")),
                MapCategoryPreset("npcs", "NPCs & Merchants", "Services", listOf("npc", "merchant", "sester", "vlas")),
                MapCategoryPreset("shrines", "Shrines & Checkpoints", "Locations", listOf("shrine", "checkpoint", "bonfire"))
            )
        )
    )

    fun findById(id: String): GameMapEntry? = games.find { it.id == id }
}
