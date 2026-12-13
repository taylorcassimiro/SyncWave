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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import com.example.data.ParticipantRole
import com.example.data.RoomPermissions
import com.example.data.RoomState
import com.example.ui.components.CinemaRoomCodeChip
import com.example.ui.components.FloatingPushToTalkButton
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaBorderMuted
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCoralSoft
import com.example.ui.theme.CinemaInkOnAccent
import com.example.ui.theme.CinemaPlumBase
import com.example.ui.theme.CinemaPlumSurface
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaPresenceGreen
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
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
        label = "Privado",
        selectedIcon = Icons.Filled.Forum,
        unselectedIcon = Icons.Outlined.Forum,
        testTag = "nav_tab_private"
    ),
    NavDestination(
        tab = RoomTab.ROOM_SETTINGS,
        label = "Sala",
        selectedIcon = Icons.Filled.Groups,
        unselectedIcon = Icons.Outlined.Groups,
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
    onPttStart: () -> Unit,
    onPttEnd: () -> Unit
) {
    val isInsidePrivateThread = uiState.activeTab == RoomTab.PRIVATE_SPACE &&
        uiState.activePrivateChatPartnerId != null

    // Handle back from secondary tabs to Player tab (when not inside a 1-on-1 DM thread)
    BackHandler(enabled = uiState.activeTab != RoomTab.PLAYER && !isInsidePrivateThread) {
        onSelectTab(RoomTab.PLAYER)
    }

    val localRoleLabel = when (roomState.localParticipant?.role) {
        ParticipantRole.HOST -> "Anfitrião"
        ParticipantRole.ADMIN -> "Admin"
        else -> if (roomState.isLocalUserHost) "Anfitrião" else "Convidado"
    }

    val presenceCountLabel = if (roomState.participants.size == 1) {
        "1 juntos agora"
    } else {
        "${roomState.participants.size} juntos agora"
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
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = CinemaPlumSurface,
                            titleContentColor = CinemaTextPrimary
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Amber room code ticket (tappable to copy)
                                CinemaRoomCodeChip(
                                    roomCode = roomState.roomCode,
                                    onClick = onCopyCode
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = roomState.displayRoomName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CinemaTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(CinemaPresenceGreen)
                                        )
                                        Text(
                                            text = "$presenceCountLabel • $localRoleLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CinemaPresenceGreen,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = onShareInvite,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("topbar_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Compartilhar convite da sala",
                                    tint = CinemaAmber
                                )
                            }
                            IconButton(
                                onClick = onLeaveRoom,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("topbar_leave_room_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Sair da sala",
                                    tint = CinemaTextSecondary
                                )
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
                            tonalElevation = 0.dp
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
                                    label = { Text(dest.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CinemaInkOnAccent,
                                        selectedTextColor = CinemaCoralSoft,
                                        indicatorColor = CinemaCoral,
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
                                    selectedIconColor = CinemaInkOnAccent,
                                    selectedTextColor = CinemaCoralSoft,
                                    indicatorColor = CinemaCoral,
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
                            privateChatThreads = uiState.privateChatThreads,
                            unreadCountsByChatId = uiState.unreadPrivateCountsByChatId,
                            activePartnerId = uiState.activePrivateChatPartnerId,
                            draftMessage = uiState.privateChatDraft,
                            onOpenChat = onOpenPrivateChat,
                            onCloseChat = onClosePrivateChat,
                            onDraftChange = onPrivateChatDraftChange,
                            onSendMessage = onSendPrivateChatMessage,
                            onSendImageMessage = onSendPrivateImageMessage
                        )

                        RoomTab.ROOM_SETTINGS -> RoomSettingsTabContent(
                            roomState = roomState,
                            onCopyCode = onCopyCode,
                            onShareInvite = onShareInvite,
                            onUpdateRoomPermissions = onUpdateRoomPermissions,
                            onUpdateParticipantOverrides = onUpdateParticipantOverrides,
                            onSetParticipantAdmin = onSetParticipantAdmin,
                            onBanParticipant = onBanParticipant,
                            onUnbanParticipant = onUnbanParticipant
                        )
                    }

                    // Floating Hold-to-Talk button (hidden inside open 1-on-1 private chat or while typing)
                    if (!isInsidePrivateThread && !isImeVisible) {
                        if (uiState.activeTab != RoomTab.BROWSER) {
                            val bottomPadding = if (uiState.activeTab == RoomTab.PLAYER) 80.dp else 14.dp
                            FloatingPushToTalkButton(
                                telemetry = uiState.pttTelemetry,
                                enabled = roomState.canLocalUserSpeak,
                                onPressStart = onPttStart,
                                onPressEnd = onPttEnd,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 16.dp, bottom = bottomPadding)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 12.dp, bottom = 12.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(CinemaPlumSurfaceRaised.copy(alpha = 0.88f))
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
                    contentColor = CinemaInkOnAccent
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
