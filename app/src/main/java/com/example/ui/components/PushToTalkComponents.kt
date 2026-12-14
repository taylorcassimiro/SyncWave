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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.AudioRouteState
import com.example.audio.PttTelemetryState
import com.example.ui.theme.SyncWaveColors

/**
 * Gesto segurar-para-falar robusto (preserva integralmente a lógica original de PttSessionGate):
 * soltar, cancelar o gesto, sair da composição ou o app ir para segundo plano SEMPRE encerram a fala.
 */
@Composable
private fun Modifier.holdToTalkGesture(
    enabled: Boolean,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit
): Modifier {
    val currentStart by rememberUpdatedState(onPressStart)
    val currentEnd by rememberUpdatedState(onPressEnd)
    val currentEnabled by rememberUpdatedState(enabled)
    var pressed by remember { mutableStateOf(false) }

    fun endIfPressed() {
        if (pressed) {
            pressed = false
            currentEnd()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                endIfPressed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            endIfPressed()
        }
    }

    return this.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val down = awaitPointerEvent(PointerEventPass.Initial).changes
                    .firstOrNull { it.pressed && !it.previousPressed }
                if (down == null) continue
                if (!currentEnabled) continue
                down.consume()
                pressed = true
                currentStart()
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            change?.consume()
                            break
                        }
                    }
                } finally {
                    endIfPressed()
                }
            }
        }
    }
}

/**
 * Full-width Hold-To-Talk Pill Button (.hold-talk / .hold-talk.pressing):
 * - Idle: Green gradient (#1FAE72 -> #3DDC97), soft green shadow, "Segurar para falar"
 * - Pressing / Speaking: Coral -> Amber gradient (#FF7A59 -> #FFB35C), coral shadow,
 *   scale 0.985f, "Falando… solte para parar"
 */
@Composable
fun FullWidthHoldToTalkBar(
    telemetry: PttTelemetryState,
    enabled: Boolean = true,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isHolding by remember { mutableStateOf(false) }
    val isLive = enabled && (isHolding || telemetry.isTransmitting)

    val scale by animateFloatAsState(
        targetValue = if (isLive) 0.985f else 1f,
        animationSpec = spring(stiffness = 520f),
        label = "full_voice_scale"
    )
    val shape = CircleShape

    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .height(58.dp)
            .then(
                if (enabled) {
                    Modifier.shadow(
                        elevation = if (isLive) 14.dp else 10.dp,
                        shape = shape,
                        ambientColor = if (isLive) SyncWaveColors.Coral.copy(alpha = 0.44f) else SyncWaveColors.Green.copy(alpha = 0.36f),
                        spotColor = if (isLive) SyncWaveColors.Coral.copy(alpha = 0.44f) else SyncWaveColors.Green.copy(alpha = 0.36f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(
                when {
                    !enabled -> Brush.horizontalGradient(listOf(SyncWaveColors.Plum800, SyncWaveColors.Plum700))
                    isLive -> SyncWaveColors.GradVoicePressing
                    else -> SyncWaveColors.GradVoiceIdle
                }
            )
            .then(
                if (!enabled) Modifier.border(1.5.dp, SyncWaveColors.Line, shape)
                else Modifier
            )
            .alpha(if (enabled) 1f else 0.65f)
            .testTag("floating_ptt_button")
            .holdToTalkGesture(
                enabled = enabled,
                onPressStart = {
                    isHolding = true
                    onPressStart()
                },
                onPressEnd = {
                    isHolding = false
                    onPressEnd()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 18.dp)
        ) {
            Icon(
                imageVector = when {
                    !enabled -> Icons.Filled.MicOff
                    isLive -> Icons.Filled.Mic
                    else -> Icons.Filled.MicNone
                },
                contentDescription = if (enabled) "Segurar para falar" else "Voz bloqueada",
                tint = if (enabled) Color.White else SyncWaveColors.Ink3,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = when {
                    !enabled -> "Voz pausada pelo anfitrião"
                    isLive -> "Falando… solte para parar"
                    else -> "Segurar para falar"
                },
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black
                ),
                color = if (enabled) Color.White else SyncWaveColors.Ink3
            )
            if (isLive) {
                Spacer(modifier = Modifier.width(12.dp))
                VoiceSpectrumVisualizer(
                    bars = telemetry.spectrumBars,
                    barColor = Color.White,
                    maxBarHeightDp = 16f
                )
            }
        }
    }
}

@Composable
fun FloatingPushToTalkButton(
    telemetry: PttTelemetryState,
    enabled: Boolean = true,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isHolding by remember { mutableStateOf(false) }
    val isLive = enabled && (isHolding || telemetry.isTransmitting)
    val scale by animateFloatAsState(
        targetValue = if (isLive) 0.98f else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "voice_scale"
    )
    val bgBrush = when {
        !enabled -> Brush.horizontalGradient(listOf(SyncWaveColors.Plum700, SyncWaveColors.Plum800))
        isLive -> SyncWaveColors.GradVoicePressing
        else -> SyncWaveColors.GradVoiceIdle
    }

    Box(
        modifier = modifier
            .scale(scale)
            .alpha(if (enabled) 1f else 0.65f)
            .shadow(
                elevation = if (isLive) 14.dp else 10.dp,
                shape = CircleShape,
                ambientColor = if (isLive) SyncWaveColors.Coral.copy(alpha = 0.42f) else SyncWaveColors.Green.copy(alpha = 0.32f),
                spotColor = if (isLive) SyncWaveColors.Coral.copy(alpha = 0.42f) else SyncWaveColors.Green.copy(alpha = 0.32f)
            )
            .clip(CircleShape)
            .background(bgBrush)
            .testTag("floating_ptt_button")
            .holdToTalkGesture(
                enabled = enabled,
                onPressStart = {
                    isHolding = true
                    onPressStart()
                },
                onPressEnd = {
                    isHolding = false
                    onPressEnd()
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = when {
                    !enabled -> Icons.Filled.MicOff
                    isLive -> Icons.Filled.Mic
                    else -> Icons.Filled.MicNone
                },
                contentDescription = if (enabled) "Segurar para falar" else "Voz bloqueada",
                tint = if (enabled) Color.White else SyncWaveColors.Ink3,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = when {
                        !enabled -> "Voz pausada"
                        isLive -> "Falando…"
                        else -> "Segurar para falar"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                    color = if (enabled) Color.White else SyncWaveColors.Ink3
                )
                if (isLive) {
                    Spacer(modifier = Modifier.height(2.dp))
                    VoiceSpectrumVisualizer(
                        bars = telemetry.spectrumBars,
                        barColor = Color.White.copy(alpha = 0.90f),
                        maxBarHeightDp = 12f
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
    var isHolding by remember { mutableStateOf(false) }
    val isLive = enabled && (isHolding || telemetry.isTransmitting)

    val ringSize by animateDpAsState(
        targetValue = if (isLive) (58 + (telemetry.voiceLevel * 12)).dp else 54.dp,
        animationSpec = spring(stiffness = 600f),
        label = "compact_voice_size"
    )

    Box(
        modifier = modifier
            .size(64.dp)
            .alpha(if (enabled) 1f else 0.55f)
            .testTag("fullscreen_ptt_button")
            .holdToTalkGesture(
                enabled = enabled,
                onPressStart = {
                    isHolding = true
                    onPressStart()
                },
                onPressEnd = {
                    isHolding = false
                    onPressEnd()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isLive) {
            Box(
                modifier = Modifier
                    .size(ringSize)
                    .clip(CircleShape)
                    .background(SyncWaveColors.Amber.copy(alpha = 0.34f))
            )
        }
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(
                    if (isLive) SyncWaveColors.GradVoicePressing
                    else Brush.horizontalGradient(
                        listOf(
                            SyncWaveColors.Plum950.copy(alpha = 0.82f),
                            SyncWaveColors.Plum950.copy(alpha = 0.82f)
                        )
                    )
                )
                .border(
                    width = 1.8.dp,
                    color = when {
                        !enabled -> Color.White.copy(alpha = 0.25f)
                        isLive -> SyncWaveColors.Amber
                        else -> SyncWaveColors.Green.copy(alpha = 0.85f)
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
                contentDescription = if (enabled) "Segurar para falar" else "Voz bloqueada",
                tint = if (isLive) Color.White else SyncWaveColors.Green,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}

@Composable
fun VoiceSpectrumVisualizer(
    bars: List<Float>,
    barColor: Color = SyncWaveColors.Amber,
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
    modifier: Modifier = Modifier,
    dotColor: Color = SyncWaveColors.Amber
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
                    .background(dotColor.copy(alpha = 0.38f))
            )
        }
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (isSpeaking) dotColor else Color.White.copy(alpha = 0.35f))
        )
    }
}

@Composable
fun AudioHiFiStatusPill(
    routeState: AudioRouteState,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(SyncWaveColors.Green.copy(alpha = 0.14f))
            .border(1.5.dp, SyncWaveColors.Green.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (routeState.isBluetoothA2dp) Icons.Filled.BluetoothAudio else Icons.Filled.Headphones,
            contentDescription = "Saída de áudio",
            tint = SyncWaveColors.Green,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = if (routeState.isBluetoothA2dp) "Bluetooth Estéreo" else "Áudio Estéreo",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
            color = SyncWaveColors.Green
        )
    }
}
