package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.ImageBase64Codec
import com.example.ui.screens.parseAvatarColor

/**
 * Reusable circular avatar displaying the user's compressed profile photo when available,
 * or falling back cleanly to a neon-bordered initial badge.
 */
@Composable
fun UserAvatarCircle(
    name: String,
    avatarColorHex: String,
    photoBase64: String,
    size: Dp,
    modifier: Modifier = Modifier,
    borderWidth: Dp = 1.5.dp,
    borderColorOverride: Color? = null
) {
    val accent = remember(avatarColorHex) { parseAvatarColor(avatarColorHex) }
    val borderColor = borderColorOverride ?: accent
    val decodedBitmap = remember(photoBase64) {
        if (photoBase64.isNotBlank()) {
            ImageBase64Codec.decodeBase64ToImageBitmap(photoBase64)
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.22f))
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
            val fontSize = (size.value * 0.42f).coerceIn(12f, 40f).sp
            Text(
                text = name.trim().take(1).uppercase().ifBlank { "?" },
                style = MaterialTheme.typography.titleMedium.copy(fontSize = fontSize),
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
