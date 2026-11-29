package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ForestGreenDark,
    onPrimary = PureWhite,
    primaryContainer = SproutMint,
    onPrimaryContainer = ForestGreenDeep,
    secondary = LeafGreen,
    onSecondary = PureWhite,
    secondaryContainer = HarvestAmberBg,
    onSecondaryContainer = SlateInk,
    tertiary = HarvestGold,
    onTertiary = SlateInk,
    background = SoftMintSurface,
    onBackground = SlateInk,
    surface = PureWhite,
    onSurface = SlateInk,
    surfaceVariant = LightGreySurface,
    onSurfaceVariant = MutedMoss,
    outline = CardBorderLight,
    error = ErrorCrimson,
    onError = PureWhite,
    errorContainer = ErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkMintPrimary,
    onPrimary = ForestGreenDeep,
    primaryContainer = ForestGreenDark,
    onPrimaryContainer = SproutMint,
    secondary = LeafGreenBright,
    onSecondary = ForestGreenDeep,
    secondaryContainer = DarkForestElevated,
    onSecondaryContainer = DarkInkLight,
    tertiary = DarkGoldSecondary,
    onTertiary = ForestGreenDeep,
    background = DarkForestBg,
    onBackground = DarkInkLight,
    surface = DarkForestSurface,
    onSurface = DarkInkLight,
    surfaceVariant = DarkForestElevated,
    onSurfaceVariant = DarkMutedText,
    outline = ColorTokens.DarkOutline,
    error = ColorTokens.DarkError,
    onError = DarkForestBg
)

private object ColorTokens {
    val DarkOutline = androidx.compose.ui.graphics.Color(0xFF2B4A3A)
    val DarkError = androidx.compose.ui.graphics.Color(0xFFEF9A9A)
}

val KrushidhanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KrushidhanTheme(
    darkTheme: Boolean = false,
    useGujaratiPrimaryFont: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val typography = buildKrushidhanTypography(useGujaratiPrimary = useGujaratiPrimaryFont)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = KrushidhanShapes,
        content = content
    )
}
