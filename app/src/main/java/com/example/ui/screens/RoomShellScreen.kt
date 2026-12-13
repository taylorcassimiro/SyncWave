package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.DetectedWebStream
import com.example.data.ParticipantPermissionOverrides
import com.example.data.RoomPermissions
import com.example.data.RoomState
import com.example.ui.components.FloatingPushToTalkButton
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaBorderMuted
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaDanger
import com.example.ui.theme.CinemaPlumBase
import com.example.ui.theme.CinemaPlumSurface
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
import com.example.ui.theme.CinemaViolet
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
        label = "Web",
        selectedIcon = Icons.Filled.Language,
        unselectedIcon = Icons.Outlined.Language,
        testTag = "nav_tab_browser"
    ),
    NavDestination(
        tab = RoomTab.PRIVATE_SPACE,
        label = "Vocês dois",
        selectedIcon = Icons.Filled.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        testTag = "nav_tab_private"
    ),
    NavDestination(
        tab = RoomTab.ROOM_SETTINGS,
        label = "Perfil & Sala",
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
    onCycleResizeMode: () -> Unit,
    onEnterFullscreen: () -> Unit,
    onChatDraftChange: (String) -> Unit,
    onSendChatMessage: () -> Unit,
    onDismissChatMessage: (String) -> Unit,
    onSendSharedReaction: (String) -> Unit,
    onBrowserUrlChanged: (String) -> Unit,
    onWebStreamDetected: (url: String, headers: Map<String, String>) -> Unit,
    onSendDetectedStream: (DetectedWebStream) -> Unit,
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp
        val showBottomNavBar = !useNavigationRail && !isInsidePrivateThread && !isImeVisible

        Scaffold(
            containerColor = CinemaPlumBase,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column {
                    CenterAlignedTopAppBar(
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = CinemaPlumSurface,
                            titleContentColor = CinemaTextPrimary
                        ),
                        navigationIcon = {
                            IconButton(
                                onClick = {
                                    if (uiState.activeTab != RoomTab.PLAYER) {
                                        onSelectTab(RoomTab.PLAYER)
                                    } else {
                                        onLeaveRoom()
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("topbar_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = if (uiState.activeTab != RoomTab.PLAYER) {
                                        "Voltar ao player"
                                    } else {
                                        "Sair da sala"
                                    },
                                    tint = CinemaTextPrimary
                                )
                            }
                        },
                        title = {
                            Text(
                                text = if (!roomState.isPublic && roomState.roomName.isBlank()) {
                                    "Sala Privada"
                                } else {
                                    roomState.displayRoomName
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = CinemaTextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            Box {
                                IconButton(
                                    onClick = { showOverflowMenu = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("topbar_more_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreHoriz,
                                        contentDescription = "Mais opções da sala",
                                        tint = CinemaTextPrimary
                                    )
                                }
                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false },
                                    containerColor = CinemaPlumSurfaceRaised
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Copiar código (#${roomState.roomCode})",
                                                color = CinemaAmber,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.ContentCopy,
                                                contentDescription = null,
                                                tint = CinemaAmber
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onCopyCode()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text("Compartilhar convite", color = CinemaTextPrimary)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.Share,
                                                contentDescription = null,
                                                tint = CinemaCoral
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onShareInvite()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text("Perfil & Sala", color = CinemaTextPrimary)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.Tune,
                                                contentDescription = null,
                                                tint = CinemaViolet
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onSelectTab(RoomTab.ROOM_SETTINGS)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text("Sair da sala", color = CinemaDanger)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                                contentDescription = null,
                                                tint = CinemaDanger
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onLeaveRoom()
                                        }
                                    )
                                }
                            }
                        }
                    )
                    HorizontalDivider(color = CinemaBorderMuted, thickness = 1.dp)
                }
            },
            bottomBar = {
                if (showBottomNavBar) {
                    Column {
                        HorizontalDivider(color = CinemaBorderMuted, thickness = 1.dp)
                        NavigationBar(
                            containerColor = CinemaPlumSurface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            ROOM_DESTINATIONS.forEach { dest ->
                                val selected = uiState.activeTab == dest.tab
                                val unreadCount = if (dest.tab == RoomTab.PRIVATE_SPACE) {
                                    uiState.totalUnreadPrivateMessages
                                } else {
                                    0
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onSelectTab(dest.tab) },
                                    icon = {
                                        DestinationNavIcon(
                                            icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            label = dest.label,
                                            badgeCount = unreadCount
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CinemaCoral,
                                        selectedTextColor = CinemaCoral,
                                        indicatorColor = CinemaCoral.copy(alpha = 0.16f),
                                        unselectedIconColor = CinemaTextMuted,
                                        unselectedTextColor = CinemaTextMuted
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = CinemaPlumSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        ROOM_DESTINATIONS.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            val unreadCount = if (dest.tab == RoomTab.PRIVATE_SPACE) {
                                uiState.totalUnreadPrivateMessages
                            } else {
                                0
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(dest.tab) },
                                icon = {
                                    DestinationNavIcon(
                                        icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        label = dest.label,
                                        badgeCount = unreadCount
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CinemaCoral,
                                    selectedTextColor = CinemaCoral,
                                    indicatorColor = CinemaCoral.copy(alpha = 0.16f),
                                    unselectedIconColor = CinemaTextMuted,
                                    unselectedTextColor = CinemaTextMuted
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (uiState.activeTab) {
                        RoomTab.PLAYER -> PlayerTabContent(
                            roomState = roomState,
                            exoPlayer = exoPlayer,
                            playback = uiState.playback,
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
                            onCycleResizeMode = onCycleResizeMode,
                            onEnterFullscreen = onEnterFullscreen,
                            onChatDraftChange = onChatDraftChange,
                            onSendChatMessage = onSendChatMessage,
                            onDismissChatMessage = onDismissChatMessage,
                            onSendQuickHeart = { onSendSharedReaction("❤️") },
                            onPttStart = onPttStart,
                            onPttEnd = onPttEnd,
                            applyBottomNavBarInset = !showBottomNavBar
                        )

                        RoomTab.BROWSER -> WebBrowserTabContent(
                            initialUrl = uiState.browserCurrentUrl,
                            detectedStreams = uiState.detectedStreams,
                            canControlMedia = roomState.canLocalUserAddMedia,
                            isHost = roomState.isLocalUserHost,
                            onUrlChanged = onBrowserUrlChanged,
                            onStreamDetected = onWebStreamDetected,
                            onSendStreamToRoom = onSendDetectedStream,
                            onClearDetectedStreams = onClearDetectedStreams
                        )

                        RoomTab.PRIVATE_SPACE -> PrivateSpaceTabContent(
                            roomState = roomState,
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

                    // Keep compact PTT accessible on the Web tab without ever floating over Player chat/send
                    if (uiState.activeTab == RoomTab.BROWSER && !isImeVisible) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 12.dp, bottom = 12.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(CinemaPlumSurfaceRaised.copy(alpha = 0.90f))
                        ) {
                            FloatingPushToTalkButton(
                                telemetry = uiState.pttTelemetry,
                                enabled = roomState.canLocalUserSpeak,
                                onPressStart = onPttStart,
                                onPressEnd = onPttEnd
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationNavIcon(
    icon: ImageVector,
    label: String,
    badgeCount: Int
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = CinemaCoral,
                    contentColor = CinemaTextPrimary
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = label)
    }
}
