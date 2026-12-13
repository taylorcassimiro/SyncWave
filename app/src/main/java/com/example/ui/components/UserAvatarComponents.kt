package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.media.ImageBase64Codec
import com.example.ui.theme.CinemaPlumSurfaceRaised

/**
 * Reusable circular avatar displaying either the user's optional custom profile photo
 * or their customizable SyncWave robot mascot in their selected color variant.
 */
@Composable
fun UserAvatarCircle(
    name: String,
    avatarColorHex: String,
    photoBase64: String,
    size: Dp,
    modifier: Modifier = Modifier,
    borderWidth: Dp = 1.5.dp,
    borderColorOverride: Color? = null,
    preferRobotAvatar: Boolean = false
) {
    val variant = remember(avatarColorHex) { RobotColorVariant.fromHex(avatarColorHex) }
    val borderColor = borderColorOverride ?: variant.color.copy(alpha = 0.85f)
    val decodedBitmap = remember(photoBase64, preferRobotAvatar) {
        if (!preferRobotAvatar && photoBase64.isNotBlank()) {
            ImageBase64Codec.decodeBase64ToImageBitmap(photoBase64)
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                if (decodedBitmap != null) {
                    variant.color.copy(alpha = 0.22f)
                } else {
                    CinemaPlumSurfaceRaised
                }
            )
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap,
                contentDescription = "Foto de perfil de $name",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            SyncWaveRobotAvatar(
                colorHex = avatarColorHex,
                size = size * 0.90f,
                state = RobotAvatarState.FELIZ,
                seedKey = "$name-$avatarColorHex"
            )
        }
    }
}
