package com.coban.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * "Gece otlağı" paleti: koyu lacivert bir gökyüzü zemini üzerinde çayır yeşili (odak),
 * fener sarısı (sürü / ödül) ve lavanta (zihin) vurguları; kırmızı yalnızca kurt içindir.
 */
object CobanColors {
    val Night = Color(0xFF070B18)
    val NightDeep = Color(0xFF0B1124)
    val NightRaised = Color(0xFF141C38)
    val Surface = Color(0xFF1A2347)

    val Meadow = Color(0xFF7CF0BE)
    val MeadowDeep = Color(0xFF2FC79A)
    val Lantern = Color(0xFFFFC46B)
    val LanternDeep = Color(0xFFFF9D4D)
    val Lavender = Color(0xFFA99BFF)
    val Sky = Color(0xFF6CB8FF)
    val Wolf = Color(0xFFFF6B7A)

    val TextPrimary = Color(0xFFF2F4FF)
    val TextSecondary = Color(0xFFA3ABCF)
    val TextMuted = Color(0xFF6F78A0)

    val GlassFill = Color(0x14FFFFFF)
    val GlassFillStrong = Color(0x22FFFFFF)
    val GlassBorder = Color(0x1FFFFFFF)

    val MeadowGradient = Brush.linearGradient(listOf(Meadow, MeadowDeep))
    val LanternGradient = Brush.linearGradient(listOf(Lantern, LanternDeep))
    val WolfGradient = Brush.linearGradient(listOf(Color(0xFFFF8A8A), Wolf))
}
