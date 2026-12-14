package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.DetectedWebStream
import com.example.data.ParticipantPermissionOverrides
import com.example.data.RoomPermissions
import com.example.data.RoomState
import com.example.ui.components.SyncWaveRoomTopBar
import com.example.ui.components.SyncWaveTopSnackbarHost
import com.example.ui.theme.SyncWaveColors
import com.example.viewmodel.RoomTab
import com.example.viewmodel.SyncWaveUiState

private data class NavDestination(
    val tab: RoomTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val ROOM_DESTINATIONS = listOf(
    NavDestination(
        tab = RoomTab.PLAYER,
        label = "Player",
        selectedIcon = Icons.Filled.PlayCircle,
        unselectedIcon = Icons.Outlined.PlayCircle,
        testTag = "nav_tab_player"
    ),
    NavDestination(
        tab = RoomTab.BROWSER,
        label = "Apps",
        selectedIcon = Icons.Filled.Apps,
        unselectedIcon = Icons.Outlined.Apps,
        testTag = "nav_tab_browser"
    ),
    NavDestination(
        tab = RoomTab.PRIVATE_SPACE,
        label = "Só vocês dois",
        selectedIcon = Icons.Filled.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        testTag = "nav_tab_private"
    ),
    NavDestination(
        tab = RoomTab.ROOM_SETTINGS,
        label = "Config.",
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_tab_room"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomShellScreen(
    uiState: SyncWaveUiState,
    roomState: RoomState,
    exoPlayer: ExoPlayer?,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (RoomTab) -> Unit,
    onLeaveRoom: () -> Unit,
    onCopyCode: () -> Unit,
    onShareInvite: () -> Unit,
    onPickLocalFile: () -> Unit,
    onLoadDirectUrl: (url: String, title: String?) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onYouTubePlaybackStateChanged: (isPlaying: Boolean, positionMs: Long, durationMs: Long, fromUserInteraction: Boolean) -> Unit = { _, _, _, _ -> },
    onCycleResizeMode: () -> Unit,
    onEnterFullscreen: () -> Unit,
    onChatDraftChange: (String) -> Unit,
    onSendChatMessage: () -> Unit,
    onDismissChatMessage: (String) -> Unit,
    onSendSharedReaction: (String) -> Unit,
    onBrowserUrlChanged: (String) -> Unit,
    onWebStreamDetected: (url: String, headers: Map<String, String>) -> Unit,
    onSendDetectedStream: (DetectedWebStream) -> Unit,
    onSendYouTubeUrl: (url: String, title: String?) -> Unit = { _, _ -> },
    onClearDetectedStreams: () -> Unit,
    onOpenPrivateChat: (String) -> Unit,
    onClosePrivateChat: () -> Unit,
    onPrivateChatDraftChange: (String) -> Unit,
    onSendPrivateChatMessage: () -> Unit,
    onSendPrivateImageMessage: (String) -> Unit,
    onUpdateRoomPermissions: (RoomPermissions) -> Unit,
    onUpdateParticipantOverrides: (String, ParticipantPermissionOverrides) -> Unit,
    onSetParticipantAdmin: (String, Boolean) -> Unit,
    onBanParticipant: (String) -> Unit,
    onUnbanParticipant: (String) -> Unit,
    onSaveProfile: (username: String, bio: String, avatarColor: String, photoBase64: String) -> Unit,
    onPttStart: () -> Unit,
    onPttEnd: () -> Unit
) {
    val isInsidePrivateThread = uiState.activeTab == RoomTab.PRIVATE_SPACE &&
        uiState.activePrivateChatPartnerId != null
    var showOverflowMenu by remember { mutableStateOf(false) }

    BackHandler(enabled = uiState.activeTab != RoomTab.PLAYER && !isInsidePrivateThread) {
        onSelectTab(RoomTab.PLAYER)
    }

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val showBottomNavBar = !isInsidePrivateThread && !isImeVisible

    val topBarTitle = when (uiState.activeTab) {
        RoomTab.BROWSER -> "Apps"
        RoomTab.ROOM_SETTINGS -> "Configurações da sala"
        RoomTab.PRIVATE_SPACE -> "Só vocês dois"
        RoomTab.PLAYER -> if (!roomState.isPublic && roomState.roomName.isBlank()) {
            "Sala Privada"
        } else {
            roomState.displayRoomName
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = SyncWaveColors.Plum900,
            contentWindowInsets = WindowInsets.statusBars,
            topBar = {
                if (!isInsidePrivateThread) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SyncWaveColors.AppTopTint)
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        SyncWaveRoomTopBar(
                            title = topBarTitle,
                            onBackClick = {
                                if (uiState.activeTab != RoomTab.PLAYER) {
                                    onSelectTab(RoomTab.PLAYER)
                                } else {
                                    onLeaveRoom()
                                }
                            },
                            trailingIcon = Icons.Filled.MoreHoriz,
                            trailingContentDescription = "Mais opções da sala",
                            onTrailingClick = { showOverflowMenu = true },
                            modifier = Modifier.testTag("room_top_bar"),
                            trailingExtra = {
                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false },
                                    containerColor = SyncWaveColors.Plum800
                                ) {
                                    if (!roomState.isCoupleRoom) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "Copiar código da sala",
                                                    color = SyncWaveColors.Amber,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.ContentCopy,
                                                    contentDescription = null,
                                                    tint = SyncWaveColors.Amber
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                onCopyCode()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text("Compartilhar convite", color = SyncWaveColors.Ink)
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.Share,
                                                    contentDescription = null,
                                                    tint = SyncWaveColors.Coral
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                onShareInvite()
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text("Configurações da sala", color = SyncWaveColors.Ink)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.Tune,
                                                contentDescription = null,
                                                tint = SyncWaveColors.VioletSoft
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onSelectTab(RoomTab.ROOM_SETTINGS)
                                        }
                                    )
                                    HorizontalDivider(color = SyncWaveColors.Line)
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Sair da sala",
                                                color = SyncWaveColors.DangerSoft,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                                contentDescription = null,
                                                tint = SyncWaveColors.DangerSoft
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onLeaveRoom()
                                        }
                                    )
                                }
                            }
                        )
                    }
                }
            },
            bottomBar = {
                if (showBottomNavBar) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SyncWaveColors.BottomNavBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.5.dp)
                                .background(SyncWaveColors.Line)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ROOM_DESTINATIONS.forEach { dest ->
                                val selected = uiState.activeTab == dest.tab
                                // Sem badge numérico confuso na aba Apps; mantém badge apenas para não lidas privadas
                                val badgeCount = when (dest.tab) {
                                    RoomTab.PRIVATE_SPACE -> uiState.unreadPrivateCountsByChatId.values.sum()
                                    else -> 0
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectTab(dest.tab) }
                                        .padding(vertical = 3.dp)
                                        .testTag(dest.testTag),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 52.dp, height = 30.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) SyncWaveColors.Coral.copy(alpha = 0.20f)
                                                else Color.Transparent
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        DestinationNavIcon(
                                            icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            label = dest.label,
                                            badgeCount = badgeCount,
                                            tint = if (selected) SyncWaveColors.Coral else SyncWaveColors.Ink3
                                        )
                                    }
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = if (selected) SyncWaveColors.Coral2 else SyncWaveColors.Ink3,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            // Transição sequencial (fade-out completo antes do fade-in) sobre Plum900 opaco = ZERO ghosting
            AnimatedContent(
                targetState = uiState.activeTab,
                transitionSpec = {
                    fadeIn(tween(110, delayMillis = 60)) togetherWith fadeOut(tween(60))
                },
                modifier = Modifier
                    .fillMaxSize()
                    .background(SyncWaveColors.Plum900)
                    .padding(innerPadding),
                label = "room_tab_transition"
            ) { tab ->
                when (tab) {
                    RoomTab.PLAYER -> PlayerTabContent(
                        roomState = roomState,
                        exoPlayer = exoPlayer,
                        playback = uiState.playback,
                        youtubeSeekCommandTick = uiState.youtubeSeekCommandTick,
                        isNetworkConnected = uiState.isNetworkConnected,
                        isPersistentlyDisconnected = uiState.isPersistentlyDisconnected,
                        typingParticipantNames = uiState.typingParticipantNames,
                        pttTelemetry = uiState.pttTelemetry,
                        videoResizeMode = uiState.videoResizeMode,
                        resizeBadgeTick = uiState.resizeBadgeTick,
                        floatingChatMessages = uiState.floatingChatMessages,
                        sessionChatMessages = uiState.sessionChatMessages,
                        chatDraft = uiState.chatDraft,
                        onPickLocalFile = onPickLocalFile,
                        onLoadDirectUrl = onLoadDirectUrl,
                        onOpenBrowserTab = { onSelectTab(RoomTab.BROWSER) },
                        onTogglePlayPause = onTogglePlayPause,
                        onSeekTo = onSeekTo,
                        onSeekRelative = onSeekRelative,
                        onYouTubePlaybackStateChanged = onYouTubePlaybackStateChanged,
                        onCycleResizeMode = onCycleResizeMode,
                        onEnterFullscreen = onEnterFullscreen,
                        onChatDraftChange = onChatDraftChange,
                        onSendChatMessage = onSendChatMessage,
                        onDismissChatMessage = onDismissChatMessage,
                        onSendQuickHeart = { onSendSharedReaction("❤️") },
                        onPttStart = onPttStart,
                        onPttEnd = onPttEnd,
                        partnerId = uiState.currentUser?.partnerId?.takeIf { it.isNotBlank() },
                        applyBottomNavBarInset = !showBottomNavBar
                    )

                    RoomTab.BROWSER -> WebBrowserTabContent(
                        initialUrl = uiState.browserCurrentUrl,
                        detectedStreams = uiState.detectedStreams,
                        canControlMedia = roomState.canLocalUserAddMedia,
                        isHost = roomState.isLocalUserHost,
                        participantCount = roomState.participants.size,
                        pttTelemetry = uiState.pttTelemetry,
                        canSpeak = roomState.canLocalUserSpeak,
                        onUrlChanged = onBrowserUrlChanged,
                        onStreamDetected = onWebStreamDetected,
                        onSendStreamToRoom = onSendDetectedStream,
                        onSendYouTubeUrlToRoom = onSendYouTubeUrl,
                        onClearDetectedStreams = onClearDetectedStreams,
                        onPttStart = onPttStart,
                        onPttEnd = onPttEnd
                    )

                    RoomTab.PRIVATE_SPACE -> PrivateSpaceTabContent(
                        roomState = roomState,
                        currentUser = uiState.currentUser,
                        daysTogetherCount = uiState.daysTogetherCount,
                        sharedReactions = uiState.sharedReactions,
                        privateChatThreads = uiState.privateChatThreads,
                        unreadCountsByChatId = uiState.unreadPrivateCountsByChatId,
                        activePartnerId = uiState.activePrivateChatPartnerId,
                        draftMessage = uiState.privateChatDraft,
                        onOpenChat = onOpenPrivateChat,
                        onCloseChat = onClosePrivateChat,
                        onDraftChange = onPrivateChatDraftChange,
                        onSendMessage = onSendPrivateChatMessage,
                        onSendImageMessage = onSendPrivateImageMessage,
                        onSendSharedReaction = onSendSharedReaction
                    )

                    RoomTab.ROOM_SETTINGS -> RoomSettingsTabContent(
                        currentUser = uiState.currentUser,
                        isSavingProfile = uiState.isSavingProfile,
                        roomState = roomState,
                        onCopyCode = onCopyCode,
                        onShareInvite = onShareInvite,
                        onUpdateRoomPermissions = onUpdateRoomPermissions,
                        onUpdateParticipantOverrides = onUpdateParticipantOverrides,
                        onSetParticipantAdmin = onSetParticipantAdmin,
                        onBanParticipant = onBanParticipant,
                        onUnbanParticipant = onUnbanParticipant,
                        onSaveProfile = onSaveProfile
                    )
                }
            }
        }

        // Snackbar posicionado no topo: nunca cobre "Segurar para falar" nem o chat!
        SyncWaveTopSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        )
    }
}

@Composable
private fun DestinationNavIcon(
    icon: ImageVector,
    label: String,
    badgeCount: Int,
    tint: Color
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = SyncWaveColors.Coral,
                    contentColor = Color.White
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                        fontWeight = FontWeight.Black
                    )
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
    }
}
