package com.example.ui.screens

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.audio.PttTelemetryState
import com.example.data.MediaSourceType
import com.example.data.RoomChatMessage
import com.example.data.RoomParticipant
import com.example.data.RoomState
import com.example.data.VideoResizeMode
import com.example.data.formatCleanMediaTitle
import com.example.media.YouTubeUrlHelper
import com.example.service.PlaybackSnapshot
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaSeats2_5D
import com.example.ui.components.CinemaSurfaceCard
import com.example.ui.components.CinemaSurfaceLevel
import com.example.ui.components.FullWidthHoldToTalkBar
import com.example.ui.components.RaveFloatingChatOverlay
import com.example.ui.components.ResizeModeIndicatorBadge
import com.example.ui.components.RobotColorVariant
import com.example.ui.components.RoomChatInputBar
import com.example.ui.components.SyncWaveRobotTransparentImage
import com.example.ui.components.SyncWaveSpeakingChip
import com.example.ui.components.cinemaTextFieldColors
import com.example.ui.components.toExoPlayerResizeMode
import com.example.ui.theme.SyncWaveColors
import com.example.viewmodel.RoomSyncBannerState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(UnstableApi::class)
@Composable
fun PlayerTabContent(
    roomState: RoomState,
    exoPlayer: ExoPlayer?,
    playback: PlaybackSnapshot,
    youtubeSeekCommandTick: Int = 0,
    isNetworkConnected: Boolean = true,
    isPersistentlyDisconnected: Boolean = false,
    typingParticipantNames: List<String> = emptyList(),
    pttTelemetry: PttTelemetryState,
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
    onYouTubePlaybackStateChanged: (isPlaying: Boolean, positionMs: Long, durationMs: Long, fromUserInteraction: Boolean) -> Unit = { _, _, _, _ -> },
    onCycleResizeMode: () -> Unit,
    onEnterFullscreen: () -> Unit,
    onChatDraftChange: (String) -> Unit,
    onSendChatMessage: () -> Unit,
    onDismissChatMessage: (String) -> Unit,
    onSendQuickHeart: () -> Unit,
    onPttStart: () -> Unit,
    onPttEnd: () -> Unit,
    partnerId: String? = null,
    applyBottomNavBarInset: Boolean = false
) {
    var showDirectLinkDialog by remember { mutableStateOf(false) }
    var directUrlInput by rememberSaveable { mutableStateOf("") }
    var directTitleInput by rememberSaveable { mutableStateOf("") }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableFloatStateOf(0f) }

    val scrollState = rememberScrollState()
    var mainStageBottomPx by remember { mutableIntStateOf(0) }

    val mediaUrl = roomState.mediaSource?.url ?: playback.mediaUrl
    val youtubeVideoId = remember(mediaUrl) { YouTubeUrlHelper.extractVideoId(mediaUrl) }
    val hasMedia = roomState.mediaSource != null || playback.mediaUrl != null

    // Máquina de estados explícita de sincronia (5 estados obrigatórios do item 2.1)
    val syncBannerState = when {
        isPersistentlyDisconnected -> RoomSyncBannerState.DISCONNECTED
        !isNetworkConnected -> RoomSyncBannerState.RECONNECTING
        roomState.participants.size <= 1 -> RoomSyncBannerState.NOT_SYNCED
        !hasMedia -> RoomSyncBannerState.WAITING_MEDIA
        else -> RoomSyncBannerState.IN_SYNC
    }

    val isLiveStream = remember(mediaUrl) {
        val u = mediaUrl.orEmpty().lowercase(Locale.US)
        u.contains("/live/") || u.contains("live=1")
    }
    val stageSourceLabel = remember(roomState.mediaSource?.type, youtubeVideoId, isLiveStream) {
        when {
            isLiveStream -> "AO VIVO"
            youtubeVideoId != null -> "YouTube"
            roomState.mediaSource?.type == MediaSourceType.LOCAL_HTTP -> "Arquivo"
            else -> "Vídeo Web"
        }
    }

    val canControlMediaSources = roomState.canLocalUserAddMedia
    val canPauseOrSeek = roomState.canLocalUserPauseVideo
    val canChat = roomState.canLocalUserChat
    val canSpeak = roomState.canLocalUserSpeak

    val cleanTitle = remember(roomState.mediaSource?.title, roomState.mediaSource?.addedByName, playback.mediaTitle) {
        val who = roomState.mediaSource?.addedByName?.takeIf { it.isNotBlank() }
        formatCleanMediaTitle(
            rawTitle = roomState.mediaSource?.title ?: playback.mediaTitle,
            fallback = if (who != null) "Vídeo de $who" else "Vídeo da sessão"
        )
    }

    val durationMs = playback.durationMs.coerceAtLeast(1L)
    val sliderValue = if (isScrubbing) {
        scrubPositionMs.coerceIn(0f, durationMs.toFloat())
    } else {
        playback.currentPositionMs.coerceIn(0L, durationMs).toFloat()
    }
    val progressFraction = (sliderValue / durationMs.toFloat()).coerceIn(0f, 1f)

    val activeSpeaker = remember(roomState.participants) {
        roomState.participants.firstOrNull { it.isSpeaking }
    }

    // Mini-player aparece SOMENTE quando o palco principal sair completamente da área visível
    val showStickyMiniPlayer by remember(hasMedia) {
        derivedStateOf {
            hasMedia && mainStageBottomPx > 0 && scrollState.value >= mainStageBottomPx
        }
    }

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    // Agrupa reações e depois constrói blocos consecutivos por autor (até 3 minutos)
    val groupedMessages = remember(sessionChatMessages) {
        groupReactionMessages(sessionChatMessages.takeLast(80))
    }

    CinemaAmbientBackdrop(warmGlowAlpha = 0.14f, coolGlowAlpha = 0.14f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .imePadding()
                .then(if (applyBottomNavBarInset) Modifier.navigationBarsPadding() else Modifier)
        ) {
            if (showStickyMiniPlayer) {
                StickyCompactMiniPlayerBar(
                    title = cleanTitle,
                    durationLabel = formatMediaTimestamp(playback.durationMs),
                    sourceLabel = stageSourceLabel,
                    isPlaying = playback.isPlaying,
                    syncState = syncBannerState,
                    canPause = canPauseOrSeek,
                    onTogglePlayPause = onTogglePlayPause,
                    onOpenFullscreen = onEnterFullscreen
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Máquina de estados de sincronia (5 estados explícitos com cores corretas)
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    SyncStatusStateBanner(state = syncBannerState)
                }

                if (hasMedia) {
                    // ---- PALCO PRINCIPAL (medido via onGloballyPositioned para evitar mini-player duplicado) ----
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .onGloballyPositioned { coords ->
                                mainStageBottomPx = (coords.positionInParent().y + coords.size.height).toInt()
                            }
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.Black)
                            .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(24.dp))
                            .testTag("inline_video_stage")
                    ) {
                        if (youtubeVideoId != null) {
                            YouTubeSyncedStagePlayer(
                                videoId = youtubeVideoId,
                                isPlaying = playback.isPlaying,
                                targetPositionMs = playback.currentPositionMs,
                                seekCommandTick = youtubeSeekCommandTick,
                                onStateChanged = onYouTubePlaybackStateChanged,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (exoPlayer != null) {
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
                                    if (view.player !== exoPlayer) {
                                        view.player = exoPlayer
                                    }
                                    val targetResize = videoResizeMode.toExoPlayerResizeMode()
                                    if (view.resizeMode != targetResize) {
                                        view.resizeMode = targetResize
                                    }
                                },
                                onRelease = { view ->
                                    view.player = null
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        if (youtubeVideoId == null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                                        )
                                    )
                            )

                            // Selo honesto da fonte (NUNCA "Ao vivo" em vídeo gravado)
                            StageSourcePill(
                                label = stageSourceLabel,
                                isLive = isLiveStream,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            )

                            if (playback.isBuffering) {
                                CircularProgressIndicator(
                                    color = SyncWaveColors.Cyan,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(36.dp)
                                )
                            }

                            ResizeModeIndicatorBadge(
                                mode = videoResizeMode,
                                triggerTick = resizeBadgeTick,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 10.dp)
                            )

                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = onCycleResizeMode,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(SyncWaveColors.Plum950.copy(alpha = 0.72f))
                                        .border(1.dp, SyncWaveColors.Line, CircleShape)
                                        .testTag("inline_aspect_ratio_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AspectRatio,
                                        contentDescription = "Alternar proporção (${videoResizeMode.label})",
                                        tint = SyncWaveColors.Amber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onEnterFullscreen,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(SyncWaveColors.Plum950.copy(alpha = 0.72f))
                                        .border(1.dp, SyncWaveColors.Line, CircleShape)
                                        .testTag("enter_fullscreen_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Fullscreen,
                                        contentDescription = "Tela cheia",
                                        tint = SyncWaveColors.Ink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            val durationSuffix = if (playback.durationMs > 0L) {
                                " • ${formatMediaTimestamp(playback.durationMs)}"
                            } else ""
                            Text(
                                text = "$cleanTitle$durationSuffix",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black
                                ),
                                color = SyncWaveColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
                            )
                        }

                        RaveFloatingChatOverlay(
                            messages = floatingChatMessages,
                            onMessageExpired = onDismissChatMessage,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 10.dp, end = 10.dp, bottom = 34.dp)
                        )
                    }

                    if (youtubeVideoId != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            StageSourcePill(label = stageSourceLabel, isLive = isLiveStream)
                            Text(
                                text = cleanTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = SyncWaveColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // ---- BARRA DE PROGRESSO GRADIENTE ----
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = formatMediaTimestamp(sliderValue.toLong()),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = SyncWaveColors.Ink2
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(SyncWaveColors.Plum700)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progressFraction)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(SyncWaveColors.GradCta)
                                )
                            }
                            Slider(
                                value = sliderValue,
                                onValueChange = { value ->
                                    if (canPauseOrSeek) {
                                        isScrubbing = true
                                        scrubPositionMs = value
                                    }
                                },
                                onValueChangeFinished = {
                                    if (canPauseOrSeek) {
                                        isScrubbing = false
                                        onSeekTo(scrubPositionMs.toLong())
                                    }
                                },
                                enabled = canPauseOrSeek,
                                valueRange = 0f..durationMs.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = SyncWaveColors.Amber,
                                    activeTrackColor = Color.Transparent,
                                    inactiveTrackColor = Color.Transparent,
                                    disabledThumbColor = Color.Transparent,
                                    disabledActiveTrackColor = Color.Transparent,
                                    disabledInactiveTrackColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (canPauseOrSeek) 1f else 0.35f)
                                    .testTag("player_seek_slider")
                            )
                        }
                        Text(
                            text = formatMediaTimestamp(playback.durationMs),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = SyncWaveColors.Ink2
                        )
                    }

                    // ---- CONTROLES CENTRAIS ----
                    if (canPauseOrSeek) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 70.dp, height = 46.dp)
                                    .clip(CircleShape)
                                    .background(SyncWaveColors.Plum700)
                                    .border(1.5.dp, SyncWaveColors.Line, CircleShape)
                                    .clickable { onSeekRelative(-10_000L) }
                                    .testTag("player_rewind_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FastRewind,
                                    contentDescription = "Voltar 10 segundos",
                                    tint = SyncWaveColors.Ink,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .shadow(
                                        elevation = 12.dp,
                                        shape = CircleShape,
                                        ambientColor = SyncWaveColors.Coral.copy(alpha = 0.45f),
                                        spotColor = SyncWaveColors.Coral.copy(alpha = 0.45f)
                                    )
                                    .clip(CircleShape)
                                    .background(SyncWaveColors.GradCta)
                                    .clickable(onClick = onTogglePlayPause)
                                    .testTag("player_play_pause_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (playback.isPlaying) "Pausar" else "Reproduzir",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(width = 70.dp, height = 46.dp)
                                    .clip(CircleShape)
                                    .background(SyncWaveColors.Plum700)
                                    .border(1.5.dp, SyncWaveColors.Line, CircleShape)
                                    .clickable { onSeekRelative(10_000L) }
                                    .testTag("player_forward_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FastForward,
                                    contentDescription = "Avançar 10 segundos",
                                    tint = SyncWaveColors.Ink,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "O anfitrião está controlando a reprodução",
                            style = MaterialTheme.typography.labelSmall,
                            color = SyncWaveColors.Ink3,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    CinemaSurfaceCard(
                        level = CinemaSurfaceLevel.Base,
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier
                            .onGloballyPositioned { coords ->
                                mainStageBottomPx = (coords.positionInParent().y + coords.size.height).toInt()
                            }
                            .testTag("empty_media_stage_card")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_stage_wave),
                                contentDescription = "Tela aguardando mídia",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(118.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(18.dp))
                            )
                            Text(
                                text = "A tela está esperando vocês",
                                style = MaterialTheme.typography.titleMedium,
                                color = SyncWaveColors.Ink,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (canControlMediaSources) {
                                    "Escolha um Arquivo, cole um Link ou abra Apps (YouTube e Web)."
                                } else {
                                    "Assim que o anfitrião escolher um vídeo, ele começa aqui em sincronia."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SyncWaveColors.Ink2,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // ---- FONTES DE MÍDIA VISÍVEIS SEM ROLAGEM ESCONDIDA (Arquivo / Link / Apps) ----
                if (canControlMediaSources) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MediaSourceTileButton(
                            label = "Arquivo",
                            icon = Icons.Filled.Description,
                            backgroundBrush = SyncWaveColors.GradSourceFile,
                            borderColor = Color.Transparent,
                            contentColor = Color.White,
                            onClick = onPickLocalFile,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("source_local_file_button")
                        )
                        MediaSourceTileButton(
                            label = "Link",
                            icon = Icons.Filled.Link,
                            backgroundBrush = SyncWaveColors.GradSourceLink,
                            borderColor = Color.Transparent,
                            contentColor = Color.White,
                            onClick = { showDirectLinkDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("source_direct_link_button")
                        )
                        MediaSourceTileButton(
                            label = "Apps",
                            icon = Icons.Filled.Apps,
                            backgroundBrush = Brush.verticalGradient(
                                listOf(SyncWaveColors.Plum700, SyncWaveColors.Plum700)
                            ),
                            borderColor = SyncWaveColors.Violet,
                            contentColor = SyncWaveColors.VioletSoft,
                            onClick = onOpenBrowserTab,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("source_web_browser_button")
                        )
                    }
                }

                // ---- PLATEIA CINEMA 2.5D (2/2 na sala do casal, x/8 nas salas comuns) ----
                CinemaSeats2_5D(
                    participants = roomState.participants,
                    partnerId = partnerId,
                    isCoupleRoom = roomState.isCoupleRoom
                )

                // ---- CONVERSA DA SESSÃO (mensagens agrupadas por autor) ----
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Conversa da sessão",
                            style = MaterialTheme.typography.titleMedium,
                            color = SyncWaveColors.Ink
                        )
                        if (activeSpeaker != null) {
                            SyncWaveSpeakingChip(text = "${activeSpeaker.name} falando")
                        }
                    }

                    if (groupedMessages.isEmpty()) {
                        CinemaSurfaceCard(
                            level = CinemaSurfaceLevel.Base,
                            cornerRadius = 24.dp,
                            contentPadding = PaddingValues(15.dp)
                        ) {
                            Text(
                                text = "Preparem a pipoca! Mandem a primeira mensagem da sessão 🍿",
                                style = MaterialTheme.typography.bodySmall,
                                color = SyncWaveColors.Ink2,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("session_chat_list")
                        ) {
                            groupedMessages.forEachIndexed { index, msg ->
                                val prev = groupedMessages.getOrNull(index - 1)
                                val next = groupedMessages.getOrNull(index + 1)
                                val isSameAsPrev = prev != null &&
                                    prev.senderId == msg.senderId &&
                                    (msg.timestamp - prev.timestamp) in 0L..180_000L
                                val isSameAsNext = next != null &&
                                    next.senderId == msg.senderId &&
                                    (next.timestamp - msg.timestamp) in 0L..180_000L

                                if (index > 0) {
                                    Spacer(modifier = Modifier.height(if (isSameAsPrev) 4.dp else 12.dp))
                                }

                                SessionChatBubbleRow(
                                    message = msg,
                                    participants = roomState.participants,
                                    localUserId = roomState.localUserId,
                                    showAuthorHeader = !isSameAsPrev,
                                    showAvatar = !isSameAsNext
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // ---- DOCK INFERIOR FIXO: Indicador de digitação + Chat + Segurar para falar ----
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SyncWaveColors.Plum900)
            ) {
                HorizontalDivider(color = SyncWaveColors.Line, thickness = 1.5.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (typingParticipantNames.isNotEmpty()) {
                        val typingLabel = if (typingParticipantNames.size == 1) {
                            "${typingParticipantNames.first()} está digitando…"
                        } else {
                            "${typingParticipantNames.take(2).joinToString(" e ")} estão digitando…"
                        }
                        Text(
                            text = typingLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SyncWaveColors.VioletSoft,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }

                    RoomChatInputBar(
                        value = chatDraft,
                        onValueChange = onChatDraftChange,
                        onSend = onSendChatMessage,
                        isTranslucentHud = false,
                        inputTestTag = "inline_chat_input",
                        sendTestTag = "inline_chat_send_button",
                        enabled = canChat,
                        onQuickHeartClick = onSendQuickHeart
                    )

                    if (!isImeVisible) {
                        FullWidthHoldToTalkBar(
                            telemetry = pttTelemetry,
                            enabled = canSpeak,
                            onPressStart = onPttStart,
                            onPressEnd = onPttEnd
                        )
                    }
                }
            }
        }
    }

    if (showDirectLinkDialog) {
        AlertDialog(
            onDismissRequest = { showDirectLinkDialog = false },
            containerColor = SyncWaveColors.Plum800,
            titleContentColor = SyncWaveColors.Ink,
            textContentColor = SyncWaveColors.Ink2,
            title = {
                Text(
                    text = "Abrir vídeo por link",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = directUrlInput,
                        onValueChange = { directUrlInput = it },
                        label = { Text("Link do vídeo ou YouTube") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = cinemaTextFieldColors(focusColor = SyncWaveColors.Coral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_link_url_input")
                    )
                    OutlinedTextField(
                        value = directTitleInput,
                        onValueChange = { directTitleInput = it.take(60) },
                        label = { Text("Nome do filme (opcional)") },
                        placeholder = { Text("Ex: Nosso filme de hoje") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = cinemaTextFieldColors(focusColor = SyncWaveColors.Violet),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = directUrlInput.trim()
                        if (trimmed.isNotBlank()) {
                            onLoadDirectUrl(trimmed, directTitleInput.trim().ifBlank { null })
                            directUrlInput = ""
                            directTitleInput = ""
                            showDirectLinkDialog = false
                        }
                    }
                ) {
                    Text("Assistir agora", color = SyncWaveColors.Coral, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDirectLinkDialog = false }) {
                    Text("Cancelar", color = SyncWaveColors.Ink3)
                }
            }
        )
    }
}

/**
 * Selo da máquina de 5 estados de sincronia (Item 2.1):
 * - NOT_SYNCED -> "Não sincronizado" em Amarelo/Âmbar (#FFB35C)
 * - WAITING_MEDIA -> "Aguardando mídia" em Violeta suave (#C4A6FF)
 * - IN_SYNC -> "Em sincronia" em Verde (#3DDC97)
 * - RECONNECTING -> "Reconectando com a sala…" em Amarelo/Âmbar (#FFB35C)
 * - DISCONNECTED -> "Desconectado" em Vermelho alerta (#FF5D73)
 */
@Composable
private fun SyncStatusStateBanner(
    state: RoomSyncBannerState,
    modifier: Modifier = Modifier
) {
    val (label, accent, solidGreen) = when (state) {
        RoomSyncBannerState.NOT_SYNCED -> Triple("Não sincronizado", SyncWaveColors.Amber, false)
        RoomSyncBannerState.WAITING_MEDIA -> Triple("Aguardando mídia", SyncWaveColors.VioletSoft, false)
        RoomSyncBannerState.IN_SYNC -> Triple("Em sincronia", SyncWaveColors.Green, true)
        RoomSyncBannerState.RECONNECTING -> Triple("Reconectando com a sala…", SyncWaveColors.Amber, false)
        RoomSyncBannerState.DISCONNECTED -> Triple("Desconectado", SyncWaveColors.Danger, false)
    }

    val bgColor = if (solidGreen) SyncWaveColors.Green else accent.copy(alpha = 0.16f)
    val textColor = if (solidGreen) SyncWaveColors.GreenInk else accent
    val borderColor = if (solidGreen) SyncWaveColors.Green else accent.copy(alpha = 0.62f)

    Row(
        modifier = modifier
            .then(
                if (solidGreen) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = SyncWaveColors.Green.copy(alpha = 0.38f),
                        spotColor = SyncWaveColors.Green.copy(alpha = 0.38f)
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .background(bgColor)
            .border(1.5.dp, borderColor, CircleShape)
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("room_sync_status_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(textColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun StageSourcePill(
    label: String,
    isLive: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (isLive) SyncWaveColors.Danger else SyncWaveColors.Plum950.copy(alpha = 0.78f)
    val fg = if (isLive) Color.White else SyncWaveColors.Ink2
    val border = if (isLive) SyncWaveColors.Danger else SyncWaveColors.Line
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (isLive) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
            color = fg
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeSyncedStagePlayer(
    videoId: String,
    isPlaying: Boolean,
    targetPositionMs: Long,
    seekCommandTick: Int,
    onStateChanged: (isPlaying: Boolean, positionMs: Long, durationMs: Long, fromUserInteraction: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val latestOnStateChanged by rememberUpdatedState(onStateChanged)
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loadedVideoId by remember { mutableStateOf("") }
    val initialStartSec = remember(videoId) { (targetPositionMs / 1000L).coerceAtLeast(0L) }

    val embedHtml = remember(videoId) {
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
          <style>
            html,body,#player{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden;}
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script>
            var player;
            var suppressBroadcastUntil = 0;
            var tag = document.createElement('script');
            tag.src = "https://www.youtube.com/iframe_api";
            document.head.appendChild(tag);
            function onYouTubeIframeAPIReady() {
              player = new YT.Player('player', {
                width: '100%',
                height: '100%',
                videoId: '$videoId',
                playerVars: {
                  autoplay: ${if (isPlaying) 1 else 0},
                  start: $initialStartSec,
                  playsinline: 1,
                  rel: 0,
                  modestbranding: 1,
                  controls: 1,
                  origin: 'https://www.youtube.com'
                },
                events: {
                  'onReady': function(e) {
                    suppressBroadcastUntil = Date.now() + 900;
                    if (${if (isPlaying) "true" else "false"}) {
                      e.target.playVideo();
                    }
                  },
                  'onStateChange': function(e) {
                    if (!player || !window.SyncWaveYT) return;
                    var playing = (e.data === 1);
                    var paused = (e.data === 2);
                    if (playing || paused) {
                      var cur = Math.round((player.getCurrentTime() || 0) * 1000);
                      var dur = Math.round((player.getDuration() || 0) * 1000);
                      var userInitiated = Date.now() > suppressBroadcastUntil;
                      window.SyncWaveYT.onPlayerState(playing, cur, dur, userInitiated);
                    }
                  }
                }
              });
              setInterval(function() {
                if (player && player.getCurrentTime && window.SyncWaveYT) {
                  var st = player.getPlayerState ? player.getPlayerState() : -1;
                  if (st === 1 || st === 2) {
                    var cur = Math.round((player.getCurrentTime() || 0) * 1000);
                    var dur = Math.round((player.getDuration() || 0) * 1000);
                    window.SyncWaveYT.onPlayerState(st === 1, cur, dur, false);
                  }
                }
              }, 1000);
            }
            function swSetPlaying(play) {
              if (!player || !player.playVideo) return;
              suppressBroadcastUntil = Date.now() + 800;
              if (play) player.playVideo(); else player.pauseVideo();
            }
            function swSeekTo(sec) {
              if (!player || !player.seekTo) return;
              suppressBroadcastUntil = Date.now() + 900;
              player.seekTo(sec, true);
            }
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    LaunchedEffect(isPlaying, webViewRef) {
        webViewRef?.evaluateJavascript("if(window.swSetPlaying){swSetPlaying($isPlaying);}", null)
    }

    LaunchedEffect(seekCommandTick, webViewRef) {
        if (seekCommandTick > 0) {
            val sec = targetPositionMs / 1000.0
            webViewRef?.evaluateJavascript("if(window.swSeekTo){swSeekTo($sec);}", null)
        }
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onPlayerState(
                            playing: Boolean,
                            posMs: Long,
                            durMs: Long,
                            fromUser: Boolean
                        ) {
                            mainHandler.post {
                                latestOnStateChanged(playing, posMs, durMs, fromUser)
                            }
                        }
                    },
                    "SyncWaveYT"
                )
                loadedVideoId = videoId
                loadDataWithBaseURL("https://www.youtube.com", embedHtml, "text/html", "UTF-8", null)
                webViewRef = this
            }
        },
        update = { view ->
            if (loadedVideoId != videoId) {
                loadedVideoId = videoId
                view.loadDataWithBaseURL("https://www.youtube.com", embedHtml, "text/html", "UTF-8", null)
            }
        },
        onRelease = { view ->
            view.stopLoading()
            view.destroy()
            if (webViewRef === view) {
                webViewRef = null
            }
        },
        modifier = modifier
    )
}

@Composable
private fun StickyCompactMiniPlayerBar(
    title: String,
    durationLabel: String,
    sourceLabel: String,
    isPlaying: Boolean,
    syncState: RoomSyncBannerState,
    canPause: Boolean,
    onTogglePlayPause: () -> Unit,
    onOpenFullscreen: () -> Unit
) {
    val statusText = when (syncState) {
        RoomSyncBannerState.IN_SYNC -> if (isPlaying) "$sourceLabel • Em sincronia" else "$sourceLabel • Pausado"
        RoomSyncBannerState.NOT_SYNCED -> "$sourceLabel • Não sincronizado"
        RoomSyncBannerState.RECONNECTING -> "Reconectando com a sala…"
        RoomSyncBannerState.DISCONNECTED -> "Desconectado"
        RoomSyncBannerState.WAITING_MEDIA -> "Aguardando mídia"
    }
    val statusColor = when (syncState) {
        RoomSyncBannerState.IN_SYNC -> SyncWaveColors.Green
        RoomSyncBannerState.NOT_SYNCED, RoomSyncBannerState.RECONNECTING -> SyncWaveColors.Amber
        RoomSyncBannerState.DISCONNECTED -> SyncWaveColors.Danger
        RoomSyncBannerState.WAITING_MEDIA -> SyncWaveColors.VioletSoft
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(SyncWaveColors.Plum800)
            .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenFullscreen)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_stage_wave),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 64.dp, height = 42.dp)
                .clip(RoundedCornerShape(12.dp))
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (durationLabel != "00:00") "$title • $durationLabel" else title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = SyncWaveColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = statusColor
            )
        }
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(SyncWaveColors.GradCta)
                .clickable(enabled = canPause, onClick = onTogglePlayPause),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                tint = Color.White,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun MediaSourceTileButton(
    label: String,
    icon: ImageVector,
    backgroundBrush: Brush,
    borderColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(backgroundBrush)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.5.dp, borderColor, shape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Black
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}

/**
 * Mensagem agrupada por autor:
 * - Mostra cabeçalho (nome + hora) apenas na primeira mensagem do bloco consecutivo
 * - Mostra o avatar robozinho apenas uma vez no fim do bloco (alinhado ao grupo)
 */
@Composable
private fun SessionChatBubbleRow(
    message: RoomChatMessage,
    participants: List<RoomParticipant>,
    localUserId: String,
    showAuthorHeader: Boolean,
    showAvatar: Boolean
) {
    val isMine = message.senderId == localUserId
    val participant = remember(participants, message.senderId) {
        participants.firstOrNull { it.id == message.senderId }
    }
    val avatarColor = participant?.avatarColor ?: if (isMine) {
        RobotColorVariant.CORAL.hex
    } else {
        RobotColorVariant.VIOLETA.hex
    }
    val timeText = remember(message.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp))
    }
    val bubbleShape = if (isMine) {
        RoundedCornerShape(
            topStart = 20.dp,
            topEnd = if (showAuthorHeader) 20.dp else 10.dp,
            bottomEnd = if (showAvatar) 7.dp else 10.dp,
            bottomStart = 20.dp
        )
    } else {
        RoundedCornerShape(
            topStart = if (showAuthorHeader) 20.dp else 10.dp,
            topEnd = 20.dp,
            bottomEnd = 20.dp,
            bottomStart = if (showAvatar) 7.dp else 10.dp
        )
    }
    val bubbleBrush = if (isMine) {
        SyncWaveColors.GradMyMessage
    } else {
        Brush.verticalGradient(listOf(SyncWaveColors.Plum800, SyncWaveColors.Plum800))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = if (isMine) {
            Arrangement.spacedBy(10.dp, Alignment.End)
        } else {
            Arrangement.spacedBy(10.dp, Alignment.Start)
        }
    ) {
        if (!isMine) {
            if (showAvatar) {
                SyncWaveRobotTransparentImage(
                    avatarColorHex = avatarColor,
                    isSpeaking = participant?.isSpeaking == true,
                    modifier = Modifier.size(40.dp)
                )
            } else {
                Spacer(modifier = Modifier.width(40.dp))
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = 276.dp)
                .clip(bubbleShape)
                .background(bubbleBrush)
                .border(1.5.dp, SyncWaveColors.Line, bubbleShape)
                .padding(horizontal = 14.dp, vertical = if (showAuthorHeader) 9.dp else 7.dp)
        ) {
            if (showAuthorHeader) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = if (participant?.isSpeaking == true) {
                            SyncWaveColors.Amber
                        } else {
                            RobotColorVariant.fromHex(avatarColor).color
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = SyncWaveColors.Ink3
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
            }
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = SyncWaveColors.Ink
            )
        }

        if (isMine) {
            if (showAvatar) {
                SyncWaveRobotTransparentImage(
                    avatarColorHex = avatarColor,
                    isSpeaking = participant?.isSpeaking == true,
                    modifier = Modifier.size(40.dp)
                )
            } else {
                Spacer(modifier = Modifier.width(40.dp))
            }
        }
    }
}

private fun formatMediaTimestamp(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

private fun groupReactionMessages(messages: List<RoomChatMessage>): List<RoomChatMessage> {
    val reactionEmojis = setOf("❤️", "🍿", "😂", "🥹", "🔥", "💜")
    val grouped = mutableListOf<RoomChatMessage>()
    for (msg in messages) {
        val last = grouped.lastOrNull()
        val isReaction = msg.text.trim() in reactionEmojis
        if (isReaction && last != null && last.senderId == msg.senderId &&
            last.text.split(" ").all { it in reactionEmojis } &&
            msg.timestamp - last.timestamp < 120_000L
        ) {
            grouped[grouped.lastIndex] = last.copy(text = last.text + " " + msg.text.trim())
        } else {
            grouped.add(msg)
        }
    }
    return grouped
}
