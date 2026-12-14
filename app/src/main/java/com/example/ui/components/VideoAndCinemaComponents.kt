package com.example.ui.components

import android.net.Uri
import android.widget.VideoView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.RoomParticipant
import com.example.ui.theme.Baloo2FontFamily
import com.example.ui.theme.SyncWaveColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LoopingMutedVideo(rawResId: Int, modifier: Modifier = Modifier) {
    AndroidView(
        factory = { ctx ->
            VideoView(ctx).apply {
                setVideoURI(Uri.parse("android.resource://${ctx.packageName}/$rawResId"))
                setOnPreparedListener { mp ->
                    mp.isLooping = true
                    mp.setVolume(0f, 0f)
                    start()
                }
                setOnErrorListener { _, _, _ -> true }
            }
        },
        modifier = modifier
    )
}

/**
 * Intro / Splash oficial:
 * - Renderizado diretamente sobre fundo sólido exato Plum950 (#160818), sem caixa/retângulo preto de vídeo
 * - Sem botão de repetir; apenas botão discreto "Pular intro"
 * - Duração curta (2,8s) com entrada suave e saída suave automática
 */
@Composable
fun SyncWaveIntroOverlay(onFinished: () -> Unit) {
    val contentAlpha = remember { Animatable(0f) }
    val contentScale = remember { Animatable(0.92f) }
    val containerAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch { contentAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
        launch { contentScale.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        delay(2_400L)
        containerAlpha.animateTo(0f, tween(380, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(containerAlpha.value)
            .background(SyncWaveColors.Plum950)
            .clickable { onFinished() }
            .testTag("syncwave_intro"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .scale(contentScale.value)
                .alpha(contentAlpha.value)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SyncWaveOfficialLogoMark(
                size = 104.dp,
                cornerRadius = 28.dp,
                showGlowRing = true
            )
            SyncWaveWordmark(
                fontSize = 44.sp,
                showSparkles = true
            )
            // Onda sutil ciano terminando em ícone play
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 72.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(SyncWaveColors.Coral, SyncWaveColors.Cyan)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(SyncWaveColors.Cyan.copy(alpha = 0.18f))
                        .border(1.5.dp, SyncWaveColors.Cyan, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = SyncWaveColors.Cyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = "Assistir junto, sentir perto",
                style = MaterialTheme.typography.bodyMedium,
                color = SyncWaveColors.Ink2,
                textAlign = TextAlign.Center
            )
        }

        // Apenas o botão discreto "Pular intro" no canto inferior direito
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 22.dp)
                .clip(CircleShape)
                .background(SyncWaveColors.Plum850.copy(alpha = 0.82f))
                .border(1.5.dp, SyncWaveColors.Line, CircleShape)
                .clickable { onFinished() }
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .testTag("intro_skip_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Pular intro",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                ),
                color = SyncWaveColors.Ink2
            )
        }
    }
}

/**
 * Cinema 2.5D Audience (.cinema):
 * - Sala do casal (`isCoupleRoom = true`): apenas 2 poltronas centralizadas lado a lado com contador `x/2`
 * - Salas comuns (`isCoupleRoom = false`): 8 poltronas (2 fileiras de 4) com contador `x/8`
 * - Poltronas livres limpas (sem texto "vaga"), robozinhos ocupados ampliados (60dp) com respiração suave
 * - Casal adjacente inclinado um para o outro com coração coral; quem fala ganha anel Âmbar brilhante
 */
@Composable
fun CinemaSeats2_5D(
    participants: List<RoomParticipant>,
    partnerId: String?,
    isCoupleRoom: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ordered = remember(participants, partnerId) {
        val local = participants.firstOrNull { it.isLocalUser }
        val partner = if (!partnerId.isNullOrBlank()) {
            participants.firstOrNull { it.id == partnerId }
        } else null
        val rest = participants.filter { it.id != local?.id && it.id != partner?.id }
        listOfNotNull(local, partner) + rest
    }
    val hasCoupleTogether = ordered.size >= 2 && (
        isCoupleRoom ||
            (!partnerId.isNullOrBlank() && ordered[0].isLocalUser && ordered[1].id == partnerId)
        )

    val maxSeats = if (isCoupleRoom) 2 else 8
    val occupiedCount = ordered.size.coerceAtMost(maxSeats)
    val capacityLabel = if (isCoupleRoom) "$occupiedCount/2" else "$occupiedCount/8 cadeiras"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(SyncWaveColors.GradCinemaPanel)
            .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(24.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag("cinema_seats_25d"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isCoupleRoom) "Poltronas de vocês dois" else "Plateia da sala",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = Baloo2FontFamily,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = SyncWaveColors.Ink
            )
            SyncWaveVioletBadge(text = capacityLabel)
        }

        if (isCoupleRoom) {
            // Sala exclusiva do casal: apenas 2 poltronas centralizadas lado a lado (1/2 ou 2/2)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
                ) {
                    for (i in 0 until 2) {
                        val p = ordered.getOrNull(i)
                        val lean = when {
                            hasCoupleTogether && i == 0 -> 4f
                            hasCoupleTogether && i == 1 -> -4f
                            else -> 0f
                        }
                        CinemaSeatItem(
                            participant = p,
                            seatIndex = i,
                            leanDegrees = lean,
                            showHeartBadge = hasCoupleTogether,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (hasCoupleTogether) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Casal junto",
                        tint = SyncWaveColors.Coral,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp)
                            .size(18.dp)
                    )
                }
            }
        } else {
            // Salas comuns: 2 fileiras de 4 poltronas (x/8)
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (i in 0 until 4) {
                        val p = ordered.getOrNull(i)
                        val lean = when {
                            hasCoupleTogether && i == 0 -> 4f
                            hasCoupleTogether && i == 1 -> -4f
                            else -> 0f
                        }
                        CinemaSeatItem(
                            participant = p,
                            seatIndex = i,
                            leanDegrees = lean,
                            showHeartBadge = hasCoupleTogether && (i == 0 || i == 1),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (hasCoupleTogether) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .padding(top = 3.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Casal junto",
                            tint = SyncWaveColors.Coral,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (i in 4 until 8) {
                    CinemaSeatItem(
                        participant = ordered.getOrNull(i),
                        seatIndex = i,
                        leanDegrees = 0f,
                        showHeartBadge = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CinemaSeatItem(
    participant: RoomParticipant?,
    seatIndex: Int,
    leanDegrees: Float,
    showHeartBadge: Boolean,
    modifier: Modifier = Modifier
) {
    val isEmpty = participant == null
    val isSpeaking = participant?.isSpeaking == true

    val transition = rememberInfiniteTransition(label = "seat_bob_$seatIndex")
    val bobOffset by transition.animateFloat(
        initialValue = if (seatIndex % 2 == 0) 0f else -3.5f,
        targetValue = if (seatIndex % 2 == 0) -3.5f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob_y_$seatIndex"
    )

    val emptyChairFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.78f) })
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Poltrona 2.5D mais legível quando livre (alpha 0.72f)
            Image(
                painter = painterResource(id = R.drawable.img_cinema_chair),
                contentDescription = if (participant == null) "Poltrona livre" else "Poltrona de ${participant.name}",
                contentScale = ContentScale.Fit,
                colorFilter = if (isEmpty) emptyChairFilter else null,
                modifier = Modifier
                    .size(width = 60.dp, height = 66.dp)
                    .alpha(if (isEmpty) 0.72f else 0.98f)
            )

            if (participant != null) {
                if (isSpeaking) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = bobOffset.dp)
                            .size(64.dp)
                            .shadow(
                                elevation = 14.dp,
                                shape = CircleShape,
                                ambientColor = SyncWaveColors.Amber.copy(alpha = 0.55f),
                                spotColor = SyncWaveColors.Amber.copy(alpha = 0.55f)
                            )
                            .clip(CircleShape)
                            .background(SyncWaveColors.Amber.copy(alpha = 0.16f))
                            .border(2.5.dp, SyncWaveColors.Amber, CircleShape)
                    )
                }

                // Robozinho com escala ampliada (60dp) e proporção fixa
                SyncWaveRobotTransparentImage(
                    avatarColorHex = participant.avatarColor,
                    isSpeaking = isSpeaking,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (2f + bobOffset).dp)
                        .size(60.dp)
                        .rotate(leanDegrees)
                )

                if (showHeartBadge) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = SyncWaveColors.Coral,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 3.dp)
                            .size(13.dp)
                    )
                }
            }
        }

        // Sem texto "vaga" repetido nas poltronas livres
        val labelText = when {
            participant == null -> " "
            isSpeaking -> "${participant.name} · falando"
            else -> participant.name
        }
        Text(
            text = labelText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Black
            ),
            color = if (isSpeaking) SyncWaveColors.Amber else SyncWaveColors.Ink2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 1.dp)
        )
    }
}

@Composable
fun SyncWaveRobotTransparentImage(
    avatarColorHex: String,
    modifier: Modifier = Modifier,
    isSpeaking: Boolean = false
) {
    val resId = if (isSpeaking) {
        R.drawable.img_robot_talking_transparent
    } else {
        R.drawable.img_robot_idle_transparent
    }
    val filter = remember(avatarColorHex) {
        hueShiftColorFilter(avatarColorHex)
    }
    Image(
        painter = painterResource(id = resId),
        contentDescription = if (isSpeaking) "Robozinho falando" else "Robozinho SyncWave",
        contentScale = ContentScale.Fit,
        colorFilter = filter,
        modifier = modifier
    )
}

fun hueShiftColorFilter(avatarColorHex: String): ColorFilter? {
    val degrees = when (avatarColorHex.trim().uppercase()) {
        "#9B6BFF", "#B79CFF", "#8B5CF6", "#A78BFA" -> 238f
        "#FBBF24", "#FFB35C", "#FFC46B", "#FFB36B" -> 32f
        "#38BDF8", "#4FE3E0", "#8FD8F2", "#22D3EE" -> 178f
        "#34D399", "#3DDC97", "#9FE8C9", "#10B981" -> 128f
        else -> 0f
    }
    if (degrees == 0f) return null
    val rad = Math.toRadians(degrees.toDouble())
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.213f + c * 0.787f - s * 0.213f, 0.715f - c * 0.715f - s * 0.715f, 0.072f - c * 0.072f + s * 0.928f, 0f, 0f,
                0.213f - c * 0.213f + s * 0.143f, 0.715f + c * 0.285f + s * 0.140f, 0.072f - c * 0.072f - s * 0.283f, 0f, 0f,
                0.213f - c * 0.213f - s * 0.787f, 0.715f - c * 0.715f + s * 0.715f, 0.072f + c * 0.928f + s * 0.072f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
}

fun formatDurationHoursMinutes(totalSeconds: Long): String {
    if (totalSeconds <= 0L) return "0min"
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}min"
        hours > 0 -> "${hours}h"
        else -> "${minutes.coerceAtLeast(1)}min"
    }
}

fun formatLastSeenLabel(lastSeenMs: Long): String {
    if (lastSeenMs <= 0L) return "offline"
    val diffSec = ((System.currentTimeMillis() - lastSeenMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 120L -> "visto agora há pouco"
        diffSec < 3600L -> "visto há ${diffSec / 60L}min"
        diffSec < 86_400L -> "visto há ${diffSec / 3600L}h"
        else -> "visto há ${diffSec / 86_400L}d"
    }
}

@Composable
fun StatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                if (highlighted) SyncWaveColors.GradStatHighlight
                else Brush.verticalGradient(
                    listOf(SyncWaveColors.Plum800, SyncWaveColors.Plum800)
                )
            )
            .border(
                width = 1.5.dp,
                color = if (highlighted) SyncWaveColors.Coral2.copy(alpha = 0.55f) else SyncWaveColors.Line,
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = if (highlighted) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = Baloo2FontFamily,
                fontSize = if (highlighted) 30.sp else 21.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = SyncWaveColors.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = if (highlighted) SyncWaveColors.Ink2 else SyncWaveColors.Ink3,
            textAlign = if (highlighted) TextAlign.Center else TextAlign.Start,
            maxLines = 3
        )
    }
}
