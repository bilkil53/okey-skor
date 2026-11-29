package com.bilkil53.okeyskor

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object Palette {
    val Felt = Color(0xFF0E3B2C)
    val FeltLight = Color(0xFF17503E)
    val FeltDark = Color(0xFF0B3125)
    val Tile = Color(0xFFF6EBD0)
    val TileShadow = Color(0xFFC9B88F)
    val GoldDeep = Color(0xFFA9832A)
    val Ink = Color(0xFF2B2B2B)
    val Gold = Color(0xFFE2B33C)
    val Plus = Color(0xFFC62828)
    val Minus = Color(0xFF2E7D32)
    val Okey = Color(0xFF8A6508)
    val Good = Color(0xFF4CAF50)
    val Bad = Color(0xFFEF5350)
    val GoodOnLight = Color(0xFF1B7A2E)
    val BadOnLight = Color(0xFFB71C1C)
    val Players = listOf(Color(0xFFD84A3A), Color(0xFF2F6FDB), Color(0xFFF2B01E), Color(0xFF90A4AE))

    /** Taş üzerindeki rakam renkleri (okey taşı: kırmızı, mavi, sarı, siyah). */
    val TileInk = listOf(Color(0xFFD84A3A), Color(0xFF2F6FDB), Color(0xFFB07800), Color(0xFF2B2B2B))
    val OkeyOnDark = Color(0xFFE9C46A)
}

enum class ThemeMode(val label: String) {
    TABLE("Yeşil masa"),
    LIGHT("Açık"),
    SYSTEM("Sistem"),
}

@Composable
fun isDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.TABLE -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun OkeyTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val scheme = if (isDarkTheme(mode)) {
        darkColorScheme(
            primary = Palette.Gold,
            onPrimary = Palette.Ink,
            background = Palette.Felt,
            onBackground = Color(0xFFF6EBD0),
            surface = Palette.FeltLight,
            onSurface = Color(0xFFF6EBD0),
            surfaceContainerHigh = Palette.FeltLight,
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF1B5E20),
            onPrimary = Color.White,
            background = Color(0xFFEFE6D2),
            onBackground = Palette.Ink,
            surface = Color(0xFFFFFAEE),
            onSurface = Palette.Ink,
            surfaceContainerHigh = Color(0xFFFFFAEE),
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
