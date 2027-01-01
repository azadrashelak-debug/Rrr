package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = OnEmeraldPrimaryDark,
    primaryContainer = PaddyMintContainerDark,
    onPrimaryContainer = OnPaddyMintContainerDark,
    secondary = HarvestGoldDark,
    onSecondary = OnHarvestGoldDark,
    secondaryContainer = GrainCreamContainerDark,
    onSecondaryContainer = OnGrainCreamContainerDark,
    tertiary = RiverTealDark,
    onTertiary = OnRiverTealDark,
    tertiaryContainer = RiverMistContainerDark,
    onTertiaryContainer = OnRiverMistContainerDark,
    background = ObsidianBackgroundDark,
    onBackground = MistOnBackgroundDark,
    surface = ForestSurfaceDark,
    onSurface = MistOnBackgroundDark,
    surfaceVariant = ForestSurfaceVariantDark,
    onSurfaceVariant = SageOnSurfaceVariantDark,
    outline = ForestOutlineDark,
    outlineVariant = ForestOutlineVariantDark,
    error = DuplicateErrorDark,
    errorContainer = DuplicateContainerDark,
    onErrorContainer = OnDuplicateContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = PaddyMintContainer,
    onPrimaryContainer = OnPaddyMintContainer,
    secondary = HarvestGoldSecondary,
    onSecondary = OnHarvestGoldSecondary,
    secondaryContainer = GrainCreamContainer,
    onSecondaryContainer = OnGrainCreamContainer,
    tertiary = RiverTealTertiary,
    onTertiary = OnRiverTealTertiary,
    tertiaryContainer = RiverMistContainer,
    onTertiaryContainer = OnRiverMistContainer,
    background = ParchmentBackground,
    onBackground = CharcoalOnBackground,
    surface = CardSurface,
    onSurface = CharcoalOnBackground,
    surfaceVariant = SoftSageSurfaceVariant,
    onSurfaceVariant = SlateOnSurfaceVariant,
    outline = HairlineOutline,
    outlineVariant = SubtleOutlineVariant,
    error = DuplicateAlertError,
    errorContainer = DuplicateAlertContainer,
    onErrorContainer = OnDuplicateAlertContainer
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SmartUaeoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
