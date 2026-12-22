package com.cordless.mappoint.data.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.cordless.mappoint.R
import kotlinx.serialization.Serializable

data class MapSubRegion(
    val name: String,
    val url: String
)

data class MapCategoryPreset(
    val id: String,
    val label: String,
    val group: String,
    val iconKey: String,
    val color: Color,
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
    val subRegions: List<MapSubRegion> = emptyList(),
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
    val foundMarkers: List<String> = emptyList(),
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
    val games: List<GameMapEntry> = listOf(
        GameMapEntry(
            id = "gta-6",
            title = "Grand Theft Auto VI",
            subtitle = "State of Leonida · Complete Interactive Atlas",
            regionName = "Leonida & Vice City",
            studio = "Rockstar Games",
            releaseYear = "2026",
            mapGenieUrl = "https://mapgenie.io/grand-theft-auto-6/maps/leonida",
            mapGenieSlug = "grand-theft-auto-6",
            accentColor = Color(0xFFE2B44D),
            keyArtRes = R.drawable.art_gta6,
            logoRes = R.drawable.logo_gta6,
            mapPreviewRes = R.drawable.map_preview_gta6,
            categories = listOf(
                // Collectibles
                MapCategoryPreset("collectible-cards", "Collectible Cards", "Collectibles", "card", Color(0xFFFACC15), listOf("collectible card", "card", "cards")),
                MapCategoryPreset("flamingos", "Cocaine Flamingos", "Collectibles", "flamingo", Color(0xFFF472B6), listOf("flamingo", "cocaine flamingo")),
                MapCategoryPreset("murals", "1010 Murals", "Collectibles", "mural", Color(0xFFC084FC), listOf("mural", "1010")),
                MapCategoryPreset("book-swaps", "Book Swaps", "Collectibles", "book", Color(0xFFE2E8F0), listOf("book swap", "book")),
                MapCategoryPreset("playlists", "Unique Playlists", "Collectibles", "music", Color(0xFF38BDF8), listOf("playlist", "music")),
                MapCategoryPreset("stunt-jumps", "Stunt Jumps", "Collectibles", "ramp", Color(0xFFF1F5F9), listOf("stunt", "jump", "ramp")),
                // Vehicles
                MapCategoryPreset("standout-vehicles", "Standout Vehicles", "Vehicles", "carGold", Color(0xFFF5C42F), listOf("standout", "unique vehicle", "special car")),
                MapCategoryPreset("randy-vehicles", "Randy Vehicles", "Vehicles", "carGold", Color(0xFFFB923C), listOf("randy")),
                MapCategoryPreset("moses-vehicles", "Moses Vehicles", "Vehicles", "carGold", Color(0xFF60A5FA), listOf("moses")),
                MapCategoryPreset("wyman-untowables", "Wyman's Untowables", "Vehicles", "carGold", Color(0xFFE2E8F0), listOf("wyman", "untowable")),
                MapCategoryPreset("mod-shops", "Mod Shops & Garages", "Vehicles", "garage", Color(0xFF2DD4BF), listOf("mod shop", "garage", "customs")),
                // Weapons
                MapCategoryPreset("unique-weapons", "Unique Weapon Variants", "Weapons", "weapon", Color(0xFFF5C42F), listOf("unique weapon", "weapon variant", "weapon")),
                MapCategoryPreset("ammunation", "Ammu-Nations", "Weapons", "gun", Color(0xFFF87171), listOf("ammu-nation", "ammunation", "gun store")),
                // Robberies & Financial
                MapCategoryPreset("banks", "Banks", "Robberies & Financial", "bank", Color(0xFF4ADE80), listOf("bank", "banks", "vault")),
                MapCategoryPreset("atms", "ATMs", "Robberies & Financial", "atm", Color(0xFF34D399), listOf("atm", "cash machine")),
                MapCategoryPreset("jewelry", "Jewelry Stores", "Robberies & Financial", "jewelry", Color(0xFFF472B6), listOf("jewelry", "jewellery")),
                MapCategoryPreset("fences", "Fences & Pawn Shops", "Robberies & Financial", "shop", Color(0xFFFACC15), listOf("fence", "pawn", "payday")),
                // Locations & Activities
                MapCategoryPreset("safehouses", "Safehouses", "Locations & Activities", "safehouse", Color(0xFFE2E8F0), listOf("safehouse", "property", "hideout")),
                MapCategoryPreset("bars", "Bars & Clubs", "Locations & Activities", "bar", Color(0xFFE2E8F0), listOf("bar", "club", "nightclub")),
                MapCategoryPreset("diners", "Diners & Restaurants", "Locations & Activities", "diner", Color(0xFFF1F5F9), listOf("diner", "restaurant", "burger", "food")),
                MapCategoryPreset("gas-stations", "Gas Stations", "Locations & Activities", "gas", Color(0xFFE2E8F0), listOf("gas", "fuel")),
                MapCategoryPreset("random-events", "Random Events", "Locations & Activities", "event", Color(0xFFFACC15), listOf("random event", "event", "stranger", "activity"))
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
            keyArtRes = R.drawable.art_borderlands_3,
            logoRes = R.drawable.logo_borderlands_3,
            mapPreviewRes = R.drawable.map_preview_borderlands_3,
            subRegions = listOf(
                MapSubRegion("Pandora", "https://mapgenie.io/borderlands-3/maps/pandora"),
                MapSubRegion("Promethea", "https://mapgenie.io/borderlands-3/maps/promethea"),
                MapSubRegion("Athenas", "https://mapgenie.io/borderlands-3/maps/athenas"),
                MapSubRegion("Eden-6", "https://mapgenie.io/borderlands-3/maps/eden-6"),
                MapSubRegion("Nekrotafeyo", "https://mapgenie.io/borderlands-3/maps/nekrotafeyo")
            ),
            categories = listOf(
                MapCategoryPreset("typhon-logs", "Typhon Logs", "Collectibles", "vault", Color(0xFFF5C42F), listOf("typhon log", "typhon")),
                MapCategoryPreset("typhon-drops", "Typhon Dead Drops", "Collectibles", "chest", Color(0xFFFB923C), listOf("dead drop", "typhon dead")),
                MapCategoryPreset("eridian", "Eridian Writings", "Collectibles", "shrine", Color(0xFFA855F7), listOf("eridian", "writing", "slab")),
                MapCategoryPreset("echo-logs", "ECHO Logs", "Collectibles", "phone", Color(0xFF38BDF8), listOf("echo", "echo log")),
                MapCategoryPreset("crimson-radio", "Crimson Radio", "Crew Challenges", "radio", Color(0xFFEF4444), listOf("crimson radio", "radio")),
                MapCategoryPreset("claptraps", "Dead Claptraps", "Crew Challenges", "npc", Color(0xFFFACC15), listOf("claptrap", "dead claptrap")),
                MapCategoryPreset("hunts", "Legendary Hunts", "Crew Challenges", "boss", Color(0xFFF97316), listOf("legendary hunt", "hammerlock", "target")),
                MapCategoryPreset("hijack", "Hijack Targets", "Crew Challenges", "vehicle", Color(0xFF22D3EE), listOf("hijack", "ellie")),
                MapCategoryPreset("red-chests", "Red Chests", "Loot & Combat", "chest", Color(0xFFF43F5E), listOf("red chest", "chest")),
                MapCategoryPreset("bl3-bosses", "Bosses", "Loot & Combat", "boss", Color(0xFFDC2626), listOf("boss", "named enemy")),
                MapCategoryPreset("bl3-ft", "Fast Travel", "Loot & Combat", "fasttravel", Color(0xFF4ADE80), listOf("fast travel", "station"))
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
                MapCategoryPreset("toilet-paper", "Toilet Paper", "Collectibles", "collectible", Color(0xFFF8FAFC), listOf("toilet paper", "tp")),
                MapCategoryPreset("shoes", "Shoes", "Collectibles", "collectible", Color(0xFF38BDF8), listOf("shoe", "shoes")),
                MapCategoryPreset("cameras", "Security Cameras", "Collectibles", "camera", Color(0xFFF87171), listOf("camera", "security")),
                MapCategoryPreset("balloons", "Fizzie Balloons", "Collectibles", "landmark", Color(0xFFFF7A1A), listOf("balloon", "fizzie")),
                MapCategoryPreset("overcharge", "Overcharge Signs", "Collectibles", "activity", Color(0xFFFACC15), listOf("overcharge", "sign")),
                MapCategoryPreset("phones", "Smartphones", "Collectibles", "phone", Color(0xFFA78BFA), listOf("phone", "smartphone")),
                MapCategoryPreset("vats", "Chaos & Vats", "Activities & Bases", "activity", Color(0xFFFB923C), listOf("vat", "challenge", "chaos")),
                MapCategoryPreset("fast-travel", "Fast Travel", "Activities & Bases", "fasttravel", Color(0xFF4ADE80), listOf("fast travel", "base", "fort"))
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
                MapCategoryPreset("chests", "Chests & Loot", "Loot & Gear", "chest", Color(0xFFF2C14E), listOf("chest", "obsidian", "gold", "loot")),
                MapCategoryPreset("runes", "Runes & Artifacts", "Loot & Gear", "shrine", Color(0xFFA855F7), listOf("rune", "artifact", "relic", "scroll")),
                MapCategoryPreset("dungeons", "Dungeons & Trials", "Locations & Combat", "dungeon", Color(0xFF38BDF8), listOf("dungeon", "trial", "crypt", "cave")),
                MapCategoryPreset("rifts", "Rifts & Portals", "Locations & Combat", "vault", Color(0xFFC084FC), listOf("rift", "portal", "secret")),
                MapCategoryPreset("bosses", "Bosses", "Locations & Combat", "boss", Color(0xFFEF4444), listOf("boss", "mini-boss", "champion")),
                MapCategoryPreset("merchants", "Merchants", "Locations & Combat", "npc", Color(0xFF4ADE80), listOf("merchant", "blacksmith", "trader", "vendor")),
                MapCategoryPreset("waypoints", "Waypoints", "Locations & Combat", "fasttravel", Color(0xFF22D3EE), listOf("waypoint", "camp", "fast travel"))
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
                MapCategoryPreset("shells", "Shells", "Builds & Gear", "npc", Color(0xFFE2E8F0), listOf("shell", "shells")),
                MapCategoryPreset("weapons", "Weapons & Upgrades", "Builds & Gear", "gun", Color(0xFFF59E0B), listOf("weapon", "anvil", "acid", "upgrade")),
                MapCategoryPreset("items", "Permanent Pickups", "Builds & Gear", "collectible", Color(0xFF38BDF8), listOf("pickup", "item", "etching", "tar", "glimpse")),
                MapCategoryPreset("bosses", "Bosses", "Combat & World", "boss", Color(0xFFEF4444), listOf("boss", "grisha", "mini-boss")),
                MapCategoryPreset("dungeons", "Dungeons & Sanctums", "Combat & World", "dungeon", Color(0xFFA855F7), listOf("dungeon", "sanctum", "temple", "crypt")),
                MapCategoryPreset("shrines", "Shrines", "Combat & World", "shrine", Color(0xFFFB923C), listOf("shrine", "checkpoint", "bonfire")),
                MapCategoryPreset("npcs", "NPCs & Merchants", "Combat & World", "npc", Color(0xFF4ADE80), listOf("npc", "merchant", "sester", "vlas"))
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
            keyArtRes = R.drawable.art_skull_and_bones,
            logoRes = R.drawable.logo_skull_and_bones,
            mapPreviewRes = R.drawable.map_preview_skull_and_bones,
            categories = listOf(
                MapCategoryPreset("sb-dens", "Pirate Dens & Outposts", "Locations", "safehouse", Color(0xFF4ADE80), listOf("den", "outpost")),
                MapCategoryPreset("sb-forts", "Forts & Settlements", "Locations", "landmark", Color(0xFFF87171), listOf("fort", "settlement")),
                MapCategoryPreset("sb-manufactories", "Manufactories", "Empire & Trade", "bank", Color(0xFFFACC15), listOf("manufactory", "foundry")),
                MapCategoryPreset("sb-shipwrecks", "Shipwrecks & Treasures", "Loot & Plunder", "chest", Color(0xFFFB923C), listOf("shipwreck", "treasure")),
                MapCategoryPreset("sb-bosses", "Sea Monsters & Bosses", "Combat", "boss", Color(0xFFEF4444), listOf("monster", "boss", "ghost ship")),
                MapCategoryPreset("sb-merchants", "Vendors & Helm", "Empire & Trade", "shop", Color(0xFF38BDF8), listOf("vendor", "merchant", "helm"))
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
            keyArtRes = R.drawable.art_gotham_knights,
            logoRes = R.drawable.logo_gotham_knights,
            mapPreviewRes = R.drawable.map_preview_gotham_knights,
            categories = listOf(
                MapCategoryPreset("gk-batarangs", "Batarangs", "Collectibles", "collectible", Color(0xFFFACC15), listOf("batarang")),
                MapCategoryPreset("gk-landmarks", "Landmarks", "Collectibles", "landmark", Color(0xFF60A5FA), listOf("landmark", "historia")),
                MapCategoryPreset("gk-streetart", "Street Art", "Collectibles", "mural", Color(0xFFC084FC), listOf("street art", "mural")),
                MapCategoryPreset("gk-historia", "Historia Strigidae", "Collectibles", "book", Color(0xFFF472B6), listOf("historia", "strigidae")),
                MapCategoryPreset("gk-caches", "Batman Caches", "Gear & Missions", "chest", Color(0xFF4ADE80), listOf("cache", "batman")),
                MapCategoryPreset("gk-fasttravel", "Fast Travel Points", "Locations", "fasttravel", Color(0xFF38BDF8), listOf("fast travel", "belfry"))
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
            keyArtRes = R.drawable.art_dying_light,
            logoRes = R.drawable.logo_dying_light,
            mapPreviewRes = R.drawable.map_preview_dying_light,
            categories = listOf(
                MapCategoryPreset("dl1-safezones", "Safe Zones", "Locations", "safehouse", Color(0xFF4ADE80), listOf("safe zone", "tower")),
                MapCategoryPreset("dl1-quarantine", "Quarantine Zones", "Locations", "dungeon", Color(0xFFEF4444), listOf("quarantine")),
                MapCategoryPreset("dl1-blueprints", "Blueprints", "Gear & Loot", "card", Color(0xFF38BDF8), listOf("blueprint")),
                MapCategoryPreset("dl1-statues", "Zombie Statues", "Collectibles", "collectible", Color(0xFFFACC15), listOf("statue")),
                MapCategoryPreset("dl1-flags", "Flags", "Collectibles", "landmark", Color(0xFFFB923C), listOf("flag")),
                MapCategoryPreset("dl1-notes", "Notes & Voice Mails", "Collectibles", "book", Color(0xFFE2E8F0), listOf("note", "voicemail", "journal"))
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
            keyArtRes = R.drawable.art_dying_light_2,
            logoRes = R.drawable.logo_dying_light_2,
            mapPreviewRes = R.drawable.map_preview_dying_light_2,
            categories = listOf(
                MapCategoryPreset("dl2-inhibitors", "Inhibitors", "Upgrades", "shrine", Color(0xFF38BDF8), listOf("inhibitor")),
                MapCategoryPreset("dl2-windmills", "Windmills & Safe Zones", "Locations", "safehouse", Color(0xFF4ADE80), listOf("windmill", "safe zone")),
                MapCategoryPreset("dl2-metro", "Metro Stations", "Locations", "fasttravel", Color(0xFFFACC15), listOf("metro", "fast travel")),
                MapCategoryPreset("dl2-gre", "GRE Anomalies & Labs", "Combat", "boss", Color(0xFFEF4444), listOf("gre", "anomaly", "quarantine")),
                MapCategoryPreset("dl2-airdrops", "Military Airdrops", "Loot & Gear", "chest", Color(0xFFFB923C), listOf("airdrop", "military")),
                MapCategoryPreset("dl2-mementos", "Mementos & Tapes", "Collectibles", "book", Color(0xFFC084FC), listOf("memento", "tape", "graffiti"))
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
            keyArtRes = R.drawable.art_sons_of_the_forest,
            logoRes = R.drawable.logo_sons_of_the_forest,
            mapPreviewRes = R.drawable.map_preview_sons_of_the_forest,
            categories = listOf(
                MapCategoryPreset("sotf-caves", "Caves", "Locations", "dungeon", Color(0xFFFB923C), listOf("cave")),
                MapCategoryPreset("sotf-bunkers", "Bunkers & Hatches", "Locations", "safehouse", Color(0xFF60A5FA), listOf("bunker", "maintenance", "hatch")),
                MapCategoryPreset("sotf-weapons", "Weapons & Tools", "Equipment", "weapon", Color(0xFFF87171), listOf("weapon", "katana", "shotgun", "rebreather", "shovel")),
                MapCategoryPreset("sotf-keycards", "Keycards & GPS", "Key Items", "card", Color(0xFFFACC15), listOf("keycard", "gps", "locator")),
                MapCategoryPreset("sotf-camps", "Abandoned Camps & Villages", "Locations", "landmark", Color(0xFF4ADE80), listOf("camp", "village", "heli")),
                MapCategoryPreset("sotf-printers", "3D Printers", "Equipment", "chest", Color(0xFFC084FC), listOf("printer", "3d printer"))
            )
        )
    )

    fun findById(id: String): GameMapEntry? = games.find { it.id == id }
}
