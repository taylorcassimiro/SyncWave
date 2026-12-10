package com.example.ui.screens

import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.audio.AudioRouteState
import com.example.data.RoomState
import com.example.media.LocalMediaServerState
import com.example.p2p.P2pSessionSnapshot
import com.example.service.PlaybackSnapshot
import com.example.ui.components.AudioHiFiStatusPill
import com.example.ui.components.P2pStatusCard
import com.example.ui.components.PulsingSpeakingDot
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SignalEmerald
import java.util.Locale

@OptIn(UnstableApi::class)
@Composable
fun PlayerTabContent(
    roomState: RoomState,
    exoPlayer: ExoPlayer?,
    playback: PlaybackSnapshot,
    localServer: LocalMediaServerState,
    p2pSession: P2pSessionSnapshot,
    audioRoute: AudioRouteState,
    onPickLocalFile: () -> Unit,
    onLoadDirectUrl: (url: String, title: String?) -> Unit,
    onOpenBrowserTab: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onEnterFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canControl = roomState.canLocalUserControlMedia
    var showDirectUrlDialog by remember { mutableStateOf(false) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderDragValue by remember { mutableFloatStateOf(0f) }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Video Stage Container (16:9)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black)
                .border(1.dp, ObsidianOutline, RoundedCornerShape(20.dp))
        ) {
            if (playback.mediaUrl != null && exoPlayer != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            keepScreenOn = true
                            player = exoPlayer
                        }
                    },
                    update = { view ->
                        if (view.player !== exoPlayer) {
                            view.player = exoPlayer
                        }
                    },
                    onRelease = { view ->
                        view.player = null
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Empty cinema stage placeholder with generated hero art
                Image(
                    painter = painterResource(id = R.drawable.img_syncwave_hero_1796928124675),
                    contentDescription = "Nenhuma mídia carregada",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.45f),
                                    Color.Black.copy(alpha = 0.85f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Text(
                            text = "Nenhuma mídia na sala ainda",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = if (canControl) {
                                "Escolha um vídeo/música local ou capture um stream no navegador embutido."
                            } else {
                                "Aguardando o anfitrião carregar uma mídia sincronizada."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (playback.isBuffering) {
                CircularProgressIndicator(
                    color = AcousticCyan,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(38.dp)
                )
            }

            // Fullscreen trigger overlay (top-right of video card)
            FilledIconButton(
                onClick = onEnterFullscreen,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.62f),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(48.dp)
                    .testTag("enter_fullscreen_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Fullscreen,
                    contentDescription = "Ativar Tela Cheia 100% sem bordas"
                )
            }

            // Mini participants overlay preview (top-left of stage)
            if (roomState.participants.any { it.isSpeaking }) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.58f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PulsingSpeakingDot(isSpeaking = true)
                    val speaker = roomState.participants.first { it.isSpeaking }
                    Text(
                        text = "${speaker.name} falando",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalEmerald
                    )
                }
            }
        }

        // Playback Controls Card
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ObsidianOutline.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = roomState.mediaSource?.title ?: "Aguardando mídia",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = playback.errorMessage
                                ?: roomState.mediaSource?.let { "Enviado por ${it.addedByName}" }
                                ?: "Pronto para sincronização em tempo real",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (playback.errorMessage != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!canControl) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(AmberWarning.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Controles bloqueados",
                                tint = AmberWarning,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Bloqueado",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberWarning
                            )
                        }
                    }
                }

                // Seekbar
                val duration = playback.durationMs.coerceAtLeast(1L)
                val currentPos = if (isDraggingSlider) {
                    (sliderDragValue * duration).toLong()
                } else {
                    playback.currentPositionMs.coerceIn(0L, duration)
                }
                val sliderPosition = if (isDraggingSlider) {
                    sliderDragValue
                } else {
                    (currentPos.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                }

                Slider(
                    value = sliderPosition,
                    onValueChange = { fraction ->
                        if (canControl) {
                            isDraggingSlider = true
                            sliderDragValue = fraction
                        }
                    },
                    onValueChangeFinished = {
                        if (canControl) {
                            isDraggingSlider = false
                            onSeekTo((sliderDragValue * duration).toLong())
                        }
                    },
                    enabled = canControl && playback.mediaUrl != null,
                    colors = SliderDefaults.colors(
                        thumbColor = AcousticCyan,
                        activeTrackColor = AcousticCyan,
                        inactiveTrackColor = ObsidianOutline
                    ),
                    modifier = Modifier.testTag("playback_seek_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDurationMs(currentPos),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatDurationMs(playback.durationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Transport buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onSeekRelative(-10_000L) },
                        enabled = canControl && playback.mediaUrl != null,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("seek_back_10s_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay10,
                            contentDescription = "Voltar 10 segundos",
                            tint = if (canControl) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        enabled = canControl && playback.mediaUrl != null,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = AcousticCyan,
                            contentColor = ObsidianBackground
                        ),
                        modifier = Modifier
                            .size(58.dp)
                            .testTag("play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playback.isPlaying) "Pausar" else "Reproduzir",
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    IconButton(
                        onClick = { onSeekRelative(10_000L) },
                        enabled = canControl && playback.mediaUrl != null,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("seek_forward_10s_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forward10,
                            contentDescription = "Avançar 10 segundos",
                            tint = if (canControl) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Media Sources Card
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceVariant),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ObsidianOutline.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Fontes de Mídia",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    AudioHiFiStatusPill(routeState = audioRoute)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onPickLocalFile,
                        enabled = canControl,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AcousticCyan,
                            contentColor = ObsidianBackground
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("pick_local_file_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Arquivo Local", maxLines = 1)
                    }

                    FilledTonalButton(
                        onClick = { showDirectUrlDialog = true },
                        enabled = canControl,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("direct_url_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Link,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Link Direto", maxLines = 1)
                    }
                }

                FilledTonalButton(
                    onClick = onOpenBrowserTab,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_browser_sniffer_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Language,
                        contentDescription = null,
                        tint = SignalEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Abrir Navegador Embutido (Detector .m3u8 / .mp4)")
                }
            }
        }

        // Local HTTP Streaming Server Status Card (visible when serving local file)
        if (localServer.isRunning) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SignalEmerald.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Dns,
                            contentDescription = "Servidor HTTP local",
                            tint = SignalEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Servidor HTTP Local Ativo (Range 206)",
                            style = MaterialTheme.typography.titleSmall,
                            color = SignalEmerald,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "Arquivo: ${localServer.fileName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "LAN: ${localServer.lanUrl}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AcousticCyan
                    )
                    Text(
                        text = "Porta :${localServer.port} • ${localServer.mimeType} • Conexões ativas: ${localServer.activeConnections}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Live WebRTC P2P DataChannel Telemetry Card
        P2pStatusCard(p2pSession = p2pSession)

        // Leave generous space at bottom so Floating PTT never overlaps content
        Spacer(modifier = Modifier.height(84.dp))
    }

    if (showDirectUrlDialog) {
        DirectUrlDialog(
            onDismiss = { showDirectUrlDialog = false },
            onConfirm = { url, title ->
                showDirectUrlDialog = false
                onLoadDirectUrl(url, title)
            }
        )
    }
}

@Composable
private fun DirectUrlDialog(
    onDismiss: () -> Unit,
    onConfirm: (url: String, title: String?) -> Unit
) {
    var urlInput by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                text = "Carregar Stream / Link Direto",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Cole a URL direta de um stream .m3u8, .mp4, .mp3 ou .webm para sincronizar na sala.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("URL da mídia (https://...)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("direct_url_input")
                )
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Título opcional") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(urlInput, titleInput.ifBlank { null }) },
                enabled = urlInput.isNotBlank(),
                modifier = Modifier.testTag("confirm_direct_url_button")
            ) {
                Text("Enviar para a sala")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

fun formatDurationMs(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
