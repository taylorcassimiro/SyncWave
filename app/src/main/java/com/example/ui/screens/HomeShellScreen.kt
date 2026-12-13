package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.auth.UserProfile
import com.example.data.PublicRoomSummary
import com.example.ui.theme.CinemaBorderMuted
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCoralSoft
import com.example.ui.theme.CinemaInkOnAccent
import com.example.ui.theme.CinemaPlumBase
import com.example.ui.theme.CinemaPlumSurface
import com.example.ui.theme.CinemaTextMuted

private enum class HomeTab {
    SALAS,
    PERFIL
}

/**
 * Initial logged-in home shell with bottom NavigationBar (or NavigationRail on wide screens)
 * switching cleanly between Salas (Lobby) and Perfil (Profile editor).
 */
@Composable
fun HomeShellScreen(
    currentUser: UserProfile,
    isSavingProfile: Boolean,
    roomNameInput: String,
    isPublicRoom: Boolean,
    joinCode: String,
    publicRoomSearchQuery: String,
    publicRooms: List<PublicRoomSummary>,
    snackbarHostState: SnackbarHostState,
    onRoomNameChange: (String) -> Unit,
    onIsPublicRoomChange: (Boolean) -> Unit,
    onJoinCodeChange: (String) -> Unit,
    onPublicRoomSearchChange: (String) -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onJoinPublicRoom: (PublicRoomSummary) -> Unit,
    onSaveProfile: (username: String, bio: String, avatarColor: String, photoBase64: String) -> Unit,
    onOpenTutorial: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeHomeTab by rememberSaveable { mutableStateOf(HomeTab.SALAS) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = CinemaPlumBase,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    Column {
                        HorizontalDivider(color = CinemaBorderMuted, thickness = 1.dp)
                        NavigationBar(
                            containerColor = CinemaPlumSurface,
                            tonalElevation = 0.dp
                        ) {
                            NavigationBarItem(
                                selected = activeHomeTab == HomeTab.SALAS,
                                onClick = { activeHomeTab = HomeTab.SALAS },
                                icon = {
                                    Icon(
                                        imageVector = if (activeHomeTab == HomeTab.SALAS) Icons.Filled.Groups else Icons.Outlined.Groups,
                                        contentDescription = "Salas"
                                    )
                                },
                                label = { Text("Salas") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CinemaInkOnAccent,
                                    selectedTextColor = CinemaCoralSoft,
                                    indicatorColor = CinemaCoral,
                                    unselectedIconColor = CinemaTextMuted,
                                    unselectedTextColor = CinemaTextMuted
                                ),
                                modifier = Modifier.testTag("home_tab_salas")
                            )
                            NavigationBarItem(
                                selected = activeHomeTab == HomeTab.PERFIL,
                                onClick = { activeHomeTab = HomeTab.PERFIL },
                                icon = {
                                    Icon(
                                        imageVector = if (activeHomeTab == HomeTab.PERFIL) Icons.Filled.Person else Icons.Outlined.Person,
                                        contentDescription = "Perfil"
                                    )
                                },
                                label = { Text("Perfil") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CinemaInkOnAccent,
                                    selectedTextColor = CinemaCoralSoft,
                                    indicatorColor = CinemaCoral,
                                    unselectedIconColor = CinemaTextMuted,
                                    unselectedTextColor = CinemaTextMuted
                                ),
                                modifier = Modifier.testTag("home_tab_perfil")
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
                        containerColor = CinemaPlumSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NavigationRailItem(
                            selected = activeHomeTab == HomeTab.SALAS,
                            onClick = { activeHomeTab = HomeTab.SALAS },
                            icon = {
                                Icon(
                                    imageVector = if (activeHomeTab == HomeTab.SALAS) Icons.Filled.Groups else Icons.Outlined.Groups,
                                    contentDescription = "Salas"
                                )
                            },
                            label = { Text("Salas") },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = CinemaInkOnAccent,
                                selectedTextColor = CinemaCoralSoft,
                                indicatorColor = CinemaCoral,
                                unselectedIconColor = CinemaTextMuted,
                                unselectedTextColor = CinemaTextMuted
                            ),
                            modifier = Modifier.testTag("home_tab_salas")
                        )
                        NavigationRailItem(
                            selected = activeHomeTab == HomeTab.PERFIL,
                            onClick = { activeHomeTab = HomeTab.PERFIL },
                            icon = {
                                Icon(
                                    imageVector = if (activeHomeTab == HomeTab.PERFIL) Icons.Filled.Person else Icons.Outlined.Person,
                                    contentDescription = "Perfil"
                                )
                            },
                            label = { Text("Perfil") },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = CinemaInkOnAccent,
                                selectedTextColor = CinemaCoralSoft,
                                indicatorColor = CinemaCoral,
                                unselectedIconColor = CinemaTextMuted,
                                unselectedTextColor = CinemaTextMuted
                            ),
                            modifier = Modifier.testTag("home_tab_perfil")
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (activeHomeTab) {
                        HomeTab.SALAS -> LobbyScreen(
                            currentUser = currentUser,
                            roomNameInput = roomNameInput,
                            isPublicRoom = isPublicRoom,
                            joinCode = joinCode,
                            publicRoomSearchQuery = publicRoomSearchQuery,
                            publicRooms = publicRooms,
                            onRoomNameChange = onRoomNameChange,
                            onIsPublicRoomChange = onIsPublicRoomChange,
                            onJoinCodeChange = onJoinCodeChange,
                            onPublicRoomSearchChange = onPublicRoomSearchChange,
                            onCreateRoom = onCreateRoom,
                            onJoinRoom = onJoinRoom,
                            onJoinPublicRoom = onJoinPublicRoom,
                            onOpenProfileTab = { activeHomeTab = HomeTab.PERFIL },
                            onOpenTutorial = onOpenTutorial,
                            contentPadding = PaddingValues(0.dp)
                        )

                        HomeTab.PERFIL -> ProfileTabScreen(
                            currentUser = currentUser,
                            isSaving = isSavingProfile,
                            onSaveProfile = onSaveProfile,
                            onSignOut = onSignOut,
                            contentPadding = PaddingValues(0.dp)
                        )
                    }
                }
            }
        }
    }
}
