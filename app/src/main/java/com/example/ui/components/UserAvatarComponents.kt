package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.ImageBase64Codec
import com.example.ui.theme.Baloo2FontFamily
import com.example.ui.theme.SyncWaveColors

/**
 * Human circular avatar matching CSS `.avatar`:
 * - Displays user's custom photo if present, or Baloo 2 initial letter on a warm gradient
 * - Optional green online presence dot (`.avatar .on`)
 * - Set `preferRobotAvatar = true` only when explicitly showing the robot mascot
 */
@Composable
fun UserAvatarCircle(
    name: String,
    avatarColorHex: String,
    photoBase64: String,
    size: Dp,
    modifier: Modifier = Modifier,
    borderWidth: Dp = 2.dp,
    borderColorOverride: Color? = null,
    preferRobotAvatar: Boolean = false,
    showOnlineDot: Boolean = false
) {
    val variant = remember(avatarColorHex) { RobotColorVariant.fromHex(avatarColorHex) }
    val borderColor = borderColorOverride ?: SyncWaveColors.Line
    val gradientBrush = remember(variant) {
        when (variant) {
            RobotColorVariant.CORAL -> Brush.linearGradient(listOf(SyncWaveColors.Coral, SyncWaveColors.Violet))
            RobotColorVariant.VIOLETA -> Brush.linearGradient(listOf(SyncWaveColors.Violet, SyncWaveColors.Coral))
            RobotColorVariant.AMBAR -> Brush.linearGradient(listOf(SyncWaveColors.Amber, SyncWaveColors.Coral))
            RobotColorVariant.CIANO -> Brush.linearGradient(listOf(SyncWaveColors.RoboCiano, SyncWaveColors.Violet))
            RobotColorVariant.MINT -> Brush.linearGradient(listOf(SyncWaveColors.Green, SyncWaveColors.Violet))
        }
    }
    val decodedBitmap = remember(photoBase64, preferRobotAvatar) {
        if (!preferRobotAvatar && photoBase64.isNotBlank()) {
            ImageBase64Codec.decodeBase64ToImageBitmap(photoBase64)
        } else {
            null
        }
    }
    val initial = remember(name) {
        name.trim().firstOrNull()?.uppercase() ?: "?"
    }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    if (preferRobotAvatar) {
                        Brush.verticalGradient(listOf(SyncWaveColors.Plum800, SyncWaveColors.Plum800))
                    } else {
                        gradientBrush
                    }
                )
                .border(borderWidth, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            when {
                preferRobotAvatar -> {
                    SyncWaveRobotTransparentImage(
                        avatarColorHex = avatarColorHex,
                        modifier = Modifier.size(size * 0.88f)
                    )
                }
                decodedBitmap != null -> {
                    Image(
                        bitmap = decodedBitmap,
                        contentDescription = "Foto de perfil de $name",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    Text(
                        text = initial,
                        fontFamily = Baloo2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (size.value * 0.44f).sp,
                        color = Color.White
                    )
                }
            }
        }

        if (showOnlineDot) {
            val dotSize = (size.value * 0.28f).coerceIn(11f, 20f).dp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(SyncWaveColors.Green)
                    .border(2.5.dp, SyncWaveColors.Plum900, CircleShape)
            )
        }
    }
}
