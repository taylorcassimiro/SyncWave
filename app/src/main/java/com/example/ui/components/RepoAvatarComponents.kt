package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.RoomParticipant
import com.example.ui.screens.parseAvatarColor
import com.example.ui.theme.ObsidianBackground
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Horizontal row of dynamic R.E.P.O.-style animated talking robot-head avatars
 * displayed directly below the inline video player controls.
 */
@Composable
fun RepoParticipantsAvatarRow(
    participants: List<RoomParticipant>,
    modifier: Modifier = Modifier
) {
    if (participants.isEmpty()) return

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("repo_avatars_row"),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(participants, key = { it.id }) { participant ->
            RepoParticipantAvatarItem(participant = participant)
        }
    }
}

@Composable
fun RepoParticipantAvatarItem(
    participant: RoomParticipant,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 68.dp
) {
    val neonColor = remember(participant.avatarColor) {
        parseAvatarColor(participant.avatarColor)
    }

    val targetSpeechLevel = if (participant.isSpeaking) {
        participant.voiceLevel.coerceIn(0.18f, 1f)
    } else {
        0f
    }

    val animatedSpeech by animateFloatAsState(
        targetValue = targetSpeechLevel,
        animationSpec = spring(
            dampingRatio = 0.52f,
            stiffness = 520f
        ),
        label = "repo_avatar_speech_${participant.id}"
    )

    // Periodic natural blinking & subtle gaze movement seeded uniquely per participant
    var isBlinking by remember(participant.id) { mutableStateOf(false) }
    var targetGazeX by remember(participant.id) { mutableFloatStateOf(0f) }
    var targetGazeY by remember(participant.id) { mutableFloatStateOf(0f) }

    LaunchedEffect(participant.id) {
        val rng = Random(participant.id.hashCode() xor 0x5A3C)
        delay(rng.nextLong(600L, 2_200L))
        while (true) {
            delay(rng.nextLong(2_100L, 4_800L))
            isBlinking = true
            delay(115L)
            isBlinking = false
            // Occasional natural double-blink
            if (rng.nextFloat() < 0.22f) {
                delay(120L)
                isBlinking = true
                delay(100L)
                isBlinking = false
            }
        }
    }

    LaunchedEffect(participant.id) {
        val rng = Random(participant.id.hashCode() xor 0x2F91)
        val gazeOptionsX = floatArrayOf(-1f, -0.45f, 0f, 0f, 0.45f, 1f)
        val gazeOptionsY = floatArrayOf(-0.45f, 0f, 0f, 0.35f)
        while (true) {
            delay(rng.nextLong(1_700L, 3_600L))
            targetGazeX = gazeOptionsX[rng.nextInt(gazeOptionsX.size)]
            targetGazeY = gazeOptionsY[rng.nextInt(gazeOptionsY.size)]
        }
    }

    val eyeOpenness by animateFloatAsState(
        targetValue = if (isBlinking) 0.08f else 1f,
        animationSpec = tween(durationMillis = if (isBlinking) 75 else 110),
        label = "repo_blink_${participant.id}"
    )

    val gazeX by animateFloatAsState(
        targetValue = if (participant.isSpeaking) targetGazeX * 0.4f else targetGazeX,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f),
        label = "repo_gaze_x_${participant.id}"
    )

    val gazeY by animateFloatAsState(
        targetValue = if (participant.isSpeaking) -0.25f else targetGazeY,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f),
        label = "repo_gaze_y_${participant.id}"
    )

    // Subtle lively vertical bounce oscillation while actively speaking
    val infiniteTransition = rememberInfiniteTransition(label = "repo_bounce_${participant.id}")
    val bouncePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "repo_bounce_phase_${participant.id}"
    )
    val verticalBounceFactor = if (animatedSpeech > 0.04f) {
        (sin(bouncePhase.toDouble()).toFloat() * 0.5f + 0.5f) * animatedSpeech
    } else {
        0f
    }

    Column(
        modifier = modifier
            .width(76.dp)
            .testTag("repo_avatar_${participant.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RepoRobotHeadCanvas(
            headColor = neonColor,
            speechLevel = animatedSpeech,
            isSpeaking = participant.isSpeaking,
            eyeOpenness = eyeOpenness,
            gazeX = gazeX,
            gazeY = gazeY,
            verticalBounce = verticalBounceFactor,
            modifier = Modifier.size(avatarSize)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = participant.name,
            style = MaterialTheme.typography.labelSmall,
            color = if (participant.isSpeaking) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (participant.isSpeaking) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Dynamic R.E.P.O.-inspired robot head drawn purely with Canvas DrawScope sizing:
 * - Wide, expressive upper-dome mouth tilt + subtle vertical bounce proportional to [speechLevel]
 * - Periodic natural eye blinking via [eyeOpenness]
 * - Subtle pupil gaze movement via [gazeX] / [gazeY]
 */
@Composable
fun RepoRobotHeadCanvas(
    headColor: Color,
    speechLevel: Float,
    isSpeaking: Boolean,
    eyeOpenness: Float = 1f,
    gazeX: Float = 0f,
    gazeY: Float = 0f,
    verticalBounce: Float = 0f,
    modifier: Modifier = Modifier
) {
    val level = speechLevel.coerceIn(0f, 1f)
    val openness = eyeOpenness.coerceIn(0.06f, 1f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Subtle ambient speaking glow behind the robot head
        if (isSpeaking || level > 0.02f) {
            val glowAlpha = (0.20f + level * 0.32f).coerceIn(0f, 0.55f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        headColor.copy(alpha = glowAlpha),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.56f),
                    radius = w * 0.58f
                ),
                radius = w * 0.58f,
                center = Offset(w * 0.5f, h * 0.56f)
            )
        }

        // Whole-head subtle vertical bounce when talking
        val wholeHeadBounceY = -verticalBounce * (h * 0.055f)

        withTransform({
            translate(left = 0f, top = wholeHeadBounceY)
        }) {
            // Proportions leaving generous top headroom for wide expressive tilt when talking
            val headWidth = w * 0.72f
            val headLeft = (w - headWidth) * 0.5f
            val headRight = headLeft + headWidth

            val jawHeight = h * 0.155f
            val jawBottom = h * 0.94f
            val jawTop = jawBottom - jawHeight

            val restMouthGap = h * 0.042f
            val domeBottomRest = jawTop - restMouthGap
            val domeHeight = h * 0.42f
            val domeTopRest = domeBottomRest - domeHeight

            val shadeColor = Color(
                red = (headColor.red * 0.70f).coerceIn(0f, 1f),
                green = (headColor.green * 0.70f).coerceIn(0f, 1f),
                blue = (headColor.blue * 0.70f).coerceIn(0f, 1f),
                alpha = 1f
            )

            // Dark mouth interior cavity visible between upper dome and lower jaw
            val mouthLift = level * (h * 0.16f)
            val cavityTop = (domeBottomRest - mouthLift * 0.65f).coerceAtLeast(h * 0.22f)
            drawRoundRect(
                color = Color(0xFF06070B),
                topLeft = Offset(headLeft + headWidth * 0.06f, cavityTop),
                size = Size(
                    headWidth * 0.88f,
                    (jawTop - cavityTop + jawHeight * 0.28f).coerceAtLeast(restMouthGap)
                ),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )

            // Lower jaw base: flat neon rectangular bar with subtle rounded bottom corners
            val jawPath = Path().apply {
                val r = w * 0.08f
                moveTo(headLeft, jawTop)
                lineTo(headRight, jawTop)
                lineTo(headRight, jawBottom - r)
                arcTo(
                    rect = Rect(headRight - r * 2f, jawBottom - r * 2f, headRight, jawBottom),
                    startAngleDegrees = 0f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                lineTo(headLeft + r, jawBottom)
                arcTo(
                    rect = Rect(headLeft, jawBottom - r * 2f, headLeft + r * 2f, jawBottom),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                close()
            }
            drawPath(
                path = jawPath,
                brush = Brush.verticalGradient(
                    colors = listOf(headColor, shadeColor),
                    startY = jawTop,
                    endY = jawBottom
                )
            )

            // Upper dome head: wide, expressive hinge tilt + vertical lift proportional to speechLevel
            val tiltDegrees = -level * 34f
            val pivot = Offset(x = headRight - headWidth * 0.07f, y = domeBottomRest)

            withTransform({
                translate(left = 0f, top = -mouthLift)
                rotate(degrees = tiltDegrees, pivot = pivot)
            }) {
                val domePath = Path().apply {
                    val arcHeight = domeHeight * 1.42f
                    moveTo(headLeft, domeBottomRest)
                    lineTo(headLeft, domeTopRest + domeHeight * 0.42f)
                    arcTo(
                        rect = Rect(
                            left = headLeft,
                            top = domeTopRest,
                            right = headRight,
                            bottom = domeTopRest + arcHeight.coerceAtMost(domeHeight * 1.9f)
                        ),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = 180f,
                        forceMoveTo = false
                    )
                    lineTo(headRight, domeBottomRest)
                    close()
                }

                drawPath(
                    path = domePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(headColor, headColor, shadeColor),
                        startY = domeTopRest,
                        endY = domeBottomRest
                    )
                )

                // Subtle glossy specular highlight on top of dome
                drawOval(
                    color = Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(headLeft + headWidth * 0.20f, domeTopRest + domeHeight * 0.10f),
                    size = Size(headWidth * 0.34f, domeHeight * 0.16f)
                )

                // Two large white circular eyes with natural blinking & subtle gaze
                val eyeRadius = headWidth * 0.195f
                val eyeCenterY = domeTopRest + domeHeight * 0.54f
                val leftEyeCenter = Offset(headLeft + headWidth * 0.30f, eyeCenterY)
                val rightEyeCenter = Offset(headLeft + headWidth * 0.70f, eyeCenterY)
                val rimColor = ObsidianBackground.copy(alpha = 0.48f)

                val drawAnimatedEye = { center: Offset ->
                    withTransform({
                        scale(scaleX = 1f, scaleY = openness, pivot = center)
                    }) {
                        drawCircle(color = rimColor, radius = eyeRadius + 1.4f, center = center)
                        drawCircle(color = Color.White, radius = eyeRadius, center = center)

                        if (openness > 0.22f) {
                            val pupilRadius = eyeRadius * (0.46f + level * 0.08f)
                            val maxGazeOffset = eyeRadius * 0.24f
                            val pupilCenter = Offset(
                                x = center.x + gazeX * maxGazeOffset,
                                y = center.y + gazeY * maxGazeOffset - level * (eyeRadius * 0.06f)
                            )
                            drawCircle(
                                color = Color(0xFF0A0C12),
                                radius = pupilRadius,
                                center = pupilCenter
                            )
                            val catchRadius = pupilRadius * 0.27f
                            drawCircle(
                                color = Color.White.copy(alpha = 0.88f),
                                radius = catchRadius,
                                center = Offset(
                                    pupilCenter.x - pupilRadius * 0.28f,
                                    pupilCenter.y - pupilRadius * 0.28f
                                )
                            )
                        }
                    }
                }

                drawAnimatedEye(leftEyeCenter)
                drawAnimatedEye(rightEyeCenter)
            }
        }
    }
}
