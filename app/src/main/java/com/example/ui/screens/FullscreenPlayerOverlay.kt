package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.audio.PttTelemetryState
import com.example.data.RoomChatMessage
import com.example.data.RoomParticipant
import com.example.data.VideoResizeMode
import com.example.ui.components.CompactOverlayPttButton
import com.example.ui.components.PulsingSpeakingDot
import com.example.ui.components.RaveFloatingChatOverlay
import com.example.ui.components.ResizeModeIndicatorBadge
import com.example.ui.components.RoomChatInputBar
import com.example.ui.components.toExoPlayerResizeMode
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCoralAmberBrush
import com.example.ui.theme.CinemaInkOnAccent
import com.example.ui.theme.CinemaPlumVoid
import com.example.ui.theme.CinemaPresenceGreen
import com.example.ui.theme.CinemaTextPrimary
import kotlinx.coroutines.delay

/**
 * Cinema Fullscreen Video Player:
 * - Tap anywhere on the video toggles all HUD controls on/off.
 * - Controls auto-hide after 3.5 seconds of inactivity (except while holding mic or typing in chat).
 * - When visible: large centered Coral->Amber Play/Pause button (permission-gated), aspect-ratio toggle,
 *   chat toggle, hold-to-talk mic button, participants presence pills, and exit fullscreen button.
 * - When hidden: EVERY UI element is hidden EXCEPT incoming floating chat message pills.
 */
@OptIn(UnstableApi::class)
@Composable
fun FullscreenPlayerOverlay(
    exoPlayer: ExoPlayer?,
    isPlaying: Boolean,
    participants: List<RoomParticipant>,
    pttTelemetry: PttTelemetryState,
    canPauseVideo: Boolean,
    canChat: Boolean,
    canSpeak: Boolean,
    videoResizeMode: VideoResizeMode,
    resizeBadgeTick: Int,
    floatingChatMessages: List<RoomChatMessage>,
    chatDraft: String,
    onTogglePlayPause: () -> Unit,
    onCycleResizeMode: () -> Unit,
    onChatDraftChange: (String) -> Unit,
    onSendChatMessage: () -> Unit,
    onDismissChatMessage: (String) -> Unit,
    onPttStart: () -> Unit,
    onPttEnd: () -> Unit,
    onExitFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showControls by remember { mutableStateOf(true) }
    var showChatInput by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableLongStateOf(System.currentTimeMillis()) }

    fun touchControls() {
        showControls = true
        interactionTick = System.currentTimeMillis()
    }

    BackHandler(enabled = true) {
        if (showChatInput) {
            showChatInput = false
            interactionTick = System.currentTimeMillis()
        } else {
            onExitFullscreen()
        }
    }

    // Configure 100% borderless immersive fullscreen + cutout short edges
    DisposableEffect(context) {
        val activity = context.findActivity()
        val window = activity?.window
        val previousCutoutMode = window?.attributes?.layoutInDisplayCutoutMode

        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }

        onDispose {
            if (window != null) {
                if (previousCutoutMode != null) {
                    window.attributes = window.attributes.apply {
                        layoutInDisplayCutoutMode = previousCutoutMode
                    }
                }
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val controller = WindowInsetsControllerCompat(window, window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Auto-hide HUD controls after 3.5 seconds of inactivity (unless holding mic or typing in chat)
    LaunchedEffect(showControls, interactionTick, pttTelemetry.isTransmitting, showChatInput) {
        if (showControls && !pttTelemetry.isTransmitting && !showChatInput) {
            delay(3_500L)
            showControls = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Fullscreen Video Surface (defaults to RESIZE_MODE_FIT so video is never cropped)
        if (exoPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = videoResizeMode.toExoPlayerResizeMode()
                        keepScreenOn = true
                        player = exoPlayer
                    }
                },
                update = { view ->
                    view.resizeMode = videoResizeMode.toExoPlayerResizeMode()
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                onRelease = { view ->
                    view.player = null
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Fullscreen tap surface behind HUD controls: tapping anywhere toggles all HUD controls on/off
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            if (showControls) {
                                showControls = false
                                showChatInput = false
                            } else {
                                touchControls()
                            }
                        }
                    )
                }
                .testTag("fullscreen_tap_surface")
        )

        // All Cinema HUD Controls (completely hidden when showControls == false)
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(260)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CinemaPlumVoid.copy(alpha = 0.28f))
            ) {
                // Top-Left: Compact participant presence list (Green strictly for presence)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 18.dp, top = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    participants.forEach { participant ->
                        val speaking = participant.isSpeaking
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (speaking) CinemaPresenceGreen.copy(alpha = 0.22f)
                                    else CinemaPlumVoid.copy(alpha = 0.56f)
                                )
                                .border(
                                    width = if (speaking) 1.dp else 0.7.dp,
                                    color = if (speaking) CinemaPresenceGreen else Color.White.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(50)
                                )
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            PulsingSpeakingDot(isSpeaking = speaking)
                            Text(
                                text = participant.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (speaking) CinemaTextPrimary else CinemaTextPrimary.copy(alpha = 0.85f),
                                fontWeight = if (speaking) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                // Center: Large Coral->Amber Play / Pause button (shown when user has pause permission)
                if (canPauseVideo) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(82.dp)
                            .clip(CircleShape)
                            .background(CinemaCoralAmberBrush)
                            .border(2.dp, Color.White.copy(alpha = 0.34f), CircleShape)
                            .clickable {
                                touchControls()
                                onTogglePlayPause()
                            }
                            .testTag("fullscreen_center_play_pause_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar vídeo" else "Reproduzir vídeo",
                            tint = CinemaInkOnAccent,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                // Center-Top: Resize Mode indicator ("Modo: Ajustar" / "Zoom" / "Esticar")
                ResizeModeIndicatorBadge(
                    mode = videoResizeMode,
                    triggerTick = resizeBadgeTick,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 24.dp)
                )

                // Bottom-Right HUD: Chat toggle + Aspect Ratio toggle + Exit Fullscreen + Mic
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = 20.dp,
                            bottom = if (showChatInput) 82.dp else 22.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = {
                            touchControls()
                            showChatInput = !showChatInput
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (showChatInput) CinemaCoral.copy(alpha = 0.28f)
                                else CinemaPlumVoid.copy(alpha = 0.68f)
                            )
                            .border(
                                1.dp,
                                if (showChatInput) CinemaCoral else Color.White.copy(alpha = 0.28f),
                                CircleShape
                            )
                            .testTag("fullscreen_chat_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (showChatInput) Icons.Filled.Close else Icons.Filled.ChatBubbleOutline,
                            contentDescription = if (showChatInput) "Fechar chat" else "Abrir chat na tela cheia",
                            tint = if (showChatInput) CinemaCoral else CinemaTextPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            touchControls()
                            onCycleResizeMode()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(CinemaPlumVoid.copy(alpha = 0.68f))
                            .border(1.dp, CinemaAmber.copy(alpha = 0.45f), CircleShape)
                            .testTag("fullscreen_aspect_ratio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AspectRatio,
                            contentDescription = "Alternar proporção (${videoResizeMode.label})",
                            tint = CinemaAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            touchControls()
                            onExitFullscreen()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(CinemaPlumVoid.copy(alpha = 0.68f))
                            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                            .testTag("exit_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FullscreenExit,
                            contentDescription = "Sair da Tela Cheia",
                            tint = CinemaTextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    CompactOverlayPttButton(
                        telemetry = pttTelemetry,
                        enabled = canSpeak,
                        onPressStart = {
                            touchControls()
                            onPttStart()
                        },
                        onPressEnd = {
                            touchControls()
                            onPttEnd()
                        }
                    )
                }

                // Compact Translucent Chat Input Bar at Bottom when toggled in Fullscreen
                AnimatedVisibility(
                    visible = showChatInput,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .imePadding()
                        .navigationBarsPadding()
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    RoomChatInputBar(
                        value = chatDraft,
                        onValueChange = {
                            touchControls()
                            onChatDraftChange(it)
                        },
                        onSend = {
                            touchControls()
                            onSendChatMessage()
                        },
                        isTranslucentHud = true,
                        inputTestTag = "fullscreen_chat_input",
                        sendTestTag = "fullscreen_chat_send_button",
                        enabled = canChat
                    )
                }
            }
        }

        // Bottom-Left: Incoming floating chat pills — ONLY element kept visible when controls are hidden
        RaveFloatingChatOverlay(
            messages = floatingChatMessages,
            onMessageExpired = onDismissChatMessage,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .imePadding()
                .padding(
                    start = 18.dp,
                    end = 120.dp,
                    bottom = if (showControls && showChatInput) 86.dp else 26.dp
                )
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
