package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SyncWaveCinemaColorScheme = darkColorScheme(
    primary = SyncWaveColors.Coral,
    onPrimary = Color.White,
    primaryContainer = CinemaCoralContainer,
    onPrimaryContainer = SyncWaveColors.CoralSoft,
    secondary = SyncWaveColors.Amber,
    onSecondary = SyncWaveColors.Plum950,
    secondaryContainer = CinemaAmberContainer,
    onSecondaryContainer = SyncWaveColors.Amber,
    tertiary = SyncWaveColors.Violet,
    onTertiary = Color.White,
    tertiaryContainer = CinemaVioletContainer,
    onTertiaryContainer = SyncWaveColors.VioletSoft,
    background = SyncWaveColors.Plum900,
    onBackground = SyncWaveColors.Ink,
    surface = SyncWaveColors.Plum850,
    onSurface = SyncWaveColors.Ink,
    surfaceVariant = SyncWaveColors.Plum800,
    onSurfaceVariant = SyncWaveColors.Ink2,
    surfaceContainerLowest = SyncWaveColors.Plum950,
    surfaceContainerLow = SyncWaveColors.Plum850,
    surfaceContainer = SyncWaveColors.Plum800,
    surfaceContainerHigh = SyncWaveColors.Plum700,
    outline = SyncWaveColors.Line,
    outlineVariant = SyncWaveColors.Line.copy(alpha = 0.72f),
    error = SyncWaveColors.Danger,
    onError = Color.White,
    errorContainer = CinemaDangerContainer,
    onErrorContainer = SyncWaveColors.DangerSoft
)

/**
 * Formas oficiais do CSS:
 * --r-card: 24px · --r-field: 18px · --r-pill: 999px
 */
val SyncWaveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(999.dp)
)

@Composable
fun SyncWaveTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SyncWaveCinemaColorScheme,
        typography = SyncWaveTypography,
        shapes = SyncWaveShapes,
        content = content
    )
}
