package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaAmberContainer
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
import com.example.ui.theme.CinemaSyncCyanBright
import com.example.ui.theme.CinemaSyncCyanContainer
import com.example.ui.theme.CinemaSyncCyanDark
import com.example.ui.theme.CinemaSyncCyanPillBrush
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily

/**
 * Official SyncWave brand mark backed by the user's official logo artwork.
 */
@Composable
fun SyncWaveOfficialLogoMark(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    showGlowRing: Boolean = true
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (showGlowRing) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = CinemaCoral.copy(alpha = 0.45f),
                        spotColor = CinemaViolet.copy(alpha = 0.45f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .border(
                width = 1.25.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        CinemaCoral.copy(alpha = 0.72f),
                        CinemaViolet.copy(alpha = 0.72f)
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.syncwave_official_logo),
            contentDescription = "Logo oficial do SyncWave",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Stylized warm Coral -> Amber "SyncWave" wordmark with playful cyan sparkles,
 * inspired by the Auth & Brand reference screen.
 */
@Composable
fun SyncWaveWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 32.sp,
    showSparkles: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        brush = Brush.horizontalGradient(
                            colors = listOf(CinemaCoral, CinemaAmber, Color(0xFFFFD8A8))
                        ),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp
                    )
                ) {
                    append("SyncWave")
                }
            },
            fontSize = fontSize
        )
        if (showSparkles) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = CinemaSyncCyanBright,
                modifier = Modifier.size((fontSize.value * 0.56f).dp)
            )
        }
    }
}

/**
 * Full-bleed deep plum canvas (#150C1C) with restrained warm (coral/amber)
 * and cool (violet) cinema ambient glows.
 */
@Composable
fun CinemaAmbientBackdrop(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopCenter,
    warmGlowAlpha: Float = 0.16f,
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
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CinemaCoral.copy(alpha = warmGlowAlpha),
                            CinemaAmber.copy(alpha = warmGlowAlpha * 0.42f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.14f, h * 0.08f),
                        radius = (w * 0.85f).coerceAtLeast(1f)
                    ),
                    radius = (w * 0.85f).coerceAtLeast(1f),
                    center = Offset(w * 0.14f, h * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CinemaViolet.copy(alpha = coolGlowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.90f, h * 0.42f),
                        radius = (w * 0.78f).coerceAtLeast(1f)
                    ),
                    radius = (w * 0.78f).coerceAtLeast(1f),
                    center = Offset(w * 0.90f, h * 0.42f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CinemaAmber.copy(alpha = warmGlowAlpha * 0.30f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.25f, h * 0.95f),
                        radius = (w * 0.68f).coerceAtLeast(1f)
                    ),
                    radius = (w * 0.68f).coerceAtLeast(1f),
                    center = Offset(w * 0.25f, h * 0.95f)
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
 * Layered deep plum surface card (#20122A / #2B1838) with soft corners and subtle border (#3D2450).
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
                CinemaPlumSurface.copy(alpha = 0.98f),
                CinemaPlumSurface.copy(alpha = 0.90f)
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
                CinemaPlumSurfaceHigh.copy(alpha = 0.95f),
                CinemaPlumSurfaceRaised.copy(alpha = 0.96f)
            )
        )
    }
    val resolvedBorder = borderColor ?: when (level) {
        CinemaSurfaceLevel.Base -> CinemaBorderSubtle.copy(alpha = 0.72f)
        CinemaSurfaceLevel.Raised -> CinemaBorderSubtle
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
 * Signature large Coral (#FF7A59) -> Amber (#FFB36B) gradient primary CTA button.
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
    shape: Shape = RoundedCornerShape(28.dp)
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
    val contentColor = if (active) Color.White else CinemaTextMuted

    Surface(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(backgroundBrush)
            .border(
                width = 1.dp,
                color = if (active) Color.White.copy(alpha = 0.25f) else CinemaBorderMuted,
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
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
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
 * Subtle layered plum pill/rounded secondary action button.
 */
@Composable
fun CinemaSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    iconTint: Color = CinemaViolet,
    borderColor: Color = CinemaBorderSubtle,
    height: Dp = 50.dp,
    shape: Shape = RoundedCornerShape(26.dp)
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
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
 * Emerald green ONLY presence/voice chip ("● Presença: você está online", "● Taylor falando").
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
            .background(CinemaPresenceGreenContainer.copy(alpha = 0.92f))
            .border(1.dp, CinemaPresenceGreen.copy(alpha = 0.48f), RoundedCornerShape(50))
            .padding(horizontal = 11.dp, vertical = 5.dp),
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
 * Glowing Cyan ONLY synchronization chip ("● Em sincronia", "● Sincronizado • ao vivo").
 */
@Composable
fun CinemaSyncChip(
    text: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    if (highlighted) {
        Row(
            modifier = modifier
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = CinemaSyncCyanBright.copy(alpha = 0.55f),
                    spotColor = CinemaSyncCyanBright.copy(alpha = 0.55f)
                )
                .clip(RoundedCornerShape(50))
                .background(CinemaSyncCyanPillBrush)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = CinemaSyncCyanDark,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    } else {
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(50))
                .background(CinemaSyncCyanContainer.copy(alpha = 0.92f))
                .border(1.dp, CinemaSyncCyan.copy(alpha = 0.52f), RoundedCornerShape(50))
                .padding(horizontal = 11.dp, vertical = 5.dp),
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
 * Consistent dark plum input field colors (#2B1838 container + #3D2450 border).
 */
@Composable
fun cinemaTextFieldColors(
    focusColor: Color = CinemaCoral
): TextFieldColors {
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = focusColor,
        unfocusedBorderColor = CinemaBorderSubtle,
        focusedContainerColor = CinemaPlumSurfaceRaised.copy(alpha = 0.85f),
        unfocusedContainerColor = CinemaPlumSurfaceRaised.copy(alpha = 0.65f),
        focusedLabelColor = focusColor,
        unfocusedLabelColor = CinemaTextSecondary,
        focusedTextColor = CinemaTextPrimary,
        unfocusedTextColor = CinemaTextPrimary,
        cursorColor = focusColor,
        focusedPlaceholderColor = CinemaTextMuted,
        unfocusedPlaceholderColor = CinemaTextMuted
    )
}
