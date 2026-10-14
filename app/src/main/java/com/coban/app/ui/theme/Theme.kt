package com.coban.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Çoban bilerek her zaman koyu: odak oturumundaki kozmik beyin sahnesiyle bütün uygulama
// aynı "gece otlağı" atmosferini paylaşsın diye dinamik renk ve açık tema kapalı.
private val CobanColorScheme = darkColorScheme(
    primary = CobanColors.Meadow,
    onPrimary = CobanColors.Night,
    primaryContainer = CobanColors.MeadowDeep,
    onPrimaryContainer = CobanColors.Night,
    secondary = CobanColors.Lantern,
    onSecondary = CobanColors.Night,
    tertiary = CobanColors.Lavender,
    onTertiary = CobanColors.Night,
    background = CobanColors.Night,
    onBackground = CobanColors.TextPrimary,
    surface = CobanColors.NightRaised,
    onSurface = CobanColors.TextPrimary,
    surfaceVariant = CobanColors.Surface,
    onSurfaceVariant = CobanColors.TextSecondary,
    surfaceContainer = CobanColors.NightRaised,
    surfaceContainerHigh = CobanColors.Surface,
    surfaceContainerHighest = CobanColors.Surface,
    outline = CobanColors.GlassBorder,
    outlineVariant = CobanColors.GlassBorder,
    error = CobanColors.Wolf,
    onError = CobanColors.Night,
    scrim = Color(0xCC000000)
)

private val CobanShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun CobanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CobanColorScheme,
        typography = Typography,
        shapes = CobanShapes,
        content = content
    )
}
