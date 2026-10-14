package com.coban.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.coban.app.R

// Manrope tek bir değişken (variable) font dosyası; her ağırlık aynı dosyadan wght ekseniyle üretilir.
@OptIn(ExperimentalTextApi::class)
private fun manrope(weight: FontWeight) = Font(
    resId = R.font.manrope,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

val Manrope = FontFamily(
    manrope(FontWeight.Normal),
    manrope(FontWeight.Medium),
    manrope(FontWeight.SemiBold),
    manrope(FontWeight.Bold),
    manrope(FontWeight.ExtraBold)
)

private fun style(size: Int, weight: FontWeight, lineHeight: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = Manrope,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.sp
)

val Typography = Typography(
    displayLarge = style(64, FontWeight.ExtraBold, 68, -2.0),
    displayMedium = style(48, FontWeight.ExtraBold, 52, -1.5),
    displaySmall = style(36, FontWeight.Bold, 42, -1.0),
    headlineLarge = style(32, FontWeight.ExtraBold, 38, -0.8),
    headlineMedium = style(26, FontWeight.Bold, 32, -0.5),
    headlineSmall = style(22, FontWeight.Bold, 28, -0.3),
    titleLarge = style(20, FontWeight.Bold, 26, -0.2),
    titleMedium = style(16, FontWeight.Bold, 22),
    titleSmall = style(14, FontWeight.SemiBold, 20),
    bodyLarge = style(16, FontWeight.Medium, 24),
    bodyMedium = style(14, FontWeight.Medium, 20),
    bodySmall = style(12, FontWeight.Medium, 17),
    labelLarge = style(14, FontWeight.Bold, 20, 0.1),
    labelMedium = style(12, FontWeight.Bold, 16, 0.4),
    labelSmall = style(11, FontWeight.Bold, 14, 0.8)
)
