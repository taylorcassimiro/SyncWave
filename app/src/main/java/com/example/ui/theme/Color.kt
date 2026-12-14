package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ============================================================================
// SyncWave — TOKENS DE DESIGN OFICIAIS (1:1 do Design HTML/CSS)
// Tema: ameixa profundo · coral→âmbar · violeta apoio
// ciano = SOMENTE sincronia · verde = SOMENTE presença/online · âmbar = fala/luz
// ============================================================================

object SyncWaveColors {
    val Plum950 = Color(0xFF160818)      // fundo mais profundo
    val Plum900 = Color(0xFF1E0B24)      // fundo do app
    val Plum850 = Color(0xFF26102F)      // superfície
    val Plum800 = Color(0xFF2E1739)      // cartão
    val Plum700 = Color(0xFF3D2050)      // cartão elevado / campo
    val Line = Color(0xFF4A2A63)         // borda

    val Ink = Color(0xFFFFF6EC)          // texto principal
    val Ink2 = Color(0xFFD9C4E8)         // texto secundário
    val Ink3 = Color(0xFFA98BC0)         // texto terciário

    val Coral = Color(0xFFFF7A59)
    val Coral2 = Color(0xFFFF9A62)
    val Amber = Color(0xFFFFB35C)

    val Violet = Color(0xFF9B6BFF)
    val VioletSoft = Color(0xFFC4A6FF)

    val Cyan = Color(0xFF4FE3E0)         // SOMENTE sincronia
    val Green = Color(0xFF3DDC97)        // SOMENTE presença/online

    val Cream = Color(0xFFFFE3C2)        // cartão convite
    val Cream2 = Color(0xFFFFF1DE)
    val Danger = Color(0xFFFF5D73)

    // Auxiliares derivados do CSS
    val AppTopTint = Color(0xFF2A1236)
    val SyncInk = Color(0xFF07333A)
    val GreenDeep = Color(0xFF1FAE72)
    val GreenInk = Color(0xFF06351F)
    val VioletDeep = Color(0xFF7C4DFF)
    val CoralSoft = Color(0xFFFFB59D)
    val DangerSoft = Color(0xFFFF8B9B)
    val InviteInk = Color(0xFF4A2410)
    val InviteInkMuted = Color(0xFF8A5A33)
    val BottomNavBg = Color(0xF01A0A22)  // rgba(26,10,34,.94)
    val SwitchThumbOff = Color(0xFFCBB8DD)

    // Robozinhos (5 cores oficiais)
    val RoboCoral = Color(0xFFFF9D8A)
    val RoboVioleta = Color(0xFFB79CFF)
    val RoboAmbar = Color(0xFFFFC46B)
    val RoboCiano = Color(0xFF8FD8F2)
    val RoboMint = Color(0xFF9FE8C9)

    // Gradientes oficiais do CSS
    val GradCta: Brush = Brush.horizontalGradient(
        0.0f to Coral,
        0.55f to Coral2,
        1.0f to Amber
    )

    val GradAppBackground: Brush = Brush.verticalGradient(
        0.0f to AppTopTint,
        0.34f to Plum900,
        1.0f to Plum900
    )

    val GradInvite: Brush = Brush.linearGradient(
        colors = listOf(Cream2, Cream)
    )

    val GradVoiceIdle: Brush = Brush.horizontalGradient(
        colors = listOf(GreenDeep, Green)
    )

    val GradVoicePressing: Brush = Brush.horizontalGradient(
        colors = listOf(Coral, Amber)
    )

    val GradHostBadge: Brush = Brush.horizontalGradient(
        colors = listOf(VioletDeep, Violet)
    )

    val GradSourceFile: Brush = Brush.linearGradient(
        colors = listOf(Color(0xFFFF8A5C), Color(0xFFFF6A4D))
    )

    val GradSourceLink: Brush = Brush.linearGradient(
        colors = listOf(Color(0xFFA678FF), VioletDeep)
    )

    val GradCinemaPanel: Brush = Brush.verticalGradient(
        colors = listOf(
            Plum700.copy(alpha = 0.55f),
            Plum950.copy(alpha = 0.65f)
        )
    )

    val GradMyMessage: Brush = Brush.linearGradient(
        colors = listOf(Color(0xFF4A2560), Plum700)
    )

    val GradStatHighlight: Brush = Brush.linearGradient(
        colors = listOf(Coral.copy(alpha = 0.22f), Violet.copy(alpha = 0.20f))
    )

    val GradAvatarDefault: Brush = Brush.linearGradient(
        colors = listOf(Coral, Violet)
    )

    val GradWordmark: Brush = Brush.horizontalGradient(
        0.0f to Color(0xFFFF8A5C),
        0.70f to Amber,
        1.0f to Color(0xFFFFD29A)
    )
}

// ============================================================================
// Aliases mapeados 1:1 para SyncWaveColors (compatibilidade com telas existentes)
// ============================================================================
val CinemaPlumVoid = SyncWaveColors.Plum950
val CinemaPlumBase = SyncWaveColors.Plum900
val CinemaPlumSurface = SyncWaveColors.Plum850
val CinemaPlumSurfaceRaised = SyncWaveColors.Plum800
val CinemaPlumSurfaceHigh = SyncWaveColors.Plum700
val CinemaBorderSubtle = SyncWaveColors.Line
val CinemaBorderMuted = SyncWaveColors.Line.copy(alpha = 0.72f)
val CinemaBorderWarm = SyncWaveColors.Coral2.copy(alpha = 0.55f)

val CinemaCoral = SyncWaveColors.Coral
val CinemaCoralDeep = Color(0xFFFF6A4D)
val CinemaCoralSoft = SyncWaveColors.CoralSoft
val CinemaCoralContainer = Color(0xFF3B1A2B)
val CinemaCoralOnContainer = SyncWaveColors.CoralSoft
val CinemaInkOnAccent = Color.White

val CinemaAmber = SyncWaveColors.Amber
val CinemaAmberWarm = SyncWaveColors.Coral2
val CinemaAmberSoft = Color(0xFFFFD29A)
val CinemaAmberContainer = Color(0xFF3B2620)
val CinemaPeachCardStart = SyncWaveColors.Cream2
val CinemaPeachCardEnd = SyncWaveColors.Cream
val CinemaPeachInk = SyncWaveColors.InviteInk

val CinemaViolet = SyncWaveColors.Violet
val CinemaVioletBright = SyncWaveColors.VioletSoft
val CinemaVioletDeep = SyncWaveColors.VioletDeep
val CinemaVioletSoft = SyncWaveColors.VioletSoft
val CinemaVioletContainer = Color(0xFF2D1D4A)

// Cyan — RESERVADO ESTRITAMENTE PARA SINCRONIA
val CinemaSyncCyan = SyncWaveColors.Cyan
val CinemaSyncCyanBright = SyncWaveColors.Cyan
val CinemaSyncCyanDark = SyncWaveColors.SyncInk
val CinemaSyncCyanContainer = Color(0xFF10344A)
val CinemaSyncCyanOnContainer = SyncWaveColors.Cyan

// Green — RESERVADO ESTRITAMENTE PARA PRESENÇA/ONLINE
val CinemaPresenceGreen = SyncWaveColors.Green
val CinemaPresenceGreenRich = SyncWaveColors.GreenDeep
val CinemaPresenceGreenDark = SyncWaveColors.GreenInk
val CinemaPresenceGreenContainer = Color(0xFF14352A)
val CinemaPresenceGreenOnContainer = SyncWaveColors.Green

// Destructive / Error
val CinemaDanger = SyncWaveColors.Danger
val CinemaDangerContainer = Color(0xFF3B1525)
val CinemaDangerOnContainer = SyncWaveColors.DangerSoft

// Typography Hierarchy
val CinemaTextPrimary = SyncWaveColors.Ink
val CinemaTextSecondary = SyncWaveColors.Ink2
val CinemaTextMuted = SyncWaveColors.Ink3

// Robot Mascot 5 Official Palette Variants
val RobotCoral = SyncWaveColors.Coral
val RobotViolet = SyncWaveColors.Violet
val RobotAmber = SyncWaveColors.Amber
val RobotCyan = SyncWaveColors.Cyan
val RobotMint = SyncWaveColors.Green

// Signature Gradients
val CinemaCoralAmberBrush: Brush = SyncWaveColors.GradCta

val CinemaCoralAmberSubtleBrush: Brush = Brush.horizontalGradient(
    colors = listOf(
        SyncWaveColors.Coral.copy(alpha = 0.22f),
        SyncWaveColors.Amber.copy(alpha = 0.16f)
    )
)

val CinemaVoiceGreenBrush: Brush = SyncWaveColors.GradVoiceIdle

val CinemaSyncCyanPillBrush: Brush = Brush.horizontalGradient(
    colors = listOf(SyncWaveColors.Cyan, SyncWaveColors.Cyan)
)

val CinemaPeachInviteBrush: Brush = SyncWaveColors.GradInvite

val CinemaStageBorderBrush: Brush = Brush.linearGradient(
    colors = listOf(
        SyncWaveColors.Line,
        SyncWaveColors.Line
    )
)

// Legacy Compatibility Aliases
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
