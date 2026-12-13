package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ============================================================================
// SyncWave "Cinema à Distância" Design Tokens
// ============================================================================

// Layered Deep Plum Surfaces
val CinemaPlumVoid = Color(0xFF0D0914)
val CinemaPlumBase = Color(0xFF130D1E)
val CinemaPlumSurface = Color(0xFF1C142B)
val CinemaPlumSurfaceRaised = Color(0xFF251B38)
val CinemaPlumSurfaceHigh = Color(0xFF302447)
val CinemaBorderSubtle = Color(0xFF3A2C54)
val CinemaBorderMuted = Color(0xFF2B2040)
val CinemaBorderWarm = Color(0xFF5A3752)

// Coral — Primary Actions & Cinema Stage Accent
val CinemaCoral = Color(0xFFFF5D6C)
val CinemaCoralDeep = Color(0xFFE0455A)
val CinemaCoralSoft = Color(0xFFFF8E99)
val CinemaCoralContainer = Color(0xFF3B1929)
val CinemaCoralOnContainer = Color(0xFFFFC5CC)
val CinemaInkOnAccent = Color(0xFF1A0B12)

// Amber — Projector Light & Room Codes
val CinemaAmber = Color(0xFFFFB55A)
val CinemaAmberWarm = Color(0xFFFF8A5B)
val CinemaAmberSoft = Color(0xFFFFD39B)
val CinemaAmberContainer = Color(0xFF39251E)

// Violet — Supporting Accent & Private Atmosphere
val CinemaViolet = Color(0xFFA98BFF)
val CinemaVioletSoft = Color(0xFFCDBBFF)
val CinemaVioletContainer = Color(0xFF2A1F47)

// Cyan — Reserved Strictly for Synchronization
val CinemaSyncCyan = Color(0xFF3CE3F2)
val CinemaSyncCyanDark = Color(0xFF072B33)
val CinemaSyncCyanContainer = Color(0xFF123240)
val CinemaSyncCyanOnContainer = Color(0xFFA2F5FC)

// Green — Reserved Strictly for Presence (Online / Together / Speaking)
val CinemaPresenceGreen = Color(0xFF3DE396)
val CinemaPresenceGreenDark = Color(0xFF092F1E)
val CinemaPresenceGreenContainer = Color(0xFF13332B)
val CinemaPresenceGreenOnContainer = Color(0xFFA3F7CE)

// Destructive / Error (Deep Crimson-Rose, distinct from warm CTA coral)
val CinemaDanger = Color(0xFFFF4D67)
val CinemaDangerContainer = Color(0xFF421422)
val CinemaDangerOnContainer = Color(0xFFFFB8C3)

// Warm Ivory Typography Hierarchy
val CinemaTextPrimary = Color(0xFFFAF5FF)
val CinemaTextSecondary = Color(0xFFC5B9DA)
val CinemaTextMuted = Color(0xFF8B7DA6)

// Signature Gradients
val CinemaCoralAmberBrush: Brush = Brush.horizontalGradient(
    colors = listOf(CinemaCoral, CinemaAmberWarm, CinemaAmber)
)

val CinemaCoralAmberSubtleBrush: Brush = Brush.horizontalGradient(
    colors = listOf(
        CinemaCoral.copy(alpha = 0.22f),
        CinemaAmber.copy(alpha = 0.16f)
    )
)

val CinemaStageBorderBrush: Brush = Brush.linearGradient(
    colors = listOf(
        CinemaCoral.copy(alpha = 0.72f),
        CinemaAmber.copy(alpha = 0.42f),
        CinemaViolet.copy(alpha = 0.35f)
    )
)

// ============================================================================
// Compatibility Aliases (mapped cleanly to Cinema à Distância tokens)
// ============================================================================
val ObsidianBackground = CinemaPlumBase
val ObsidianSurface = CinemaPlumSurface
val ObsidianSurfaceVariant = CinemaPlumSurfaceRaised
val ObsidianSurfaceElevated = CinemaPlumSurfaceHigh
val ObsidianOutline = CinemaBorderSubtle
val ObsidianOutlineSubtle = CinemaBorderMuted

val AcousticCyan = CinemaSyncCyan
val AcousticCyanDark = CinemaSyncCyanDark
val AcousticCyanContainer = CinemaSyncCyanContainer
val AcousticCyanOnContainer = CinemaSyncCyanOnContainer

val SignalEmerald = CinemaPresenceGreen
val SignalEmeraldDark = CinemaPresenceGreenDark
val SignalEmeraldContainer = CinemaPresenceGreenContainer
val SignalEmeraldOnContainer = CinemaPresenceGreenOnContainer

val ElectricViolet = CinemaViolet
val ElectricVioletContainer = CinemaVioletContainer

val AlertCoral = CinemaDanger
val AlertCoralContainer = CinemaDangerContainer
val AlertCoralOnContainer = CinemaDangerOnContainer

val AmberWarning = CinemaAmber

val TextPrimary = CinemaTextPrimary
val TextSecondary = CinemaTextSecondary
val TextMuted = CinemaTextMuted
