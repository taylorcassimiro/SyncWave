package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.RoomParticipant
import com.example.ui.theme.CinemaBorderSubtle
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaPresenceGreen
import com.example.ui.theme.CinemaTextPrimary

/**
 * Side-by-side colorful SyncWave robot cards for 1–2 participants (matching Mockup #2:
 * Coral "Taylor" & Violet "Amor" cards directly under the video), or a clean scrollable row
 * when more than 2 friends are watching together.
 */
@Composable
fun RepoParticipantsAvatarRow(
    participants: List<RoomParticipant>,
    modifier: Modifier = Modifier,
    isMediaPaused: Boolean = false,
    isMediaBuffering: Boolean = false
) {
    if (participants.isEmpty()) return

    if (participants.size <= 2) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .testTag("repo_avatars_row"),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            participants.forEach { participant ->
                RobotParticipantWideCard(
                    participant = participant,
                    isMediaPaused = isMediaPaused,
                    isMediaBuffering = isMediaBuffering,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    } else {
        LazyRow(
            modifier = modifier
                .fillMaxWidth()
                .testTag("repo_avatars_row"),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(participants, key = { it.id }) { participant ->
                RobotParticipantWideCard(
                    participant = participant,
                    isMediaPaused = isMediaPaused,
                    isMediaBuffering = isMediaBuffering,
                    modifier = Modifier.width(156.dp)
                )
            }
        }
    }
}

@Composable
private fun RobotParticipantWideCard(
    participant: RoomParticipant,
    isMediaPaused: Boolean,
    isMediaBuffering: Boolean,
    modifier: Modifier = Modifier
) {
    val variant = remember(participant.avatarColor) {
        RobotColorVariant.fromHex(participant.avatarColor)
    }
    val robotState = when {
        participant.isSpeaking -> RobotAvatarState.FALANDO
        isMediaBuffering -> RobotAvatarState.CARREGANDO
        isMediaPaused -> RobotAvatarState.PAUSADO
        else -> RobotAvatarState.FELIZ
    }

    val cardShape = RoundedCornerShape(18.dp)
    val cardGradient = Brush.horizontalGradient(
        colors = listOf(
            variant.color.copy(alpha = if (participant.isSpeaking) 0.88f else 0.72f),
            variant.color.copy(alpha = if (participant.isSpeaking) 0.62f else 0.42f)
        )
    )
    val borderColor = when {
        participant.isSpeaking -> CinemaPresenceGreen
        else -> variant.color.copy(alpha = 0.78f)
    }

    Row(
        modifier = modifier
            .clip(cardShape)
            .background(cardGradient)
            .border(
                width = if (participant.isSpeaking) 1.6.dp else 1.dp,
                color = borderColor,
                shape = cardShape
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("repo_avatar_${participant.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SyncWaveRobotAvatar(
            colorHex = participant.avatarColor,
            size = 48.dp,
            state = robotState,
            speechLevel = participant.voiceLevel,
            seedKey = participant.id
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = participant.name,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = when {
                    participant.isSpeaking -> "● falando"
                    participant.isLocalUser -> "você"
                    else -> "juntos agora"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (participant.isSpeaking) {
                    Color(0xFFD1FAE5)
                } else {
                    Color.White.copy(alpha = 0.85f)
                },
                fontWeight = if (participant.isSpeaking) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact participant robot item used in FullscreenPlayerOverlay and compact strips.
 */
@Composable
fun RepoParticipantAvatarItem(
    participant: RoomParticipant,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 64.dp
) {
    val robotState = if (participant.isSpeaking) {
        RobotAvatarState.FALANDO
    } else {
        RobotAvatarState.FELIZ
    }

    Column(
        modifier = modifier
            .width(74.dp)
            .testTag("repo_avatar_${participant.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(avatarSize)
                .clip(RoundedCornerShape(18.dp))
                .background(CinemaPlumSurfaceRaised.copy(alpha = 0.8f))
                .border(
                    width = if (participant.isSpeaking) 1.5.dp else 1.dp,
                    color = if (participant.isSpeaking) CinemaPresenceGreen else CinemaBorderSubtle,
                    shape = RoundedCornerShape(18.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            SyncWaveRobotAvatar(
                colorHex = participant.avatarColor,
                size = avatarSize - 6.dp,
                state = robotState,
                speechLevel = participant.voiceLevel,
                seedKey = participant.id
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = participant.name,
            style = MaterialTheme.typography.labelSmall,
            color = if (participant.isSpeaking) CinemaPresenceGreen else CinemaTextPrimary,
            fontWeight = if (participant.isSpeaking) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
