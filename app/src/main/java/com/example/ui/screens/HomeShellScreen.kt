package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.auth.UserProfile
import com.example.data.PublicRoomSummary
import com.example.data.PublicUserProfile
import com.example.data.SharedReactionEvent
import com.example.data.SocialRequest
import com.example.data.SocialSnapshot
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaPresenceChip
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.components.CinemaSurfaceCard
import com.example.ui.components.CinemaSurfaceLevel
import com.example.ui.components.StatPill
import com.example.ui.components.SyncWaveCoralBadge
import com.example.ui.components.SyncWaveRobotTransparentImage
import com.example.ui.components.SyncWaveTopSnackbarHost
import com.example.ui.components.SyncWaveVioletBadge
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.formatDurationHoursMinutes
import com.example.ui.components.formatLastSeenLabel
import com.example.ui.theme.Baloo2FontFamily
import com.example.ui.theme.SyncWaveColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HomeBottomTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    ROOMS("Salas", Icons.Filled.Home, Icons.Outlined.Home, "home_tab_rooms"),
    FRIENDS("Amigos", Icons.Filled.Group, Icons.Outlined.Group, "home_tab_friends"),
    PRIVATE_SPACE("Só vocês dois", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "home_tab_private"),
    PROFILE("Perfil", Icons.Filled.Person, Icons.Outlined.Person, "home_tab_profile")
}

@Composable
fun HomeShellScreen(
    currentUser: UserProfile,
    isSavingProfile: Boolean,
    daysTogetherCount: Int,
    sharedReactions: List<SharedReactionEvent>,
    social: SocialSnapshot,
    isLoadingSocial: Boolean,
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
    onOpenCouplePrivateRoom: () -> Unit = onCreateRoom,
    onJoinRoom: () -> Unit,
    onJoinPublicRoom: (PublicRoomSummary) -> Unit,
    onQuickCopyInviteLink: () -> Unit,
    onSendSharedReaction: (String) -> Unit,
    onRefreshSocial: () -> Unit,
    onSendFriendRequest: (PublicUserProfile) -> Unit,
    onRespondFriendRequest: (SocialRequest, Boolean) -> Unit,
    onSendDatingRequest: (PublicUserProfile) -> Unit,
    onRespondDatingRequest: (SocialRequest, Boolean) -> Unit,
    onSaveProfile: (username: String, bio: String, avatarColor: String, photoBase64: String) -> Unit,
    onUpdatePrivacySettings: (showOnlineStatus: Boolean, discoverableInPeople: Boolean) -> Unit = { _, _ -> },
    onOpenTutorial: () -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(HomeBottomTab.ROOMS) }
    val partnerProfile = remember(social.directory, currentUser.partnerId) {
        if (currentUser.partnerId.isBlank()) null
        else social.directory.firstOrNull { it.uid == currentUser.partnerId }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = SyncWaveColors.Plum900,
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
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
                            .padding(horizontal = 8.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HomeBottomTab.entries.forEach { tab ->
                            val active = selectedTab == tab
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedTab = tab
                                        if (tab == HomeBottomTab.FRIENDS || tab == HomeBottomTab.PRIVATE_SPACE) {
                                            onRefreshSocial()
                                        }
                                    }
                                    .padding(vertical = 4.dp)
                                    .testTag(tab.testTag),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 52.dp, height = 30.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) SyncWaveColors.Coral.copy(alpha = 0.20f)
                                            else Color.Transparent
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (active) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        tint = if (active) SyncWaveColors.Coral else SyncWaveColors.Ink3,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = if (active) SyncWaveColors.Coral2 else SyncWaveColors.Ink3,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            // Transição sequencial (fade-out completo antes do fade-in) sobre Plum900 opaco = ZERO ghosting
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(tween(110, delayMillis = 60)) togetherWith fadeOut(tween(60))
                },
                modifier = Modifier
                    .fillMaxSize()
                    .background(SyncWaveColors.Plum900),
                label = "home_tab_transition"
            ) { tab ->
                when (tab) {
                    HomeBottomTab.ROOMS -> {
                        LobbyScreen(
                            currentUser = currentUser,
                            partnerProfile = partnerProfile,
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

                    HomeBottomTab.FRIENDS -> {
                        FriendsTabScreen(
                            currentUser = currentUser,
                            social = social,
                            isLoading = isLoadingSocial,
                            onRefresh = onRefreshSocial,
                            onSendFriendRequest = onSendFriendRequest,
                            onRespondFriendRequest = onRespondFriendRequest,
                            onSendDatingRequest = onSendDatingRequest,
                            onRespondDatingRequest = onRespondDatingRequest,
                            onInviteToRoom = {
                                onIsPublicRoomChange(false)
                                selectedTab = HomeBottomTab.ROOMS
                            },
                            contentPadding = innerPadding
                        )
                    }

                    HomeBottomTab.PRIVATE_SPACE -> {
                        HomePrivateSpaceScreen(
                            currentUser = currentUser,
                            partnerProfile = partnerProfile,
                            daysTogetherCount = daysTogetherCount,
                            onOpenFriends = {
                                selectedTab = HomeBottomTab.FRIENDS
                                onRefreshSocial()
                            },
                            onOpenCouplePrivateRoom = onOpenCouplePrivateRoom,
                            contentPadding = innerPadding
                        )
                    }

                    HomeBottomTab.PROFILE -> {
                        ProfileTabScreen(
                            currentUser = currentUser,
                            partnerProfile = partnerProfile,
                            friendCount = social.friendIds.size,
                            onOpenFriends = {
                                selectedTab = HomeBottomTab.FRIENDS
                                onRefreshSocial()
                            },
                            onOpenCoupleRoom = onOpenCouplePrivateRoom,
                            isSaving = isSavingProfile,
                            onSaveProfile = onSaveProfile,
                            onUpdatePrivacySettings = onUpdatePrivacySettings,
                            onOpenTutorial = onOpenTutorial,
                            onSignOut = onSignOut,
                            contentPadding = innerPadding
                        )
                    }
                }
            }
        }

        // Snackbar posicionado no topo: nunca cobre barra inferior ou botões de ação
        SyncWaveTopSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        )
    }
}

@Composable
private fun HomePrivateSpaceScreen(
    currentUser: UserProfile,
    partnerProfile: PublicUserProfile?,
    daysTogetherCount: Int,
    onOpenFriends: () -> Unit,
    onOpenCouplePrivateRoom: () -> Unit,
    contentPadding: PaddingValues
) {
    val isPartnerOnline = partnerProfile?.isEffectivelyOnline == true

    CinemaAmbientBackdrop(warmGlowAlpha = 0.16f, coolGlowAlpha = 0.14f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Só vocês dois",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SyncWaveColors.Ink
                    )
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Espaço privado",
                        tint = SyncWaveColors.Coral,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Text(
                    text = if (currentUser.isDating) {
                        "espaço exclusivo do casal"
                    } else {
                        "espaço privado para quando vocês oficializarem"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = SyncWaveColors.Ink2
                )
            }

            if (!currentUser.isDating) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SyncWaveRobotTransparentImage(
                        avatarColorHex = currentUser.avatarColor,
                        modifier = Modifier.size(136.dp)
                    )
                    Text(
                        text = "Vocês dois… quem? 💜",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = Baloo2FontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = SyncWaveColors.Ink,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Esta aba nasce quando alguém aceita seu pedido de namoro no app. Aí ela mostra a data do aceite, conta o tempo real juntos e libera a sala fixa de vocês dois.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                        color = SyncWaveColors.Ink2,
                        textAlign = TextAlign.Center
                    )
                }

                CinemaSurfaceCard(
                    level = CinemaSurfaceLevel.Base,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        EmptyCoupleStepRow(
                            stepNumber = "1",
                            title = "Adicione a pessoa em Amigos",
                            subtitle = "Pesquise, adicione e espere ela aceitar."
                        )
                        EmptyCoupleStepRow(
                            stepNumber = "2",
                            title = "Peça em namoro pelo perfil dela",
                            subtitle = "O pedido só existe entre amigos."
                        )
                        EmptyCoupleStepRow(
                            stepNumber = "3",
                            title = "Com o aceite, o espaço é liberado",
                            subtitle = "Status vira Namorando, o contador real começa e a sala exclusiva fica pronta."
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                CinemaPrimaryGradientButton(
                    text = "Ir para Amigos",
                    onClick = onOpenFriends,
                    leadingIcon = Icons.Filled.Group,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("private_go_friends")
                )

                Text(
                    text = "Por padrão, todo mundo começa como Solteiro(a)",
                    style = MaterialTheme.typography.bodySmall,
                    color = SyncWaveColors.Ink3,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                // Status honesto do par (verde apenas se realmente online)
                if (isPartnerOnline) {
                    CinemaPresenceChip(text = "${currentUser.partnerName} online agora")
                } else {
                    val lastSeen = partnerProfile?.takeIf { it.showOnlineStatus }?.lastSeenMs ?: 0L
                    SyncWaveVioletBadge(text = "${currentUser.partnerName} • ${formatLastSeenLabel(lastSeen)}")
                }

                // Dois avatares humanos + coração central
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatarCircle(
                        name = currentUser.username,
                        avatarColorHex = currentUser.avatarColor,
                        photoBase64 = currentUser.photoBase64,
                        size = 54.dp,
                        borderColorOverride = SyncWaveColors.Coral,
                        showOnlineDot = currentUser.showOnlineStatus,
                        modifier = Modifier.offset(x = 8.dp)
                    )
                    Box(
                        modifier = Modifier
                            .zIndex(2f)
                            .size(40.dp)
                            .shadow(
                                elevation = 10.dp,
                                shape = CircleShape,
                                ambientColor = SyncWaveColors.Coral.copy(alpha = 0.45f),
                                spotColor = SyncWaveColors.Coral.copy(alpha = 0.45f)
                            )
                            .clip(CircleShape)
                            .background(SyncWaveColors.GradCta),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    UserAvatarCircle(
                        name = currentUser.partnerName,
                        avatarColorHex = partnerProfile?.avatarColor ?: "#9B6BFF",
                        photoBase64 = partnerProfile?.photoBase64.orEmpty(),
                        size = 54.dp,
                        borderColorOverride = SyncWaveColors.Violet,
                        showOnlineDot = isPartnerOnline,
                        modifier = Modifier.offset(x = (-8).dp)
                    )
                }

                val sinceLabel = remember(currentUser.relationshipSinceMs) {
                    if (currentUser.relationshipSinceMs > 0L) {
                        SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale("pt", "BR"))
                            .format(Date(currentUser.relationshipSinceMs))
                    } else {
                        "hoje"
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${currentUser.username} & ${currentUser.partnerName}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = Baloo2FontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = SyncWaveColors.Ink,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "namorando desde $sinceLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SyncWaveColors.Ink2,
                        textAlign = TextAlign.Center
                    )
                }

                // Enquadramento seguro 16:9 centralizado para não cortar os robozinhos nas laterais
                Image(
                    painter = painterResource(id = R.drawable.img_couple_sofa),
                    contentDescription = "Robozinhos coral e violeta juntinhos no sofá",
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(24.dp))
                )

                StatPill(
                    label = "tempo juntos dentro de salas — contando de verdade, só quando os dois estão na mesma sala",
                    value = formatDurationHoursMinutes(currentUser.coupleTogetherSeconds),
                    highlighted = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val daysValue = daysTogetherCount.coerceAtLeast(1)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    StatPill(
                        label = "desde o aceite do pedido",
                        value = if (daysValue == 1) "1 dia" else "$daysValue dias",
                        modifier = Modifier.weight(1f)
                    )
                    StatPill(
                        label = "sessão mais longa",
                        value = formatDurationHoursMinutes(currentUser.longestSessionSeconds),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    StatPill(
                        label = "tempo total seu em salas",
                        value = formatDurationHoursMinutes(currentUser.totalRoomSeconds),
                        modifier = Modifier.weight(1f)
                    )
                    StatPill(
                        label = "tempo total do seu par em salas",
                        value = formatDurationHoursMinutes(partnerProfile?.totalRoomSeconds ?: 0L),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Abre diretamente a sala fixa exclusiva do casal (couple_room_<coupleId>)
                CinemaPrimaryGradientButton(
                    text = "Abrir nossa sala privada",
                    onClick = onOpenCouplePrivateRoom,
                    leadingIcon = Icons.Filled.PlayArrow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("couple_open_fixed_room_button")
                )
            }
        }
    }
}

@Composable
private fun EmptyCoupleStepRow(
    stepNumber: String,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        SyncWaveCoralBadge(text = stepNumber)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                color = SyncWaveColors.Ink
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                color = SyncWaveColors.Ink3
            )
        }
    }
}
