package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class IconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object CategoryVisuals {
    val availableIcons: List<IconOption> = listOf(
        IconOption("payments", "Gaji / Uang", Icons.Rounded.Payments),
        IconOption("work", "Kerja / Proyek", Icons.Rounded.Work),
        IconOption("card_giftcard", "Bonus / Hadiah", Icons.Rounded.CardGiftcard),
        IconOption("storefront", "Penjualan", Icons.Rounded.Storefront),
        IconOption("savings", "Tabungan", Icons.Rounded.Savings),
        IconOption("wallet", "Dompet", Icons.Rounded.AccountBalanceWallet),
        IconOption("restaurant", "Makanan", Icons.Rounded.Restaurant),
        IconOption("local_drink", "Minuman", Icons.Rounded.LocalDrink),
        IconOption("local_cafe", "Kopi / Kafe", Icons.Rounded.LocalCafe),
        IconOption("directions_car", "Transportasi", Icons.Rounded.DirectionsCar),
        IconOption("shopping_bag", "Belanja", Icons.Rounded.ShoppingBag),
        IconOption("checkroom", "Pakaian", Icons.Rounded.Checkroom),
        IconOption("receipt_long", "Tagihan", Icons.AutoMirrored.Rounded.ReceiptLong),
        IconOption("school", "Pendidikan", Icons.Rounded.School),
        IconOption("menu_book", "Buku / ATK", Icons.AutoMirrored.Rounded.MenuBook),
        IconOption("devices", "Elektronik", Icons.Rounded.Devices),
        IconOption("spa", "Perawatan Diri", Icons.Rounded.Spa),
        IconOption("medical_services", "Kesehatan", Icons.Rounded.MedicalServices),
        IconOption("home", "Rumah", Icons.Rounded.Home),
        IconOption("flight", "Liburan", Icons.Rounded.Flight),
        IconOption("fitness_center", "Olahraga", Icons.Rounded.FitnessCenter),
        IconOption("pets", "Peliharaan", Icons.Rounded.Pets),
        IconOption("category", "Lainnya", Icons.Rounded.Category)
    )

    val availableColorHexes: List<String> = listOf(
        "#059669", // Emerald
        "#0D9488", // Teal
        "#16A34A", // Green
        "#0284C7", // Sky Blue
        "#2563EB", // Royal Blue
        "#4F46E5", // Indigo
        "#7C3AED", // Violet
        "#DB2777", // Rose Pink
        "#E11D48", // Coral Red
        "#EA580C", // Warm Orange
        "#D97706", // Amber
        "#0891B2", // Cyan
        "#64748B"  // Slate
    )

    fun iconForKey(key: String?): ImageVector {
        availableIcons.firstOrNull { it.key == key }?.let { return it.icon }
        return when (key) {
            "receipt" -> Icons.AutoMirrored.Rounded.ReceiptLong
            "trending_up" -> Icons.AutoMirrored.Rounded.TrendingUp
            else -> Icons.Rounded.Category
        }
    }

    fun parseColor(hex: String?, fallback: Color = Color(0xFF0D9488)): Color {
        if (hex.isNullOrBlank()) return fallback
        return try {
            val cleaned = hex.trim().removePrefix("#")
            val parsed = when (cleaned.length) {
                6 -> (0xFF000000L or cleaned.toLong(16))
                8 -> cleaned.toLong(16)
                else -> return fallback
            }
            Color(parsed)
        } catch (_: Exception) {
            fallback
        }
    }
}
