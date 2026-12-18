package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RusticLightScheme = lightColorScheme(
    primary = MeadowGreen,
    onPrimary = Color.White,
    primaryContainer = SproutLight,
    onPrimaryContainer = DeepForest,
    secondary = WarmTimber,
    onSecondary = Color.White,
    secondaryContainer = WarmParchment,
    onSecondaryContainer = InkBrown,
    tertiary = SunGold,
    onTertiary = InkBrown,
    background = CreamParchment,
    onBackground = InkBrown,
    surface = CreamParchment,
    onSurface = InkBrown,
    surfaceVariant = WarmParchment,
    onSurfaceVariant = MutedInk,
    outline = DividerWood,
    error = BerryRed,
    onError = Color.White
)

@Composable
fun LembahPanenTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RusticLightScheme,
        typography = Typography,
        content = content
    )
}
