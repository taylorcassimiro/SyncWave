package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.UserProfile
import com.example.data.ParticipantPermissionOverrides
import com.example.data.ParticipantRole
import com.example.data.RoomParticipant
import com.example.data.RoomPermissions
import com.example.data.RoomState
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaPresenceChip
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.components.CinemaSecondaryButton
import com.example.ui.components.CinemaSurfaceCard
import com.example.ui.components.CinemaSurfaceLevel
import com.example.ui.components.PulsingSpeakingDot
import com.example.ui.components.RobotAvatarState
import com.example.ui.components.RobotColorVariant
import com.example.ui.components.SyncWaveRobotAvatar
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.cinemaTextFieldColors
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaBorderMuted
import com.example.ui.theme.CinemaBorderSubtle
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaDanger
import com.example.ui.theme.CinemaPlumSurfaceHigh
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaPlumVoid
import com.example.ui.theme.CinemaPresenceGreen
import com.example.ui.theme.CinemaPresenceGreenRich
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomSettingsTabContent(
    currentUser: UserProfile?,
    isSavingProfile: Boolean,
    roomState: RoomState,
    onCopyCode: () -> Unit,
    onShareInvite: () -> Unit,
    onUpdateRoomPermissions: (RoomPermissions) -> Unit,
    onUpdateParticipantOverrides: (participantId: String, overrides: ParticipantPermissionOverrides) -> Unit,
    onSetParticipantAdmin: (participantId: String, makeAdmin: Boolean) -> Unit,
    onBanParticipant: (String) -> Unit,
    onUnbanParticipant: (String) -> Unit,
    onSaveProfile: (username: String, bio: String, avatarColor: String, photoBase64: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedParticipantId by remember { mutableStateOf<String?>(null) }
    val selectedParticipant = remember(selectedParticipantId, roomState.participants) {
        selectedParticipantId?.let { id -> roomState.participants.firstOrNull { it.id == id } }
    }

    var draftName by remember(currentUser?.uid, currentUser?.username) {
        mutableStateOf(currentUser?.username.orEmpty())
    }
    var draftBio by remember(currentUser?.uid, currentUser?.bio) {
        mutableStateOf(currentUser?.bio.orEmpty())
    }
    var draftColor by remember(currentUser?.uid, currentUser?.avatarColor) {
        mutableStateOf(
            RobotColorVariant.fromHex(currentUser?.avatarColor ?: RobotColorVariant.CORAL.hex).hex
        )
    }

    val profileHasChanges = currentUser != null && (
        draftName.trim() != currentUser.username ||
            draftBio.trim() != currentUser.bio ||
            !draftColor.equals(currentUser.avatarColor, ignoreCase = true)
        )

    CinemaAmbientBackdrop(
        modifier = modifier.fillMaxSize(),
        warmGlowAlpha = 0.14f,
        coolGlowAlpha = 0.14f
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Unified "Perfil & Sala" Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Perfil & Sala",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CinemaTextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Personalize seu robozinho e ajuste as permissões da sessão.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CinemaTextSecondary
                    )
                }
            }

            // Interactive "Avatar do robozinho" Card (Mockup #3 Right in Dark Plum)
            if (currentUser != null) {
                item {
                    val selectedVariant = RobotColorVariant.fromHex(draftColor)
                    CinemaSurfaceCard(
                        level = CinemaSurfaceLevel.Raised,
                        cornerRadius = 22.dp,
                        borderColor = selectedVariant.color.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Avatar do robozinho",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CinemaTextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Personalize seu robô",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CinemaTextSecondary
                                )
                            }

                            SyncWaveRobotAvatar(
                                colorHex = draftColor,
                                size = 94.dp,
                                state = RobotAvatarState.FELIZ,
                                showSparkles = true,
                                seedKey = "room_settings_robot_$draftColor"
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                RobotColorVariant.entries.forEach { variant ->
                                    val isSelected = draftColor.equals(variant.hex, ignoreCase = true)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { draftColor = variant.hex }
                                            .padding(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(variant.color)
                                                .border(
                                                    width = if (isSelected) 2.5.dp else 1.dp,
                                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = variant.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) variant.color else CinemaTextMuted,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = draftName,
                                onValueChange = { draftName = it.take(30) },
                                label = { Text("Nome") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = cinemaTextFieldColors(focusColor = selectedVariant.color),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = draftBio,
                                onValueChange = { draftBio = it.take(180) },
                                label = { Text("Bio") },
                                placeholder = { Text("Amante de sci-fi e pipoca ♡") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = cinemaTextFieldColors(focusColor = CinemaViolet),
                                modifier = Modifier.fillMaxWidth()
                            )

                            CinemaPrimaryGradientButton(
                                text = if (profileHasChanges) "Salvar alterações" else "Salvar alterações • sem mudanças",
                                onClick = {
                                    onSaveProfile(draftName, draftBio, draftColor, currentUser.photoBase64)
                                },
                                enabled = profileHasChanges && !isSavingProfile && draftName.trim().length >= 2,
                                isLoading = isSavingProfile,
                                height = 48.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Room Identity, 6-Digit Amber Code & Invite Share Card
            item {
                CinemaSurfaceCard(
                    level = CinemaSurfaceLevel.WarmHighlight,
                    cornerRadius = 22.dp,
                    borderColor = CinemaAmber.copy(alpha = 0.42f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                    Icon(
                                        imageVector = if (roomState.isPublic) Icons.Filled.Public else Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = if (roomState.isPublic) CinemaPresenceGreen else CinemaViolet,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (roomState.isPublic) "Sala Pública" else "Sala Privada",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (roomState.isPublic) CinemaPresenceGreen else CinemaViolet,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            val localRole = roomState.localParticipant?.role ?: if (roomState.isLocalUserHost) {
                                ParticipantRole.HOST
                            } else {
                                ParticipantRole.GUEST
                            }
                            RoleBadgeChip(role = localRole)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(CinemaPlumVoid.copy(alpha = 0.72f))
                                .border(1.dp, CinemaAmber.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "CÓDIGO DA SALA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CinemaTextSecondary
                                )
                                Text(
                                    text = roomState.roomCode.chunked(3).joinToString(" "),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = CinemaAmber,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            CinemaSecondaryButton(
                                text = "Copiar",
                                onClick = onCopyCode,
                                leadingIcon = Icons.Filled.ContentCopy,
                                iconTint = CinemaAmber,
                                borderColor = CinemaAmber.copy(alpha = 0.50f),
                                height = 42.dp,
                                modifier = Modifier.testTag("copy_room_code_button")
                            )
                        }

                        CinemaPrimaryGradientButton(
                            text = "Compartilhar convite da sala",
                            onClick = onShareInvite,
                            leadingIcon = Icons.Filled.Share,
                            height = 50.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("share_invite_button")
                        )
                    }
                }
            }

            // "Configurações da sala" with Emerald Green switches (Mockup #3 Right)
            item {
                val perms = roomState.permissions
                val canEdit = roomState.canLocalUserModerate

                CinemaSurfaceCard(
                    level = CinemaSurfaceLevel.Base,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Configurações da sala",
                                style = MaterialTheme.typography.titleMedium,
                                color = CinemaTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (canEdit) {
                                    "Defina o que todos podem fazer durante a sessão."
                                } else {
                                    "Ajustado pelo anfitrião da sala."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = CinemaTextSecondary
                            )
                        }

                        HorizontalDivider(color = CinemaBorderMuted)

                        PermissionSwitchRow(
                            icon = Icons.Filled.PauseCircleOutline,
                            title = "Todos podem pausar",
                            subtitle = "Quem estiver na sessão pode pausar o filme",
                            checked = perms.everyoneCanPause,
                            enabled = canEdit,
                            onCheckedChange = { onUpdateRoomPermissions(perms.copy(everyoneCanPause = it)) },
                            testTag = "perm_everyone_pause_switch"
                        )

                        PermissionSwitchRow(
                            icon = Icons.Filled.VideoLibrary,
                            title = "Todos podem escolher vídeos",
                            subtitle = "Permitir que todos escolham vídeos na sala",
                            checked = perms.everyoneCanAddMedia,
                            enabled = canEdit,
                            onCheckedChange = { onUpdateRoomPermissions(perms.copy(everyoneCanAddMedia = it)) },
                            testTag = "perm_everyone_media_switch"
                        )

                        PermissionSwitchRow(
                            icon = Icons.Filled.ChatBubbleOutline,
                            title = "Conversa",
                            subtitle = "Mensagens da sessão ativadas",
                            checked = perms.everyoneCanChat,
                            enabled = canEdit,
                            onCheckedChange = { onUpdateRoomPermissions(perms.copy(everyoneCanChat = it)) },
                            testTag = "perm_everyone_chat_switch"
                        )

                        PermissionSwitchRow(
                            icon = Icons.Filled.Mic,
                            title = "Voz",
                            subtitle = "Chat de voz habilitado",
                            checked = perms.everyoneCanSpeak,
                            enabled = canEdit,
                            onCheckedChange = { onUpdateRoomPermissions(perms.copy(everyoneCanSpeak = it)) },
                            testTag = "perm_everyone_speak_switch"
                        )
                    }
                }
            }

            // Participants Header & List
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Na sala agora",
                            style = MaterialTheme.typography.titleMedium,
                            color = CinemaTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (roomState.canLocalUserModerate) {
                            Text(
                                text = "Toque em alguém para ajustar permissões ou cargo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CinemaTextSecondary
                            )
                        }
                    }
                    CinemaPresenceChip(
                        text = if (roomState.participants.size == 1) "1 na sala" else "${roomState.participants.size} juntos agora"
                    )
                }
            }

            items(roomState.participants, key = { it.id }) { participant ->
                val canModerateTarget = roomState.canLocalUserModerateTarget(participant)
                ParticipantRowCard(
                    participant = participant,
                    canModerateTarget = canModerateTarget,
                    onClick = {
                        if (canModerateTarget) {
                            selectedParticipantId = participant.id
                        }
                    }
                )
            }

            if (roomState.canLocalUserModerate && roomState.bannedUsers.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Banidos da sala (${roomState.bannedUsers.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = CinemaDanger,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(roomState.bannedUsers, key = { it.id }) { banned ->
                    CinemaSurfaceCard(
                        level = CinemaSurfaceLevel.Base,
                        cornerRadius = 16.dp,
                        borderColor = CinemaDanger.copy(alpha = 0.42f),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = banned.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = CinemaTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { onUnbanParticipant(banned.id) },
                                modifier = Modifier.testTag("unban_user_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Restore,
                                    contentDescription = null,
                                    tint = CinemaAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Desbanir", color = CinemaAmber)
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (selectedParticipant != null && roomState.canLocalUserModerateTarget(selectedParticipant)) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedParticipantId = null },
            sheetState = sheetState,
            containerColor = CinemaPlumSurfaceRaised
        ) {
            ParticipantModerationSheetContent(
                roomState = roomState,
                participant = selectedParticipant,
                onUpdateOverrides = { updated ->
                    onUpdateParticipantOverrides(selectedParticipant.id, updated)
                },
                onToggleAdmin = { makeAdmin ->
                    onSetParticipantAdmin(selectedParticipant.id, makeAdmin)
                },
                onBan = {
                    onBanParticipant(selectedParticipant.id)
                    selectedParticipantId = null
                }
            )
        }
    }
}

@Composable
private fun PermissionSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) CinemaPresenceGreen else CinemaTextMuted,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CinemaTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaTextSecondary
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = CinemaPresenceGreenRich,
                uncheckedThumbColor = CinemaTextSecondary,
                uncheckedTrackColor = CinemaPlumSurfaceHigh,
                uncheckedBorderColor = CinemaBorderSubtle
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun ParticipantRowCard(
    participant: RoomParticipant,
    canModerateTarget: Boolean,
    onClick: () -> Unit
) {
    CinemaSurfaceCard(
        level = if (participant.isSpeaking) CinemaSurfaceLevel.Raised else CinemaSurfaceLevel.Base,
        cornerRadius = 18.dp,
        borderColor = if (participant.isSpeaking) CinemaPresenceGreen.copy(alpha = 0.72f) else null,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = if (canModerateTarget) onClick else null,
        modifier = if (canModerateTarget) {
            Modifier.testTag("participant_card_${participant.id}")
        } else {
            Modifier
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatarCircle(
                name = participant.name,
                avatarColorHex = participant.avatarColor,
                photoBase64 = participant.photoBase64,
                size = 44.dp,
                borderWidth = if (participant.isSpeaking) 2.5.dp else 1.5.dp,
                borderColorOverride = if (participant.isSpeaking) CinemaPresenceGreen else null
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (participant.isLocalUser) "${participant.name} (Você)" else participant.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = CinemaTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RoleBadgeChip(role = participant.role)
                    if (participant.isSpeaking) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PulsingSpeakingDot(isSpeaking = true)
                            Text(
                                text = "Falando",
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaPresenceGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (canModerateTarget) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Gerenciar participante",
                    tint = CinemaTextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun RoleBadgeChip(role: ParticipantRole) {
    val isHost = role == ParticipantRole.HOST
    val bgColor = when (role) {
        ParticipantRole.HOST -> CinemaViolet.copy(alpha = 0.24f)
        ParticipantRole.ADMIN -> CinemaCoral.copy(alpha = 0.20f)
        ParticipantRole.GUEST -> CinemaPlumSurfaceHigh
    }
    val textColor = when (role) {
        ParticipantRole.HOST -> Color(0xFFE0CEFF)
        ParticipantRole.ADMIN -> CinemaCoral
        ParticipantRole.GUEST -> CinemaTextSecondary
    }
    val borderColor = when (role) {
        ParticipantRole.HOST -> CinemaViolet.copy(alpha = 0.60f)
        ParticipantRole.ADMIN -> CinemaCoral.copy(alpha = 0.45f)
        ParticipantRole.GUEST -> CinemaBorderSubtle
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isHost) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = CinemaAmber,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = if (isHost) "👑 Anfitrião" else role.displayBadge,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ParticipantModerationSheetContent(
    roomState: RoomState,
    participant: RoomParticipant,
    onUpdateOverrides: (ParticipantPermissionOverrides) -> Unit,
    onToggleAdmin: (makeAdmin: Boolean) -> Unit,
    onBan: () -> Unit
) {
    val canSpeak = roomState.canParticipantSpeak(participant)
    val canChat = roomState.canParticipantChat(participant)
    val canAddMedia = roomState.canParticipantAddMedia(participant)
    val canPause = roomState.canParticipantPauseVideo(participant)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatarCircle(
                name = participant.name,
                avatarColorHex = participant.avatarColor,
                photoBase64 = participant.photoBase64,
                size = 48.dp,
                borderWidth = 2.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = participant.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = CinemaTextPrimary
                )
                RoleBadgeChip(role = participant.role)
            }
        }

        HorizontalDivider(color = CinemaBorderMuted)

        Text(
            text = "Permissões individuais",
            style = MaterialTheme.typography.labelLarge,
            color = CinemaAmber
        )

        PermissionSwitchRow(
            icon = Icons.Filled.Mic,
            title = "Voz",
            subtitle = "Permitir usar Segurar para falar",
            checked = canSpeak,
            enabled = true,
            onCheckedChange = { checked ->
                onUpdateOverrides(participant.permissions.copy(canSpeak = checked))
            },
            testTag = "sheet_perm_speak"
        )

        PermissionSwitchRow(
            icon = Icons.Filled.ChatBubbleOutline,
            title = "Conversa",
            subtitle = "Permitir enviar mensagens na sala",
            checked = canChat,
            enabled = true,
            onCheckedChange = { checked ->
                onUpdateOverrides(participant.permissions.copy(canChat = checked))
            },
            testTag = "sheet_perm_chat"
        )

        PermissionSwitchRow(
            icon = Icons.Filled.VideoLibrary,
            title = "Escolher vídeos",
            subtitle = "Permitir carregar vídeos e links",
            checked = canAddMedia,
            enabled = true,
            onCheckedChange = { checked ->
                onUpdateOverrides(participant.permissions.copy(canAddMedia = checked))
            },
            testTag = "sheet_perm_media"
        )

        PermissionSwitchRow(
            icon = Icons.Filled.PauseCircleOutline,
            title = "Pausar e controlar vídeo",
            subtitle = "Permitir pausar, retomar e avançar",
            checked = canPause,
            enabled = true,
            onCheckedChange = { checked ->
                onUpdateOverrides(participant.permissions.copy(canPauseVideo = checked))
            },
            testTag = "sheet_perm_pause"
        )

        HorizontalDivider(color = CinemaBorderMuted)

        if (roomState.isLocalUserHost && participant.role != ParticipantRole.HOST) {
            val isCurrentlyAdmin = participant.role == ParticipantRole.ADMIN
            CinemaSecondaryButton(
                text = if (isCurrentlyAdmin) "Remover co-anfitrião" else "Tornar co-anfitrião",
                onClick = { onToggleAdmin(!isCurrentlyAdmin) },
                leadingIcon = Icons.Filled.AdminPanelSettings,
                iconTint = CinemaViolet,
                borderColor = CinemaViolet.copy(alpha = 0.55f),
                height = 48.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_toggle_admin_button")
            )
        }

        Button(
            onClick = onBan,
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CinemaDanger,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sheet_ban_participant_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Block,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Remover da sala",
                fontWeight = FontWeight.Bold
            )
        }
    }
}
