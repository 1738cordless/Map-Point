package com.cordless.mappoint.data.model

data class NativeMapPin(
    val id: String,
    val title: String,
    val categoryLabel: String,
    val region: String,
    val description: String,
    /** Normalized map coordinates (0f..1f) */
    val x: Float,
    val y: Float
)

object NativeMapMarkers {
    fun markersFor(gameId: String): List<NativeMapPin> = when (gameId) {
        "gta-6" -> gta6Pins
        "borderlands-3" -> borderlands3Pins
        "sunset-overdrive" -> sunsetOverdrivePins
        "minecraft-dungeons-2" -> mcd2Pins
        "mortal-shell-2" -> mortalShell2Pins
        else -> emptyList()
    }

    private val gta6Pins = listOf(
        // Collectible Cards (Gold)
        NativeMapPin("g-card-1", "Collectible Card #01 — Vice Pier", "Collectible Cards", "Vice Beach", "Tucked under the lifeguard tower stairs along the boardwalk.", 0.80f, 0.52f),
        NativeMapPin("g-card-2", "Collectible Card #07 — Starfish Villa", "Collectible Cards", "Starfish Island", "Resting on the marble patio table beside the infinity pool.", 0.67f, 0.56f),
        NativeMapPin("g-card-3", "Collectible Card #14 — Gellhorn Docks", "Collectible Cards", "Port Gellhorn", "Inside the open rusted shipping container on Pier 4.", 0.28f, 0.61f),
        NativeMapPin("g-card-4", "Collectible Card #22 — Keys Marina", "Collectible Cards", "Leonida Keys", "Behind the bait shop counter near the fuel jetty.", 0.63f, 0.84f),
        NativeMapPin("g-card-5", "Collectible Card #31 — Kelly Overlook", "Collectible Cards", "Kelly County", "On the wooden picnic bench overlooking the highway.", 0.48f, 0.22f),
        // Standout & Special Vehicles (Gold Cars)
        NativeMapPin("g-car-1", "Gold Cheetah Classic", "Standout Vehicles", "Ocean Beach", "Parked behind the neon hotel valet lot.", 0.83f, 0.60f),
        NativeMapPin("g-car-2", "Custom Vice Banshee", "Standout Vehicles", "Downtown Vice City", "Spawns on the top deck of the central parking garage.", 0.71f, 0.47f),
        NativeMapPin("g-car-3", "Swamp Runner 4x4", "Standout Vehicles", "Grassrivers", "Hidden beside the airboat repair shed.", 0.41f, 0.44f),
        NativeMapPin("g-randy-1", "Randy Custom Lowrider", "Randy Vehicles", "Little Cuba", "Spawns after dusk outside the corner hydraulics shop.", 0.58f, 0.59f),
        NativeMapPin("g-moses-1", "Moses Armored Muscle", "Moses Vehicles", "Port Gellhorn", "Parked inside the fenced salvage yard.", 0.25f, 0.53f),
        NativeMapPin("g-wyman-1", "Wyman's Untowable Flatbed", "Wyman's Untowables", "Kelly County", "Beside the north interstate weigh station.", 0.51f, 0.27f),
        NativeMapPin("g-mod-1", "Leonida Customs Mod Shop", "Mod Shops & Garages", "Downtown Vice City", "Full performance tuning, armor, and custom respray.", 0.60f, 0.48f),
        // Weapons
        NativeMapPin("g-weap-1", "Gold-Plated Vice SMG", "Unique Weapon Variants", "Vice Beach Motel", "Locked briefcase in Room 204 overlooking the pool.", 0.78f, 0.44f),
        NativeMapPin("g-weap-2", "Swamp Sawed-Off Shotgun", "Unique Weapon Variants", "Grassrivers", "Stashed beneath the sunken wooden dock.", 0.37f, 0.49f),
        NativeMapPin("g-ammu-1", "Vice City Ammu-Nation", "Ammu-Nations", "Downtown Vice City", "Full rifle, SMG, tactical armor, and shooting range.", 0.69f, 0.53f),
        NativeMapPin("g-ammu-2", "Port Gellhorn Ammu-Nation", "Ammu-Nations", "Port Gellhorn", "Strip-mall gun store with heavy ammo stock.", 0.31f, 0.57f),
        // Banks & Financial
        NativeMapPin("g-bank-1", "Vice City Central Bank", "Banks", "Downtown Vice City", "Main financial tower vault on Ocean Blvd. Armored vans patrol nearby.", 0.64f, 0.51f),
        NativeMapPin("g-bank-2", "Port Gellhorn Credit Bank", "Banks", "Port Gellhorn", "Corner branch across from the pawn strip.", 0.33f, 0.66f),
        NativeMapPin("g-bank-3", "Leonida Keys Savings Bank", "Banks", "Leonida Keys", "Island branch right off the main causeway bridge.", 0.72f, 0.81f),
        NativeMapPin("g-bank-4", "Kelly County Regional Bank", "Banks", "Kelly County", "Small-town branch with an accessible rear alley exit.", 0.45f, 0.30f),
        NativeMapPin("g-atm-1", "Boardwalk Strip ATM", "ATMs", "Vice Beach", "Outside the 24/7 convenience market.", 0.77f, 0.57f),
        NativeMapPin("g-jewel-1", "Vangelico Vice Showroom", "Jewelry Stores", "Vice Beach", "High-value display cases on the main avenue.", 0.75f, 0.48f),
        NativeMapPin("g-fence-1", "Gellhorn Pawn & Fence", "Fences & Pawn Shops", "Port Gellhorn", "Sell stolen jewelry, watches, and rare loot.", 0.29f, 0.59f),
        // Stunt Jumps & Other Collectibles
        NativeMapPin("g-jump-1", "Causeway Drawbridge Jump", "Stunt Jumps", "Vice Bay", "Hit the raised drawbridge ramp at full speed heading east.", 0.55f, 0.45f),
        NativeMapPin("g-jump-2", "Airport Hangar Roof Jump", "Stunt Jumps", "Vice International", "Use the luggage ramp to clear the main hangar.", 0.52f, 0.69f),
        NativeMapPin("g-jump-3", "Gellhorn Overpass Jump", "Stunt Jumps", "Port Gellhorn", "Broken concrete ramp over the canal.", 0.36f, 0.62f),
        NativeMapPin("g-flam-1", "Cocaine Flamingo #03", "Cocaine Flamingos", "Vice Keys", "Perched on the sandbar dock at low tide.", 0.84f, 0.74f),
        NativeMapPin("g-mural-1", "1010 Street Mural", "1010 Murals", "Wynwood District", "Full alley wall facing north.", 0.62f, 0.41f),
        NativeMapPin("g-book-1", "Beachfront Book Swap", "Book Swaps", "Vice Beach", "Painted wooden box beside the palm promenade.", 0.81f, 0.40f),
        NativeMapPin("g-music-1", "Vice Synthwave Playlist", "Unique Playlists", "Starfish Island", "Inside the beachfront recording studio booth.", 0.63f, 0.56f),
        // Locations & Activities
        NativeMapPin("g-safe-1", "Vice Harbor Safehouse", "Safehouses", "Vice Harbor", "4-car garage, wardrobe, and private boat slip.", 0.68f, 0.39f),
        NativeMapPin("g-bar-1", "Club Malibu Neon", "Bars & Clubs", "Vice Beach", "Nightclub with VIP lounge and side contacts.", 0.79f, 0.65f),
        NativeMapPin("g-diner-1", "Hank's Waffles Diner", "Diners & Restaurants", "Port Gellhorn", "24-hour roadside diner.", 0.38f, 0.60f),
        NativeMapPin("g-gas-1", "Route 27 Gas Station", "Gas Stations", "Grassrivers", "Refuel and quick-repair stop.", 0.45f, 0.54f),
        NativeMapPin("g-ev-1", "Armored Cash Convoy", "Random Events", "North Causeway", "Dynamic highway ambush opportunity.", 0.52f, 0.35f)
    )

    private val borderlands3Pins = listOf(
        NativeMapPin("bl3-1", "The Droughts Typhon Log #1", "Typhon Logs", "The Droughts · Pandora", "Perched on the rocky ledge above the bandit camp.", 0.40f, 0.46f),
        NativeMapPin("bl3-2", "The Droughts Typhon Log #2", "Typhon Logs", "The Droughts · Pandora", "Inside the rusted skag den tunnel.", 0.54f, 0.34f),
        NativeMapPin("bl3-3", "Droughts Typhon Dead Drop", "Typhon Dead Drops", "The Droughts · Pandora", "Unlocks after finding all 3 Typhon Logs in the zone.", 0.49f, 0.41f),
        NativeMapPin("bl3-4", "Highway Red Chest", "Red Chests", "The Droughts · Pandora", "Climb the shipping containers behind Ellie's Garage.", 0.59f, 0.53f),
        NativeMapPin("bl3-5", "Crimson Radio Tower", "Crimson Radio", "Ascension Bluff", "Parkour up the antenna scaffolding to sabotage.", 0.68f, 0.43f),
        NativeMapPin("bl3-6", "Dead Claptrap — Scrapyard", "Dead Claptraps", "The Droughts · Pandora", "Wedged inside the crushed bus near the highway.", 0.33f, 0.51f),
        NativeMapPin("bl3-7", "Eridian Slab — Proving", "Eridian Writings", "Devil's Razor", "Requires the Eridian Analyzer from the main story.", 0.35f, 0.64f),
        NativeMapPin("bl3-8", "Mouthpiece Boss Arena", "Bosses", "Ascension Bluff", "Drops the Mind-Killer legendary shotgun.", 0.74f, 0.58f),
        NativeMapPin("bl3-9", "Lavender Crawly Hunt", "Legendary Hunts", "The Droughts · Pandora", "Sir Hammerlock's varkid legendary hunt.", 0.62f, 0.30f),
        NativeMapPin("bl3-10", "Ellie's Hijack Technical", "Hijack Targets", "Devil's Razor", "Steal the heavy-armor technical and return to Catch-A-Ride.", 0.44f, 0.68f),
        NativeMapPin("bl3-11", "Roland's Rest Fast Travel", "Fast Travel", "Devil's Razor", "Main Crimson Raiders hub station.", 0.53f, 0.65f)
    )

    private val sunsetOverdrivePins = listOf(
        NativeMapPin("so-1", "Fizzie Balloon #12", "Fizzie Balloons", "Little Tokyo", "Grind the neon rail and air-dash into the balloon.", 0.45f, 0.41f),
        NativeMapPin("so-2", "FizzCo Security Camera #7", "Security Cameras", "Downtown", "Mounted high above the monorail pillar.", 0.61f, 0.54f),
        NativeMapPin("so-3", "Toilet Paper Roll #04", "Toilet Paper", "Old Factory District", "Hanging from the power lines over the alley.", 0.33f, 0.57f),
        NativeMapPin("so-4", "Hanging Sneakers #09", "Shoes", "Harbor District", "Bounce off the awning onto the telephone wire.", 0.72f, 0.60f),
        NativeMapPin("so-5", "Overcharge Billboard Sign", "Overcharge Signs", "Downtown", "Smash the neon sign on the hotel rooftop.", 0.55f, 0.48f),
        NativeMapPin("so-6", "Lost Smartphone #15", "Smartphones", "Little Tokyo", "On the pagoda balcony next to the vending machine.", 0.48f, 0.32f),
        NativeMapPin("so-7", "Night Defense Chaos Vat", "Chaos & Vats", "Old Factory District", "Defend the Overcharge vat against OD waves.", 0.38f, 0.44f),
        NativeMapPin("so-8", "Brewery Fort Fast Travel", "Fast Travel", "Old Factory District", "Main safe zone and overdrive upgrade bench.", 0.52f, 0.35f)
    )

    private val mcd2Pins = listOf(
        NativeMapPin("mcd-1", "Obsidian Chest — Creeper Woods", "Chests & Loot", "Creeper Woods", "Behind the hidden mossy brick lever.", 0.51f, 0.45f),
        NativeMapPin("mcd-2", "Golden Loot Chest", "Chests & Loot", "Pumpkin Pastures", "Guarded by an enchanted pillager patrol.", 0.35f, 0.52f),
        NativeMapPin("mcd-3", "Ancient Rift Gate", "Rifts & Portals", "Soggy Swamp", "Spawns high-tier enchanted guardians.", 0.67f, 0.38f),
        NativeMapPin("mcd-4", "Crypt Trial Dungeon", "Dungeons & Trials", "Pumpkin Pastures", "Secret dungeon unlocked via rune switch.", 0.38f, 0.63f),
        NativeMapPin("mcd-5", "Ancient Rune Pedestal", "Runes & Artifacts", "Redstone Mines", "Collect the glowing rune for the church vault.", 0.60f, 0.62f),
        NativeMapPin("mcd-6", "Corrupted Cauldron Boss", "Bosses", "Soggy Swamp", "Drops unique swamp armor and glaive.", 0.72f, 0.51f),
        NativeMapPin("mcd-7", "Camp Blacksmith", "Merchants", "Overworld Camp", "Upgrades weapon power level between runs.", 0.47f, 0.57f),
        NativeMapPin("mcd-8", "Overworld Camp Waypoint", "Waypoints", "Overworld Camp", "Central hub fast travel beacon.", 0.43f, 0.49f)
    )

    private val mortalShell2Pins = listOf(
        NativeMapPin("ms-1", "Foundling Shell Alcove", "Shells", "Fallgrim Outskirts", "Crawl through the hollow log near the swamp.", 0.45f, 0.48f),
        NativeMapPin("ms-2", "Harros the Vassal Shell", "Shells", "Fallgrim Clearing", "Resting beside the stone archway.", 0.34f, 0.42f),
        NativeMapPin("ms-3", "Mechanical Spike Upgrade", "Weapons & Upgrades", "Fallgrim Tower", "Inside the chest guarded by the Grisha.", 0.59f, 0.45f),
        NativeMapPin("ms-4", "Grisha Boss Arena", "Bosses", "Fallgrim Tower", "Mini-boss guarding the weapon upgrade chest.", 0.62f, 0.41f),
        NativeMapPin("ms-5", "Sunken Sanctum Entrance", "Dungeons & Sanctums", "Crypt of Martyrs", "Contains Quenching Acid and gland boss.", 0.34f, 0.61f),
        NativeMapPin("ms-6", "Quenching Acid Pickup", "Permanent Pickups", "Abandoned Camp", "Increases weapon damage at the anvil.", 0.68f, 0.57f),
        NativeMapPin("ms-7", "Sester Genessa Shrine", "Shrines", "Fallgrim Tower", "Unlock shell abilities and restore health.", 0.51f, 0.55f),
        NativeMapPin("ms-8", "Vlas the Merchant", "NPCs & Merchants", "Fallgrim Tower", "Sells roasted rats, quenching acid, and tools.", 0.54f, 0.51f)
    )
}
