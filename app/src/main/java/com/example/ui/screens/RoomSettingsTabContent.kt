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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.SyncWaveCoralBadge
import com.example.ui.components.SyncWaveSwitch
import com.example.ui.components.SyncWaveVioletBadge
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.Baloo2FontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SyncWaveColors

/**
 * Room Settings Screen matching HTML `#config` 1:1:
 * - Role card with violet gradient Host badge (.host-badge)
 * - "Permissões" section with 4 `.set-row` cards and custom green `.switch` toggles
 * - Room code `.field` with lock icon & copy link icon
 * - 2-column bottom action bar (Copiar link + Compartilhar convite)
 * - Preserves participant list & moderation bottom sheet
 */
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
    onBanParticipant: (participantId: String) -> Unit,
    onUnbanParticipant: (participantId: String) -> Unit,
    onSaveProfile: (username: String, bio: String, avatarColor: String, photoBase64: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedParticipantId by remember { mutableStateOf<String?>(null) }
    val selectedParticipant = remember(roomState.participants, selectedParticipantId) {
        roomState.participants.firstOrNull { it.id == selectedParticipantId }
    }

    val perms = roomState.permissions
    val canEdit = roomState.canLocalUserModerate

    val roleLabel = when {
        roomState.isLocalUserHost -> "Anfitrião"
        roomState.canLocalUserModerate -> "Co-anfitrião"
        else -> "Participante"
    }
    val roleDescription = when {
        roomState.isCoupleRoom -> "Sala privada exclusiva de vocês dois — ambos têm controle total da sessão."
        roomState.isLocalUserHost -> "Você gerencia as permissões e o acesso desta sala."
        roomState.canLocalUserModerate -> "Você ajuda o anfitrião a gerenciar as permissões e o acesso desta sala."
        else -> "As permissões desta sala são gerenciadas pelo anfitrião."
    }

    CinemaAmbientBackdrop(warmGlowAlpha = 0.14f, coolGlowAlpha = 0.15f, modifier = modifier) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Role Card (.card + .host-badge)
            item {
                CinemaSurfaceCard(
                    level = CinemaSurfaceLevel.Base,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Sua função na sala",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black
                            ),
                            color = SyncWaveColors.Ink2
                        )
                        Row(
                            modifier = Modifier
                                .shadow(
                                    elevation = 12.dp,
                                    shape = CircleShape,
                                    ambientColor = SyncWaveColors.VioletDeep.copy(alpha = 0.45f),
                                    spotColor = SyncWaveColors.VioletDeep.copy(alpha = 0.45f)
                                )
                                .clip(CircleShape)
                                .background(SyncWaveColors.GradHostBadge)
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = roleLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black
                                ),
                                color = Color.White
                            )
                        }
                        Text(
                            text = roleDescription,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                            color = SyncWaveColors.Ink3,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Section Title: Permissões
            item {
                Text(
                    text = "Permissões",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = Baloo2FontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = SyncWaveColors.Ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // 4 Permission .set-row cards
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSwitchCard(
                        title = "Todos podem pausar",
                        subtitle = "Quem estiver na sessão pode pausar o filme",
                        checked = perms.everyoneCanPause,
                        enabled = canEdit,
                        onCheckedChange = { onUpdateRoomPermissions(perms.copy(everyoneCanPause = it)) },
                        testTag = "perm_everyone_pause_switch"
                    )
                    SettingsSwitchCard(
                        title = "Todos podem escolher vídeos",
                        subtitle = "Permitir que todos adicionem vídeos à fila",
                        checked = perms.everyoneCanAddMedia,
                        enabled = canEdit,
                        onCheckedChange = { onUpdateRoomPermissions(perms.copy(everyoneCanAddMedia = it)) },
                        testTag = "perm_everyone_media_switch"
                    )
                    SettingsSwitchCard(
                        title = "Conversa",
                        subtitle = "Mensagens da sessão ativadas",
                        checked = perms.everyoneCanChat,
                        enabled = canEdit,
                        onCheckedChange = { onUpdateRoomPermissions(perms.copy(everyoneCanChat = it)) },
                        testTag = "perm_everyone_chat_switch"
                    )
                    SettingsSwitchCard(
                        title = "Voz",
                        subtitle = "Chat de voz segurar-para-falar habilitado",
                        checked = perms.everyoneCanSpeak,
                        enabled = canEdit,
                        onCheckedChange = { onUpdateRoomPermissions(perms.copy(everyoneCanSpeak = it)) },
                        testTag = "perm_everyone_speak_switch"
                    )
                }
            }

            // Room Code Field mascarado por padrão (SW-••• •••) com botão de olho para revelar/ocultar
            item {
                var revealRoomCode by remember(roomState.roomCode) { mutableStateOf(false) }
                val formattedCode = if (roomState.roomCode.length == 6) {
                    "SW-${roomState.roomCode.substring(0, 3)} ${roomState.roomCode.substring(3)}"
                } else {
                    "SW-${roomState.roomCode}"
                }

                Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    if (roomState.isCoupleRoom) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(SyncWaveColors.Plum800)
                                .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(18.dp))
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = SyncWaveColors.Coral,
                                modifier = Modifier.size(21.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Acesso restrito",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = SyncWaveColors.Ink3
                                )
                                Text(
                                    text = "Sala exclusiva do casal (máx. 2 pessoas)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SyncWaveColors.Ink
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(SyncWaveColors.Plum800)
                                .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(18.dp))
                                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
                                .testTag("settings_copy_code_field"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = SyncWaveColors.VioletSoft,
                                modifier = Modifier.size(21.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Código da sala",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = SyncWaveColors.Ink3
                                )
                                Text(
                                    text = if (revealRoomCode) formattedCode else "SW-••• •••",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        letterSpacing = 1.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = SyncWaveColors.Ink
                                )
                            }
                            IconButton(
                                onClick = { revealRoomCode = !revealRoomCode },
                                modifier = Modifier.testTag("settings_toggle_code_visibility")
                            ) {
                                Icon(
                                    imageVector = if (revealRoomCode) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (revealRoomCode) "Ocultar código" else "Revelar código",
                                    tint = SyncWaveColors.VioletSoft,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = onCopyCode) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copiar código",
                                    tint = SyncWaveColors.VioletSoft,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            CinemaSecondaryButton(
                                text = "Copiar link",
                                onClick = onCopyCode,
                                leadingIcon = Icons.Filled.Link,
                                height = 48.dp,
                                modifier = Modifier.weight(1f)
                            )
                            CinemaPrimaryGradientButton(
                                text = "Compartilhar",
                                onClick = onShareInvite,
                                leadingIcon = Icons.Filled.Share,
                                height = 48.dp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Participants Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Na sala agora",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = Baloo2FontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = SyncWaveColors.Ink
                        )
                        if (roomState.canLocalUserModerate) {
                            Text(
                                text = "Toque em alguém para ajustar permissões ou cargo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SyncWaveColors.Ink3
                            )
                        }
                    }
                    CinemaPresenceChip(
                        text = if (roomState.participants.size == 1) "1 na sala" else "${roomState.participants.size} juntos"
                    )
                }
            }

            items(roomState.participants, key = { it.id }) { participant ->
                val canModerateTarget = roomState.canLocalUserModerateTarget(participant)
                ParticipantRowCard(
                    participant = participant,
                    canModerateTarget = canModerateTarget,
                    onClick = { selectedParticipantId = participant.id }
                )
            }

            // Banned users list (if host/admin)
            if (roomState.canLocalUserModerate && roomState.bannedUserIds.isNotEmpty()) {
                item {
                    Text(
                        text = "Removidos da sala",
                        style = MaterialTheme.typography.titleMedium,
                        color = SyncWaveColors.DangerSoft,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(roomState.bannedUserIds.toList(), key = { "ban_$it" }) { bannedId ->
                    CinemaSurfaceCard(
                        level = CinemaSurfaceLevel.Base,
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Usuário ${bannedId.take(8)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SyncWaveColors.Ink2
                            )
                            TextButton(onClick = { onUnbanParticipant(bannedId) }) {
                                Icon(
                                    imageVector = Icons.Filled.Restore,
                                    contentDescription = null,
                                    tint = SyncWaveColors.Green,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Permitir volta", color = SyncWaveColors.Green, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }

    // Participant Moderation Bottom Sheet
    if (selectedParticipant != null && roomState.canLocalUserModerateTarget(selectedParticipant)) {
        ModalBottomSheet(
            onDismissRequest = { selectedParticipantId = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SyncWaveColors.Plum850,
            contentColor = SyncWaveColors.Ink
        ) {
            ParticipantModerationSheetContent(
                roomState = roomState,
                participant = selectedParticipant,
                onUpdateOverrides = { overrides ->
                    onUpdateParticipantOverrides(selectedParticipant.id, overrides)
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
private fun SettingsSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SyncWaveColors.Plum800)
            .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(20.dp))
            .padding(horizontal = 15.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold),
                color = SyncWaveColors.Ink
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = SyncWaveColors.Ink3
            )
        }
        SyncWaveSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(testTag)
        )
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
                tint = if (checked) SyncWaveColors.Green else SyncWaveColors.Ink3,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SyncWaveColors.Ink
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = SyncWaveColors.Ink3
                )
            }
        }
        SyncWaveSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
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
        level = CinemaSurfaceLevel.Base,
        cornerRadius = 22.dp,
        borderColor = if (participant.isSpeaking) SyncWaveColors.Amber else SyncWaveColors.Line,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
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
                borderColorOverride = if (participant.isSpeaking) SyncWaveColors.Amber else SyncWaveColors.Line,
                showOnlineDot = true
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (participant.isLocalUser) "${participant.name} (Você)" else participant.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = SyncWaveColors.Ink,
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
                            PulsingSpeakingDot(isSpeaking = true, dotColor = SyncWaveColors.Amber)
                            Text(
                                text = "Falando",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = SyncWaveColors.Amber
                            )
                        }
                    }
                }
            }

            if (canModerateTarget) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Gerenciar participante",
                    tint = SyncWaveColors.Ink3,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun RoleBadgeChip(role: ParticipantRole) {
    when (role) {
        ParticipantRole.HOST -> SyncWaveCoralBadge(text = "Anfitrião")
        ParticipantRole.ADMIN -> SyncWaveVioletBadge(text = "Co-anfitrião")
        ParticipantRole.GUEST -> SyncWaveVioletBadge(text = "Na sala")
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
                    color = SyncWaveColors.Ink
                )
                RoleBadgeChip(role = participant.role)
            }
        }

        HorizontalDivider(color = SyncWaveColors.Line)

        Text(
            text = "Permissões individuais",
            style = MaterialTheme.typography.labelLarge,
            color = SyncWaveColors.Amber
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

        HorizontalDivider(color = SyncWaveColors.Line)

        if (roomState.isLocalUserHost && participant.role != ParticipantRole.HOST) {
            val isCurrentlyAdmin = participant.role == ParticipantRole.ADMIN
            CinemaSecondaryButton(
                text = if (isCurrentlyAdmin) "Remover co-anfitrião" else "Tornar co-anfitrião",
                onClick = { onToggleAdmin(!isCurrentlyAdmin) },
                leadingIcon = Icons.Filled.AdminPanelSettings,
                iconTint = SyncWaveColors.VioletSoft,
                borderColor = SyncWaveColors.Violet,
                height = 48.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_toggle_admin_button")
            )
        }

        Button(
            onClick = onBan,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = SyncWaveColors.Danger,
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
                fontWeight = FontWeight.Black
            )
        }
    }
}
