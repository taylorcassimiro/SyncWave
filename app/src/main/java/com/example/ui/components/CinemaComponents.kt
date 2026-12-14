package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreHoriz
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Baloo2FontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.SyncWaveColors

/**
 * Official SyncWave brand mark (.logo-badge: 46dp, 15dp radius, 1.5dp Line border).
 */
@Composable
fun SyncWaveOfficialLogoMark(
    size: Dp = 46.dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 15.dp,
    showGlowRing: Boolean = false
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
                        ambientColor = SyncWaveColors.Coral.copy(alpha = 0.35f),
                        spotColor = SyncWaveColors.Violet.copy(alpha = 0.35f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .border(1.5.dp, SyncWaveColors.Line, shape),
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
 * Stylized warm Coral -> Amber "SyncWave" wordmark in Baloo 2 ExtraBold with cyan spark ✦.
 */
@Composable
fun SyncWaveWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 36.sp,
    showSparkles: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        brush = SyncWaveColors.GradWordmark,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                ) {
                    append("SyncWave")
                }
                if (showSparkles) {
                    withStyle(
                        SpanStyle(
                            color = SyncWaveColors.Cyan,
                            fontFamily = Baloo2FontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (fontSize.value * 0.45f).sp
                        )
                    ) {
                        append("✦")
                    }
                }
            },
            fontSize = fontSize
        )
    }
}

/**
 * Full-bleed deep plum canvas matching HTML `.phone` / `body`:
 * vertical gradient #2A1236 -> Plum900 (34%) with soft radial coral/violet glows.
 */
@Composable
fun CinemaAmbientBackdrop(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopCenter,
    warmGlowAlpha: Float = 0.14f,
    coolGlowAlpha: Float = 0.15f,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SyncWaveColors.GradAppBackground)
            .drawBehind {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SyncWaveColors.Coral.copy(alpha = warmGlowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.12f, h * 0.02f),
                        radius = (w * 0.85f).coerceAtLeast(1f)
                    ),
                    radius = (w * 0.85f).coerceAtLeast(1f),
                    center = Offset(w * 0.12f, h * 0.02f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SyncWaveColors.Violet.copy(alpha = coolGlowAlpha),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.92f, h * 0.12f),
                        radius = (w * 0.80f).coerceAtLeast(1f)
                    ),
                    radius = (w * 0.80f).coerceAtLeast(1f),
                    center = Offset(w * 0.92f, h * 0.12f)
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
 * Standardized SyncWave Card (.card):
 * 24.dp corner radius, 1.5.dp SyncWaveColors.Line border, Plum800 surface (or Plum700 raised).
 */
@Composable
fun CinemaSurfaceCard(
    modifier: Modifier = Modifier,
    level: CinemaSurfaceLevel = CinemaSurfaceLevel.Base,
    cornerRadius: Dp = 24.dp,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(15.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = when (level) {
        CinemaSurfaceLevel.Base -> Brush.verticalGradient(
            colors = listOf(SyncWaveColors.Plum800, SyncWaveColors.Plum800)
        )
        CinemaSurfaceLevel.Raised -> Brush.verticalGradient(
            colors = listOf(SyncWaveColors.Plum800, SyncWaveColors.Plum850)
        )
        CinemaSurfaceLevel.WarmHighlight -> Brush.linearGradient(
            colors = listOf(
                SyncWaveColors.Coral.copy(alpha = 0.16f),
                SyncWaveColors.Violet.copy(alpha = 0.14f)
            )
        )
    }
    val resolvedBorder = borderColor ?: when (level) {
        CinemaSurfaceLevel.WarmHighlight -> SyncWaveColors.Coral.copy(alpha = 0.55f)
        else -> SyncWaveColors.Line
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgBrush)
            .border(1.5.dp, resolvedBorder, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Standardized Pill Tabs (.pill-tabs):
 * CircleShape container (Plum950 55%, 1.5dp Line border, 5dp padding),
 * active tab gets Coral -> Coral2 -> Amber gradient + soft coral shadow.
 */
@Composable
fun SyncWavePillTabs(
    tabs: List<Pair<String, ImageVector?>>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(SyncWaveColors.Plum950.copy(alpha = 0.55f))
            .border(1.5.dp, SyncWaveColors.Line, CircleShape)
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        tabs.forEachIndexed { index, (label, icon) ->
            val selected = index == selectedIndex
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .then(
                        if (selected) {
                            Modifier.shadow(
                                elevation = 10.dp,
                                shape = CircleShape,
                                ambientColor = SyncWaveColors.Coral.copy(alpha = 0.42f),
                                spotColor = SyncWaveColors.Coral.copy(alpha = 0.42f)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(CircleShape)
                    .background(
                        if (selected) SyncWaveColors.GradCta
                        else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .clickable { onSelectTab(index) }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) Color.White else SyncWaveColors.Ink2,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) Color.White else SyncWaveColors.Ink2,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Primary CTA Gradient Button (.btn-cta):
 * CircleShape, Coral -> Coral2 -> Amber gradient, white Black text, soft coral shadow.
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
    shape: Shape = CircleShape
) {
    val active = enabled && !isLoading
    val backgroundBrush = if (active) {
        SyncWaveColors.GradCta
    } else {
        Brush.horizontalGradient(
            colors = listOf(SyncWaveColors.Plum700, SyncWaveColors.Plum800)
        )
    }
    val contentColor = if (active) Color.White else SyncWaveColors.Ink3

    Surface(
        modifier = modifier
            .height(height)
            .then(
                if (active) {
                    Modifier.shadow(
                        elevation = 12.dp,
                        shape = shape,
                        ambientColor = SyncWaveColors.Coral.copy(alpha = 0.42f),
                        spotColor = SyncWaveColors.Coral.copy(alpha = 0.42f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(backgroundBrush)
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
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Secondary Violet Button (.btn-ghost):
 * CircleShape, 1.8.dp Violet border, Violet 10% fill, Ink Black text.
 */
@Composable
fun CinemaSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    iconTint: Color = SyncWaveColors.Ink,
    borderColor: Color = SyncWaveColors.Violet,
    height: Dp = 52.dp,
    shape: Shape = CircleShape
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        border = BorderStroke(
            width = 1.8.dp,
            color = if (enabled) borderColor else SyncWaveColors.Line
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = SyncWaveColors.Violet.copy(alpha = 0.10f),
            contentColor = SyncWaveColors.Ink,
            disabledContainerColor = SyncWaveColors.Plum800.copy(alpha = 0.45f),
            disabledContentColor = SyncWaveColors.Ink3
        ),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.65f)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (enabled) iconTint else SyncWaveColors.Ink3,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Black
            ),
            color = if (enabled) SyncWaveColors.Ink else SyncWaveColors.Ink3,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Dashed Cyan Button (.btn-dashed):
 * CircleShape, 1.8.dp dashed Cyan stroke, Cyan Black text (used for Quick Guest Entry).
 */
@Composable
fun SyncWaveDashedCyanButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    height: Dp = 54.dp
) {
    val strokeColor = if (enabled) SyncWaveColors.Cyan else SyncWaveColors.Line
    val textColor = if (enabled) SyncWaveColors.Cyan else SyncWaveColors.Ink3
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 1.8.dp.toPx()
            val inset = strokePx / 2f
            drawRoundRect(
                color = strokeColor,
                topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(
                    width = size.width - strokePx,
                    height = size.height - strokePx
                ),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                style = Stroke(
                    width = strokePx,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                )
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.padding(horizontal = 18.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Black
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Danger Action Button (.danger-btn):
 * CircleShape, 1.8.dp Danger 65% border, Danger 8% fill, DangerSoft Black text.
 */
@Composable
fun SyncWaveDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    height: Dp = 52.dp
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        border = BorderStroke(1.8.dp, SyncWaveColors.Danger.copy(alpha = 0.65f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = SyncWaveColors.Danger.copy(alpha = 0.08f),
            contentColor = SyncWaveColors.DangerSoft
        ),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = modifier.height(height)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = SyncWaveColors.DangerSoft,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            ),
            color = SyncWaveColors.DangerSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Standardized Field (.field):
 * 18.dp rounded corners, Plum800 background, 1.5.dp Line border,
 * top label in Ink3 (12.5.sp Black), leading icon in VioletSoft, value in Ink (16.sp ExtraBold).
 */
@Composable
fun SyncWaveLabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SyncWaveColors.Plum800)
            .border(1.5.dp, SyncWaveColors.Line, shape)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = label,
                tint = SyncWaveColors.VioletSoft,
                modifier = Modifier
                    .padding(top = if (singleLine) 0.dp else 4.dp)
                    .size(21.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = NunitoFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Black
                ),
                color = SyncWaveColors.Ink3
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = NunitoFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = SyncWaveColors.Ink3.copy(alpha = 0.78f),
                        maxLines = if (singleLine) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = maxLines,
                    visualTransformation = visualTransformation,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = NunitoFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SyncWaveColors.Ink
                    ),
                    cursorBrush = SolidColor(SyncWaveColors.Coral),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (trailingContent != null) {
            trailingContent()
        }
    }
}

/**
 * Rounded Room Top Bar (.roombar):
 * Plum950 50% bg, 1.5.dp Line border, 20.dp corners, back button, centered Baloo 2 title, trailing button.
 */
@Composable
fun SyncWaveRoomTopBar(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: ImageVector = Icons.Filled.MoreHoriz,
    trailingContentDescription: String = "Opções da sala",
    onTrailingClick: (() -> Unit)? = null,
    trailingExtra: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SyncWaveColors.Plum950.copy(alpha = 0.55f))
            .border(1.5.dp, SyncWaveColors.Line, shape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onBackClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Voltar",
                tint = SyncWaveColors.Ink2,
                modifier = Modifier.size(21.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = Baloo2FontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = SyncWaveColors.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Box(contentAlignment = Alignment.Center) {
            if (onTrailingClick != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTrailingClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = trailingContentDescription,
                        tint = SyncWaveColors.Ink2,
                        modifier = Modifier.size(21.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(40.dp))
            }
            if (trailingExtra != null) {
                trailingExtra()
            }
        }
    }
}

/**
 * Custom SyncWave Switch matching CSS `.switch` (56dp x 32dp, Green gradient when ON).
 */
@Composable
fun SyncWaveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 26.dp else 3.dp,
        animationSpec = tween(180),
        label = "sw_thumb_offset"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) Color.White else SyncWaveColors.SwitchThumbOff,
        animationSpec = tween(180),
        label = "sw_thumb_color"
    )
    Box(
        modifier = modifier
            .size(width = 56.dp, height = 32.dp)
            .clip(CircleShape)
            .background(
                if (checked) SyncWaveColors.GradVoiceIdle
                else Brush.horizontalGradient(listOf(SyncWaveColors.Plum700, SyncWaveColors.Plum700))
            )
            .then(
                if (!checked) Modifier.border(1.5.dp, SyncWaveColors.Line, CircleShape)
                else Modifier
            )
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

/**
 * Semantic Badge — Green ONLY for presence/online (.badge.presence).
 */
@Composable
fun CinemaPresenceChip(
    text: String,
    modifier: Modifier = Modifier,
    pulsing: Boolean = false
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(SyncWaveColors.Green.copy(alpha = 0.14f))
            .border(1.5.dp, SyncWaveColors.Green.copy(alpha = 0.50f), CircleShape)
            .padding(horizontal = 13.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (pulsing) {
            PulsingSpeakingDot(isSpeaking = true, dotColor = SyncWaveColors.Green)
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(SyncWaveColors.Green)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = SyncWaveColors.Green,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Semantic Badge — Amber ONLY for active speaking / highlight.
 */
@Composable
fun SyncWaveSpeakingChip(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(SyncWaveColors.Amber.copy(alpha = 0.16f))
            .border(1.5.dp, SyncWaveColors.Amber.copy(alpha = 0.58f), CircleShape)
            .padding(horizontal = 13.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        PulsingSpeakingDot(isSpeaking = true, dotColor = SyncWaveColors.Amber)
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = SyncWaveColors.Amber,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Semantic Badge — Cyan ONLY for synchronization (.badge.sync).
 */
@Composable
fun CinemaSyncChip(
    text: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = true
) {
    if (highlighted) {
        Row(
            modifier = modifier
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = SyncWaveColors.Cyan.copy(alpha = 0.35f),
                    spotColor = SyncWaveColors.Cyan.copy(alpha = 0.35f)
                )
                .clip(CircleShape)
                .background(SyncWaveColors.Cyan)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(SyncWaveColors.SyncInk)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                color = SyncWaveColors.SyncInk,
                maxLines = 1
            )
        }
    } else {
        Row(
            modifier = modifier
                .clip(CircleShape)
                .background(SyncWaveColors.Cyan.copy(alpha = 0.15f))
                .border(1.5.dp, SyncWaveColors.Cyan.copy(alpha = 0.52f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Sync,
                contentDescription = null,
                tint = SyncWaveColors.Cyan,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                color = SyncWaveColors.Cyan,
                maxLines = 1
            )
        }
    }
}

/**
 * Violet Support Badge (.badge.violet).
 */
@Composable
fun SyncWaveVioletBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(SyncWaveColors.Violet.copy(alpha = 0.18f))
            .border(1.5.dp, SyncWaveColors.Violet.copy(alpha = 0.55f), CircleShape)
            .padding(horizontal = 13.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = SyncWaveColors.VioletSoft,
            maxLines = 1
        )
    }
}

/**
 * Coral Accent Badge (.badge.coral).
 */
@Composable
fun SyncWaveCoralBadge(
    text: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(SyncWaveColors.Coral.copy(alpha = 0.16f))
            .border(1.5.dp, SyncWaveColors.Coral.copy(alpha = 0.55f), CircleShape)
            .padding(horizontal = 13.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = SyncWaveColors.CoralSoft,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = SyncWaveColors.CoralSoft,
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
            .background(SyncWaveColors.Amber.copy(alpha = 0.16f))
            .border(1.5.dp, SyncWaveColors.Amber.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = formatted,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = SyncWaveColors.Amber
        )
    }
}

/**
 * Consistent dark plum input field colors (Plum800 container + Line border + Ink3 label).
 */
@Composable
fun cinemaTextFieldColors(
    focusColor: Color = SyncWaveColors.Coral
): TextFieldColors {
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = focusColor,
        unfocusedBorderColor = SyncWaveColors.Line,
        focusedContainerColor = SyncWaveColors.Plum800,
        unfocusedContainerColor = SyncWaveColors.Plum800,
        focusedLabelColor = focusColor,
        unfocusedLabelColor = SyncWaveColors.Ink3,
        focusedTextColor = SyncWaveColors.Ink,
        unfocusedTextColor = SyncWaveColors.Ink,
        cursorColor = focusColor,
        focusedPlaceholderColor = SyncWaveColors.Ink3,
        unfocusedPlaceholderColor = SyncWaveColors.Ink3
    )
}

/**
 * Snackbar posicionado no topo da tela para nunca cobrir "Segurar para falar",
 * campo de chat ou barra de navegação inferior.
 */
@Composable
fun SyncWaveTopSnackbarHost(
    hostState: androidx.compose.material3.SnackbarHostState,
    modifier: Modifier = Modifier
) {
    androidx.compose.material3.SnackbarHost(
        hostState = hostState,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) { data ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(SyncWaveColors.Plum700)
                .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                color = SyncWaveColors.Ink,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
