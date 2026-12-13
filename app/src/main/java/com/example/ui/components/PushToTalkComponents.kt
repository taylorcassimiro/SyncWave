package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicNone
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.AudioRouteState
import com.example.audio.PttTelemetryState
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SignalEmerald

@Composable
fun FloatingPushToTalkButton(
    telemetry: PttTelemetryState,
    enabled: Boolean = true,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentStart by rememberUpdatedState(onPressStart)
    val currentEnd by rememberUpdatedState(onPressEnd)
    val currentEnabled by rememberUpdatedState(enabled)

    val isLive = enabled && telemetry.isTransmitting
    val scale by animateFloatAsState(
        targetValue = if (isLive) 1.04f + (telemetry.voiceLevel * 0.08f) else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "voice_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isLive) SignalEmerald else ObsidianSurfaceElevated,
        animationSpec = tween(160),
        label = "voice_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> ObsidianOutline
            isLive -> SignalEmerald
            else -> AcousticCyan.copy(alpha = 0.6f)
        },
        animationSpec = tween(160),
        label = "voice_border"
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .alpha(if (enabled) 1f else 0.65f)
            .testTag("floating_ptt_button")
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        if (!currentEnabled) {
                            currentStart()
                            return@detectTapGestures
                        }
                        currentStart()
                        try {
                            tryAwaitRelease()
                        } finally {
                            currentEnd()
                        }
                    }
                )
            },
        shape = RoundedCornerShape(28.dp),
        color = bgColor,
        shadowElevation = if (isLive) 16.dp else 8.dp
    ) {
        Row(
            modifier = Modifier
                .border(1.5.dp, borderColor, RoundedCornerShape(28.dp))
                .padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            !enabled -> Color.White.copy(alpha = 0.08f)
                            isLive -> Color.Black.copy(alpha = 0.18f)
                            else -> AcousticCyan.copy(alpha = 0.14f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        !enabled -> Icons.Filled.MicOff
                        isLive -> Icons.Filled.Mic
                        else -> Icons.Filled.MicNone
                    },
                    contentDescription = if (enabled) "Segurar para Falar" else "Áudio bloqueado",
                    tint = when {
                        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
                        isLive -> Color.Black
                        else -> AcousticCyan
                    },
                    modifier = Modifier.size(18.dp)
                )
            }

            Column {
                Text(
                    text = when {
                        !enabled -> "Áudio bloqueado"
                        isLive -> "NO AR • FALANDO"
                        else -> "Segurar para Falar"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isLive) Color.Black else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                if (isLive) {
                    Spacer(modifier = Modifier.height(2.dp))
                    VoiceSpectrumVisualizer(
                        bars = telemetry.spectrumBars,
                        barColor = Color.Black.copy(alpha = 0.78f),
                        maxBarHeightDp = 12f
                    )
                } else {
                    Text(
                        text = if (enabled) "Voz da sala" else "Sem permissão de voz",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun CompactOverlayPttButton(
    telemetry: PttTelemetryState,
    enabled: Boolean = true,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentStart by rememberUpdatedState(onPressStart)
    val currentEnd by rememberUpdatedState(onPressEnd)
    val currentEnabled by rememberUpdatedState(enabled)
    val isLive = enabled && telemetry.isTransmitting

    val ringSize by animateDpAsState(
        targetValue = if (isLive) (58 + (telemetry.voiceLevel * 12)).dp else 54.dp,
        animationSpec = spring(stiffness = 600f),
        label = "compact_voice_size"
    )

    Box(
        modifier = modifier
            .size(68.dp)
            .alpha(if (enabled) 1f else 0.55f)
            .testTag("fullscreen_ptt_button")
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        if (!currentEnabled) {
                            currentStart()
                            return@detectTapGestures
                        }
                        currentStart()
                        try {
                            tryAwaitRelease()
                        } finally {
                            currentEnd()
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (isLive) {
            Box(
                modifier = Modifier
                    .size(ringSize)
                    .clip(CircleShape)
                    .background(SignalEmerald.copy(alpha = 0.28f))
            )
        }
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(
                    if (isLive) SignalEmerald
                    else Color.Black.copy(alpha = 0.62f)
                )
                .border(
                    width = 1.5.dp,
                    color = when {
                        !enabled -> Color.White.copy(alpha = 0.28f)
                        isLive -> Color.White
                        else -> SignalEmerald.copy(alpha = 0.75f)
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when {
                    !enabled -> Icons.Filled.MicOff
                    isLive -> Icons.Filled.Mic
                    else -> Icons.Filled.MicNone
                },
                contentDescription = if (enabled) "Segurar para Falar em Tela Cheia" else "Áudio bloqueado",
                tint = if (isLive) Color.Black else Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun VoiceSpectrumVisualizer(
    bars: List<Float>,
    barColor: Color = SignalEmerald,
    maxBarHeightDp: Float = 20f,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.height(maxBarHeightDp.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        bars.forEach { level ->
            val animatedHeight by animateFloatAsState(
                targetValue = (level.coerceIn(0.12f, 1f) * maxBarHeightDp),
                animationSpec = tween(durationMillis = 75),
                label = "spectrum_bar"
            )
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(animatedHeight.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
fun PulsingSpeakingDot(
    isSpeaking: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "speaking_pulse")
    val pulseScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_scale"
    )

    Box(
        modifier = modifier.size(14.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isSpeaking) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(SignalEmerald.copy(alpha = 0.42f))
            )
        }
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (isSpeaking) SignalEmerald else Color.White.copy(alpha = 0.35f))
        )
    }
}

@Composable
fun AudioHiFiStatusPill(
    routeState: AudioRouteState,
    modifier: Modifier = Modifier
) {
    val pillBrush = Brush.horizontalGradient(
        colors = listOf(
            SignalEmerald.copy(alpha = 0.16f),
            AcousticCyan.copy(alpha = 0.14f)
        )
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(pillBrush)
            .border(1.dp, SignalEmerald.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (routeState.isBluetoothA2dp) Icons.Filled.BluetoothAudio else Icons.Filled.Headphones,
            contentDescription = "Saída de áudio",
            tint = SignalEmerald,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = if (routeState.isBluetoothA2dp) "Bluetooth Estéreo" else "Áudio Estéreo",
            style = MaterialTheme.typography.labelSmall,
            color = SignalEmerald
        )
    }
}
