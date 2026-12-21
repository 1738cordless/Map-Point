package com.cordless.mappoint.ui.map

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryIcons {
    fun resolve(key: String): ImageVector = when (key.lowercase()) {
        "bank" -> Icons.Rounded.AccountBalance
        "atm" -> Icons.Rounded.CreditCard
        "shop" -> Icons.Rounded.Storefront
        "gun" -> Icons.Rounded.GpsFixed
        "collectible" -> Icons.Rounded.Star
        "jump" -> Icons.Rounded.TrendingUp
        "landmark" -> Icons.Rounded.Flag
        "vehicle" -> Icons.Rounded.DirectionsCar
        "aircraft" -> Icons.Rounded.Flight
        "safehouse" -> Icons.Rounded.Home
        "activity" -> Icons.Rounded.Bolt
        "chest" -> Icons.Rounded.Inventory2
        "dungeon" -> Icons.Rounded.DoorFront
        "boss" -> Icons.Rounded.WarningAmber
        "shrine" -> Icons.Rounded.LocalFireDepartment
        "npc" -> Icons.Rounded.Person
        "vault" -> Icons.Rounded.WorkspacePremium
        "radio" -> Icons.Rounded.Radio
        "camera" -> Icons.Rounded.PhotoCamera
        "phone" -> Icons.Rounded.Smartphone
        "fasttravel" -> Icons.Rounded.NearMe
        else -> Icons.Rounded.Star
    }
}
