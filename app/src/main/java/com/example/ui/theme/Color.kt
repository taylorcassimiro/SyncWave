package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ============================================================================
// SyncWave "Cinema à Distância" — Dark Plum Production Design System
// ============================================================================

// Layered Deep Plum Surfaces (exact mockup palette)
val CinemaPlumVoid = Color(0xFF100816)
val CinemaPlumBase = Color(0xFF150C1C)
val CinemaPlumSurface = Color(0xFF20122A)
val CinemaPlumSurfaceRaised = Color(0xFF2B1838)
val CinemaPlumSurfaceHigh = Color(0xFF351F46)
val CinemaBorderSubtle = Color(0xFF3D2450)
val CinemaBorderMuted = Color(0xFF2F1B3E)
val CinemaBorderWarm = Color(0xFF5D3354)

// Coral & Amber — Primary Warm CTA Gradient & Stage Accents
val CinemaCoral = Color(0xFFFF7A59)
val CinemaCoralDeep = Color(0xFFE85A47)
val CinemaCoralSoft = Color(0xFFFFA58E)
val CinemaCoralContainer = Color(0xFF3D1D2C)
val CinemaCoralOnContainer = Color(0xFFFFD3C7)
val CinemaInkOnAccent = Color(0xFF1A0B14)

val CinemaAmber = Color(0xFFFFB36B)
val CinemaAmberWarm = Color(0xFFFF965F)
val CinemaAmberSoft = Color(0xFFFFD7A8)
val CinemaAmberContainer = Color(0xFF3B2620)
val CinemaPeachCardStart = Color(0xFFFFCBA4)
val CinemaPeachCardEnd = Color(0xFFFFE1BA)
val CinemaPeachInk = Color(0xFF2A1424)

// Violet — Secondary Accent & Private Atmosphere
val CinemaViolet = Color(0xFF9B6BFF)
val CinemaVioletBright = Color(0xFFA78BFA)
val CinemaVioletDeep = Color(0xFF8B5CF6)
val CinemaVioletSoft = Color(0xFFD2BEFF)
val CinemaVioletContainer = Color(0xFF2D1D4A)

// Cyan — RESERVED STRICTLY FOR SYNCHRONIZATION ("Em sincronia", "Sincronizado • ao vivo")
val CinemaSyncCyan = Color(0xFF38BDF8)
val CinemaSyncCyanBright = Color(0xFF22D3EE)
val CinemaSyncCyanDark = Color(0xFF0A2A3B)
val CinemaSyncCyanContainer = Color(0xFF10344A)
val CinemaSyncCyanOnContainer = Color(0xFFB3EEFF)

// Emerald Green — RESERVED STRICTLY FOR PRESENCE & VOICE ("online", "falando", "Segurar para falar")
val CinemaPresenceGreen = Color(0xFF34D399)
val CinemaPresenceGreenRich = Color(0xFF10B981)
val CinemaPresenceGreenDark = Color(0xFF0A2E22)
val CinemaPresenceGreenContainer = Color(0xFF12362C)
val CinemaPresenceGreenOnContainer = Color(0xFFA7F3D0)

// Destructive / Error (Deep Crimson-Rose, visually distinct from warm Coral CTAs)
val CinemaDanger = Color(0xFFF43F5E)
val CinemaDangerContainer = Color(0xFF421526)
val CinemaDangerOnContainer = Color(0xFFFFC1CE)

// Warm Ivory Typography Hierarchy
val CinemaTextPrimary = Color(0xFFFCF7FF)
val CinemaTextSecondary = Color(0xFFCBBCD9)
val CinemaTextMuted = Color(0xFF8E7AA3)

// Robot Mascot 5 Official Palette Variants
val RobotCoral = Color(0xFFFF7A59)
val RobotViolet = Color(0xFF9B6BFF)
val RobotAmber = Color(0xFFFBBF24)
val RobotCyan = Color(0xFF38BDF8)
val RobotMint = Color(0xFF34D399)

// Signature Gradients
val CinemaCoralAmberBrush: Brush = Brush.horizontalGradient(
    colors = listOf(CinemaCoral, CinemaAmberWarm, CinemaAmber)
)

val CinemaCoralAmberSubtleBrush: Brush = Brush.horizontalGradient(
    colors = listOf(
        CinemaCoral.copy(alpha = 0.24f),
        CinemaAmber.copy(alpha = 0.16f)
    )
)

val CinemaVoiceGreenBrush: Brush = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFF22C55E),
        Color(0xFF34D399),
        Color(0xFF10B981)
    )
)

val CinemaSyncCyanPillBrush: Brush = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFF22D3EE),
        Color(0xFF38BDF8)
    )
)

val CinemaPeachInviteBrush: Brush = Brush.linearGradient(
    colors = listOf(
        Color(0xFFFFBC97),
        Color(0xFFFFD8A8)
    )
)

val CinemaStageBorderBrush: Brush = Brush.linearGradient(
    colors = listOf(
        CinemaCoral.copy(alpha = 0.75f),
        CinemaAmber.copy(alpha = 0.48f),
        CinemaViolet.copy(alpha = 0.45f)
    )
)

// ============================================================================
// Compatibility Aliases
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
