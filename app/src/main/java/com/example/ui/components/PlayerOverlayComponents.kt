package com.example.ui.components

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import com.example.data.RoomChatMessage
import com.example.data.VideoResizeMode
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaAmberSoft
import com.example.ui.theme.CinemaBorderSubtle
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCoralAmberBrush
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaPlumVoid
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
fun VideoResizeMode.toExoPlayerResizeMode(): Int = when (this) {
    VideoResizeMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    VideoResizeMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    VideoResizeMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
}

/**
 * Brief translucent center-top badge displaying the selected aspect ratio / resize mode
 * ("Modo: Mostrar inteiro" / "Preencher tela" / "Esticar") for 1.5 seconds whenever cycled.
 */
@Composable
fun ResizeModeIndicatorBadge(
    mode: VideoResizeMode,
    triggerTick: Int,
    modifier: Modifier = Modifier
) {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(triggerTick) {
        if (triggerTick > 0) {
            visible = true
            delay(1_500L)
            visible = false
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = tween(180)),
        exit = fadeOut(tween(260)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(CinemaPlumVoid.copy(alpha = 0.86f))
                .border(1.dp, CinemaAmber.copy(alpha = 0.58f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 7.dp)
                .testTag("resize_mode_badge"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AspectRatio,
                contentDescription = null,
                tint = CinemaAmber,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Modo: ${mode.label}",
                style = MaterialTheme.typography.labelLarge,
                color = CinemaTextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * Rave-style floating chat overlay rendered on top of the video player surface.
 */
@Composable
fun RaveFloatingChatOverlay(
    messages: List<RoomChatMessage>,
    onMessageExpired: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeMessages = messages.takeLast(3)
    if (activeMessages.isEmpty()) return

    Column(
        modifier = modifier.widthIn(max = 360.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.Start
    ) {
        activeMessages.forEach { message ->
            key(message.id) {
                RaveFloatingMessagePill(
                    message = message,
                    onExpired = { onMessageExpired(message.id) }
                )
            }
        }
    }
}

@Composable
private fun RaveFloatingMessagePill(
    message: RoomChatMessage,
    onExpired: () -> Unit
) {
    val currentOnExpired by rememberUpdatedState(onExpired)
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(message.id) {
        visible = true
        delay(5_620L)
        visible = false
        delay(380L)
        currentOnExpired()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + slideInVertically(
            initialOffsetY = { it / 3 },
            animationSpec = tween(220)
        ),
        exit = fadeOut(tween(380))
    ) {
        val formattedText = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontWeight = FontWeight.Bold,
                    color = CinemaAmberSoft
                )
            ) {
                append(message.senderName)
            }
            withStyle(
                SpanStyle(
                    fontWeight = FontWeight.Normal,
                    color = CinemaTextPrimary
                )
            ) {
                append(": ")
                append(message.text)
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(CinemaPlumVoid.copy(alpha = 0.78f))
                .border(0.75.dp, CinemaAmber.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                .padding(horizontal = 13.dp, vertical = 8.dp)
                .testTag("floating_chat_pill")
        ) {
            Text(
                text = formattedText,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3
            )
        }
    }
}

/**
 * Sleek Session Chat input bar matching Mockup #2 Right ("+ Escreva uma mensagem..." + Coral-Amber send button).
 */
@Composable
fun RoomChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    isTranslucentHud: Boolean,
    inputTestTag: String,
    sendTestTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onQuickHeartClick: (() -> Unit)? = null,
    disabledPlaceholder: String = "Chat pausado para você"
) {
    val containerColor = if (isTranslucentHud) {
        CinemaPlumVoid.copy(alpha = 0.84f)
    } else {
        CinemaPlumSurfaceRaised
    }
    val borderColor = if (isTranslucentHud) {
        CinemaCoral.copy(alpha = 0.42f)
    } else {
        CinemaBorderSubtle
    }
    val canSend = enabled && value.isNotBlank()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(28.dp))
            .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (onQuickHeartClick != null && enabled) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable(onClick = onQuickHeartClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Enviar reação rápida",
                    tint = CinemaTextSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 40.dp)
                .padding(start = if (onQuickHeartClick == null) 8.dp else 2.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty() || !enabled) {
                Text(
                    text = if (enabled) "Escreva uma mensagem..." else disabledPlaceholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CinemaTextMuted
                )
            }
            if (enabled) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = CinemaTextPrimary),
                    cursorBrush = SolidColor(CinemaCoral),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (canSend) onSend()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(inputTestTag)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .then(
                    if (canSend) {
                        Modifier.background(CinemaCoralAmberBrush)
                    } else {
                        Modifier.background(Color.White.copy(alpha = 0.10f))
                    }
                )
                .clickable(enabled = canSend) { onSend() }
                .testTag(sendTestTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Enviar mensagem",
                tint = if (canSend) Color.White else CinemaTextMuted,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}
