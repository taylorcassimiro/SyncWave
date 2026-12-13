package com.example.ui.screens

import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.RoomChatMessage
import com.example.data.RoomParticipant
import com.example.data.RoomState
import com.example.data.VideoResizeMode
import com.example.service.PlaybackSnapshot
import com.example.ui.components.PulsingSpeakingDot
import com.example.ui.components.RaveFloatingChatOverlay
import com.example.ui.components.RepoParticipantsAvatarRow
import com.example.ui.components.ResizeModeIndicatorBadge
import com.example.ui.components.RoomChatInputBar
import com.example.ui.components.toExoPlayerResizeMode
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SignalEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(UnstableApi::class)
@Composable
fun PlayerTabContent(
    roomState: RoomState,
    exoPlayer: ExoPlayer?,
    playback: PlaybackSnapshot,
    videoResizeMode: VideoResizeMode,
    resizeBadgeTick: Int,
    floatingChatMessages: List<RoomChatMessage>,
    sessionChatMessages: List<RoomChatMessage>,
    chatDraft: String,
    onPickLocalFile: () -> Unit,
    onLoadDirectUrl: (url: String, title: String?) -> Unit,
    onOpenBrowserTab: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onCycleResizeMode: () -> Unit,
    onEnterFullscreen: () -> Unit,
    onChatDraftChange: (String) -> Unit,
    onSendChatMessage: () -> Unit,
    onDismissChatMessage: (String) -> Unit,
    applyBottomNavBarInset: Boolean = false,
    modifier: Modifier = Modifier
) {
    val canPauseVideo = roomState.canLocalUserPauseVideo
    val canAddMedia = roomState.canLocalUserAddMedia
    val canChat = roomState.canLocalUserChat

    var showDirectUrlDialog by remember { mutableStateOf(false) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderDragValue by remember { mutableFloatStateOf(0f) }

    val scrollState = rememberScrollState()

    Scaffold(
        containerColor = ObsidianBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianBackground)
                    .imePadding()
                    .then(
                        if (applyBottomNavBarInset) Modifier.navigationBarsPadding()
                        else Modifier
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                RoomChatInputBar(
                    value = chatDraft,
                    onValueChange = onChatDraftChange,
                    onSend = onSendChatMessage,
                    isTranslucentHud = false,
                    inputTestTag = "player_chat_input",
                    sendTestTag = "player_chat_send_button",
                    enabled = canChat
                )
            }
        },
        modifier = modifier.fillMaxSize()
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 16:9 Cinema Video Stage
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
                                resizeMode = videoResizeMode.toExoPlayerResizeMode()
                                keepScreenOn = true
                                player = exoPlayer
                            }
                        },
                        update = { view ->
                            view.resizeMode = videoResizeMode.toExoPlayerResizeMode()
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
                                text = if (canAddMedia) {
                                    "Escolha um vídeo ou música do aparelho, cole um link ou use a aba Web."
                                } else {
                                    "Aguardando um vídeo ou música ser colocado na sala."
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

                // Center-top brief aspect ratio / resize mode badge (1.5s)
                ResizeModeIndicatorBadge(
                    mode = videoResizeMode,
                    triggerTick = resizeBadgeTick,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                )

                // Top-right HUD: Aspect Ratio toggle + Fullscreen button
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledIconButton(
                        onClick = onCycleResizeMode,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.62f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("inline_aspect_ratio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AspectRatio,
                            contentDescription = "Alternar proporção (${videoResizeMode.label})"
                        )
                    }

                    FilledIconButton(
                        onClick = onEnterFullscreen,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.62f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("enter_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fullscreen,
                            contentDescription = "Ativar Tela Cheia"
                        )
                    }
                }

                // Speaking indicator pill on video top-left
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

                // Temporary translucent floating chat pills (auto-fade after 6s)
                RaveFloatingChatOverlay(
                    messages = floatingChatMessages,
                    onMessageExpired = onDismissChatMessage,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                )
            }

            // Inline Playback Info & Permission-Gated Controls Card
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
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = roomState.mediaSource?.title ?: "Aguardando mídia",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = playback.errorMessage
                                ?: roomState.mediaSource?.let { "Colocado por ${it.addedByName}" }
                                ?: "Tudo pronto para assistir juntos",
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

                    val duration = playback.durationMs.coerceAtLeast(1L)
                    val currentPos = if (isDraggingSlider) {
                        (sliderDragValue * duration).toLong()
                    } else {
                        playback.currentPositionMs.coerceIn(0L, duration)
                    }
                    val progressFraction = if (isDraggingSlider) {
                        sliderDragValue
                    } else {
                        (currentPos.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                    }

                    if (canPauseVideo) {
                        Slider(
                            value = progressFraction,
                            onValueChange = { fraction ->
                                isDraggingSlider = true
                                sliderDragValue = fraction
                            },
                            onValueChangeFinished = {
                                isDraggingSlider = false
                                onSeekTo((sliderDragValue * duration).toLong())
                            },
                            enabled = playback.mediaUrl != null,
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onSeekRelative(-10_000L) },
                                enabled = playback.mediaUrl != null,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("seek_back_10s_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Replay10,
                                    contentDescription = "Voltar 10 segundos",
                                    tint = if (playback.mediaUrl != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            FilledIconButton(
                                onClick = onTogglePlayPause,
                                enabled = playback.mediaUrl != null,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = AcousticCyan,
                                    contentColor = ObsidianBackground
                                ),
                                modifier = Modifier
                                    .size(56.dp)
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
                                enabled = playback.mediaUrl != null,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("seek_forward_10s_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Forward10,
                                    contentDescription = "Avançar 10 segundos",
                                    tint = if (playback.mediaUrl != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (playback.mediaUrl != null) {
                        // Read-only progress display for participants without pause/seek permission
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            color = AcousticCyan,
                            trackColor = ObsidianOutline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatDurationMs(currentPos),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatDurationMs(playback.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // R.E.P.O.-Style Animated Talking Avatars Row (directly below player controls)
            RepoParticipantsAvatarRow(participants = roomState.participants)

            // Permission-Gated Media Sources Card (completely hidden if user lacks media permission)
            if (canAddMedia) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceVariant),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianOutline.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        .testTag("media_sources_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Fontes de Mídia",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onPickLocalFile,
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
                                Text("Arquivo Local", maxLines = 1, fontWeight = FontWeight.Bold)
                            }

                            FilledTonalButton(
                                onClick = { showDirectUrlDialog = true },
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
                            Text("Web")
                        }
                    }
                }
            }

            // Persistent Scrollable Session Chat Card (Chat da Sessão)
            SessionChatCard(
                messages = sessionChatMessages,
                participants = roomState.participants,
                localUserId = roomState.localUserId
            )

            // Space so content never hides behind the floating hold-to-talk button
            Spacer(modifier = Modifier.height(74.dp))
        }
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
private fun SessionChatCard(
    messages: List<RoomChatMessage>,
    participants: List<RoomParticipant>,
    localUserId: String,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val participantColors = remember(participants) {
        participants.associate { it.id to parseAvatarColor(it.avatarColor) }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .testTag("session_chat_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChatBubbleOutline,
                        contentDescription = "Chat da Sessão",
                        tint = AcousticCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Chat da Sessão",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "${messages.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))

            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nenhuma mensagem na sessão ainda. Digite abaixo para conversar com a sala.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 230.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val isMine = msg.senderId == localUserId
                        val nameColor = participantColors[msg.senderId] ?: AcousticCyan
                        val bubbleShape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isMine) 16.dp else 4.dp,
                            bottomEnd = if (isMine) 4.dp else 16.dp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                        ) {
                            Column(
                                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                                modifier = Modifier
                                    .widthIn(max = 280.dp)
                                    .clip(bubbleShape)
                                    .background(
                                        if (isMine) AcousticCyan.copy(alpha = 0.22f)
                                        else ObsidianSurfaceVariant
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isMine) AcousticCyan.copy(alpha = 0.55f)
                                        else ObsidianOutline.copy(alpha = 0.7f),
                                        shape = bubbleShape
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                if (!isMine) {
                                    Text(
                                        text = msg.senderName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = nameColor,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                }
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White
                                )
                                val formattedTime = formatSessionChatTime(msg.timestamp)
                                if (formattedTime.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = formattedTime,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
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
                text = "Carregar Link Direto",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Cole o link direto de um vídeo ou música para sincronizar na sala.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Link da mídia (https://...)") },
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

private fun formatSessionChatTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return ""
    val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    return formatter.format(Date(timestampMs))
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
