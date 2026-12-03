package com.example.margin.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryIconMapper {
    val availableIcons: List<Pair<String, ImageVector>> = listOf(
        "restaurant" to Icons.Rounded.Restaurant,
        "directions_car" to Icons.Rounded.DirectionsCar,
        "shopping_bag" to Icons.Rounded.ShoppingBag,
        "receipt_long" to Icons.AutoMirrored.Rounded.ReceiptLong,
        "home" to Icons.Rounded.Home,
        "movie" to Icons.Rounded.Movie,
        "medical_services" to Icons.Rounded.MedicalServices,
        "school" to Icons.Rounded.School,
        "spa" to Icons.Rounded.Spa,
        "family_restroom" to Icons.Rounded.FamilyRestroom,
        "wifi" to Icons.Rounded.Wifi,
        "payments" to Icons.Rounded.Payments,
        "storefront" to Icons.Rounded.Storefront,
        "laptop_mac" to Icons.Rounded.LaptopMac,
        "card_giftcard" to Icons.Rounded.CardGiftcard,
        "replay" to Icons.Rounded.Replay,
        "local_cafe" to Icons.Rounded.LocalCafe,
        "flight" to Icons.Rounded.Flight,
        "fitness_center" to Icons.Rounded.FitnessCenter,
        "pets" to Icons.Rounded.Pets,
        "build" to Icons.Rounded.Build,
        "bolt" to Icons.Rounded.Bolt,
        "category" to Icons.Rounded.Category,
    )

    val presetColorPalette: List<Long> = listOf(
        0xFF9DB8A3,
        0xFFD4B36A,
        0xFF8BB5B0,
        0xFFE5A94C,
        0xFFE07A6B,
        0xFF7CA48F,
        0xFFB09CD6,
        0xFF7FA6C9,
    )

    fun iconFor(key: String?): ImageVector = when (key) {
        "restaurant" -> Icons.Rounded.Restaurant
        "directions_car" -> Icons.Rounded.DirectionsCar
        "shopping_bag" -> Icons.Rounded.ShoppingBag
        "receipt_long" -> Icons.AutoMirrored.Rounded.ReceiptLong
        "home" -> Icons.Rounded.Home
        "movie" -> Icons.Rounded.Movie
        "medical_services" -> Icons.Rounded.MedicalServices
        "school" -> Icons.Rounded.School
        "spa" -> Icons.Rounded.Spa
        "family_restroom" -> Icons.Rounded.FamilyRestroom
        "wifi" -> Icons.Rounded.Wifi
        "payments" -> Icons.Rounded.Payments
        "storefront" -> Icons.Rounded.Storefront
        "laptop_mac" -> Icons.Rounded.LaptopMac
        "card_giftcard" -> Icons.Rounded.CardGiftcard
        "replay" -> Icons.Rounded.Replay
        "local_cafe" -> Icons.Rounded.LocalCafe
        "flight" -> Icons.Rounded.Flight
        "fitness_center" -> Icons.Rounded.FitnessCenter
        "pets" -> Icons.Rounded.Pets
        "build" -> Icons.Rounded.Build
        "bolt" -> Icons.Rounded.Bolt
        "transfer" -> Icons.Rounded.SwapHoriz
        else -> Icons.Rounded.Category
    }
}
