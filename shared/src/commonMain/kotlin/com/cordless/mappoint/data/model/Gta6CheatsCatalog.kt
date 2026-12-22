package com.cordless.mappoint.data.model

import androidx.compose.ui.graphics.Color

enum class CheatCategory(val title: String, val badge: String, val accent: Color) {
    COMBAT("Combat", "COMBAT", Color(0xFFF87171)),
    ENVIRONMENT("Environment", "WORLD", Color(0xFF38BDF8)),
    PLAYER("Player", "PLAYER", Color(0xFF4ADE80)),
    SCREEN_FILTER("Screen Filters", "FILTER", Color(0xFFC084FC)),
    VEHICLE("Vehicles", "VEHICLE", Color(0xFFF5C42F))
}

data class CheatEntry(
    val id: String,
    val name: String,
    val category: CheatCategory,
    val requirement: String,
    val password: List<String>
)

object Gta6CheatsCatalog {
    val allCheats: List<CheatEntry> = listOf(
        // Combat Cheats (11)
        CheatEntry("c-all-explosive", "All Explosive Weapons", CheatCategory.COMBAT, "Throw 100 Grenades", listOf("→", "↑", "←", "↑", "→", "↑", "←", "↑", "←")),
        CheatEntry("c-attack-force", "Attack Force", CheatCategory.COMBAT, "Complete the main story", listOf("↓", "↑", "←", "←", "→", "↓", "↓", "↑", "↓")),
        CheatEntry("c-exploding-balls", "Exploding Balls", CheatCategory.COMBAT, "Hit 20 enemies with explosive damage", listOf("↓", "↑", "←", "←", "→", "↓", "↓", "↑", "→")),
        CheatEntry("c-exploding-bottles", "Exploding Bottles", CheatCategory.COMBAT, "Throw 100 Molotov cocktails", listOf("↓", "↑", "←", "←", "→", "↓", "↓", "↑", "←")),
        CheatEntry("c-explosive-shotgun", "Explosive Shotgun", CheatCategory.COMBAT, "Hit 100 enemies with explosive damage", listOf("↓", "↑", "→", "↓", "←", "↓", "↑", "→", "↓", "←")),
        CheatEntry("c-hauners-hat", "Hauners H-AT", CheatCategory.COMBAT, "Blow up 100 vehicles", listOf("→", "↑", "←", "↑", "→", "↑", "←", "↑", "↑")),
        CheatEntry("c-incendiary", "Incendiary Ammo", CheatCategory.COMBAT, "Burn 100 enemies with fire damage", listOf("↓", "↑", "→", "↓", "←", "↓", "↑", "→", "↓", "↓")),
        CheatEntry("c-infinite-ammo", "Infinite Ammo", CheatCategory.COMBAT, "Win 25 silver-or-better shooting-range medals", listOf("↓", "↑", "→", "↓", "←", "←", "↑", "↓", "↓", "↓")),
        CheatEntry("c-max-ammo", "Max Ammo", CheatCategory.COMBAT, "Win 25 bronze-or-better shooting-range medals", listOf("↓", "↑", "→", "↓", "←", "←", "↑", "↑", "↓", "←")),
        CheatEntry("c-no-reload", "No Reload", CheatCategory.COMBAT, "Win 25 gold shooting-range medals", listOf("↓", "↑", "→", "↓", "←", "←", "↑", "↓", "↓", "↑")),
        CheatEntry("c-vehicle-force", "Vehicle Force", CheatCategory.COMBAT, "Kill 25 enemies with a vehicle", listOf("↓", "↑", "←", "←", "→", "↓", "←", "↑", "↓")),

        // Environment Cheats (3)
        CheatEntry("e-cycle-weather", "Cycle Weather", CheatCategory.ENVIRONMENT, "Finish the main story and uncover the full map", listOf("↓", "→", "↑", "↓", "→", "↑", "→")),
        CheatEntry("e-move-time", "Move Time Forward", CheatCategory.ENVIRONMENT, "Find 10 collectible watches", listOf("↓", "→", "↑", "↓", "→", "↑", "↑")),
        CheatEntry("e-pause-time", "Pause Time of Day", CheatCategory.ENVIRONMENT, "Find 20 collectible watches", listOf("↓", "→", "↑", "↓", "→", "↑", "←")),

        // Player Cheats (10)
        CheatEntry("p-cash-250k", "$250,000", CheatCategory.PLAYER, "Finish the main story", listOf("↑", "→", "↓", "←", "↑", "←", "↓", "→")),
        CheatEntry("p-body-armor", "Body Armor", CheatCategory.PLAYER, "Complete 100 workouts", listOf("↓", "↑", "←", "↑", "↑", "↑", "↑", "↑", "↓", "↓")),
        CheatEntry("p-drunk", "Drunk", CheatCategory.PLAYER, "Spend $2,500 on alcohol", listOf("↑", "←", "→", "↑", "↑", "←", "→", "↑", "←", "→")),
        CheatEntry("p-no-fall", "No Fall Damage", CheatCategory.PLAYER, "Survive 20 freefalls from at least 40 feet", listOf("↓", "↑", "↑", "↑", "↑", "↑", "↑", "↑", "↓")),
        CheatEntry("p-parachute", "Parachute", CheatCategory.PLAYER, "Complete 50 skydives or BASE jumps from 300 feet or higher", listOf("→", "↑", "←", "↑", "→", "↑", "←", "↑", "→")),
        CheatEntry("p-raise-heat", "Raise Heat Level", CheatCategory.PLAYER, "Lose a 3-star wanted level 25 times", listOf("←", "↓", "→", "↓", "↑", "↓", "↑")),
        CheatEntry("p-raise-wanted", "Raise Wanted Level", CheatCategory.PLAYER, "Lose a 3-star wanted level 50 times", listOf("←", "↓", "→", "↓", "↑", "→", "↑")),
        CheatEntry("p-repair-vehicle", "Repair Vehicle", CheatCategory.PLAYER, "Win 10 races at Gellhorn Raceway, Thrillbilly Mud Club, and Boone Speedway", listOf("↓", "↑", "→", "↓", "←", "←", "↑", "↓", "↓", "↑")),
        CheatEntry("p-unlimited-focus", "Unlimited Focus", CheatCategory.PLAYER, "Finish the main story", listOf("↓", "↑", "↑", "↓", "↑", "↓", "↑", "↓", "↑", "→")),
        CheatEntry("p-unlimited-nitrous", "Unlimited Nitrous", CheatCategory.PLAYER, "Complete 50 stunt jumps", listOf("→", "↓", "↓", "→", "↓", "→", "→", "←")),

        // Screen Filter Cheats (16)
        CheatEntry("f-bubblegum", "Bubblegum", CheatCategory.SCREEN_FILTER, "Collect all 24 Vice City Flamingos", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "↓", "↓")),
        CheatEntry("f-cataclysm", "Cataclysm", CheatCategory.SCREEN_FILTER, "Discover Martha's Vamos in the Progress menu", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "→", "→")),
        CheatEntry("f-dark-mirror", "Dark Mirror", CheatCategory.SCREEN_FILTER, "Earn $500,000 from selling vehicles", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "→", "←")),
        CheatEntry("f-dollhouse", "Dollhouse", CheatCategory.SCREEN_FILTER, "Spend eight hours with your partner", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "↓", "→")),
        CheatEntry("f-faded-glory", "Faded Glory", CheatCategory.SCREEN_FILTER, "Rob 50 stores with your partner", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "←", "→")),
        CheatEntry("f-fast-forward", "Fast Forward", CheatCategory.SCREEN_FILTER, "Meditate 50 times", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "↓", "←")),
        CheatEntry("f-fisheye", "Fisheye", CheatCategory.SCREEN_FILTER, "Catch 100 fish", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "←", "↑")),
        CheatEntry("f-golden-hour", "Golden Hour", CheatCategory.SCREEN_FILTER, "Spend 4 hours holding hands with your partner", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "↑", "↑")),
        CheatEntry("f-hellscape", "Hellscape", CheatCategory.SCREEN_FILTER, "Steal 100 police vehicles", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "←", "←")),
        CheatEntry("f-migraine", "Migraine", CheatCategory.SCREEN_FILTER, "Survive 6 minutes with a 6-star wanted level", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "↓", "↑")),
        CheatEntry("f-neon-jungle", "Neon Jungle", CheatCategory.SCREEN_FILTER, "Discover all 16 Girlypop vehicles", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "↑", "←")),
        CheatEntry("f-pinhole", "Pinhole", CheatCategory.SCREEN_FILTER, "Clear 25 gang operations with your partner", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "↑", "↓")),
        CheatEntry("f-pixel-art", "Pixel Art", CheatCategory.SCREEN_FILTER, "Make $250,000 selling collectibles", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "←", "↓")),
        CheatEntry("f-powdered-sugar", "Powdered Sugar", CheatCategory.SCREEN_FILTER, "Scan all space debris with WAiNK", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "↑", "→")),
        CheatEntry("f-videotape", "Videotape", CheatCategory.SCREEN_FILTER, "Complete 50 activities with your partner", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "→", "↓")),
        CheatEntry("f-yesteryear", "Yesteryear", CheatCategory.SCREEN_FILTER, "Discover the Ridgeway", listOf("↓", "↓", "↑", "→", "→", "↑", "←", "←", "→", "↑")),

        // Vehicle Cheats (21)
        CheatEntry("v-dominator", "'65 Vapid Dominator", CheatCategory.VEHICLE, "Complete all fitness challenges", listOf("←", "↑", "→", "↓", "←", "→", "←", "→")),
        CheatEntry("v-airboat", "Airboat 09", CheatCategory.VEHICLE, "Complete five survival challenges", listOf("←", "↑", "→", "↓", "←", "↓", "↑", "→")),
        CheatEntry("v-banshee", "Bravado Banshee", CheatCategory.VEHICLE, "Complete all combat challenges", listOf("←", "↑", "→", "↓", "←", "→", "↑", "←")),
        CheatEntry("v-golfer", "Brimstone Golfer", CheatCategory.VEHICLE, "Complete all sports challenges", listOf("←", "↑", "→", "↓", "←", "→", "↑", "↓")),
        CheatEntry("v-lazer", "Hauners P-996 Lazer", CheatCategory.VEHICLE, "Complete all challenges", listOf("←", "↑", "→", "↓", "←", "↑", "↑", "↓")),
        CheatEntry("v-rhino", "Hauners Rhino Tank", CheatCategory.VEHICLE, "Complete the main story", listOf("←", "↑", "→", "↓", "←", "→", "←", "↑")),
        CheatEntry("v-bulldozer", "HVY Bulldozer", CheatCategory.VEHICLE, "Discover the HVY Bulldozer in the Progress menu", listOf("←", "↑", "→", "↓", "←", "→", "→", "↓")),
        CheatEntry("v-flamingo", "Inflatable Flamingo", CheatCategory.VEHICLE, "Destroy 50 cocaine flamingos", listOf("←", "↑", "→", "↓", "←", "↓", "↑", "↓")),
        CheatEntry("v-ambulance", "Interstate Ambulance", CheatCategory.VEHICLE, "Discover the Interstate Ambulance in the Progress menu", listOf("←", "↑", "→", "↓", "←", "→", "→", "→")),
        CheatEntry("v-mallard", "Lapwing Mallard", CheatCategory.VEHICLE, "Complete five vehicle challenges", listOf("←", "↑", "→", "↓", "←", "↑", "↑", "↑")),
        CheatEntry("v-boomazoom", "Maibatsu Boomazoom", CheatCategory.VEHICLE, "Complete five shopping challenges", listOf("←", "↑", "→", "↓", "←", "←", "↑", "←")),
        CheatEntry("v-sanchez", "Maibatsu Sanchez", CheatCategory.VEHICLE, "Complete the main story", listOf("←", "↑", "→", "↓", "←", "←", "→", "↑")),
        CheatEntry("v-pumper", "MTL Pumper", CheatCategory.VEHICLE, "Discover the MTL Pumper in the Progress menu", listOf("←", "↑", "→", "↓", "←", "→", "→", "↑")),
        CheatEntry("v-carbon-rs", "Nagasaki Carbon RS", CheatCategory.VEHICLE, "Complete all exploration challenges", listOf("←", "↑", "→", "↓", "←", "←", "↑", "↑")),
        CheatEntry("v-sea-sparrow", "Nagasaki Sea Sparrow", CheatCategory.VEHICLE, "Complete 5 exploration challenges", listOf("←", "↑", "→", "↓", "←", "↑", "↑", "→")),
        CheatEntry("v-emerus", "Progen Emerus", CheatCategory.VEHICLE, "Complete all vehicle challenges", listOf("←", "↑", "→", "↓", "←", "→", "↑", "→")),
        CheatEntry("v-speeder", "Speeder 700 GT", CheatCategory.VEHICLE, "Complete 5 combat challenges", listOf("←", "↑", "→", "↓", "←", "↓", "↑", "↑")),
        CheatEntry("v-thrax", "Truffade Thrax", CheatCategory.VEHICLE, "Complete all shopping challenges", listOf("←", "↑", "→", "↓", "←", "→", "↑", "↑")),
        CheatEntry("v-tuff-bmx", "Tuff BMX", CheatCategory.VEHICLE, "Complete 5 fitness challenges", listOf("←", "↑", "→", "↓", "←", "←", "↑", "→")),
        CheatEntry("v-taxi", "Vapid Stanier G2 Taxi", CheatCategory.VEHICLE, "Complete 5 sports challenges", listOf("←", "↑", "→", "↓", "←", "→", "→", "←")),
        CheatEntry("v-bobber", "Western Zombie Bobber", CheatCategory.VEHICLE, "Complete all criminal challenges", listOf("←", "↑", "→", "↓", "←", "←", "↑", "↓"))
    )
}
