package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.auth.UserProfile
import com.example.data.PublicRoomSummary
import com.example.data.PublicUserProfile
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaPresenceChip
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.components.CinemaRoomCodeChip
import com.example.ui.components.CinemaSecondaryButton
import com.example.ui.components.CinemaSurfaceCard
import com.example.ui.components.CinemaSurfaceLevel
import com.example.ui.components.SyncWaveLabeledTextField
import com.example.ui.components.SyncWaveOfficialLogoMark
import com.example.ui.components.SyncWaveRobotTransparentImage
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.cinemaTextFieldColors
import com.example.ui.components.formatLastSeenLabel
import com.example.ui.theme.Baloo2FontFamily
import com.example.ui.theme.SyncWaveColors

@Composable
fun LobbyScreen(
    currentUser: UserProfile,
    partnerProfile: PublicUserProfile? = null,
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

    val isPartnerReallyOnline = currentUser.isDating && (partnerProfile?.isEffectivelyOnline == true)

    CinemaAmbientBackdrop(warmGlowAlpha = 0.16f, coolGlowAlpha = 0.14f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Row (.toprow)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SyncWaveOfficialLogoMark(size = 46.dp, cornerRadius = 15.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hoje é noite de assistir junto",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = Baloo2FontFamily,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = SyncWaveColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (currentUser.isDating) {
                            "Pronto para assistir com ${currentUser.partnerName}?"
                        } else {
                            "Abra uma sala ou entre com um código"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = SyncWaveColors.Ink2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                UserAvatarCircle(
                    name = currentUser.username,
                    avatarColorHex = currentUser.avatarColor,
                    photoBase64 = currentUser.photoBase64,
                    size = 42.dp,
                    borderColorOverride = SyncWaveColors.Line,
                    showOnlineDot = currentUser.showOnlineStatus,
                    modifier = Modifier
                        .clickable(onClick = onOpenProfile)
                        .testTag("lobby_profile_button")
                )
            }

            // Hero estático aprovado preenchendo toda a largura útil (sem faixas vazias de vídeo)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(24.dp))
                    .testTag("lobby_hero_banner")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_lobby_hero),
                    contentDescription = "Robozinhos do SyncWave prontos para assistir juntos",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Pill Tabs: Sala privada | Salas públicas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(SyncWaveColors.Plum950.copy(alpha = 0.65f))
                    .border(1.5.dp, SyncWaveColors.Line, CircleShape)
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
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

            // Transição sequencial sem ghosting entre Sala privada e Salas públicas
            AnimatedContent(
                targetState = isPublicRoom,
                transitionSpec = {
                    fadeIn(tween(110, delayMillis = 60)) togetherWith fadeOut(tween(60))
                },
                label = "lobby_mode_content"
            ) { showingPublic ->
                if (!showingPublic) {
                    // ---- SALA PRIVADA ----
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Nome da sala",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black
                            ),
                            color = SyncWaveColors.Ink2,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        SyncWaveLabeledTextField(
                            label = "Nome da sessão (opcional)",
                            value = roomNameInput,
                            onValueChange = onRoomNameChange,
                            placeholder = "Ex: Nosso filme de hoje",
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = null,
                                    tint = SyncWaveColors.VioletSoft,
                                    modifier = Modifier.size(19.dp)
                                )
                            },
                            modifier = Modifier.testTag("create_room_name_input")
                        )

                        CinemaPrimaryGradientButton(
                            text = "Abrir nossa sala",
                            onClick = onCreateRoom,
                            leadingIcon = Icons.Filled.PlayArrow,
                            height = 54.dp,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_room_button")
                        )

                        CinemaSecondaryButton(
                            text = if (showCodeEntry) "Ocultar campo de código" else "Tenho um código",
                            onClick = { showCodeEntry = !showCodeEntry },
                            leadingIcon = Icons.Filled.Link,
                            iconTint = SyncWaveColors.Ink,
                            borderColor = SyncWaveColors.Violet,
                            height = 52.dp,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("toggle_join_code_button")
                        )

                        AnimatedVisibility(visible = showCodeEntry) {
                            CinemaSurfaceCard(
                                level = CinemaSurfaceLevel.Base,
                                cornerRadius = 24.dp,
                                contentPadding = PaddingValues(15.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = joinCode,
                                        onValueChange = { onJoinCodeChange(it.filter { c -> c.isDigit() }.take(6)) },
                                        label = { Text("Código de 6 dígitos") },
                                        placeholder = { Text("Digite o código") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(18.dp),
                                        colors = cinemaTextFieldColors(focusColor = SyncWaveColors.Violet),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("join_room_code_input")
                                    )
                                    CinemaPrimaryGradientButton(
                                        text = "Entrar na sala",
                                        onClick = onJoinRoom,
                                        enabled = joinCode.length == 6,
                                        height = 48.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("join_room_button")
                                    )
                                }
                            }
                        }

                        // Convite rápido (.invite: Cream2 -> Cream) com presença honesta
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(SyncWaveColors.GradInvite)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = SyncWaveColors.Coral,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Convite rápido",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = Baloo2FontFamily,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = SyncWaveColors.InviteInk
                                    )
                                    Text(
                                        text = "Abre uma sala privada e copia o link na hora",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                                        color = SyncWaveColors.InviteInkMuted
                                    )
                                }
                            }

                            // Status real do par: ponto verde APENAS se estiver online e permitir mostrar status
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.62f))
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isPartnerReallyOnline) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(SyncWaveColors.Green)
                                    )
                                    Spacer(modifier = Modifier.width(9.dp))
                                }
                                val partnerStatusText = when {
                                    isPartnerReallyOnline -> "${currentUser.partnerName} online agora"
                                    currentUser.isDating -> {
                                        val lastSeen = partnerProfile?.takeIf { it.showOnlineStatus }?.lastSeenMs ?: 0L
                                        "${currentUser.partnerName} • ${formatLastSeenLabel(lastSeen)}"
                                    }
                                    else -> "Sem par conectado • convide qualquer amigo pelo link"
                                }
                                Text(
                                    text = partnerStatusText,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = SyncWaveColors.InviteInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.72f))
                                    .clickable(onClick = onQuickCopyInviteLink)
                                    .padding(horizontal = 16.dp, vertical = 11.dp)
                                    .testTag("quick_copy_invite_link_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Link,
                                    contentDescription = null,
                                    tint = SyncWaveColors.Violet,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(9.dp))
                                Text(
                                    text = "Criar sala e copiar link de convite",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = SyncWaveColors.InviteInk
                                )
                            }
                        }
                    }
                } else {
                    // ---- SALAS PÚBLICAS ----
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = publicRoomSearchQuery,
                            onValueChange = onPublicRoomSearchChange,
                            placeholder = { Text("Buscar sala pública por nome ou anfitrião…") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = SyncWaveColors.Ink3
                                )
                            },
                            singleLine = true,
                            shape = CircleShape,
                            colors = cinemaTextFieldColors(focusColor = SyncWaveColors.Violet),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("public_rooms_search_input")
                        )

                        if (filteredPublicRooms.isEmpty()) {
                            CinemaSurfaceCard(
                                level = CinemaSurfaceLevel.Base,
                                cornerRadius = 24.dp,
                                contentPadding = PaddingValues(22.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SyncWaveRobotTransparentImage(
                                        avatarColorHex = currentUser.avatarColor,
                                        modifier = Modifier.size(84.dp)
                                    )
                                    Text(
                                        text = if (publicRoomSearchQuery.isBlank()) {
                                            "A sessão pública ainda está vazia 🍿"
                                        } else {
                                            "Nenhuma sala encontrada para \"$publicRoomSearchQuery\""
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = SyncWaveColors.Ink,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Abra a primeira sala pública da noite e convide a galera para assistir em sincronia.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SyncWaveColors.Ink2,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    CinemaPrimaryGradientButton(
                                        text = "Abrir primeira sala pública",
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
            }
        }
    }
}

@Composable
private fun LobbyModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .then(
                if (selected) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = SyncWaveColors.Coral.copy(alpha = 0.42f),
                        spotColor = SyncWaveColors.Coral.copy(alpha = 0.42f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(CircleShape)
            .background(
                if (selected) SyncWaveColors.GradCta
                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else SyncWaveColors.Ink2,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
            color = if (selected) Color.White else SyncWaveColors.Ink2,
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
        level = CinemaSurfaceLevel.Base,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(15.dp),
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
                    style = MaterialTheme.typography.titleMedium,
                    color = SyncWaveColors.Ink,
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
                    color = SyncWaveColors.Ink3,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CinemaPrimaryGradientButton(
                text = "Entrar",
                onClick = onJoin,
                height = 42.dp,
                shape = CircleShape,
                modifier = Modifier.width(90.dp)
            )
        }
    }
}
