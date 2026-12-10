package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ParticipantRole
import com.example.data.RoomParticipant
import com.example.data.RoomState
import com.example.ui.components.PulsingSpeakingDot
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SignalEmerald

@Composable
fun RoomSettingsTabContent(
    roomState: RoomState,
    onCopyCode: () -> Unit,
    onShareInvite: () -> Unit,
    onAllowGuestControlChanged: (Boolean) -> Unit,
    onAddGuestParticipant: (String) -> Unit,
    onBanParticipant: (String) -> Unit,
    onUnbanParticipant: (String) -> Unit,
    onToggleParticipantSpeaking: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showInviteDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Room Code & Invite Card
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
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily
                                ),
                                color = AcousticCyan
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (roomState.isLocalUserHost) SignalEmerald.copy(alpha = 0.16f)
                                    else AcousticCyan.copy(alpha = 0.16f)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (roomState.isLocalUserHost) "Você é o Dono" else "Convidado",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (roomState.isLocalUserHost) SignalEmerald else AcousticCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCopyCode,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_room_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copiar")
                        }

                        Button(
                            onClick = onShareInvite,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AcousticCyan,
                                contentColor = ObsidianBackground
                            ),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("share_invite_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compartilhar Convite", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Owner-Only Permissions Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Permissões do dono",
                            tint = AcousticCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Configurações da Sala (Exclusivo do Dono)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Permitir que convidados pausem ou troquem a mídia",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (roomState.allowGuestMediaControl) {
                                    "Ativado: qualquer participante pode pausar, buscar tempo ou carregar novo vídeo/link."
                                } else {
                                    "Desativado: controles de mídia bloqueados para convidados."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Switch(
                            checked = roomState.allowGuestMediaControl,
                            onCheckedChange = onAllowGuestControlChanged,
                            enabled = roomState.isLocalUserHost,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBackground,
                                checkedTrackColor = SignalEmerald
                            ),
                            modifier = Modifier.testTag("allow_guests_control_switch")
                        )
                    }
                }
            }
        }

        // Participants Header + Add/Invite button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Participantes (${roomState.participants.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FilledTonalButton(
                    onClick = { showInviteDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("add_invite_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Adicionar / Convidar")
                }
            }
        }

        // Participants List
        items(roomState.participants, key = { it.id }) { participant ->
            ParticipantRowCard(
                participant = participant,
                canBan = roomState.isLocalUserHost && participant.role != ParticipantRole.HOST,
                onToggleSpeakingTest = { onToggleParticipantSpeaking(participant.id) },
                onBan = { onBanParticipant(participant.id) }
            )
        }

        // Banned Users Section (Owner-only when non-empty)
        if (roomState.isLocalUserHost && roomState.bannedUsers.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Banidos da Sala (${roomState.bannedUsers.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = AlertCoral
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
                        Column {
                            Text(
                                text = banned.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "ID: ${banned.id}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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

        // Sync Activity Feed
        if (roomState.syncEvents.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianOutline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Eventos de Sincronização (RoomSyncRepository)",
                            style = MaterialTheme.typography.labelMedium,
                            color = AcousticCyan
                        )
                        roomState.syncEvents.take(6).forEachIndexed { idx, event ->
                            if (idx > 0) {
                                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.35f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = event.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = event.timestampLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(84.dp))
        }
    }

    if (showInviteDialog) {
        AddOrInviteDialog(
            roomCode = roomState.roomCode,
            onDismiss = { showInviteDialog = false },
            onShareInvite = {
                showInviteDialog = false
                onShareInvite()
            },
            onAddLocalGuest = { guestName ->
                showInviteDialog = false
                onAddGuestParticipant(guestName)
            }
        )
    }
}

@Composable
private fun ParticipantRowCard(
    participant: RoomParticipant,
    canBan: Boolean,
    onToggleSpeakingTest: () -> Unit,
    onBan: () -> Unit
) {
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
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (participant.role == ParticipantRole.HOST) AcousticCyan.copy(alpha = 0.18f)
                        else ObsidianSurfaceVariant
                    )
                    .border(
                        width = if (participant.isSpeaking) 2.dp else 1.dp,
                        color = if (participant.isSpeaking) SignalEmerald else ObsidianOutline,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = participant.name.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (participant.role == ParticipantRole.HOST) AcousticCyan else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (participant.isLocalUser) "${participant.name} (Você)" else participant.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PulsingSpeakingDot(isSpeaking = participant.isSpeaking)
                    Text(
                        text = when {
                            participant.isSpeaking -> "Falando (PTT)"
                            participant.role == ParticipantRole.HOST -> "Anfitrião • ID ${participant.id.takeLast(4)}"
                            else -> "Convidado • ID ${participant.id.takeLast(4)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (participant.isSpeaking) SignalEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // For non-local participants, allow toggling PTT speaking state to preview Discord overlay locally
            if (!participant.isLocalUser) {
                IconButton(
                    onClick = onToggleSpeakingTest,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = "Alternar status de voz para teste",
                        tint = if (participant.isSpeaking) SignalEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (canBan) {
                IconButton(
                    onClick = onBan,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ban_participant_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Block,
                        contentDescription = "Banir da Sala",
                        tint = AlertCoral
                    )
                }
            }
        }
    }
}

@Composable
private fun AddOrInviteDialog(
    roomCode: String,
    onDismiss: () -> Unit,
    onShareInvite: () -> Unit,
    onAddLocalGuest: (String) -> Unit
) {
    var guestName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                text = "Adicionar / Convidar",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Compartilhe o código $roomCode com amigos ou adicione um convidado localmente para testar o overlay e o banimento.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = onShareInvite,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compartilhar Convite Externo")
                }

                HorizontalDivider(color = ObsidianOutline)

                OutlinedTextField(
                    value = guestName,
                    onValueChange = { guestName = it.take(24) },
                    label = { Text("Nome do convidado na sala") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_guest_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAddLocalGuest(guestName) },
                enabled = guestName.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_guest_button")
            ) {
                Text("Adicionar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        }
    )
}
