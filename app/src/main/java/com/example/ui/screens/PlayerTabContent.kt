package com.example.ui.screens

import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.components.CinemaSecondaryButton
import com.example.ui.components.CinemaSurfaceCard
import com.example.ui.components.CinemaSurfaceLevel
import com.example.ui.components.CinemaSyncChip
import com.example.ui.components.PulsingSpeakingDot
import com.example.ui.components.RaveFloatingChatOverlay
import com.example.ui.components.RepoParticipantsAvatarRow
import com.example.ui.components.ResizeModeIndicatorBadge
import com.example.ui.components.RoomChatInputBar
import com.example.ui.components.cinemaTextFieldColors
import com.example.ui.components.toExoPlayerResizeMode
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaBorderMuted
import com.example.ui.theme.CinemaBorderSubtle
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCoralAmberBrush
import com.example.ui.theme.CinemaCoralContainer
import com.example.ui.theme.CinemaDanger
import com.example.ui.theme.CinemaInkOnAccent
import com.example.ui.theme.CinemaPlumBase
import com.example.ui.theme.CinemaPlumSurface
import com.example.ui.theme.CinemaPlumSurfaceHigh
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaPlumVoid
import com.example.ui.theme.CinemaPresenceGreen
import com.example.ui.theme.CinemaStageBorderBrush
import com.example.ui.theme.CinemaSyncCyan
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.JetBrainsMonoFontFamily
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
        containerColor = CinemaPlumBase,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CinemaPlumSurface)
                    .imePadding()
                    .then(
                        if (applyBottomNavBarInset) Modifier.navigationBarsPadding()
                        else Modifier
                    )
                    .padding(horizontal = 14.dp, vertical = 9.dp)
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
        CinemaAmbientBackdrop(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding),
            warmGlowAlpha = 0.14f,
            coolGlowAlpha = 0.11f
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 16:9 Cinema Stage with signature Coral->Amber border
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(CinemaPlumVoid)
                        .border(1.5.dp, CinemaStageBorderBrush, RoundedCornerShape(22.dp))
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
                            contentDescription = "A tela está esperando vocês",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            CinemaCoral.copy(alpha = 0.16f),
                                            CinemaPlumVoid.copy(alpha = 0.72f),
                                            CinemaPlumVoid.copy(alpha = 0.92f)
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
                                    text = "A tela está esperando vocês",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = CinemaTextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (canAddMedia) {
                                        "Escolha um filme do aparelho, cole um link ou traga direto da aba Web."
                                    } else {
                                        "Assim que alguém escolher a mídia, tudo começa aqui na mesma hora."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CinemaTextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    if (playback.isBuffering) {
                        CircularProgressIndicator(
                            color = CinemaSyncCyan,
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
                                containerColor = CinemaPlumVoid.copy(alpha = 0.70f),
                                contentColor = CinemaTextPrimary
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
                                containerColor = CinemaPlumVoid.copy(alpha = 0.70f),
                                contentColor = CinemaTextPrimary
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

                    // Speaking presence pill on video top-left (Green strictly for presence)
                    if (roomState.participants.any { it.isSpeaking }) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(CinemaPlumVoid.copy(alpha = 0.74f))
                                .border(1.dp, CinemaPresenceGreen.copy(alpha = 0.55f), RoundedCornerShape(50))
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PulsingSpeakingDot(isSpeaking = true)
                            val speaker = roomState.participants.first { it.isSpeaking }
                            Text(
                                text = "${speaker.name} falando",
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaPresenceGreen,
                                fontWeight = FontWeight.SemiBold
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
                CinemaSurfaceCard(
                    level = CinemaSurfaceLevel.Raised,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = roomState.mediaSource?.title ?: "A tela está esperando vocês",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CinemaTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = playback.errorMessage
                                        ?: roomState.mediaSource?.let { "Escolhido por ${it.addedByName}" }
                                        ?: "Tudo pronto para o primeiro play",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (playback.errorMessage != null) {
                                        CinemaDanger
                                    } else {
                                        CinemaTextSecondary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (playback.mediaUrl != null) {
                                CinemaSyncChip(
                                    text = if (playback.isBuffering) "Sincronizando" else "Em sincronia"
                                )
                            }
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
                            // Sync timeline in Cyan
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
                                    thumbColor = CinemaSyncCyan,
                                    activeTrackColor = CinemaSyncCyan,
                                    inactiveTrackColor = CinemaBorderSubtle
                                ),
                                modifier = Modifier.testTag("playback_seek_slider")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatDurationMs(currentPos),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = CinemaTextSecondary
                                )
                                Text(
                                    text = formatDurationMs(playback.durationMs),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = CinemaTextSecondary
                                )
                            }

                            // Transport Row with Larger Coral->Amber Play/Pause
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onSeekRelative(-10_000L) },
                                    enabled = playback.mediaUrl != null,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(CinemaPlumSurfaceHigh.copy(alpha = 0.72f))
                                        .testTag("seek_back_10s_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Replay10,
                                        contentDescription = "Voltar 10 segundos",
                                        tint = if (playback.mediaUrl != null) CinemaTextPrimary else CinemaTextMuted
                                    )
                                }

                                val playEnabled = playback.mediaUrl != null
                                Box(
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (playEnabled) {
                                                Modifier.background(CinemaCoralAmberBrush)
                                            } else {
                                                Modifier.background(CinemaPlumSurfaceHigh)
                                            }
                                        )
                                        .border(
                                            width = 1.5.dp,
                                            color = if (playEnabled) Color.White.copy(alpha = 0.28f) else CinemaBorderSubtle,
                                            shape = CircleShape
                                        )
                                        .alpha(if (playEnabled) 1f else 0.6f)
                                        .clickable(enabled = playEnabled, onClick = onTogglePlayPause)
                                        .testTag("play_pause_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (playback.isPlaying) "Pausar" else "Reproduzir",
                                        tint = if (playEnabled) CinemaInkOnAccent else CinemaTextMuted,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { onSeekRelative(10_000L) },
                                    enabled = playback.mediaUrl != null,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(CinemaPlumSurfaceHigh.copy(alpha = 0.72f))
                                        .testTag("seek_forward_10s_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Forward10,
                                        contentDescription = "Avançar 10 segundos",
                                        tint = if (playback.mediaUrl != null) CinemaTextPrimary else CinemaTextMuted
                                    )
                                }
                            }
                        } else if (playback.mediaUrl != null) {
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                color = CinemaSyncCyan,
                                trackColor = CinemaBorderSubtle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatDurationMs(currentPos),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = CinemaTextSecondary
                                )
                                Text(
                                    text = formatDurationMs(playback.durationMs),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = CinemaTextSecondary
                                )
                            }
                        }
                    }
                }

                // R.E.P.O.-Style Animated Talking Avatars Row (directly below player controls)
                RepoParticipantsAvatarRow(participants = roomState.participants)

                // Permission-Gated Media Sources Card ("O que vamos assistir?")
                if (canAddMedia) {
                    CinemaSurfaceCard(
                        level = CinemaSurfaceLevel.WarmHighlight,
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.testTag("media_sources_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "O que vamos assistir?",
                                style = MaterialTheme.typography.titleLarge,
                                color = CinemaTextPrimary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CinemaPrimaryGradientButton(
                                    text = "Arquivo local",
                                    onClick = onPickLocalFile,
                                    leadingIcon = Icons.Filled.FolderOpen,
                                    height = 50.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pick_local_file_button")
                                )

                                CinemaSecondaryButton(
                                    text = "Link direto",
                                    onClick = { showDirectUrlDialog = true },
                                    leadingIcon = Icons.Filled.Link,
                                    iconTint = CinemaAmber,
                                    height = 50.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("direct_url_button")
                                )
                            }

                            CinemaSecondaryButton(
                                text = "Buscar na Web",
                                onClick = onOpenBrowserTab,
                                leadingIcon = Icons.Filled.Language,
                                iconTint = CinemaSyncCyan,
                                borderColor = CinemaSyncCyan.copy(alpha = 0.35f),
                                height = 48.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_browser_sniffer_button")
                            )
                        }
                    }
                }

                // Persistent Scrollable Session Chat Card ("Conversa da sessão")
                SessionChatCard(
                    messages = sessionChatMessages,
                    participants = roomState.participants,
                    localUserId = roomState.localUserId
                )

                // Space so content never hides behind the floating hold-to-talk button
                Spacer(modifier = Modifier.height(76.dp))
            }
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

    CinemaSurfaceCard(
        level = CinemaSurfaceLevel.Base,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.testTag("session_chat_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChatBubbleOutline,
                        contentDescription = "Conversa da sessão",
                        tint = CinemaCoral,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Conversa da sessão",
                        style = MaterialTheme.typography.titleMedium,
                        color = CinemaTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CinemaPlumSurfaceHigh)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${messages.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CinemaTextSecondary
                    )
                }
            }

            HorizontalDivider(color = CinemaBorderMuted)

            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "A conversa começa aqui. Comente a cena abaixo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CinemaTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 230.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val isMine = msg.senderId == localUserId
                        val nameColor = participantColors[msg.senderId] ?: CinemaAmber
                        val bubbleShape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isMine) 18.dp else 4.dp,
                            bottomEnd = if (isMine) 4.dp else 18.dp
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
                                        if (isMine) CinemaCoralContainer
                                        else CinemaPlumSurfaceRaised
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isMine) CinemaCoral.copy(alpha = 0.52f)
                                        else CinemaBorderSubtle.copy(alpha = 0.75f),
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
                                    color = CinemaTextPrimary
                                )
                                val formattedTime = formatSessionChatTime(msg.timestamp)
                                if (formattedTime.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = formattedTime,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CinemaTextMuted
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
        containerColor = CinemaPlumSurface,
        title = {
            Text(
                text = "Carregar link direto",
                style = MaterialTheme.typography.titleLarge,
                color = CinemaTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Cole o link direto de um vídeo ou música para assistir em sincronia na sala.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CinemaTextSecondary
                )
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Link da mídia (https://...)") },
                    singleLine = true,
                    colors = cinemaTextFieldColors(focusColor = CinemaCoral),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("direct_url_input")
                )
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Título opcional") },
                    singleLine = true,
                    colors = cinemaTextFieldColors(focusColor = CinemaViolet),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            CinemaPrimaryGradientButton(
                text = "Enviar para a sala",
                onClick = { onConfirm(urlInput, titleInput.ifBlank { null }) },
                enabled = urlInput.isNotBlank(),
                height = 44.dp,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("confirm_direct_url_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = CinemaTextSecondary)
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
