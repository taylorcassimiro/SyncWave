package com.example.ui.screens

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Movie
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.audio.PttTelemetryState
import com.example.data.RoomChatMessage
import com.example.data.RoomParticipant
import com.example.data.RoomState
import com.example.data.VideoResizeMode
import com.example.data.formatCleanMediaTitle
import com.example.service.PlaybackSnapshot
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaPresenceChip
import com.example.ui.components.CinemaSurfaceCard
import com.example.ui.components.CinemaSurfaceLevel
import com.example.ui.components.CinemaSyncChip
import com.example.ui.components.FullWidthHoldToTalkBar
import com.example.ui.components.RaveFloatingChatOverlay
import com.example.ui.components.RepoParticipantsAvatarRow
import com.example.ui.components.ResizeModeIndicatorBadge
import com.example.ui.components.RobotAvatarState
import com.example.ui.components.RobotColorVariant
import com.example.ui.components.RoomChatInputBar
import com.example.ui.components.SyncWaveRobotAvatar
import com.example.ui.components.cinemaTextFieldColors
import com.example.ui.components.toExoPlayerResizeMode
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaBorderMuted
import com.example.ui.theme.CinemaBorderSubtle
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCoralAmberBrush
import com.example.ui.theme.CinemaPlumSurface
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaPlumVoid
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
    onCycleResizeMode: () -> Unit,
    onEnterFullscreen: () -> Unit,
    onChatDraftChange: (String) -> Unit,
    onSendChatMessage: () -> Unit,
    onDismissChatMessage: (String) -> Unit,
    onSendQuickHeart: () -> Unit,
    onPttStart: () -> Unit,
    onPttEnd: () -> Unit,
    applyBottomNavBarInset: Boolean = false
) {
    var showDirectLinkDialog by remember { mutableStateOf(false) }
    var directUrlInput by rememberSaveable { mutableStateOf("") }
    var directTitleInput by rememberSaveable { mutableStateOf("") }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableFloatStateOf(0f) }

    val scrollState = rememberScrollState()
    val hasMedia = roomState.mediaSource != null || playback.mediaUrl != null
    val canControlMediaSources = roomState.canLocalUserAddMedia
    val canPauseOrSeek = roomState.canLocalUserPauseVideo
    val canChat = roomState.canLocalUserChat
    val canSpeak = roomState.canLocalUserSpeak

    val cleanTitle = remember(roomState.mediaSource?.title, playback.mediaTitle) {
        formatCleanMediaTitle(
            rawTitle = roomState.mediaSource?.title ?: playback.mediaTitle,
            fallback = "Vídeo da sessão"
        )
    }

    val durationMs = playback.durationMs.coerceAtLeast(1L)
    val sliderValue = if (isScrubbing) {
        scrubPositionMs.coerceIn(0f, durationMs.toFloat())
    } else {
        playback.currentPositionMs.coerceIn(0L, durationMs).toFloat()
    }

    val activeSpeaker = remember(roomState.participants) {
        roomState.participants.firstOrNull { it.isSpeaking }
    }

    // Reveal sticky compact mini-player when scrolled down into Session Chat (matches Mockup #2 Right!)
    val showStickyMiniPlayer by remember(hasMedia) {
        derivedStateOf { hasMedia && scrollState.value > 380 }
    }

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    CinemaAmbientBackdrop(warmGlowAlpha = 0.16f, coolGlowAlpha = 0.13f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .imePadding()
                .then(if (applyBottomNavBarInset) Modifier.navigationBarsPadding() else Modifier)
        ) {
            // Sticky Mini-Player bar when scrolled into Session Chat
            AnimatedVisibility(
                visible = showStickyMiniPlayer,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                StickyCompactMiniPlayerBar(
                    title = cleanTitle,
                    durationLabel = formatMediaTimestamp(playback.durationMs),
                    isPlaying = playback.isPlaying,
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Centered glowing Cyan sync status pill (Cyan reserved exclusively for sync!)
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CinemaSyncChip(
                        text = if (playback.isBuffering) "Sincronizando..." else "Em sincronia",
                        highlighted = true
                    )
                }

                if (hasMedia) {
                    // ---- ACTIVE VIDEO STAGE (Matches Mockup #2 Left) ----
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.Black)
                            .border(1.5.dp, CinemaStageBorderBrush, RoundedCornerShape(22.dp))
                            .testTag("inline_video_stage")
                    ) {
                        if (exoPlayer != null) {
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
                        }

                        if (playback.isBuffering) {
                            CircularProgressIndicator(
                                color = CinemaSyncCyan,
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

                        // Top-right HUD: Aspect ratio + Fullscreen
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = onCycleResizeMode,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CinemaPlumVoid.copy(alpha = 0.72f))
                                    .border(1.dp, CinemaAmber.copy(alpha = 0.45f), CircleShape)
                                    .testTag("inline_aspect_ratio_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AspectRatio,
                                    contentDescription = "Alternar proporção (${videoResizeMode.label})",
                                    tint = CinemaAmber,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(
                                onClick = onEnterFullscreen,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CinemaPlumVoid.copy(alpha = 0.72f))
                                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                    .testTag("enter_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Fullscreen,
                                    contentDescription = "Tela cheia",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Rave-style floating chat overlay on video
                        RaveFloatingChatOverlay(
                            messages = floatingChatMessages,
                            onMessageExpired = onDismissChatMessage,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                        )
                    }

                    // Side-by-side colorful robot cards reacting live to voice/pause/buffering
                    RepoParticipantsAvatarRow(
                        participants = roomState.participants,
                        isMediaPaused = !playback.isPlaying,
                        isMediaBuffering = playback.isBuffering
                    )

                    // Clean human-readable media title & duration
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val durationText = if (playback.durationMs > 0L) {
                            " • ${formatMediaTimestamp(playback.durationMs)}"
                        } else {
                            ""
                        }
                        Text(
                            text = "$cleanTitle$durationText",
                            style = MaterialTheme.typography.titleMedium,
                            color = CinemaTextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        val addedBy = roomState.mediaSource?.addedByName?.takeIf { it.isNotBlank() }
                        if (addedBy != null) {
                            Text(
                                text = "Escolhido por $addedBy",
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaTextMuted
                            )
                        }
                    }

                    // Playback transport controls (ONLY shown when media is loaded)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                                thumbColor = CinemaAmber,
                                activeTrackColor = CinemaCoral,
                                inactiveTrackColor = CinemaPlumSurfaceRaised,
                                disabledThumbColor = CinemaTextMuted,
                                disabledActiveTrackColor = CinemaBorderSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("player_seek_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatMediaTimestamp(sliderValue.toLong()),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = CinemaTextSecondary
                            )
                            Text(
                                text = formatMediaTimestamp(playback.durationMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = CinemaTextSecondary
                            )
                        }

                        if (canPauseOrSeek) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Soft Rewind pill (-10s)
                                Box(
                                    modifier = Modifier
                                        .width(74.dp)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(CinemaPlumSurfaceRaised)
                                        .border(1.dp, CinemaCoral.copy(alpha = 0.30f), RoundedCornerShape(24.dp))
                                        .clickable { onSeekRelative(-10_000L) }
                                        .testTag("player_rewind_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FastRewind,
                                        contentDescription = "Voltar 10 segundos",
                                        tint = CinemaTextPrimary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(18.dp))

                                // Large Coral -> Amber circular Play/Pause hero button
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .shadow(
                                            elevation = 14.dp,
                                            shape = CircleShape,
                                            ambientColor = CinemaCoral.copy(alpha = 0.55f),
                                            spotColor = CinemaCoral.copy(alpha = 0.55f)
                                        )
                                        .clip(CircleShape)
                                        .background(CinemaCoralAmberBrush)
                                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                        .clickable(onClick = onTogglePlayPause)
                                        .testTag("player_play_pause_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (playback.isPlaying) "Pausar" else "Reproduzir",
                                        tint = Color.White,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(18.dp))

                                // Soft Forward pill (+10s)
                                Box(
                                    modifier = Modifier
                                        .width(74.dp)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(CinemaPlumSurfaceRaised)
                                        .border(1.dp, CinemaCoral.copy(alpha = 0.30f), RoundedCornerShape(24.dp))
                                        .clickable { onSeekRelative(10_000L) }
                                        .testTag("player_forward_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FastForward,
                                        contentDescription = "Avançar 10 segundos",
                                        tint = CinemaTextPrimary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "O anfitrião está controlando a reprodução",
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaTextMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    // ---- CLEAN EMPTY MEDIA STATE (Hides playback transport controls!) ----
                    CinemaSurfaceCard(
                        level = CinemaSurfaceLevel.Raised,
                        cornerRadius = 24.dp,
                        borderColor = CinemaCoral.copy(alpha = 0.36f),
                        contentPadding = PaddingValues(20.dp),
                        modifier = Modifier.testTag("empty_media_stage_card")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val firstColor = roomState.participants.getOrNull(0)?.avatarColor
                                    ?: RobotColorVariant.CORAL.hex
                                val secondColor = roomState.participants.getOrNull(1)?.avatarColor
                                    ?: if (firstColor.equals(RobotColorVariant.VIOLETA.hex, ignoreCase = true)) {
                                        RobotColorVariant.CORAL.hex
                                    } else {
                                        RobotColorVariant.VIOLETA.hex
                                    }
                                SyncWaveRobotAvatar(
                                    colorHex = firstColor,
                                    size = 76.dp,
                                    state = RobotAvatarState.FELIZ,
                                    showSparkles = true,
                                    seedKey = "empty_stage_1"
                                )
                                SyncWaveRobotAvatar(
                                    colorHex = secondColor,
                                    size = 76.dp,
                                    state = RobotAvatarState.EM_SINCRONIA,
                                    seedKey = "empty_stage_2"
                                )
                            }
                            Text(
                                text = "A tela está esperando vocês",
                                style = MaterialTheme.typography.titleMedium,
                                color = CinemaTextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (canControlMediaSources) {
                                    "Escolha um filme do celular, cole um link ou abra a Web para dar o mesmo play juntos."
                                } else {
                                    "Assim que o anfitrião escolher um vídeo, ele começa aqui em sincronia."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = CinemaTextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Show participants strip right below empty stage so everyone sees who is present
                    RepoParticipantsAvatarRow(
                        participants = roomState.participants,
                        isMediaPaused = false,
                        isMediaBuffering = false
                    )
                }

                // ---- "O que vamos assistir" 3 Colorful Source Pills (Permission-gated) ----
                if (canControlMediaSources) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "O que vamos assistir",
                            style = MaterialTheme.typography.titleSmall,
                            color = CinemaTextPrimary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MediaSourceTileButton(
                                label = "Arquivo",
                                icon = Icons.Filled.Description,
                                gradient = Brush.verticalGradient(
                                    colors = listOf(CinemaCoral, CinemaAmber)
                                ),
                                onClick = onPickLocalFile,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("source_local_file_button")
                            )
                            MediaSourceTileButton(
                                label = "Link",
                                icon = Icons.Filled.Link,
                                gradient = Brush.verticalGradient(
                                    colors = listOf(Color(0xFF9B6BFF), Color(0xFF6D4AE6))
                                ),
                                onClick = { showDirectLinkDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("source_direct_link_button")
                            )
                            MediaSourceTileButton(
                                label = "Web",
                                icon = Icons.Filled.Language,
                                gradient = Brush.verticalGradient(
                                    colors = listOf(Color(0xFF47215E), Color(0xFF2B1838))
                                ),
                                onClick = onOpenBrowserTab,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("source_web_browser_button")
                            )
                        }
                    }
                }

                // ---- SESSION CHAT SECTION ("Conversa da sessão" — Matches Mockup #2 Right) ----
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Conversa da sessão",
                            style = MaterialTheme.typography.titleSmall,
                            color = CinemaTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (activeSpeaker != null) {
                            CinemaPresenceChip(
                                text = "${activeSpeaker.name} falando",
                                pulsing = true
                            )
                        }
                    }

                    if (sessionChatMessages.isEmpty()) {
                        CinemaSurfaceCard(
                            level = CinemaSurfaceLevel.Base,
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Text(
                                text = "Preparem a pipoca! Mandem a primeira mensagem da sessão 🍿",
                                style = MaterialTheme.typography.bodySmall,
                                color = CinemaTextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("session_chat_list"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            sessionChatMessages.takeLast(60).forEach { msg ->
                                SessionChatBubbleRow(
                                    message = msg,
                                    participants = roomState.participants,
                                    localUserId = roomState.localUserId
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // ---- PINNED BOTTOM DOCK: Chat Input + Full-width Green "Segurar para falar" ----
            // Cleanly stacked so NOTHING ever covers chat messages or the send button!
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CinemaPlumSurface.copy(alpha = 0.96f))
            ) {
                HorizontalDivider(color = CinemaBorderMuted, thickness = 1.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
            containerColor = CinemaPlumSurface,
            titleContentColor = CinemaTextPrimary,
            textContentColor = CinemaTextSecondary,
            title = {
                Text(
                    text = "Abrir vídeo por link",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = directUrlInput,
                        onValueChange = { directUrlInput = it },
                        label = { Text("Link do vídeo") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = cinemaTextFieldColors(focusColor = CinemaCoral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_link_url_input")
                    )
                    OutlinedTextField(
                        value = directTitleInput,
                        onValueChange = { directTitleInput = it.take(60) },
                        label = { Text("Nome do filme (opcional)") },
                        placeholder = { Text("Ex: Nosso filme de sexta") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = cinemaTextFieldColors(focusColor = CinemaViolet),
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
                    Text("Assistir agora", color = CinemaCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDirectLinkDialog = false }) {
                    Text("Cancelar", color = CinemaTextMuted)
                }
            }
        )
    }
}

@Composable
private fun StickyCompactMiniPlayerBar(
    title: String,
    durationLabel: String,
    isPlaying: Boolean,
    canPause: Boolean,
    onTogglePlayPause: () -> Unit,
    onOpenFullscreen: () -> Unit
) {
    Surface(
        color = CinemaPlumSurfaceRaised,
        border = BorderStroke(1.dp, CinemaBorderSubtle),
        shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenFullscreen)
            .testTag("sticky_mini_player_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(listOf(CinemaCoral.copy(alpha = 0.7f), CinemaViolet.copy(alpha = 0.75f)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Movie,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$title • $durationLabel",
                    style = MaterialTheme.typography.labelLarge,
                    color = CinemaTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                CinemaSyncChip(text = "Em sincronia")
            }

            if (canPause) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(CinemaCoralAmberBrush)
                        .clickable(onClick = onTogglePlayPause),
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
    }
}

@Composable
private fun MediaSourceTileButton(
    label: String,
    icon: ImageVector,
    gradient: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .height(68.dp)
            .clip(shape)
            .background(gradient)
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun SessionChatBubbleRow(
    message: RoomChatMessage,
    participants: List<RoomParticipant>,
    localUserId: String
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

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SyncWaveRobotAvatar(
            colorHex = avatarColor,
            size = 42.dp,
            state = if (participant?.isSpeaking == true) RobotAvatarState.FALANDO else RobotAvatarState.FELIZ,
            speechLevel = participant?.voiceLevel ?: 0f,
            seedKey = "chat_${message.senderId}"
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (isMine) {
                        CinemaPlumSurfaceRaised
                    } else {
                        CinemaPlumSurface
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (isMine) {
                        RobotColorVariant.fromHex(avatarColor).color.copy(alpha = 0.45f)
                    } else {
                        CinemaBorderSubtle
                    },
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.labelSmall,
                    color = RobotColorVariant.fromHex(avatarColor).color,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaTextMuted
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = CinemaTextPrimary
            )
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
