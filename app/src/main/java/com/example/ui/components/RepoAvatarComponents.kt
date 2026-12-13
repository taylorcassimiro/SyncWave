package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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

/**
 * Clean horizontal row of R.E.P.O.-style animated talking robot-head avatars
 * displayed below the inline video player controls.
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
    avatarSize: Dp = 64.dp
) {
    val neonColor = remember(participant.avatarColor) {
        parseAvatarColor(participant.avatarColor)
    }

    val targetSpeechLevel = if (participant.isSpeaking) {
        participant.voiceLevel.coerceIn(0.14f, 1f)
    } else {
        0f
    }

    val animatedSpeech by animateFloatAsState(
        targetValue = targetSpeechLevel,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = 480f
        ),
        label = "repo_avatar_speech_${participant.id}"
    )

    Column(
        modifier = modifier
            .width(74.dp)
            .testTag("repo_avatar_${participant.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RepoRobotHeadCanvas(
            headColor = neonColor,
            speechLevel = animatedSpeech,
            isSpeaking = participant.isSpeaking,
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
 * R.E.P.O.-inspired robot head drawn purely with Canvas DrawScope sizing:
 * - Solid neon rounded dome upper head with two large white circular eyes & dark pupils
 * - Thin dark mouth gap separating upper dome from a matching flat rectangular lower jaw base
 * - Upper dome smoothly tilts and lifts open in proportion to [speechLevel] (0f..1f)
 */
@Composable
fun RepoRobotHeadCanvas(
    headColor: Color,
    speechLevel: Float,
    isSpeaking: Boolean,
    modifier: Modifier = Modifier
) {
    val level = speechLevel.coerceIn(0f, 1f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Subtle ambient speaking glow behind the robot head
        if (isSpeaking || level > 0.02f) {
            val glowAlpha = (0.18f + level * 0.28f).coerceIn(0f, 0.5f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        headColor.copy(alpha = glowAlpha),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.56f),
                    radius = w * 0.56f
                ),
                radius = w * 0.56f,
                center = Offset(w * 0.5f, h * 0.56f)
            )
        }

        // Proportions leaving top headroom for the dome to lift/tilt when talking
        val headWidth = w * 0.74f
        val headLeft = (w - headWidth) * 0.5f
        val headRight = headLeft + headWidth

        val jawHeight = h * 0.16f
        val jawBottom = h * 0.94f
        val jawTop = jawBottom - jawHeight

        val restMouthGap = h * 0.045f
        val domeBottomRest = jawTop - restMouthGap
        val domeHeight = h * 0.44f
        val domeTopRest = domeBottomRest - domeHeight

        val shadeColor = Color(
            red = (headColor.red * 0.72f).coerceIn(0f, 1f),
            green = (headColor.green * 0.72f).coerceIn(0f, 1f),
            blue = (headColor.blue * 0.72f).coerceIn(0f, 1f),
            alpha = 1f
        )

        // Dark mouth interior cavity visible between dome and jaw
        val mouthLift = level * (h * 0.13f)
        val cavityTop = (domeBottomRest - mouthLift * 0.55f).coerceAtLeast(h * 0.25f)
        drawRoundRect(
            color = Color(0xFF07080D),
            topLeft = Offset(headLeft + headWidth * 0.06f, cavityTop),
            size = Size(headWidth * 0.88f, (jawTop - cavityTop + jawHeight * 0.25f).coerceAtLeast(restMouthGap)),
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

        // Upper dome head (lifts upward and tilts back around its rear hinge when talking)
        val tiltDegrees = -level * 22f
        val pivot = Offset(x = headRight - headWidth * 0.08f, y = domeBottomRest)

        withTransform({
            translate(left = 0f, top = -mouthLift)
            rotate(degrees = tiltDegrees, pivot = pivot)
        }) {
            val domePath = Path().apply {
                val radiusX = headWidth * 0.5f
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
                    colors = listOf(
                        headColor,
                        headColor,
                        shadeColor
                    ),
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

            // Two large iconic white circular eyes + dark pupils
            val eyeRadius = headWidth * 0.195f
            val eyeCenterY = domeTopRest + domeHeight * 0.54f
            val leftEyeCenter = Offset(headLeft + headWidth * 0.30f, eyeCenterY)
            val rightEyeCenter = Offset(headLeft + headWidth * 0.70f, eyeCenterY)

            // Dark rim around white eyes for crisp definition on bright neon heads
            val rimColor = ObsidianBackground.copy(alpha = 0.45f)
            drawCircle(color = rimColor, radius = eyeRadius + 1.4f, center = leftEyeCenter)
            drawCircle(color = rimColor, radius = eyeRadius + 1.4f, center = rightEyeCenter)

            // White sclera
            drawCircle(color = Color.White, radius = eyeRadius, center = leftEyeCenter)
            drawCircle(color = Color.White, radius = eyeRadius, center = rightEyeCenter)

            // Dark pupils (slightly wider/more expressive while speaking)
            val pupilRadius = eyeRadius * (0.46f + level * 0.06f)
            val pupilShiftY = -level * (eyeRadius * 0.08f)
            val leftPupilCenter = Offset(leftEyeCenter.x + eyeRadius * 0.05f, leftEyeCenter.y + pupilShiftY)
            val rightPupilCenter = Offset(rightEyeCenter.x - eyeRadius * 0.05f, rightEyeCenter.y + pupilShiftY)

            drawCircle(color = Color(0xFF0A0C12), radius = pupilRadius, center = leftPupilCenter)
            drawCircle(color = Color(0xFF0A0C12), radius = pupilRadius, center = rightPupilCenter)

            // Tiny crisp specular catchlight inside pupils
            val catchRadius = pupilRadius * 0.26f
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = catchRadius,
                center = Offset(leftPupilCenter.x - pupilRadius * 0.28f, leftPupilCenter.y - pupilRadius * 0.28f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = catchRadius,
                center = Offset(rightPupilCenter.x - pupilRadius * 0.28f, rightPupilCenter.y - pupilRadius * 0.28f)
            )
        }
    }
}
