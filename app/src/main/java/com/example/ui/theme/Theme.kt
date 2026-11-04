package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = Krushi700,
    onPrimary = FarmGreenOnPrimaryLight,
    primaryContainer = Krushi100,
    onPrimaryContainer = Krushi900,
    secondary = FarmEarthBrownLight,
    onSecondary = FarmEarthBrownOnLight,
    secondaryContainer = FarmEarthBrownContainerLight,
    onSecondaryContainer = FarmEarthBrownOnContainerLight,
    tertiary = FarmGoldAccentLight,
    onTertiary = FarmGreenOnPrimaryLight,
    tertiaryContainer = PastelAmberBgLight,
    onTertiaryContainer = PastelAmberIconLight,
    background = StoneBackgroundLight,
    onBackground = StoneTextPrimaryLight,
    surface = StoneSurfaceLight,
    onSurface = StoneTextPrimaryLight,
    surfaceVariant = StoneSurfaceVariantLight,
    onSurfaceVariant = StoneTextSecondaryLight,
    outline = StoneBorderLight,
    outlineVariant = StoneBorderLight,
    error = FarmErrorRed,
    errorContainer = StatusErrorBgLight,
    onErrorContainer = StatusErrorTextLight
)

private val DarkColorScheme = darkColorScheme(
    primary = FarmGreenPrimaryDark,
    onPrimary = FarmGreenOnPrimaryDark,
    primaryContainer = Krushi800,
    onPrimaryContainer = Krushi100,
    secondary = FarmEarthBrownDark,
    onSecondary = FarmEarthBrownOnDark,
    secondaryContainer = FarmEarthBrownContainerDark,
    onSecondaryContainer = FarmEarthBrownOnContainerDark,
    tertiary = FarmGoldAccentDark,
    onTertiary = FarmGreenOnPrimaryDark,
    tertiaryContainer = PastelAmberBgDark,
    onTertiaryContainer = PastelAmberIconDark,
    background = StoneBackgroundDark,
    onBackground = StoneTextPrimaryDark,
    surface = StoneSurfaceDark,
    onSurface = StoneTextPrimaryDark,
    surfaceVariant = StoneSurfaceVariantDark,
    onSurfaceVariant = StoneTextSecondaryDark,
    outline = StoneBorderDark,
    outlineVariant = StoneBorderDark,
    error = StatusErrorTextDark,
    errorContainer = StatusErrorBgDark,
    onErrorContainer = StatusErrorTextDark
)

// Section 1.2 Shapes:
// - Input radius: 12dp (small)
// - Icon containers: 14-16dp
// - Standard card radius: 16dp (medium)
// - Large hero card radius: 24dp (large)
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KrishiMitraTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = AppShapes,
        typography = Typography,
        content = content
    )
}
