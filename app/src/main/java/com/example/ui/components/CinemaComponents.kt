package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaAmberContainer
import com.example.ui.theme.CinemaAmberWarm
import com.example.ui.theme.CinemaBorderMuted
import com.example.ui.theme.CinemaBorderSubtle
import com.example.ui.theme.CinemaBorderWarm
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCoralAmberBrush
import com.example.ui.theme.CinemaInkOnAccent
import com.example.ui.theme.CinemaPlumBase
import com.example.ui.theme.CinemaPlumSurface
import com.example.ui.theme.CinemaPlumSurfaceHigh
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaPlumVoid
import com.example.ui.theme.CinemaPresenceGreen
import com.example.ui.theme.CinemaPresenceGreenContainer
import com.example.ui.theme.CinemaSyncCyan
import com.example.ui.theme.CinemaSyncCyanContainer
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.JetBrainsMonoFontFamily

/**
 * Full-bleed deep plum canvas with restrained warm (coral/amber) and cool (violet/cyan)
 * ambient cinema room glows.
 */
@Composable
fun CinemaAmbientBackdrop(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopCenter,
    warmGlowAlpha: Float = 0.17f,
    coolGlowAlpha: Float = 0.13f,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        CinemaPlumBase,
                        CinemaPlumVoid,
                        CinemaPlumBase
                    )
                )
            )
            .drawBehind {
                val w = size.width
                val h = size.height
                // Top-left warm projector glow (coral -> amber)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CinemaCoral.copy(alpha = warmGlowAlpha),
                            CinemaAmber.copy(alpha = warmGlowAlpha * 0.45f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.12f, h * 0.06f),
                        radius = (w * 0.85f).coerceAtLeast(1f)
                    ),
                    radius = (w * 0.85f).coerceAtLeast(1f),
                    center = Offset(w * 0.12f, h * 0.06f)
                )
                // Mid-right restrained cool violet glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CinemaViolet.copy(alpha = coolGlowAlpha),
                            CinemaSyncCyan.copy(alpha = coolGlowAlpha * 0.25f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.94f, h * 0.44f),
                        radius = (w * 0.78f).coerceAtLeast(1f)
                    ),
                    radius = (w * 0.78f).coerceAtLeast(1f),
                    center = Offset(w * 0.94f, h * 0.44f)
                )
                // Soft bottom warm vignette
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CinemaAmber.copy(alpha = warmGlowAlpha * 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.28f, h * 0.96f),
                        radius = (w * 0.72f).coerceAtLeast(1f)
                    ),
                    radius = (w * 0.72f).coerceAtLeast(1f),
                    center = Offset(w * 0.28f, h * 0.96f)
                )
            },
        contentAlignment = contentAlignment,
        content = content
    )
}

enum class CinemaSurfaceLevel {
    Base,
    Raised,
    WarmHighlight
}

/**
 * Layered deep plum surface card with soft corners, subtle top sheen, and discreet border.
 */
@Composable
fun CinemaSurfaceCard(
    modifier: Modifier = Modifier,
    level: CinemaSurfaceLevel = CinemaSurfaceLevel.Base,
    cornerRadius: Dp = 22.dp,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = when (level) {
        CinemaSurfaceLevel.Base -> Brush.verticalGradient(
            colors = listOf(
                CinemaPlumSurface.copy(alpha = 0.96f),
                CinemaPlumSurface.copy(alpha = 0.88f)
            )
        )
        CinemaSurfaceLevel.Raised -> Brush.verticalGradient(
            colors = listOf(
                CinemaPlumSurfaceRaised,
                CinemaPlumSurface
            )
        )
        CinemaSurfaceLevel.WarmHighlight -> Brush.verticalGradient(
            colors = listOf(
                CinemaPlumSurfaceHigh.copy(alpha = 0.94f),
                CinemaPlumSurfaceRaised.copy(alpha = 0.96f)
            )
        )
    }
    val resolvedBorder = borderColor ?: when (level) {
        CinemaSurfaceLevel.Base -> CinemaBorderMuted.copy(alpha = 0.9f)
        CinemaSurfaceLevel.Raised -> CinemaBorderSubtle.copy(alpha = 0.85f)
        CinemaSurfaceLevel.WarmHighlight -> CinemaBorderWarm.copy(alpha = 0.9f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, resolvedBorder, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Signature large Coral -> Amber gradient primary CTA button.
 */
@Composable
fun CinemaPrimaryGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    height: Dp = 54.dp,
    shape: Shape = RoundedCornerShape(18.dp)
) {
    val active = enabled && !isLoading
    val backgroundBrush = if (active) {
        CinemaCoralAmberBrush
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                CinemaPlumSurfaceHigh,
                CinemaPlumSurfaceRaised
            )
        )
    }
    val contentColor = if (active) CinemaInkOnAccent else CinemaTextMuted

    Surface(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(backgroundBrush)
            .border(
                width = 1.dp,
                color = if (active) Color.White.copy(alpha = 0.24f) else CinemaBorderMuted,
                shape = shape
            )
            .clickable(enabled = active, onClick = onClick),
        color = Color.Transparent,
        shape = shape
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = CinemaInkOnAccent,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Subtle layered plum secondary action button.
 */
@Composable
fun CinemaSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    iconTint: Color = CinemaAmber,
    borderColor: Color = CinemaBorderSubtle,
    height: Dp = 50.dp
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) borderColor else CinemaBorderMuted
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CinemaPlumSurfaceRaised.copy(alpha = 0.85f),
            contentColor = CinemaTextPrimary,
            disabledContainerColor = CinemaPlumSurface.copy(alpha = 0.5f),
            disabledContentColor = CinemaTextMuted
        ),
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.7f)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (enabled) iconTint else CinemaTextMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Green-only presence chip ("2 juntos agora", "3 abertas", etc.).
 */
@Composable
fun CinemaPresenceChip(
    text: String,
    modifier: Modifier = Modifier,
    pulsing: Boolean = false
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(CinemaPresenceGreenContainer.copy(alpha = 0.9f))
            .border(1.dp, CinemaPresenceGreen.copy(alpha = 0.42f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (pulsing) {
            PulsingSpeakingDot(isSpeaking = true)
        } else {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(CinemaPresenceGreen)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = CinemaPresenceGreen,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Cyan-only synchronization chip ("Em sincronia", "Sincronizando").
 */
@Composable
fun CinemaSyncChip(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(CinemaSyncCyanContainer.copy(alpha = 0.9f))
            .border(1.dp, CinemaSyncCyan.copy(alpha = 0.42f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Sync,
            contentDescription = null,
            tint = CinemaSyncCyan,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = CinemaSyncCyan,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * Amber ticket-style room code chip ("#482 915").
 */
@Composable
fun CinemaRoomCodeChip(
    roomCode: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val formatted = if (roomCode.length == 6) {
        "#${roomCode.substring(0, 3)} ${roomCode.substring(3)}"
    } else {
        "#$roomCode"
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CinemaAmberContainer.copy(alpha = 0.92f))
            .border(1.dp, CinemaAmber.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = formatted,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            color = CinemaAmber,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Consistent deep plum input field colors.
 */
@Composable
fun cinemaTextFieldColors(
    focusColor: Color = CinemaCoral
): TextFieldColors {
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = focusColor,
        unfocusedBorderColor = CinemaBorderSubtle,
        focusedContainerColor = CinemaPlumVoid.copy(alpha = 0.55f),
        unfocusedContainerColor = CinemaPlumVoid.copy(alpha = 0.42f),
        focusedLabelColor = focusColor,
        unfocusedLabelColor = CinemaTextSecondary,
        focusedTextColor = CinemaTextPrimary,
        unfocusedTextColor = CinemaTextPrimary,
        cursorColor = focusColor,
        focusedPlaceholderColor = CinemaTextMuted,
        unfocusedPlaceholderColor = CinemaTextMuted
    )
}
