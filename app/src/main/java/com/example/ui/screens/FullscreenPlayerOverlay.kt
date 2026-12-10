package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FullscreenExit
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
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
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.audio.PttTelemetryState
import com.example.data.RoomParticipant
import com.example.ui.components.CompactOverlayPttButton
import com.example.ui.components.PulsingSpeakingDot
import com.example.ui.theme.SignalEmerald
import kotlinx.coroutines.delay

/**
 * 100% Borderless Fullscreen Video Mode with Discord-style minimal overlays:
 * - System bars hidden via WindowInsetsControllerCompat
 * - LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES for true edge-to-edge display
 * - Top-left: minimalist transparent vertical participant list with pulsing green PTT indicators
 * - Bottom-right: compact semi-transparent PTT button + discreet exit fullscreen button,
 *   auto-dimming after 3 seconds of inactivity.
 */
@OptIn(UnstableApi::class)
@Composable
fun FullscreenPlayerOverlay(
    exoPlayer: ExoPlayer?,
    participants: List<RoomParticipant>,
    pttTelemetry: PttTelemetryState,
    isZoomFill: Boolean,
    onPttStart: () -> Unit,
    onPttEnd: () -> Unit,
    onExitFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    BackHandler(enabled = true) {
        onExitFullscreen()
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

    // Auto-fade bottom-right controls after 3 seconds without touch
    var lastTouchTimestamp by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isIdleDimmed by remember { mutableStateOf(false) }

    LaunchedEffect(lastTouchTimestamp, pttTelemetry.isTransmitting) {
        if (pttTelemetry.isTransmitting) {
            isIdleDimmed = false
        } else {
            isIdleDimmed = false
            delay(3_000L)
            isIdleDimmed = true
        }
    }

    val controlsAlpha by animateFloatAsState(
        targetValue = when {
            pttTelemetry.isTransmitting -> 0.96f
            isIdleDimmed -> 0.24f
            else -> 0.86f
        },
        animationSpec = tween(durationMillis = 380),
        label = "fullscreen_controls_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    lastTouchTimestamp = System.currentTimeMillis()
                }
            }
    ) {
        // 100% Fullscreen Video Surface
        if (exoPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = if (isZoomFill) {
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        } else {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                        keepScreenOn = true
                        player = exoPlayer
                    }
                },
                update = { view ->
                    view.resizeMode = if (isZoomFill) {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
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

        // Top-Left ONLY: Minimalist transparent vertical participant list (Discord style)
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
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (speaking) SignalEmerald.copy(alpha = 0.22f)
                            else Color.Black.copy(alpha = 0.28f)
                        )
                        .border(
                            width = if (speaking) 1.dp else 0.5.dp,
                            color = if (speaking) SignalEmerald else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    PulsingSpeakingDot(isSpeaking = speaking)
                    Text(
                        text = participant.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (speaking) Color.White else Color.White.copy(alpha = 0.78f),
                        fontWeight = if (speaking) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        // Bottom-Right ONLY: Compact semi-transparent PTT button + discreet Exit Fullscreen button
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 22.dp)
                .alpha(controlsAlpha),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = {
                    lastTouchTimestamp = System.currentTimeMillis()
                    onExitFullscreen()
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.52f))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                    .testTag("exit_fullscreen_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.FullscreenExit,
                    contentDescription = "Sair da Tela Cheia",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            CompactOverlayPttButton(
                telemetry = pttTelemetry,
                onPressStart = {
                    lastTouchTimestamp = System.currentTimeMillis()
                    onPttStart()
                },
                onPressEnd = {
                    lastTouchTimestamp = System.currentTimeMillis()
                    onPttEnd()
                }
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
