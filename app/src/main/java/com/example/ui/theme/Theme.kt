package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.ThemeMode

private val ColorErrorInk = androidx.compose.ui.graphics.Color(0xFF3E0808)

private val EmeraldDarkColorScheme = darkColorScheme(
    primary = EmeraldMintAccent,
    onPrimary = EmeraldOnMint,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldMintAccent,
    secondary = EmeraldSecondaryAccent,
    onSecondary = EmeraldOnMint,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldPrimaryText,
    tertiary = EmeraldMintAccent,
    onTertiary = EmeraldOnMint,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldPrimaryText,
    background = EmeraldBackground,
    onBackground = EmeraldPrimaryText,
    surface = EmeraldSurface,
    onSurface = EmeraldPrimaryText,
    surfaceVariant = EmeraldContainer,
    onSurfaceVariant = EmeraldSecondaryText,
    surfaceContainerLowest = EmeraldTrackDark,
    surfaceContainerLow = EmeraldSurface,
    surfaceContainer = EmeraldSurface,
    surfaceContainerHigh = EmeraldContainer,
    surfaceContainerHighest = EmeraldContainer,
    outline = EmeraldOutline,
    outlineVariant = EmeraldOutline,
    error = StatusErrorTextDark,
    onError = ColorErrorInk,
    errorContainer = StatusErrorBgDark,
    onErrorContainer = StatusErrorTextDark
)

// Shapes:
// - Input radius: 12dp (small)
// - Quick action / icon badge: 14dp
// - Standard card radius: 16dp (medium)
// - Dialog / large card radius: 24dp (large)
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KrishiMitraTheme(
    @Suppress("UNUSED_PARAMETER") themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    // Sleek dark-first Deep Emerald Fintech theme enforced globally across all screens, dialogs, and sheets
    MaterialTheme(
        colorScheme = EmeraldDarkColorScheme,
        shapes = AppShapes,
        typography = Typography,
        content = content
    )
}
