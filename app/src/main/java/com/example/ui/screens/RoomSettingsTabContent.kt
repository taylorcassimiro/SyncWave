package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import com.example.data.ParticipantPermissionOverrides
import com.example.data.ParticipantRole
import com.example.data.RoomParticipant
import com.example.data.RoomPermissions
import com.example.data.RoomState
import com.example.ui.components.PulsingSpeakingDot
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SignalEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomSettingsTabContent(
    roomState: RoomState,
    onCopyCode: () -> Unit,
    onShareInvite: () -> Unit,
    onUpdateRoomPermissions: (RoomPermissions) -> Unit,
    onUpdateParticipantOverrides: (participantId: String, overrides: ParticipantPermissionOverrides) -> Unit,
    onSetParticipantAdmin: (participantId: String, makeAdmin: Boolean) -> Unit,
    onBanParticipant: (String) -> Unit,
    onUnbanParticipant: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedParticipantId by remember { mutableStateOf<String?>(null) }
    val selectedParticipant = remember(selectedParticipantId, roomState.participants) {
        selectedParticipantId?.let { id -> roomState.participants.firstOrNull { it.id == id } }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Room Identity, 6-Digit Code & Share Link Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, AcousticCyan.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = roomState.displayRoomName,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (roomState.isPublic) Icons.Filled.Public else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (roomState.isPublic) SignalEmerald else AcousticCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (roomState.isPublic) "Sala Pública" else "Sala Privada",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (roomState.isPublic) SignalEmerald else AcousticCyan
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
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianBackground.copy(alpha = 0.72f))
                            .border(1.dp, ObsidianOutline.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "CÓDIGO DA SALA",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = roomState.roomCode.chunked(3).joinToString(" "),
                                style = MaterialTheme.typography.headlineMedium,
                                color = AcousticCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onCopyCode,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("copy_room_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copiar")
                        }
                    }

                    Button(
                        onClick = onShareInvite,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AcousticCyan,
                            contentColor = ObsidianBackground
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("share_invite_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Compartilhar Link da Sala",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // General Room Permissions Card (4 Granular Switches)
        item {
            val perms = roomState.permissions
            val canEdit = roomState.canLocalUserModerate

            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Permissões gerais da sala",
                            tint = AcousticCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Permissões Gerais da Sala",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (canEdit) {
                                    "Ajuste o que todos os convidados podem fazer na sala."
                                } else {
                                    "Definido pelo anfitrião e administradores."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))

                    PermissionSwitchRow(
                        icon = Icons.Filled.PauseCircleOutline,
                        title = "Todos podem pausar o vídeo",
                        subtitle = "Pausar, continuar e avançar o tempo",
                        checked = perms.everyoneCanPause,
                        enabled = canEdit,
                        onCheckedChange = { onUpdateRoomPermissions(perms.copy(everyoneCanPause = it)) },
                        testTag = "perm_everyone_pause_switch"
                    )

                    PermissionSwitchRow(
                        icon = Icons.Filled.VideoLibrary,
                        title = "Todos podem colocar vídeos/mídias",
                        subtitle = "Carregar arquivos locais, links ou vídeos da web",
                        checked = perms.everyoneCanAddMedia,
                        enabled = canEdit,
                        onCheckedChange = { onUpdateRoomPermissions(perms.copy(everyoneCanAddMedia = it)) },
                        testTag = "perm_everyone_media_switch"
                    )

                    PermissionSwitchRow(
                        icon = Icons.Filled.ChatBubbleOutline,
                        title = "Todos podem digitar no chat",
                        subtitle = "Enviar mensagens na conversa da sala",
                        checked = perms.everyoneCanChat,
                        enabled = canEdit,
                        onCheckedChange = { onUpdateRoomPermissions(perms.copy(everyoneCanChat = it)) },
                        testTag = "perm_everyone_chat_switch"
                    )

                    PermissionSwitchRow(
                        icon = Icons.Filled.Mic,
                        title = "Todos podem falar no áudio",
                        subtitle = "Usar o botão Segurar para Falar",
                        checked = perms.everyoneCanSpeak,
                        enabled = canEdit,
                        onCheckedChange = { onUpdateRoomPermissions(perms.copy(everyoneCanSpeak = it)) },
                        testTag = "perm_everyone_speak_switch"
                    )
                }
            }
        }

        // Participants Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Participantes (${roomState.participants.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                if (roomState.canLocalUserModerate) {
                    Text(
                        text = "Toque em um participante para gerenciar permissões ou cargo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Participants List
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

        // Banned Users Section (Host & Admins when non-empty)
        if (roomState.canLocalUserModerate && roomState.bannedUsers.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Banidos da Sala (${roomState.bannedUsers.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = AlertCoral,
                    fontWeight = FontWeight.Bold
                )
            }
            items(roomState.bannedUsers, key = { it.id }) { banned ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AlertCoral.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = banned.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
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
                                tint = AcousticCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Desbanir", color = AcousticCyan)
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(84.dp))
        }
    }

    // Participant Moderation Bottom Sheet
    if (selectedParticipant != null && roomState.canLocalUserModerateTarget(selectedParticipant)) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedParticipantId = null },
            sheetState = sheetState,
            containerColor = ObsidianSurfaceVariant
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
                tint = if (checked) SignalEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBackground,
                checkedTrackColor = SignalEmerald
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
    val avatarColor = remember(participant.avatarColor) { parseAvatarColor(participant.avatarColor) }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (participant.isSpeaking) SignalEmerald else ObsidianOutline.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp)
            )
            .then(
                if (canModerateTarget) {
                    Modifier
                        .clickable(onClick = onClick)
                        .testTag("participant_card_${participant.id}")
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(avatarColor.copy(alpha = 0.2f))
                    .border(
                        width = if (participant.isSpeaking) 2.5.dp else 1.5.dp,
                        color = if (participant.isSpeaking) SignalEmerald else avatarColor,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = participant.name.take(1).uppercase().ifBlank { "?" },
                    style = MaterialTheme.typography.titleMedium,
                    color = avatarColor,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (participant.isLocalUser) "${participant.name} (Você)" else participant.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (participant.role == ParticipantRole.HOST) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Anfitrião",
                            tint = AcousticCyan,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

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
                                color = SignalEmerald,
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
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun RoleBadgeChip(role: ParticipantRole) {
    val accent = when (role) {
        ParticipantRole.HOST -> SignalEmerald
        ParticipantRole.ADMIN -> AcousticCyan
        ParticipantRole.GUEST -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = role.displayBadge,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.SemiBold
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
    val avatarColor = remember(participant.avatarColor) { parseAvatarColor(participant.avatarColor) }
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
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(avatarColor.copy(alpha = 0.22f))
                    .border(2.dp, avatarColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = participant.name.take(1).uppercase().ifBlank { "?" },
                    style = MaterialTheme.typography.titleLarge,
                    color = avatarColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = participant.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                RoleBadgeChip(role = participant.role)
            }
        }

        HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.5f))

        Text(
            text = "Permissões individuais",
            style = MaterialTheme.typography.labelLarge,
            color = AcousticCyan
        )

        PermissionSwitchRow(
            icon = Icons.Filled.Mic,
            title = "Falar no áudio",
            subtitle = "Permitir usar Segurar para Falar",
            checked = canSpeak,
            enabled = true,
            onCheckedChange = { checked ->
                onUpdateOverrides(participant.permissions.copy(canSpeak = checked))
            },
            testTag = "sheet_perm_speak"
        )

        PermissionSwitchRow(
            icon = Icons.Filled.ChatBubbleOutline,
            title = "Digitar no chat",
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
            title = "Colocar vídeos/mídias",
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
            title = "Pausar/controlar vídeo",
            subtitle = "Permitir pausar, retomar e avançar",
            checked = canPause,
            enabled = true,
            onCheckedChange = { checked ->
                onUpdateOverrides(participant.permissions.copy(canPauseVideo = checked))
            },
            testTag = "sheet_perm_pause"
        )

        HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.5f))

        // Only Host can promote/demote Admin
        if (roomState.isLocalUserHost && participant.role != ParticipantRole.HOST) {
            val isCurrentlyAdmin = participant.role == ParticipantRole.ADMIN
            OutlinedButton(
                onClick = { onToggleAdmin(!isCurrentlyAdmin) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sheet_toggle_admin_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = AcousticCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isCurrentlyAdmin) "Remover Admin" else "Tornar Admin",
                    color = AcousticCyan,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Button(
            onClick = onBan,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AlertCoral,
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
                text = "Banir da Sala",
                fontWeight = FontWeight.Bold
            )
        }
    }
}
