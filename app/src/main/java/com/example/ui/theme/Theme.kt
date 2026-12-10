package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SyncWaveDarkColorScheme = darkColorScheme(
    primary = AcousticCyan,
    onPrimary = AcousticCyanDark,
    primaryContainer = AcousticCyanContainer,
    onPrimaryContainer = AcousticCyanOnContainer,
    secondary = SignalEmerald,
    onSecondary = SignalEmeraldDark,
    secondaryContainer = SignalEmeraldContainer,
    onSecondaryContainer = SignalEmeraldOnContainer,
    tertiary = ElectricViolet,
    tertiaryContainer = ElectricVioletContainer,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceVariant,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = AlertCoral,
    onError = ObsidianBackground,
    errorContainer = AlertCoralContainer,
    onErrorContainer = AlertCoralOnContainer
)

val SyncWaveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SyncWaveTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SyncWaveDarkColorScheme,
        typography = SyncWaveTypography,
        shapes = SyncWaveShapes,
        content = content
    )
}
