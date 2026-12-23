package com.cordless.mappoint.data.model

data class NativeMapPin(
    val id: String,
    val title: String,
    val categoryLabel: String,
    val region: String,
    val description: String,
    /** Normalized map coordinates (0f..1f) */
    val x: Float,
    val y: Float,
    /** Reference photo URLs (weapons, standout vehicles, collectibles, locations) */
    val mediaUrls: List<String> = emptyList(),
    /** Structured key-value details (e.g., Cost to Register, Sell Value, Security, Access, Tracker, Specs) */
    val specs: List<Pair<String, String>> = emptyList()
)

object NativeMapMarkers {
    fun markersFor(gameId: String, subRegionId: String? = null): List<NativeMapPin> {
        val game = CuratedGameCatalog.findById(gameId)
        if (game != null) {
            if (subRegionId != null && game.subRegions.isNotEmpty()) {
                val sr = game.subRegions.firstOrNull { it.id.equals(subRegionId, ignoreCase = true) }
                if (sr != null && sr.datasetKey.isNotBlank()) {
                    MapGenieDatasetLoader.load(sr.datasetKey)?.pins?.takeIf { it.isNotEmpty() }?.let { return it }
                }
            } else if (subRegionId == null && game.subRegions.isNotEmpty()) {
                val combined = game.subRegions.flatMap { sr ->
                    MapGenieDatasetLoader.load(sr.datasetKey)?.pins.orEmpty()
                }
                if (combined.isNotEmpty()) return combined
            } else if (game.datasetKey.isNotBlank()) {
                MapGenieDatasetLoader.load(game.datasetKey)?.pins?.takeIf { it.isNotEmpty() }?.let { return it }
            }
        }
        return when (gameId) {
            "gta-6" -> Gta6DatasetLoader.pins.ifEmpty { gta6Pins }
            "borderlands-3" -> when (subRegionId?.lowercase()) {
                "pandora" -> bl3PandoraPins
                "promethea" -> bl3PrometheaPins
                "athenas" -> bl3AthenasPins
                "eden-6" -> bl3Eden6Pins
                "nekrotafeyo" -> bl3NekrotafeyoPins
                else -> bl3PandoraPins + bl3PrometheaPins + bl3AthenasPins + bl3Eden6Pins + bl3NekrotafeyoPins
            }
            "sunset-overdrive" -> sunsetOverdrivePins
            "minecraft-dungeons-2" -> mcd2Pins
            "mortal-shell-2" -> mortalShell2Pins
            "skull-and-bones" -> skullAndBonesPins
            "gotham-knights" -> gothamKnightsPins
            "dying-light" -> dyingLight1Pins
            "dying-light-2" -> dyingLight2Pins
            "sons-of-the-forest" -> sonsOfTheForestPins
            else -> emptyList()
        }
    }

    // Coordinates calibrated directly to the genuine 4x4 z=11 MapGenie Leonida map (map_preview_gta6.jpg)
    private val gta6Pins = listOf(
        // Robberies: Banks & Big Banks
        NativeMapPin("g-bank-1", "Vice City Central Big Bank", "Big Bank", "Downtown Vice City", "Major downtown financial tower vault on Vice Blvd.", 0.67f, 0.51f),
        NativeMapPin("g-bank-2", "Vice Beach Ocean Big Bank", "Big Bank", "Vice Beach", "Beachfront high-security vault tower.", 0.82f, 0.52f),
        NativeMapPin("g-bank-3", "Downtown Corner Bank", "Bank", "Downtown Vice City", "Mid-tier branch near the elevated highway.", 0.64f, 0.57f),
        NativeMapPin("g-bank-4", "Port Gellhorn Credit Bank", "Bank", "Port Gellhorn", "West coast branch along the harbor strip.", 0.31f, 0.53f),
        NativeMapPin("g-bank-5", "Ambrosia Industrial Bank", "Bank", "Ambrosia", "Branch south of Lake Leonida.", 0.56f, 0.32f),
        NativeMapPin("g-bank-6", "Leonida Keys Savings Bank", "Bank", "Leonida Keys", "Island branch right off the Keys causeway.", 0.60f, 0.89f),
        NativeMapPin("g-payday-1", "Port Gellhorn Payday Loans", "Payday Loans", "Port Gellhorn", "Quick-cash storefront near the pawn strip.", 0.29f, 0.49f),
        NativeMapPin("g-jewel-hi-1", "Vangelico Vice Flagship", "High-End Jewelry Store", "Vice Beach", "Luxury jewelry showroom on Ocean Drive.", 0.83f, 0.55f),
        NativeMapPin("g-jewel-lo-1", "Little Cuba Jewelry Exchange", "Low-End Jewelry Store", "Vice City West", "Corner storefront with glass display cases.", 0.61f, 0.52f),
        NativeMapPin("g-pawn-1", "Gellhorn Pawn & Loans", "Pawn Shop", "Port Gellhorn", "Pawn shop across from the industrial docks.", 0.33f, 0.56f),
        NativeMapPin("g-atm-1", "Vice Beach Boardwalk ATM", "ATM", "Vice Beach", "Outside the beachfront strip arcade.", 0.84f, 0.49f),
        NativeMapPin("g-atm-tow-1", "Convenience Store Towable ATM", "ATM (Towable)", "Ambrosia", "Exterior freestanding ATM pullable with a truck.", 0.59f, 0.38f),
        NativeMapPin("g-conv-1", "24/7 Vice Causeway Market", "Convenience Store", "Vice City North", "Open 24 hours along the bay bridge.", 0.72f, 0.45f),
        NativeMapPin("g-safe-1", "Motel Manager's Wall Safe", "Safe", "Port Gellhorn", "Back office safe behind the reception desk.", 0.30f, 0.33f),
        // Points of Interest
        NativeMapPin("g-ammu-1", "Vice City Ammu-Nation", "Ammu-Nation", "Downtown Vice City", "Full rifle, SMG, body armor, and shooting range.", 0.66f, 0.55f),
        NativeMapPin("g-ammu-2", "Port Gellhorn Ammu-Nation", "Ammu-Nation", "Port Gellhorn", "West coast gun shop and ammo depot.", 0.32f, 0.31f),
        NativeMapPin("g-gym-1", "Vice Beach Muscle Gym", "Gym", "Vice Beach", "Open-air beachfront weight training gym.", 0.83f, 0.58f),
        NativeMapPin("g-club-1", "Club Malibu Neon", "Club", "Vice Beach", "Iconic Vice Beach nightclub with VIP deck.", 0.82f, 0.47f),
        // Vehicles & Standout Vehicles (Gold Cars)
        NativeMapPin("g-car-1", "Gold Cheetah Classic", "Standout Vehicles", "Vice Beach", "Standout supercar parked behind the hotel valet.", 0.83f, 0.51f),
        NativeMapPin("g-car-2", "Custom Vice Banshee", "Standout Vehicles", "Starfish Island", "Spawns in the circular driveway on Starfish Island.", 0.77f, 0.50f),
        NativeMapPin("g-car-3", "Swamp Runner 4x4", "Standout Vehicles", "Grassrivers", "Parked beside the airboat launch in the marsh.", 0.49f, 0.76f),
        NativeMapPin("g-car-4", "Ambrosia Drag Muscle", "Standout Vehicles", "Ambrosia", "Custom muscle build near the refinery yard.", 0.65f, 0.36f),
        NativeMapPin("g-rare-1", "Rare Prototype Coupe", "Rare Vehicle", "Vice Harbor", "Spawns along the container terminal pier.", 0.65f, 0.66f),
        NativeMapPin("g-randy-1", "Randy Custom Lowrider", "Randy Vehicle", "Vice City South", "Spawns after dusk outside the hydraulics garage.", 0.61f, 0.64f),
        NativeMapPin("g-moses-1", "Moses Armored Muscle", "Moses Vehicle", "Port Gellhorn", "Inside the fenced salvage lot.", 0.27f, 0.25f),
        NativeMapPin("g-wyman-1", "Wyman's Untowable Flatbed", "Wyman's Untowables", "Mount Kalaga", "Parked beside the northern highway weigh station.", 0.49f, 0.16f),
        NativeMapPin("g-spray-1", "Vice Pay 'N' Spray", "Pay 'N' Spray", "Downtown Vice City", "Instant heat-clearing paint & bodywork bay.", 0.68f, 0.59f),
        NativeMapPin("g-mod-1", "Leonida Customs Mod Shop", "Mod Shop", "Vice City North", "Full engine tuning, turbo, and liveries.", 0.70f, 0.43f),
        NativeMapPin("g-gas-1", "Grassrivers Highway Fuel", "Gas Station", "Grassrivers", "Roadside gas station along the east-west interstate.", 0.46f, 0.50f),
        NativeMapPin("g-elec-1", "Downtown Fast Charger", "Electric Charger", "Downtown Vice City", "Supercharger bank beside the plaza.", 0.65f, 0.48f),
        NativeMapPin("g-bus-1", "Vice Terminal Bus Stop", "Bus Stop", "Downtown Vice City", "Central transit hub stop.", 0.63f, 0.53f),
        NativeMapPin("g-gar-1", "Vice Harbor 6-Car Garage", "Purchasable Garage", "Vice City South", "Buyable storage garage near the docks.", 0.60f, 0.74f),
        // Food & Drink
        NativeMapPin("g-bar-1", "Keys Tiki Pier Bar", "Bar", "Leonida Keys", "Waterfront tiki bar overlooking the reef.", 0.63f, 0.85f),
        NativeMapPin("g-food-1", "Burger Shot Vice", "Fast Food", "Vice City West", "24-hour drive-thru burger joint.", 0.58f, 0.49f),
        NativeMapPin("g-cafe-1", "Little Cuba Cafecito", "Cafes & Takeout", "Vice City Central", "Street window espresso & Cuban sandwiches.", 0.66f, 0.62f),
        // Collections: Collectible Cards (Gold), Unique Weapon Variants (Gold), Flamingos, Treasures
        NativeMapPin("g-card-1", "Vice City Flamingos Card #01", "Collectible Cards", "Vice Beach", "Under the lifeguard tower stairs on the sand.", 0.85f, 0.54f),
        NativeMapPin("g-card-2", "Vice City Narcos Card #07", "Collectible Cards", "Starfish Island", "Marble patio table beside the infinity pool.", 0.75f, 0.53f),
        NativeMapPin("g-card-3", "Los Santos Corkers Card #14", "Collectible Cards", "Port Gellhorn", "Inside the open shipping container on Pier 4.", 0.28f, 0.52f),
        NativeMapPin("g-card-4", "Jack of Hearts Card #22", "Collectible Cards", "Leonida Keys", "Behind the marina bait shop counter.", 0.57f, 0.92f),
        NativeMapPin("g-card-5", "Nine1Nine Card #31", "Collectible Cards", "Mount Kalaga", "On the wooden scenic overlook bench.", 0.51f, 0.11f),
        NativeMapPin("g-weap-1", "Gold-Plated Vice SMG", "Unique Weapon Variant", "Vice Beach", "Locked briefcase inside the pastel motel Room 204.", 0.81f, 0.43f),
        NativeMapPin("g-weap-2", "Swamp Sawed-Off Shotgun", "Unique Weapon Variant", "Grassrivers", "Hidden beneath the sunken wooden airboat dock.", 0.44f, 0.66f),
        NativeMapPin("g-weap-3", "Key Lento Tactical Carbine", "Unique Weapon Variant", "Key Lento", "Inside the abandoned naval hangar crate.", 0.30f, 0.94f),
        NativeMapPin("g-flam-1", "Cocaine Flamingo #03", "Cocaine Flamingo", "Vice Keys", "Perched on the outer sandbar jetty.", 0.82f, 0.63f),
        NativeMapPin("g-meteor-1", "Leonida Basin Meteorite", "Meteorite", "Lake Leonida", "Embedded along the northern lakeshore.", 0.61f, 0.24f),
        NativeMapPin("g-book-1", "Beachfront Book Swap", "Book Swap", "Vice Beach", "Painted wooden box beside the palm promenade.", 0.77f, 0.36f),
        NativeMapPin("g-music-1", "Vice Synthwave Playlist", "Unique Playlist", "Vice City East", "Inside the beachfront recording studio.", 0.78f, 0.58f),
        NativeMapPin("g-mural-1", "1010 Wynwood Mural", "1010 Mural", "Vice City North", "Full brick alley mural facing north.", 0.69f, 0.46f),
        NativeMapPin("g-treas-1", "Kenton's Sunken Chest", "Kenton's Treasure", "Leonida Keys", "Dive along the coral drop-off near Key Lento.", 0.42f, 0.94f),
        // Activities: Stunts & Sports
        NativeMapPin("g-jump-1", "Vice Bay Causeway Stunt Jump", "Stunt Jump", "Vice Bay", "Hit the raised drawbridge ramp heading east.", 0.73f, 0.49f),
        NativeMapPin("g-jump-2", "Vice Airport Hangar Roof Jump", "Stunt Jump", "Vice International", "Use the baggage ramp to clear the runway hangar.", 0.56f, 0.59f),
        NativeMapPin("g-jump-3", "Gellhorn Canal Overpass Jump", "Stunt Jump", "Port Gellhorn", "Broken concrete highway ramp over the bay.", 0.34f, 0.46f),
        NativeMapPin("g-base-1", "Mount Kalaga Peak Base Jump", "Base Jump", "Mount Kalaga", "Parachute launch cliff overlooking northern Leonida.", 0.47f, 0.19f),
        NativeMapPin("g-knife-1", "Downtown Twin Towers Knife Flight", "Knife Flight", "Downtown Vice City", "Fly sideways between the two glass skyscrapers.", 0.68f, 0.50f),
        NativeMapPin("g-bridge-1", "Keys Long Span Under the Bridge", "Under the Bridge", "Leonida Keys", "Fly beneath the central concrete arch.", 0.59f, 0.82f),
        NativeMapPin("g-range-1", "Vice Tactical Shooting Range", "Shooting Range", "Downtown Vice City", "Timed target challenges for weapon perks.", 0.64f, 0.60f),
        NativeMapPin("g-arcade-1", "Neon Wave Retro Arcade", "Arcade Machine", "Vice Beach", "Playable classic cabinets on the boardwalk.", 0.83f, 0.50f),
        NativeMapPin("g-golf-1", "Leaf Links Golf Course", "Golf Course", "Vice Bay", "9-hole island championship golf club.", 0.76f, 0.40f)
    )

    private val bl3PandoraPins = listOf(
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

    private val bl3PrometheaPins = listOf(
        NativeMapPin("bl3-pr-1", "Meridian Metroplex Typhon Log #1", "Typhon Logs", "Meridian Metroplex", "On the elevated catwalk overlooking the Maliwan blockade.", 0.32f, 0.42f),
        NativeMapPin("bl3-pr-2", "Lectra City Typhon Log #2", "Typhon Logs", "Lectra City", "Down the neon alley behind Moxxi's subway entrance.", 0.58f, 0.31f),
        NativeMapPin("bl3-pr-3", "Metroplex Typhon Dead Drop", "Typhon Dead Drops", "Meridian Metroplex", "Hidden in the maintenance tunnel under the monorail.", 0.46f, 0.52f),
        NativeMapPin("bl3-pr-4", "Atlas HQ Executive Red Chest", "Red Chests", "Atlas HQ", "Behind Rhys's office mezzanine after clearing Maliwan troops.", 0.70f, 0.44f),
        NativeMapPin("bl3-pr-5", "Meridian Crimson Radio", "Crimson Radio", "Meridian Outskirts", "Jump from the billboard scaffolding onto the comms tower.", 0.28f, 0.62f),
        NativeMapPin("bl3-pr-6", "Dead Claptrap — Subway", "Dead Claptraps", "Lectra City", "Lying beside the electrified railcar in the metro tunnel.", 0.52f, 0.66f),
        NativeMapPin("bl3-pr-7", "Eridian Writing — Skywell", "Eridian Writings", "Skywell-27", "Low-gravity alcove near the thruster exhaust shaft.", 0.74f, 0.28f),
        NativeMapPin("bl3-pr-8", "Gigamind Boss Arena", "Bosses", "Meridian Metroplex", "Drops the Smart-Gun XXL legendary SMG.", 0.41f, 0.34f),
        NativeMapPin("bl3-pr-9", "Katagawa Ball Arena", "Bosses", "Skywell-27", "Drops the Brainstormer legendary shotgun.", 0.68f, 0.65f),
        NativeMapPin("bl3-pr-10", "Meridian Metroplex Fast Travel", "Fast Travel", "Meridian Metroplex", "Central Atlas transit hub and Catch-A-Ride bay.", 0.48f, 0.45f)
    )

    private val bl3AthenasPins = listOf(
        NativeMapPin("bl3-at-1", "Stormhaven Typhon Log #1", "Typhon Logs", "Stormhaven Square", "On the stone balcony overlooking the misty ravine.", 0.34f, 0.58f),
        NativeMapPin("bl3-at-2", "Courtyard Typhon Log #2", "Typhon Logs", "Monastery Courtyard", "Tucked behind the bell tower archway.", 0.56f, 0.44f),
        NativeMapPin("bl3-at-3", "Athenas Typhon Dead Drop", "Typhon Dead Drops", "Anchorhold", "Inside the flooded cellar beneath the brewery.", 0.64f, 0.56f),
        NativeMapPin("bl3-at-4", "Private Beans' Red Chest", "Red Chests", "Anchorhold", "Reward vault in the graveyard mausoleum.", 0.47f, 0.34f),
        NativeMapPin("bl3-at-5", "Chupacabratch Legendary Hunt", "Legendary Hunts", "Courtyard", "Hammerlock's ratch boss inside the ruined garden.", 0.42f, 0.48f),
        NativeMapPin("bl3-at-6", "Dead Claptrap — Cliffside", "Dead Claptraps", "Stormhaven Square", "Resting on the broken stone bridge near the waterfall.", 0.28f, 0.41f),
        NativeMapPin("bl3-at-7", "Captain Traunt Boss Arena", "Bosses", "The Anchorhold", "Final monastery courtyard — drops Kaoson on Mayhem 6+.", 0.72f, 0.36f),
        NativeMapPin("bl3-at-8", "Athenas Landing Fast Travel", "Fast Travel", "Stormhaven Square", "Drop-pod landing pad at the base of the monastery.", 0.25f, 0.68f)
    )

    private val bl3Eden6Pins = listOf(
        NativeMapPin("bl3-ed-1", "Floodmoor Basin Typhon Log #1", "Typhon Logs", "Floodmoor Basin", "On the mossy stump beside Reliance's wooden boardwalk.", 0.36f, 0.52f),
        NativeMapPin("bl3-ed-2", "Jakobs Estate Typhon Log #2", "Typhon Logs", "Jakobs Estate", "Behind the hedge maze fountain near the theater.", 0.66f, 0.36f),
        NativeMapPin("bl3-ed-3", "Ambermire Typhon Dead Drop", "Typhon Dead Drops", "Ambermire", "Inside the sunken barge hull past the jabber camp.", 0.52f, 0.66f),
        NativeMapPin("bl3-ed-4", "Family Jewel Red Chest", "Red Chests", "Voracious Canopy", "Hidden behind the crashed starship's cargo bulkhead.", 0.44f, 0.32f),
        NativeMapPin("bl3-ed-5", "Floodmoor Crimson Radio", "Crimson Radio", "Floodmoor Basin", "Climb the crane above the lumber mill.", 0.58f, 0.48f),
        NativeMapPin("bl3-ed-6", "Dead Claptrap — Bayou", "Dead Claptraps", "Ambermire", "Half-submerged under the giant cypress roots.", 0.31f, 0.64f),
        NativeMapPin("bl3-ed-7", "Eridian Writing — Anvil", "Eridian Writings", "The Anvil", "Inside the upper prison cellblock alcove.", 0.72f, 0.58f),
        NativeMapPin("bl3-ed-8", "Jabbermogwai Legendary Hunt", "Legendary Hunts", "Voracious Canopy", "Swamp waterfall grotto — duplicates when hit with Cryo.", 0.38f, 0.38f),
        NativeMapPin("bl3-ed-9", "Graveward Vault Boss", "Bosses", "The Floating Tomb", "Massive Vault Monster — prime legendary farm.", 0.74f, 0.42f),
        NativeMapPin("bl3-ed-10", "Reliance Fast Travel", "Fast Travel", "Floodmoor Basin", "Clay's timber town headquarters.", 0.46f, 0.50f)
    )

    private val bl3NekrotafeyoPins = listOf(
        NativeMapPin("bl3-nk-1", "Desolation's Edge Typhon Log #1", "Typhon Logs", "Desolation's Edge", "On the glowing sandstone ridge overlooking the canyon.", 0.35f, 0.48f),
        NativeMapPin("bl3-nk-2", "Tazendeer Ruins Typhon Log #2", "Typhon Logs", "Tazendeer Ruins", "Inside the overgrown Eridian amphitheater.", 0.62f, 0.36f),
        NativeMapPin("bl3-nk-3", "Nekrotafeyo Typhon Dead Drop", "Typhon Dead Drops", "Desolation's Edge", "Tucked inside the crystalline cave behind the waterfall.", 0.49f, 0.56f),
        NativeMapPin("bl3-nk-4", "Pyre of Stars Red Chest", "Red Chests", "The Pyre of Stars", "Behind the rotating Eridian obelisk gate.", 0.72f, 0.46f),
        NativeMapPin("bl3-nk-5", "Desolation Crimson Radio", "Crimson Radio", "Desolation's Edge", "Atop the Maliwan forward relay spire.", 0.42f, 0.33f),
        NativeMapPin("bl3-nk-6", "Dead Claptrap — Ruins", "Dead Claptraps", "Tazendeer Ruins", "Wedged between two fallen Eridian columns.", 0.57f, 0.64f),
        NativeMapPin("bl3-nk-7", "Eridian Slab — First Vault", "Eridian Writings", "The Pyre of Stars", "Final Eridian lore inscription near the Vault pedestal.", 0.68f, 0.60f),
        NativeMapPin("bl3-nk-8", "General Traunt Boss Arena", "Bosses", "Desolation's Edge", "Maliwan base commander — drops Recursion shotgun.", 0.30f, 0.62f),
        NativeMapPin("bl3-nk-9", "Typhon's Camp Fast Travel", "Fast Travel", "Desolation's Edge", "Typhon DeLeon's base camp and Drop Pod.", 0.46f, 0.44f)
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

    private val skullAndBonesPins = listOf(
        NativeMapPin("sb-1", "Sainte-Anne Pirate Den", "Pirate Dens & Outposts", "Red Isle", "Primary pirate hub with Blacksmith, Carpenter, and Helm Empire office.", 0.44f, 0.56f),
        NativeMapPin("sb-2", "Telok Penjarah Den", "Pirate Dens & Outposts", "East Indies", "Eastern pirate sanctuary and high-tier blueprint vendors.", 0.78f, 0.42f),
        NativeMapPin("sb-3", "Fort Premie", "Forts & Settlements", "Red Isle", "Heavily fortified Compagnie Royale stronghold — high plunder yield.", 0.36f, 0.63f),
        NativeMapPin("sb-4", "Guérande Manufactory", "Manufactories", "Red Isle", "Produces Pieces of Eight once captured in Hostile Takeover.", 0.49f, 0.48f),
        NativeMapPin("sb-5", "Sunken Royal Galleon", "Shipwrecks & Treasures", "Coast of Africa", "Use a crowbar to pry open the captain's chest.", 0.25f, 0.45f),
        NativeMapPin("sb-6", "Kuharibu Sea Monster", "Sea Monsters & Bosses", "Open Seas", "Colossal sea beast hunting the deep reef trench.", 0.61f, 0.66f),
        NativeMapPin("sb-7", "Overseer's Helm Outpost", "Vendors & Helm", "East Indies", "Trade sugar cane and poppy contraband for gold.", 0.71f, 0.52f)
    )

    private val gothamKnightsPins = listOf(
        NativeMapPin("gk-1", "Belfry Clock Tower", "Fast Travel Points", "Downtown Gotham", "Main Knights headquarters and workbench.", 0.50f, 0.49f),
        NativeMapPin("gk-2", "Wayne Tower Batarang", "Batarangs", "Financial District", "Perched on the gargoyle spire facing south.", 0.56f, 0.44f),
        NativeMapPin("gk-3", "Elliot Center Batarang", "Batarangs", "New Gotham", "High ledge above the neon plaza sign.", 0.41f, 0.38f),
        NativeMapPin("gk-4", "Gotham Cathedral Landmark", "Landmarks", "Old Gotham", "Historic plaque beside the arched courtyard entrance.", 0.63f, 0.58f),
        NativeMapPin("gk-5", "Bowery Alley Street Art", "Street Art", "The Bowery", "Large mural painted under the elevated rail overpass.", 0.34f, 0.55f),
        NativeMapPin("gk-6", "Court of Owls Page #04", "Historia Strigidae", "Tricorner Island", "Hidden owl emblem carved behind the stone seawall.", 0.52f, 0.72f),
        NativeMapPin("gk-7", "Batman Supply Cache #02", "Batman Caches", "North Gotham", "Timed rooftop grapple run to unlock Bruce's cache.", 0.46f, 0.27f)
    )

    private val dyingLight1Pins = listOf(
        NativeMapPin("dl1-1", "The Tower Safe Zone", "Safe Zones", "The Slums", "Main runner HQ with Quartermaster, stash, and shops.", 0.52f, 0.46f),
        NativeMapPin("dl1-2", "Infamy Bridge Safe Zone", "Safe Zones", "The Slums", "High-altitude safe zone atop the broken suspension tower.", 0.79f, 0.38f),
        NativeMapPin("dl1-3", "Stuffed Turtle Quarantine", "Quarantine Zones", "The Slums", "Fastest Relief Package farming zone in Harran.", 0.41f, 0.58f),
        NativeMapPin("dl1-4", "EXPcalibur Blueprint", "Blueprints", "Southeast Coast", "Pull the sword from the zombie on the tiny coastal rock island.", 0.83f, 0.73f),
        NativeMapPin("dl1-5", "Korek Machete Blueprint", "Blueprints", "North Slums", "Hidden blue toolbox on the apartment rooftop — kick 75 times.", 0.47f, 0.31f),
        NativeMapPin("dl1-6", "Golden Zombie Statue #11", "Zombie Statues", "Old Town", "On the fountain rim inside the central square.", 0.62f, 0.52f),
        NativeMapPin("dl1-7", "Radio Tower Flag #03", "Flags", "The Slums", "Climb the antenna mast for the collectible flag.", 0.32f, 0.42f),
        NativeMapPin("dl1-8", "Battle Journal #06", "Notes & Voice Mails", "Slums Rail Yard", "Inside the derailed passenger train car.", 0.37f, 0.66f)
    )

    private val dyingLight2Pins = listOf(
        NativeMapPin("dl2-1", "GRE Inhibitor Crate #04", "Inhibitors", "Trinity · Old Villedor", "Locked inside the GRE quarantine container — use GRE Key.", 0.39f, 0.44f),
        NativeMapPin("dl2-2", "Central Loop Inhibitor #19", "Inhibitors", "Downtown", "High rooftop military supply drop.", 0.64f, 0.53f),
        NativeMapPin("dl2-3", "Alder Windmill", "Windmills & Safe Zones", "Horseshoe", "Climb the rotating blades to unlock the safe zone.", 0.45f, 0.36f),
        NativeMapPin("dl2-4", "VNC Tower Metro Station", "Metro Stations", "Downtown", "Fast travel hub right beneath the tallest skyscraper.", 0.61f, 0.49f),
        NativeMapPin("dl2-5", "GRE Anomaly C-A-01", "GRE Anomalies & Labs", "Quarry End", "Defeat the Revenant at night to loot the GRE container.", 0.33f, 0.59f),
        NativeMapPin("dl2-6", "Sunken Military Airdrop", "Military Airdrops", "Newfound Lost Lands", "High-level artifact weapon chest in the flooded district.", 0.74f, 0.71f),
        NativeMapPin("dl2-7", "Bazaar Memento Tape", "Mementos & Tapes", "Trinity", "Resting on the craftsman's table inside the church.", 0.48f, 0.52f)
    )

    private val sonsOfTheForestPins = listOf(
        NativeMapPin("sotf-1", "Rebreather Beach Cave", "Caves", "North Coast", "Coastal cave containing the Rebreather and Stun Gun.", 0.46f, 0.24f),
        NativeMapPin("sotf-2", "Rope Gun Cave", "Caves", "West Forest", "Essential cave for the Zipline Rope Gun and Cross.", 0.31f, 0.48f),
        NativeMapPin("sotf-3", "Shovel Cave", "Caves", "Central Mountain", "Requires Rebreather & Rope Gun; contains the Shovel.", 0.48f, 0.55f),
        NativeMapPin("sotf-4", "Maintenance Bunker A", "Bunkers & Hatches", "Northwest Woods", "Dig open hatch to get the Maintenance Keycard and Fire Axe.", 0.36f, 0.36f),
        NativeMapPin("sotf-5", "Residential Bunker (Katana)", "Weapons & Tools", "East Foothills", "Home to the Katana, Golden Armor, and Putter.", 0.73f, 0.58f),
        NativeMapPin("sotf-6", "VIP Keycard — Food Bunker", "Keycards & GPS", "West River", "Inside the security room past the hydroponic bays.", 0.27f, 0.41f),
        NativeMapPin("sotf-7", "3D Printer Bunker", "3D Printers", "West Foothills", "Craft Tech Mesh, Flask, Sled, and Arrows using resin.", 0.34f, 0.52f),
        NativeMapPin("sotf-8", "Crash Site Camp", "Abandoned Camps & Villages", "West Beach", "Starting helicopter crash supplies and GPS tracker.", 0.24f, 0.57f)
    )
}
