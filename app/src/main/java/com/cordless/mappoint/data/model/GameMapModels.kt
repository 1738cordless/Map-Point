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
     * "ALL"  -> all items visible except [disabledItems]
     * "NONE" -> all items hidden except [enabledItems]
     */
    val filterMode: String = "ALL",
    val enabledItems: List<String> = emptyList(),
    val disabledItems: List<String> = emptyList(),
    val searchQuery: String = "",
    val hideFound: Boolean = false,
    val lastUrl: String = "",
    val lastOpenedEpochMs: Long = 0L
) {
    val isHideAllBase: Boolean
        get() = filterMode == "NONE"

    val hasActiveFilter: Boolean
        get() = isHideAllBase || disabledItems.isNotEmpty() || searchQuery.isNotBlank() || hideFound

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
            // Hide every item in this category group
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
            // Show/highlight every item in this category group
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
                MapCategoryPreset("banks", "Banks", "Economy & Heists", listOf("bank", "banks", "vault")),
                MapCategoryPreset("atms", "ATMs & Safes", "Economy & Heists", listOf("atm", "safe", "cash")),
                MapCategoryPreset("shops", "Shops & Stores", "Economy & Heists", listOf("shop", "store", "clothing", "convenience")),
                MapCategoryPreset("ammunation", "Gun Stores", "Economy & Heists", listOf("gun", "ammunation", "weapon shop")),
                MapCategoryPreset("collectibles", "Collectibles", "Exploration", listOf("collectible", "letter", "scrap", "figure", "card")),
                MapCategoryPreset("stunt-jumps", "Stunt Jumps", "Exploration", listOf("stunt", "jump", "ramp")),
                MapCategoryPreset("viewpoints", "Landmarks & Sightseeing", "Exploration", listOf("landmark", "viewpoint", "poi")),
                MapCategoryPreset("vehicles", "Unique Vehicles", "Vehicles & Travel", listOf("vehicle", "car", "supercar")),
                MapCategoryPreset("aircraft", "Boats & Aircraft", "Vehicles & Travel", listOf("boat", "helicopter", "aircraft", "heli")),
                MapCategoryPreset("safehouses", "Safehouses & Garages", "Locations", listOf("safehouse", "property", "garage", "hideout")),
                MapCategoryPreset("activities", "Side Activities", "Combat & Activities", listOf("activity", "mission", "stranger", "event", "race")),
                MapCategoryPreset("weapons", "Weapons & Stashes", "Combat & Activities", listOf("weapon", "armor", "ammo", "stash"))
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
                MapCategoryPreset("challenges", "Traversal Challenges", "Activities", listOf("traversal", "buck", "challenge")),
                MapCategoryPreset("fast-travel", "Fast Travel & Bases", "Locations", listOf("fast travel", "base", "fort"))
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
                MapCategoryPreset("chests", "Chests & Loot", "Loot & Gear", listOf("chest", "obsidian", "gold", "loot")),
                MapCategoryPreset("runes", "Runes & Artifacts", "Loot & Gear", listOf("rune", "artifact", "relic", "scroll")),
                MapCategoryPreset("dungeons", "Dungeons & Trials", "Locations", listOf("dungeon", "trial", "crypt", "cave")),
                MapCategoryPreset("waypoints", "Waypoints & Camps", "Locations", listOf("waypoint", "camp", "fast travel")),
                MapCategoryPreset("rifts", "Rifts & Portals", "Exploration", listOf("rift", "portal", "secret")),
                MapCategoryPreset("bosses", "Bosses & Champions", "Combat", listOf("boss", "mini-boss", "champion")),
                MapCategoryPreset("merchants", "Merchants & Blacksmiths", "Services", listOf("merchant", "blacksmith", "trader", "vendor"))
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
                MapCategoryPreset("shells", "Shells", "Builds & Gear", listOf("shell", "shells")),
                MapCategoryPreset("weapons", "Weapons & Upgrades", "Builds & Gear", listOf("weapon", "anvil", "acid", "upgrade")),
                MapCategoryPreset("items", "Permanent Pickups", "Builds & Gear", listOf("pickup", "item", "etching", "tar", "glimpse")),
                MapCategoryPreset("bosses", "Bosses", "Combat", listOf("boss", "grisha", "mini-boss")),
                MapCategoryPreset("dungeons", "Dungeons & Sanctums", "Locations", listOf("dungeon", "sanctum", "temple", "crypt")),
                MapCategoryPreset("shrines", "Shrines & Checkpoints", "Locations", listOf("shrine", "checkpoint", "bonfire")),
                MapCategoryPreset("npcs", "NPCs & Merchants", "Services", listOf("npc", "merchant", "sester", "vlas"))
            )
        )
    )

    fun findById(id: String): GameMapEntry? = games.find { it.id == id }
}
