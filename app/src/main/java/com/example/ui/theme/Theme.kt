package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ChessWorldDarkScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = MidnightAbyss,
    primaryContainer = RoyalGoldDark,
    onPrimaryContainer = ParchmentWhite,
    secondary = HoloCyan,
    onSecondary = MidnightAbyss,
    secondaryContainer = ElevatedCardNavy,
    onSecondaryContainer = HoloCyan,
    tertiary = CrimsonEmber,
    onTertiary = ParchmentWhite,
    background = MidnightAbyss,
    onBackground = ParchmentWhite,
    surface = RoyalNavy,
    onSurface = ParchmentWhite,
    surfaceVariant = SlateBlueSurface,
    onSurfaceVariant = MistGrey,
    outline = SoftGlassBorder,
    outlineVariant = ElevatedCardNavy,
    error = CrimsonEmber,
    onError = ParchmentWhite
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ChessWorldDarkScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
