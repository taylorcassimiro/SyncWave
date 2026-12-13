package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auth.UserProfile
import com.example.data.PublicRoomSummary
import com.example.data.SharedReactionEvent
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaPresenceChip
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.components.CinemaSurfaceCard
import com.example.ui.components.CinemaSurfaceLevel
import com.example.ui.components.CinemaSyncChip
import com.example.ui.components.RobotColorVariant
import com.example.ui.components.SyncWaveCoupleSofaIllustration
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaBorderMuted
import com.example.ui.theme.CinemaBorderSubtle
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCoralAmberBrush
import com.example.ui.theme.CinemaPlumBase
import com.example.ui.theme.CinemaPlumSurface
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
import com.example.ui.theme.CinemaViolet

private enum class HomeBottomTab {
    ROOMS,
    PRIVATE_SPACE,
    PROFILE
}

@Composable
fun HomeShellScreen(
    currentUser: UserProfile,
    isSavingProfile: Boolean,
    daysTogetherCount: Int,
    sharedReactions: List<SharedReactionEvent>,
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
    onQuickCopyInviteLink: () -> Unit,
    onSendSharedReaction: (String) -> Unit,
    onSaveProfile: (username: String, bio: String, avatarColor: String, photoBase64: String) -> Unit,
    onOpenTutorial: () -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(HomeBottomTab.ROOMS) }

    Scaffold(
        containerColor = CinemaPlumBase,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(CinemaBorderSubtle.copy(alpha = 0.7f))
                )
                NavigationBar(
                    containerColor = CinemaPlumSurface,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    NavigationBarItem(
                        selected = selectedTab == HomeBottomTab.ROOMS,
                        onClick = { selectedTab = HomeBottomTab.ROOMS },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == HomeBottomTab.ROOMS) {
                                    Icons.Filled.Home
                                } else {
                                    Icons.Outlined.Home
                                },
                                contentDescription = "Salas"
                            )
                        },
                        label = { Text("Salas") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CinemaCoral,
                            selectedTextColor = CinemaCoral,
                            indicatorColor = CinemaCoral.copy(alpha = 0.16f),
                            unselectedIconColor = CinemaTextMuted,
                            unselectedTextColor = CinemaTextMuted
                        ),
                        modifier = Modifier.testTag("home_tab_rooms")
                    )
                    NavigationBarItem(
                        selected = selectedTab == HomeBottomTab.PRIVATE_SPACE,
                        onClick = { selectedTab = HomeBottomTab.PRIVATE_SPACE },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == HomeBottomTab.PRIVATE_SPACE) {
                                    Icons.Filled.Favorite
                                } else {
                                    Icons.Outlined.FavoriteBorder
                                },
                                contentDescription = "Só vocês dois"
                            )
                        },
                        label = { Text("Só vocês dois") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CinemaCoral,
                            selectedTextColor = CinemaCoral,
                            indicatorColor = CinemaCoral.copy(alpha = 0.16f),
                            unselectedIconColor = CinemaTextMuted,
                            unselectedTextColor = CinemaTextMuted
                        ),
                        modifier = Modifier.testTag("home_tab_private")
                    )
                    NavigationBarItem(
                        selected = selectedTab == HomeBottomTab.PROFILE,
                        onClick = { selectedTab = HomeBottomTab.PROFILE },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == HomeBottomTab.PROFILE) {
                                    Icons.Filled.Person
                                } else {
                                    Icons.Outlined.Person
                                },
                                contentDescription = "Perfil"
                            )
                        },
                        label = { Text("Perfil") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CinemaViolet,
                            selectedTextColor = CinemaViolet,
                            indicatorColor = CinemaViolet.copy(alpha = 0.18f),
                            unselectedIconColor = CinemaTextMuted,
                            unselectedTextColor = CinemaTextMuted
                        ),
                        modifier = Modifier.testTag("home_tab_profile")
                    )
                }
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            HomeBottomTab.ROOMS -> {
                LobbyScreen(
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
                    onQuickCopyInviteLink = onQuickCopyInviteLink,
                    onOpenProfile = { selectedTab = HomeBottomTab.PROFILE },
                    contentPadding = innerPadding
                )
            }

            HomeBottomTab.PRIVATE_SPACE -> {
                HomePrivateSpaceOverview(
                    currentUser = currentUser,
                    daysTogetherCount = daysTogetherCount,
                    sharedReactions = sharedReactions,
                    onOpenPrivateRoom = {
                        onIsPublicRoomChange(false)
                        onCreateRoom()
                    },
                    onSendSharedReaction = onSendSharedReaction,
                    contentPadding = innerPadding
                )
            }

            HomeBottomTab.PROFILE -> {
                ProfileTabScreen(
                    currentUser = currentUser,
                    isSaving = isSavingProfile,
                    onSaveProfile = onSaveProfile,
                    onOpenTutorial = onOpenTutorial,
                    onSignOut = onSignOut,
                    contentPadding = innerPadding
                )
            }
        }
    }
}

@Composable
private fun HomePrivateSpaceOverview(
    currentUser: UserProfile,
    daysTogetherCount: Int,
    sharedReactions: List<SharedReactionEvent>,
    onOpenPrivateRoom: () -> Unit,
    onSendSharedReaction: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val partnerColor = if (currentUser.avatarColor.equals(RobotColorVariant.VIOLETA.hex, ignoreCase = true)) {
        RobotColorVariant.CORAL.hex
    } else {
        RobotColorVariant.VIOLETA.hex
    }

    CinemaAmbientBackdrop(warmGlowAlpha = 0.17f, coolGlowAlpha = 0.14f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Só vocês dois",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CinemaTextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Espaço privado",
                        tint = CinemaCoral,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = "espaço privado • sincronizado",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CinemaTextSecondary
                )
                CinemaSyncChip(text = "Sincronizado • agora")
            }

            // Warm Coral-Amber milestone pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(CinemaCoralAmberBrush)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val daysLabel = if (daysTogetherCount == 1) {
                    "1 dia assistindo juntos ♡"
                } else {
                    "$daysTogetherCount dias assistindo juntos ♡"
                }
                Text(
                    text = daysLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            // Couple robots on sofa card
            CinemaSurfaceCard(
                level = CinemaSurfaceLevel.Raised,
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    SyncWaveCoupleSofaIllustration(
                        leftColorHex = currentUser.avatarColor,
                        rightColorHex = partnerColor,
                        height = 156.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Você e seu par — prontos para assistir",
                    style = MaterialTheme.typography.titleSmall,
                    color = CinemaTextPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CinemaPresenceChip(text = "Presente • online")
                }
                Spacer(modifier = Modifier.height(14.dp))
                CinemaPrimaryGradientButton(
                    text = "Abrir nossa sala privada",
                    onClick = onOpenPrivateRoom,
                    leadingIcon = Icons.Filled.PlayArrow,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Interactive Shared Reactions section
            CinemaSurfaceCard(
                level = CinemaSurfaceLevel.Base,
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "Reações compartilhadas",
                    style = MaterialTheme.typography.titleSmall,
                    color = CinemaTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Toque para mandar um carinho instantâneo",
                    style = MaterialTheme.typography.bodySmall,
                    color = CinemaTextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("❤️", "🍿", "😂", "🥹", "🔥", "💜").forEach { emoji ->
                        Surface(
                            shape = CircleShape,
                            color = CinemaPlumSurfaceRaised,
                            border = BorderStroke(1.dp, CinemaBorderSubtle),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { onSendSharedReaction(emoji) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 20.sp)
                            }
                        }
                    }
                }

                if (sharedReactions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sharedReactions.take(5).forEach { reaction ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = CinemaPlumSurfaceRaised,
                                border = BorderStroke(1.dp, CinemaBorderMuted)
                            ) {
                                Text(
                                    text = "${reaction.emoji} ${reaction.senderName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CinemaTextSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
