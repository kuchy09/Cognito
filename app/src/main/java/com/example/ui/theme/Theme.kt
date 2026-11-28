package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalAppThemeMode = staticCompositionLocalOf { AppThemeMode.WHITE_BROWN }

private val LightColors = lightColorScheme(
    primary = TealPrimary,
    onPrimary = TealOnPrimary,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealOnContainer,
    secondary = TerracottaSecondary,
    onSecondary = TerracottaOnSecondary,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = TerracottaOnContainer,
    tertiary = BlueprintTertiary,
    onTertiary = BlueprintOnTertiary,
    tertiaryContainer = BlueprintContainer,
    onTertiaryContainer = BlueprintOnContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightInkBorder,
    error = ErrorCrimson
)

private val WhiteBrownColors = lightColorScheme(
    primary = WhiteBrownPrimary,
    onPrimary = WhiteBrownOnPrimary,
    primaryContainer = WhiteBrownPrimaryContainer,
    onPrimaryContainer = WhiteBrownOnPrimaryContainer,
    secondary = WhiteBrownSecondary,
    onSecondary = TealOnPrimary,
    secondaryContainer = WhiteBrownSecondaryContainer,
    onSecondaryContainer = WhiteBrownOnPrimaryContainer,
    tertiary = WhiteBrownTertiary,
    onTertiary = TealOnPrimary,
    tertiaryContainer = TealContainer,
    onTertiaryContainer = TealOnContainer,
    background = WhiteBrownBackground,
    onBackground = WhiteBrownOnBackground,
    surface = WhiteBrownSurface,
    onSurface = WhiteBrownOnBackground,
    surfaceVariant = WhiteBrownSurfaceVariant,
    onSurfaceVariant = WhiteBrownOnSurfaceVariant,
    outline = WhiteBrownBorder,
    error = ErrorCrimson
)

private val DarkColors = darkColorScheme(
    primary = DarkTealPrimary,
    onPrimary = DarkTealOnPrimary,
    primaryContainer = DarkTealContainer,
    onPrimaryContainer = DarkTealOnContainer,
    secondary = DarkTerracottaSecondary,
    onSecondary = DarkTerracottaOnSecondary,
    secondaryContainer = DarkTerracottaContainer,
    onSecondaryContainer = DarkTerracottaOnContainer,
    tertiary = DarkBlueprintTertiary,
    onTertiary = DarkBlueprintOnTertiary,
    tertiaryContainer = DarkBlueprintContainer,
    onTertiaryContainer = DarkBlueprintOnContainer,
    background = ObsidianBackground,
    onBackground = ObsidianOnBackground,
    surface = ObsidianSurface,
    onSurface = ObsidianOnBackground,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = ObsidianOnSurfaceVariant,
    outline = ObsidianOutline
)

val FolioShape = RoundedCornerShape(
    topStart = 4.dp,
    topEnd = 16.dp,
    bottomEnd = 16.dp,
    bottomStart = 16.dp
)

private val CognitoShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = FolioShape,
    large = RoundedCornerShape(topStart = 6.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 22.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CognitoTheme(
    themeMode: AppThemeMode = AppThemeMode.WHITE_BROWN,
    content: @Composable () -> Unit
) {
    val scheme = when (themeMode) {
        AppThemeMode.LIGHT -> LightColors
        AppThemeMode.WHITE_BROWN -> WhiteBrownColors
        AppThemeMode.DARK -> DarkColors
    }
    CompositionLocalProvider(LocalAppThemeMode provides themeMode) {
        MaterialTheme(
            colorScheme = scheme,
            typography = BeaconTypography,
            shapes = CognitoShapes,
            content = content
        )
    }
}
