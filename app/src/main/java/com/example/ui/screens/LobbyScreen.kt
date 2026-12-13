package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalMovies
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.UserProfile
import com.example.data.PublicRoomSummary
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaPresenceChip
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.components.CinemaSecondaryButton
import com.example.ui.components.CinemaSurfaceCard
import com.example.ui.components.CinemaSurfaceLevel
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.cinemaTextFieldColors
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaAmberContainer
import com.example.ui.theme.CinemaAmberSoft
import com.example.ui.theme.CinemaBorderSubtle
import com.example.ui.theme.CinemaBorderWarm
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaPlumBase
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaPlumVoid
import com.example.ui.theme.CinemaPresenceGreen
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.JetBrainsMonoFontFamily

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
    onOpenProfileTab: () -> Unit,
    onOpenTutorial: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    val userAvatarColor = remember(currentUser.avatarColor) {
        parseAvatarColor(currentUser.avatarColor)
    }

    val filteredPublicRooms = remember(publicRooms, publicRoomSearchQuery) {
        val query = publicRoomSearchQuery.trim().lowercase()
        if (query.isBlank()) {
            publicRooms
        } else {
            publicRooms.filter { room ->
                room.roomName.lowercase().contains(query) ||
                    room.hostName.lowercase().contains(query) ||
                    room.roomCode.contains(query)
            }
        }
    }

    CinemaAmbientBackdrop(
        modifier = modifier
            .padding(contentPadding)
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
        warmGlowAlpha = 0.20f,
        coolGlowAlpha = 0.12f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Bar: Brand + Tutorial (?) + Profile Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_syncwave_icon_1796928123898),
                        contentDescription = "Ícone SyncWave",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.2.dp, CinemaCoral.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                    )
                    Text(
                        text = "SyncWave",
                        style = MaterialTheme.typography.headlineSmall,
                        color = CinemaTextPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onOpenTutorial,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("lobby_tutorial_help_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "Ver guia rápido",
                            tint = CinemaAmber
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(CinemaPlumSurfaceRaised)
                            .border(1.dp, userAvatarColor.copy(alpha = 0.5f), RoundedCornerShape(50))
                            .clickable(onClick = onOpenProfileTab)
                            .padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp)
                            .testTag("lobby_profile_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UserAvatarCircle(
                            name = currentUser.username,
                            avatarColorHex = currentUser.avatarColor,
                            photoBase64 = currentUser.photoBase64,
                            size = 32.dp
                        )
                        Text(
                            text = currentUser.username,
                            style = MaterialTheme.typography.labelLarge,
                            color = CinemaTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 110.dp)
                        )
                    }
                }
            }

            // Atmospheric Cinema Hero Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(158.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, CinemaBorderWarm, RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_syncwave_hero_1796928124675),
                    contentDescription = "Capa SyncWave",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    CinemaCoral.copy(alpha = 0.14f),
                                    CinemaPlumBase.copy(alpha = 0.72f),
                                    CinemaPlumVoid.copy(alpha = 0.94f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(CinemaAmberContainer.copy(alpha = 0.85f))
                            .border(1.dp, CinemaAmber.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "CINEMA À DISTÂNCIA",
                            style = MaterialTheme.typography.labelSmall,
                            color = CinemaAmberSoft,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Hoje é noite de assistir junto",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CinemaTextPrimary
                        )
                        Text(
                            text = "Escolham o filme, apertem o play na mesma hora e conversem sem sair da sala.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CinemaTextSecondary
                        )
                    }
                }
            }

            // Primary Action Card: Abrir nossa sala
            CinemaSurfaceCard(
                level = CinemaSurfaceLevel.WarmHighlight,
                cornerRadius = 24.dp,
                borderColor = CinemaCoral.copy(alpha = 0.42f),
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(CinemaCoral.copy(alpha = 0.18f))
                                .border(1.dp, CinemaCoral.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalMovies,
                                contentDescription = "Abrir nossa sala",
                                tint = CinemaCoral,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Abrir nossa sala",
                                style = MaterialTheme.typography.titleLarge,
                                color = CinemaTextPrimary
                            )
                            Text(
                                text = "Dê um nome à sessão e escolha se ela fica aberta ou reservada.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CinemaTextSecondary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = roomNameInput,
                        onValueChange = { onRoomNameChange(it.take(36)) },
                        singleLine = true,
                        label = { Text("Nome da sala") },
                        placeholder = { Text("Ex: Sessão de sexta à noite") },
                        colors = cinemaTextFieldColors(focusColor = CinemaCoral),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_room_name_input")
                    )

                    // Sala Pública (Presence Green) vs Sala Privada (Supporting Violet)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(CinemaPlumVoid.copy(alpha = 0.65f))
                            .border(1.dp, CinemaBorderSubtle, RoundedCornerShape(16.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RoomVisibilityOption(
                            label = "Sala Pública",
                            icon = Icons.Filled.Public,
                            selected = isPublicRoom,
                            accent = CinemaPresenceGreen,
                            onClick = { onIsPublicRoomChange(true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("toggle_public_room")
                        )
                        RoomVisibilityOption(
                            label = "Sala Privada",
                            icon = Icons.Filled.Lock,
                            selected = !isPublicRoom,
                            accent = CinemaViolet,
                            onClick = { onIsPublicRoomChange(false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("toggle_private_room")
                        )
                    }

                    CinemaPrimaryGradientButton(
                        text = "Abrir nossa sala",
                        onClick = onCreateRoom,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_room_button")
                    )
                }
            }

            // Join with 6-Digit Amber Code Card
            CinemaSurfaceCard(
                level = CinemaSurfaceLevel.Base,
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Entrar com código",
                        style = MaterialTheme.typography.titleLarge,
                        color = CinemaTextPrimary
                    )
                    Text(
                        text = "Digite os 6 dígitos do convite para entrar direto na sessão.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CinemaTextSecondary
                    )

                    OutlinedTextField(
                        value = joinCode,
                        onValueChange = onJoinCodeChange,
                        singleLine = true,
                        label = { Text("Código da sala (ex: 482915)") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Tag,
                                contentDescription = "Código da sala",
                                tint = CinemaAmber
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = CinemaAmberSoft
                        ),
                        colors = cinemaTextFieldColors(focusColor = CinemaAmber),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("join_code_input")
                    )

                    CinemaSecondaryButton(
                        text = "Entrar na sala",
                        onClick = onJoinRoom,
                        enabled = joinCode.length == 6,
                        leadingIcon = Icons.AutoMirrored.Filled.Login,
                        iconTint = CinemaAmber,
                        borderColor = CinemaAmber.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("join_room_button")
                    )
                }
            }

            // Public Rooms Section + Live Search
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Public,
                            contentDescription = "Salas abertas agora",
                            tint = CinemaPresenceGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Salas abertas agora",
                            style = MaterialTheme.typography.titleLarge,
                            color = CinemaTextPrimary
                        )
                    }
                    CinemaPresenceChip(
                        text = "${filteredPublicRooms.size} ativas"
                    )
                }

                OutlinedTextField(
                    value = publicRoomSearchQuery,
                    onValueChange = onPublicRoomSearchChange,
                    singleLine = true,
                    placeholder = { Text("Pesquisar sala por nome...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Pesquisar sala",
                            tint = CinemaTextMuted
                        )
                    },
                    trailingIcon = {
                        if (publicRoomSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onPublicRoomSearchChange("") },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Limpar pesquisa",
                                    tint = CinemaTextSecondary
                                )
                            }
                        }
                    },
                    colors = cinemaTextFieldColors(focusColor = CinemaViolet),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("public_rooms_search_input")
                )

                if (filteredPublicRooms.isEmpty()) {
                    CinemaSurfaceCard(
                        level = CinemaSurfaceLevel.Base,
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(vertical = 24.dp, horizontal = 18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = CinemaViolet.copy(alpha = 0.75f),
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = if (publicRoomSearchQuery.isBlank()) {
                                    "Nenhuma sala aberta neste momento"
                                } else {
                                    "Nenhuma sala encontrada para \"$publicRoomSearchQuery\""
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = CinemaTextPrimary
                            )
                            Text(
                                text = "Abra uma sala pública acima para convidar mais gente para assistir junto.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CinemaTextSecondary
                            )
                        }
                    }
                } else {
                    filteredPublicRooms.forEach { room ->
                        PublicRoomCard(
                            room = room,
                            onClick = { onJoinPublicRoom(room) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun RoomVisibilityOption(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) accent.copy(alpha = 0.65f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) accent else CinemaTextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) CinemaTextPrimary else CinemaTextSecondary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun PublicRoomCard(
    room: PublicRoomSummary,
    onClick: () -> Unit
) {
    CinemaSurfaceCard(
        level = CinemaSurfaceLevel.Base,
        cornerRadius = 20.dp,
        borderColor = CinemaBorderSubtle.copy(alpha = 0.85f),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        onClick = onClick,
        modifier = Modifier.testTag("public_room_card_${room.roomCode}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = room.roomName.ifBlank { "Sala #${room.roomCode}" },
                    style = MaterialTheme.typography.titleMedium,
                    color = CinemaTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Com ${room.hostName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CinemaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            CinemaPresenceChip(
                text = if (room.participantCount == 1) "1 na sala" else "${room.participantCount} juntos"
            )
        }
    }
}
