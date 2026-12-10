package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.RoomState
import com.example.ui.components.FloatingPushToTalkButton
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SignalEmerald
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
        selectedIcon = Icons.Filled.VisibilityOff,
        unselectedIcon = Icons.Outlined.VisibilityOff,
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
    onEnterFullscreen: () -> Unit,
    onBrowserUrlChanged: (String) -> Unit,
    onWebStreamDetected: (String) -> Unit,
    onClearDetectedStreams: () -> Unit,
    onPrivateDraftChange: (String) -> Unit,
    onSavePrivateNote: () -> Unit,
    onDeletePrivateNote: (String) -> Unit,
    onAllowGuestControlChanged: (Boolean) -> Unit,
    onAddGuestParticipant: (String) -> Unit,
    onBanParticipant: (String) -> Unit,
    onUnbanParticipant: (String) -> Unit,
    onToggleParticipantSpeaking: (String) -> Unit,
    onPttStart: () -> Unit,
    onPttEnd: () -> Unit
) {
    // Handle back from secondary tabs to Player tab
    BackHandler(enabled = uiState.activeTab != RoomTab.PLAYER) {
        onSelectTab(RoomTab.PLAYER)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBackground,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ObsidianSurface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AcousticCyan.copy(alpha = 0.14f))
                                    .border(1.dp, AcousticCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "#${roomState.roomCode}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AcousticCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text(
                                    text = "SyncWave",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${roomState.participants.size} na sala • ${if (roomState.isLocalUserHost) "Anfitrião" else "Convidado"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (roomState.isLocalUserHost) SignalEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                                tint = AcousticCyan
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
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 0.dp
                    ) {
                        ROOM_DESTINATIONS.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianBackground,
                                    selectedTextColor = AcousticCyan,
                                    indicatorColor = AcousticCyan,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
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
                        containerColor = ObsidianSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        ROOM_DESTINATIONS.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianBackground,
                                    selectedTextColor = AcousticCyan,
                                    indicatorColor = AcousticCyan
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
                            localServer = uiState.localServer,
                            p2pSession = uiState.p2pSession,
                            audioRoute = uiState.audioRoute,
                            onPickLocalFile = onPickLocalFile,
                            onLoadDirectUrl = onLoadDirectUrl,
                            onOpenBrowserTab = { onSelectTab(RoomTab.BROWSER) },
                            onTogglePlayPause = onTogglePlayPause,
                            onSeekTo = onSeekTo,
                            onSeekRelative = onSeekRelative,
                            onEnterFullscreen = onEnterFullscreen
                        )

                        RoomTab.BROWSER -> WebBrowserTabContent(
                            initialUrl = uiState.browserCurrentUrl,
                            detectedStreams = uiState.detectedStreams,
                            canControlMedia = roomState.canLocalUserControlMedia,
                            isHost = roomState.isLocalUserHost,
                            onUrlChanged = onBrowserUrlChanged,
                            onStreamDetected = onWebStreamDetected,
                            onSendStreamToRoom = { url, title -> onLoadDirectUrl(url, title) },
                            onClearDetectedStreams = onClearDetectedStreams
                        )

                        RoomTab.PRIVATE_SPACE -> PrivateSpaceTabContent(
                            isHost = roomState.isLocalUserHost,
                            playback = uiState.playback,
                            canControlMedia = roomState.canLocalUserControlMedia,
                            notes = uiState.privateNotes,
                            draftText = uiState.privateNoteDraft,
                            onDraftChange = onPrivateDraftChange,
                            onSaveNote = onSavePrivateNote,
                            onDeleteNote = onDeletePrivateNote,
                            onTogglePlayPause = onTogglePlayPause,
                            onReturnToFullscreen = onEnterFullscreen
                        )

                        RoomTab.ROOM_SETTINGS -> RoomSettingsTabContent(
                            roomState = roomState,
                            onCopyCode = onCopyCode,
                            onShareInvite = onShareInvite,
                            onAllowGuestControlChanged = onAllowGuestControlChanged,
                            onAddGuestParticipant = onAddGuestParticipant,
                            onBanParticipant = onBanParticipant,
                            onUnbanParticipant = onUnbanParticipant,
                            onToggleParticipantSpeaking = onToggleParticipantSpeaking
                        )
                    }

                    // Floating Push-to-Talk button (Hold to Talk) — stays available across tabs
                    if (uiState.activeTab != RoomTab.BROWSER) {
                        FloatingPushToTalkButton(
                            telemetry = uiState.pttTelemetry,
                            onPressStart = onPttStart,
                            onPressEnd = onPttEnd,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 16.dp, bottom = 14.dp)
                        )
                    } else {
                        // Compact corner PTT on Browser tab so it doesn't obscure web pages
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 12.dp, bottom = 12.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(ObsidianSurfaceVariant.copy(alpha = 0.85f))
                        ) {
                            FloatingPushToTalkButton(
                                telemetry = uiState.pttTelemetry,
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
