package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.p2p.P2pSessionSnapshot
import com.example.p2p.SignalingConnectionState
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SignalEmerald
import java.util.Locale

@Composable
fun P2pStatusCard(
    p2pSession: P2pSessionSnapshot,
    modifier: Modifier = Modifier
) {
    val accent = when (p2pSession.signalingState) {
        SignalingConnectionState.CONNECTED -> SignalEmerald
        SignalingConnectionState.CONNECTING -> AmberWarning
        else -> AcousticCyan
    }

    val statusText = when (p2pSession.signalingState) {
        SignalingConnectionState.CONNECTED -> "Sincronizado"
        SignalingConnectionState.CONNECTING -> "Conectando..."
        SignalingConnectionState.ERROR -> "Reconectando..."
        SignalingConnectionState.DISCONNECTED -> "Offline"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianSurfaceVariant)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Hub,
                    contentDescription = "Sincronização P2P",
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Streaming P2P em Tempo Real",
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }

        val fileChannelLabel = if (p2pSession.isFileChannelOpen) "Mídia P2P: Ativa" else "Mídia P2P: Aguardando par"
        val voiceChannelLabel = if (p2pSession.isVoiceChannelOpen) "Voz PTT: Ativa" else "Voz PTT: Aguardando par"
        Text(
            text = "Pares conectados: ${p2pSession.connectedPeersCount} • $fileChannelLabel • $voiceChannelLabel",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (p2pSession.isHost && p2pSession.fileStreamerTelemetry.isServingUri) {
            val sentMb = formatBytesReadable(p2pSession.fileStreamerTelemetry.totalBytesSent)
            Text(
                text = "Transmitindo sob demanda: $sentMb enviados • Fluxos ativos: ${p2pSession.fileStreamerTelemetry.activeTransfers}",
                style = MaterialTheme.typography.labelSmall,
                color = SignalEmerald
            )
        } else if (!p2pSession.isHost && p2pSession.proxyState.isRunning) {
            val recvMb = formatBytesReadable(p2pSession.proxyState.totalBytesReceived)
            Text(
                text = "Recebendo stream direto: $recvMb carregados",
                style = MaterialTheme.typography.labelSmall,
                color = AcousticCyan
            )
        }
    }
}

private fun formatBytesReadable(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.2f MB", mb)
    } else {
        String.format(Locale.US, "%.0f KB", kb)
    }
}
