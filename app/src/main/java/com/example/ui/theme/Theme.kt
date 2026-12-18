package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.model.ThemePreference

private val CadenceDarkColorScheme = darkColorScheme(
    primary = AmberPrimary,
    onPrimary = ObsidianBg,
    primaryContainer = AmberContainer,
    onPrimaryContainer = OnAmberContainer,
    secondary = TerracottaSecondary,
    onSecondary = ObsidianBg,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = LiveEmerald,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = CreamText,
    surface = CharcoalSurface,
    onSurface = CreamText,
    surfaceVariant = CardContainer,
    onSurfaceVariant = WarmTaupe,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CardContainer,
    surfaceContainerHigh = ElevatedContainer,
    surfaceContainerHighest = SubtleOutline,
    outline = SubtleOutline,
    outlineVariant = ElevatedContainer,
    error = ErrorCoral,
    onError = ObsidianBg
)

private val CadenceLightColorScheme = lightColorScheme(
    primary = AmberLightThemePrimary,
    onPrimary = AlabasterCard,
    primaryContainer = AmberLightThemeContainer,
    onPrimaryContainer = OnAmberLightThemeContainer,
    secondary = TerracottaSecondary,
    onSecondary = AlabasterCard,
    secondaryContainer = OnTerracottaContainer,
    onSecondaryContainer = EspressoText,
    tertiary = LiveEmerald,
    onTertiary = EspressoText,
    background = AlabasterBg,
    onBackground = EspressoText,
    surface = AlabasterSurface,
    onSurface = EspressoText,
    surfaceVariant = AlabasterElevated,
    onSurfaceVariant = WarmStoneText,
    surfaceContainerLowest = AlabasterCard,
    surfaceContainerLow = AlabasterBg,
    surfaceContainer = AlabasterSurface,
    surfaceContainerHigh = AlabasterElevated,
    surfaceContainerHighest = LightOutline,
    outline = LightOutline,
    outlineVariant = AlabasterElevated
)

private val CadenceShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CadenceTheme(
    preference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (preference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (useDark) CadenceDarkColorScheme else CadenceLightColorScheme

    MaterialTheme(
        colorScheme = colors,
        typography = CadenceTypography,
        shapes = CadenceShapes,
        content = content
    )
}
