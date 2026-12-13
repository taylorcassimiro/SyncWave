package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.UserProfile
import com.example.data.PublicRoomSummary
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaPresenceChip
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.components.CinemaRoomCodeChip
import com.example.ui.components.CinemaSecondaryButton
import com.example.ui.components.CinemaSurfaceCard
import com.example.ui.components.CinemaSurfaceLevel
import com.example.ui.components.CinemaSyncChip
import com.example.ui.components.RobotAvatarState
import com.example.ui.components.RobotColorVariant
import com.example.ui.components.SyncWaveOfficialLogoMark
import com.example.ui.components.SyncWaveRobotAvatar
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.cinemaTextFieldColors
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaBorderSubtle
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCoralAmberBrush
import com.example.ui.theme.CinemaPeachInk
import com.example.ui.theme.CinemaPeachInviteBrush
import com.example.ui.theme.CinemaPlumSurface
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaPresenceGreen
import com.example.ui.theme.CinemaPresenceGreenRich
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
import com.example.ui.theme.CinemaViolet

@Composable
fun LobbyScreen(
    currentUser: UserProfile,
    roomNameInput: String,
    isPublicRoom: Boolean,
    joinCode: String,
    publicRoomSearchQuery: String,
    publicRooms: List<PublicRoomSummary>,
    onRoomNameChange: (String) -> Unit,
    onIsPublicRoomChange: (Boolean) -> Unit,
    onJoinCodeChange: (String) -> Unit,
    onPublicRoomSearchChange: (String) -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
    onJoinPublicRoom: (PublicRoomSummary) -> Unit,
    onQuickCopyInviteLink: () -> Unit,
    onOpenProfile: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var showCodeEntry by rememberSaveable { mutableStateOf(joinCode.isNotBlank()) }

    val filteredPublicRooms = remember(publicRooms, publicRoomSearchQuery) {
        val q = publicRoomSearchQuery.trim()
        if (q.isEmpty()) {
            publicRooms
        } else {
            publicRooms.filter {
                it.roomName.contains(q, ignoreCase = true) ||
                    it.hostName.contains(q, ignoreCase = true) ||
                    it.roomCode.contains(q, ignoreCase = true)
            }
        }
    }

    val partnerPreviewColor = if (currentUser.avatarColor.equals(RobotColorVariant.VIOLETA.hex, ignoreCase = true)) {
        RobotColorVariant.CORAL.hex
    } else {
        RobotColorVariant.VIOLETA.hex
    }

    CinemaAmbientBackdrop(warmGlowAlpha = 0.19f, coolGlowAlpha = 0.14f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Brand Header: Official Logo + Headline + Avatar button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SyncWaveOfficialLogoMark(size = 42.dp, cornerRadius = 13.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hoje é noite de assistir junto",
                        style = MaterialTheme.typography.titleLarge,
                        color = CinemaTextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Pronto para sincronizar com parceiro(a)?",
                        style = MaterialTheme.typography.bodySmall,
                        color = CinemaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                UserAvatarCircle(
                    name = currentUser.username,
                    avatarColorHex = currentUser.avatarColor,
                    photoBase64 = currentUser.photoBase64,
                    size = 42.dp,
                    modifier = Modifier
                        .clickable(onClick = onOpenProfile)
                        .testTag("lobby_profile_button")
                )
            }

            // Hero Card with Coral & Violet robots + Glowing Cyan "● Sincronizado • ao vivo" pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(166.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF421C49),
                                Color(0xFF6B2D52),
                                Color(0xFF3E2257)
                            )
                        )
                    )
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    CinemaAmber.copy(alpha = 0.42f),
                                    CinemaCoral.copy(alpha = 0.22f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.62f),
                                radius = size.width * 0.48f
                            ),
                            radius = size.width * 0.48f,
                            center = Offset(size.width * 0.5f, size.height * 0.62f)
                        )
                    }
                    .border(1.dp, CinemaAmber.copy(alpha = 0.30f), RoundedCornerShape(24.dp))
            ) {
                // Cyan sync pill in top-right (cyan strictly for sync)
                CinemaSyncChip(
                    text = "Sincronizado • ao vivo",
                    highlighted = true,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                )

                // Coral & Violet cute robots together in the center
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SyncWaveRobotAvatar(
                        colorHex = currentUser.avatarColor,
                        size = 102.dp,
                        state = RobotAvatarState.FELIZ,
                        showSparkles = true,
                        seedKey = "lobby_hero_me_${currentUser.uid}"
                    )
                    SyncWaveRobotAvatar(
                        colorHex = partnerPreviewColor,
                        size = 102.dp,
                        state = RobotAvatarState.FELIZ,
                        showSparkles = true,
                        seedKey = "lobby_hero_partner"
                    )
                }
            }

            // Segmented pill: 🔒 Sala privada (DEFAULT) vs Salas públicas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(CinemaPlumSurface)
                    .border(1.dp, CinemaBorderSubtle, RoundedCornerShape(28.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LobbyModePill(
                    label = "Sala privada",
                    icon = Icons.Filled.Lock,
                    selected = !isPublicRoom,
                    onClick = { onIsPublicRoomChange(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("create_room_private_chip")
                )
                LobbyModePill(
                    label = "Salas públicas",
                    icon = Icons.Filled.Public,
                    selected = isPublicRoom,
                    onClick = { onIsPublicRoomChange(true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("create_room_public_chip")
                )
            }

            if (!isPublicRoom) {
                // ---- PRIVATE ROOM FLOW (Primary Mockup #1 Right) ----
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Nome da sala",
                        style = MaterialTheme.typography.titleSmall,
                        color = CinemaTextPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = roomNameInput,
                        onValueChange = onRoomNameChange,
                        placeholder = { Text("Noite de filme • Sexta 21h") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                tint = CinemaViolet,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        colors = cinemaTextFieldColors(focusColor = CinemaCoral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_room_name_input")
                    )

                    CinemaPrimaryGradientButton(
                        text = "Abrir nossa sala",
                        onClick = onCreateRoom,
                        leadingIcon = Icons.Filled.PlayArrow,
                        height = 56.dp,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_room_button")
                    )

                    // "🔗 Tenho um código" toggle pill
                    CinemaSecondaryButton(
                        text = if (showCodeEntry) "Ocultar campo de código" else "Tenho um código",
                        onClick = { showCodeEntry = !showCodeEntry },
                        leadingIcon = Icons.Filled.Link,
                        iconTint = CinemaViolet,
                        borderColor = CinemaViolet.copy(alpha = 0.55f),
                        height = 48.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_join_code_button")
                    )

                    AnimatedVisibility(visible = showCodeEntry) {
                        CinemaSurfaceCard(
                            level = CinemaSurfaceLevel.Raised,
                            cornerRadius = 20.dp,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Text(
                                text = "Digite o código de 6 números da sala",
                                style = MaterialTheme.typography.labelMedium,
                                color = CinemaTextSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = joinCode,
                                    onValueChange = onJoinCodeChange,
                                    placeholder = { Text("000000") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = cinemaTextFieldColors(focusColor = CinemaAmber),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("join_code_input")
                                )
                                CinemaPrimaryGradientButton(
                                    text = "Entrar",
                                    onClick = onJoinRoom,
                                    enabled = joinCode.length == 6,
                                    height = 54.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .width(116.dp)
                                        .testTag("join_room_button")
                                )
                            }
                        }
                    }

                    // Warm peach-amber "Convite rápido" card matching Mockup #1 right!
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(CinemaPeachInviteBrush)
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = CinemaCoral,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Convite rápido",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CinemaPeachInk,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Envie para seu parceiro(a) um link de acesso",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CinemaPeachInk.copy(alpha = 0.78f)
                                )
                            }
                        }

                        // Soft online status strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.38f))
                                .border(1.dp, CinemaPeachInk.copy(alpha = 0.12f), RoundedCornerShape(50))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(CinemaPresenceGreenRich)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Você está online • pronto para assistir",
                                style = MaterialTheme.typography.labelMedium,
                                color = CinemaPeachInk,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // One-tap Copy Invite Link pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.52f),
                            border = BorderStroke(1.dp, CinemaPeachInk.copy(alpha = 0.18f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onQuickCopyInviteLink)
                                .testTag("quick_copy_invite_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Link,
                                    contentDescription = null,
                                    tint = CinemaViolet,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Copiar link de convite",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CinemaPeachInk,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                // ---- PUBLIC ROOMS TAB (Never displays "0 ativas") ----
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = publicRoomSearchQuery,
                        onValueChange = onPublicRoomSearchChange,
                        placeholder = { Text("Buscar sala por nome ou anfitrião...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = CinemaViolet
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = cinemaTextFieldColors(focusColor = CinemaViolet),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("public_rooms_search_input")
                    )

                    if (filteredPublicRooms.isEmpty()) {
                        CinemaSurfaceCard(
                            level = CinemaSurfaceLevel.Raised,
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SyncWaveRobotAvatar(
                                    colorHex = currentUser.avatarColor,
                                    size = 66.dp,
                                    state = RobotAvatarState.FELIZ,
                                    showSparkles = true,
                                    seedKey = "empty_public_rooms"
                                )
                                Text(
                                    text = if (publicRoomSearchQuery.isBlank()) {
                                        "Nenhuma sala aberta no momento"
                                    } else {
                                        "Não encontramos salas para essa busca"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CinemaTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Que tal abrir a primeira sala pública e convidar seus amigos?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CinemaTextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                CinemaPrimaryGradientButton(
                                    text = "Abrir sala pública",
                                    onClick = onCreateRoom,
                                    leadingIcon = Icons.Filled.PlayArrow,
                                    height = 50.dp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
                        filteredPublicRooms.forEach { room ->
                            PublicRoomDiscoveryCard(
                                room = room,
                                onJoin = { onJoinPublicRoom(room) }
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        CinemaPrimaryGradientButton(
                            text = "Abrir nova sala pública",
                            onClick = onCreateRoom,
                            leadingIcon = Icons.Filled.PlayArrow,
                            height = 52.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Bottom subtle real-time sync readiness footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(CinemaPresenceGreen)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "Status de sincronização: pronto em tempo real",
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaTextMuted
                )
            }
        }
    }
}

@Composable
private fun LobbyModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(
                if (selected) {
                    CinemaCoralAmberBrush
                } else {
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else CinemaTextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else CinemaTextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PublicRoomDiscoveryCard(
    room: PublicRoomSummary,
    onJoin: () -> Unit
) {
    CinemaSurfaceCard(
        level = CinemaSurfaceLevel.Raised,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp),
        onClick = onJoin,
        modifier = Modifier.testTag("public_room_card_${room.roomCode}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.roomName,
                    style = MaterialTheme.typography.titleSmall,
                    color = CinemaTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CinemaRoomCodeChip(roomCode = room.roomCode)
                    CinemaPresenceChip(
                        text = if (room.participantCount == 1) "1 na sala" else "${room.participantCount} juntos"
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "Anfitrião: ${room.hostName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CinemaPrimaryGradientButton(
                text = "Entrar",
                onClick = onJoin,
                height = 42.dp,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.width(88.dp)
            )
        }
    }
}
