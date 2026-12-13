package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SyncWaveCinemaColorScheme = darkColorScheme(
    primary = CinemaCoral,
    onPrimary = CinemaInkOnAccent,
    primaryContainer = CinemaCoralContainer,
    onPrimaryContainer = CinemaCoralOnContainer,
    secondary = CinemaAmber,
    onSecondary = CinemaInkOnAccent,
    secondaryContainer = CinemaAmberContainer,
    onSecondaryContainer = CinemaAmberSoft,
    tertiary = CinemaViolet,
    onTertiary = CinemaPlumVoid,
    tertiaryContainer = CinemaVioletContainer,
    onTertiaryContainer = CinemaVioletSoft,
    background = CinemaPlumBase,
    onBackground = CinemaTextPrimary,
    surface = CinemaPlumSurface,
    onSurface = CinemaTextPrimary,
    surfaceVariant = CinemaPlumSurfaceRaised,
    onSurfaceVariant = CinemaTextSecondary,
    surfaceContainerLowest = CinemaPlumVoid,
    surfaceContainerLow = CinemaPlumSurface,
    surfaceContainer = CinemaPlumSurfaceRaised,
    surfaceContainerHigh = CinemaPlumSurfaceHigh,
    outline = CinemaBorderSubtle,
    outlineVariant = CinemaBorderMuted,
    error = CinemaDanger,
    onError = CinemaTextPrimary,
    errorContainer = CinemaDangerContainer,
    onErrorContainer = CinemaDangerOnContainer
)

val SyncWaveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
