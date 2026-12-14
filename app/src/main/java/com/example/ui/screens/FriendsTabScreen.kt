package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.auth.UserProfile
import com.example.data.PublicUserProfile
import com.example.data.SocialRequest
import com.example.data.SocialSnapshot
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaPresenceChip
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.components.CinemaSecondaryButton
import com.example.ui.components.CinemaSurfaceCard
import com.example.ui.components.CinemaSurfaceLevel
import com.example.ui.components.StatPill
import com.example.ui.components.SyncWaveCoralBadge
import com.example.ui.components.SyncWaveRobotTransparentImage
import com.example.ui.components.SyncWaveRoomTopBar
import com.example.ui.components.SyncWaveVioletBadge
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.formatDurationHoursMinutes
import com.example.ui.components.formatLastSeenLabel
import com.example.ui.theme.Baloo2FontFamily
import com.example.ui.theme.SyncWaveColors

@Composable
fun FriendsTabScreen(
    currentUser: UserProfile,
    social: SocialSnapshot,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onSendFriendRequest: (PublicUserProfile) -> Unit,
    onRespondFriendRequest: (SocialRequest, Boolean) -> Unit,
    onSendDatingRequest: (PublicUserProfile) -> Unit,
    onRespondDatingRequest: (SocialRequest, Boolean) -> Unit,
    onInviteToRoom: () -> Unit = {},
    contentPadding: PaddingValues
) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<PublicUserProfile?>(null) }

    val byId = remember(social.directory) { social.directory.associateBy { it.uid } }
    val friends = remember(social.directory, social.friendIds) {
        social.directory.filter { it.uid in social.friendIds }
    }
    // Respeita a preferência de privacidade "Aparecer em Pessoas para conhecer"
    val discover = remember(social.directory, social.friendIds, query) {
        social.directory.filter { person ->
            person.uid !in social.friendIds &&
                person.discoverableInPeople &&
                (query.isBlank() || person.username.contains(query, true) || person.bio.contains(query, true))
        }
    }
    val filteredFriends = remember(friends, query) {
        friends.filter {
            query.isBlank() || it.username.contains(query, true) || it.bio.contains(query, true)
        }
    }
    val pendingInFriend = social.incomingFriendRequests.filter { it.status == "pending" }
    val pendingInDating = social.incomingDatingRequests.filter { it.status == "pending" }
    val totalPendingRequests = pendingInFriend.size + pendingInDating.size

    CinemaAmbientBackdrop(warmGlowAlpha = 0.14f, coolGlowAlpha = 0.15f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Amigos",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SyncWaveColors.Ink
                    )
                    Text(
                        text = "Encontre quem vai assistir com você",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SyncWaveColors.Ink2
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(SyncWaveColors.Plum800)
                        .border(1.5.dp, SyncWaveColors.Line, CircleShape)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = SyncWaveColors.Coral
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Atualizar",
                            tint = SyncWaveColors.Ink2,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Pill Search Bar (.search)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(SyncWaveColors.Plum800)
                    .border(1.5.dp, SyncWaveColors.Line, CircleShape)
                    .padding(horizontal = 18.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = SyncWaveColors.Ink3,
                    modifier = Modifier.size(20.dp)
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Pesquisar amigos novos ou que você já tem",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SyncWaveColors.Ink3,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = SyncWaveColors.Ink),
                        cursorBrush = SolidColor(SyncWaveColors.Coral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("friends_search_input")
                    )
                }
            }

            // Pedidos recebidos
            if (totalPendingRequests > 0) {
                SectionHeaderRow(
                    title = "Pedidos recebidos",
                    trailing = {
                        SyncWaveCoralBadge(
                            text = if (totalPendingRequests == 1) "1 novo" else "$totalPendingRequests novos"
                        )
                    }
                )

                pendingInDating.forEach { req ->
                    val sender = byId[req.fromId]
                    val senderOnline = sender?.isEffectivelyOnline == true
                    PersonRequestCard(
                        name = req.fromName,
                        subtitle = "quer namorar com você 💜",
                        avatarColorHex = sender?.avatarColor ?: "#FF7A59",
                        photoBase64 = sender?.photoBase64.orEmpty(),
                        isOnline = senderOnline,
                        onAccept = { onRespondDatingRequest(req, true) },
                        onDecline = { onRespondDatingRequest(req, false) }
                    )
                }

                pendingInFriend.forEach { req ->
                    val sender = byId[req.fromId]
                    val senderOnline = sender?.isEffectivelyOnline == true
                    val prefix = if (senderOnline) "online agora • " else ""
                    PersonRequestCard(
                        name = req.fromName,
                        subtitle = "${prefix}quer ser sua amiga(o)",
                        avatarColorHex = sender?.avatarColor ?: "#8FD8F2",
                        photoBase64 = sender?.photoBase64.orEmpty(),
                        isOnline = senderOnline,
                        onAccept = { onRespondFriendRequest(req, true) },
                        onDecline = { onRespondFriendRequest(req, false) }
                    )
                }
            }

            // Seus amigos
            SectionHeaderRow(
                title = "Seus amigos",
                trailing = { SyncWaveVioletBadge(text = "${friends.size}") }
            )

            if (filteredFriends.isEmpty()) {
                CinemaSurfaceCard(
                    level = CinemaSurfaceLevel.Base,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SyncWaveRobotTransparentImage(
                            avatarColorHex = currentUser.avatarColor,
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            text = if (friends.isEmpty()) {
                                "Sua lista de amigos ainda está vazia"
                            } else {
                                "Nenhum amigo encontrado para \"$query\""
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = SyncWaveColors.Ink,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (friends.isEmpty()) {
                                "Pesquise pelo nome ou adicione alguém em Pessoas para conhecer para assistir juntos."
                            } else {
                                "Tente pesquisar por outro nome ou limpe a busca."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SyncWaveColors.Ink3,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                filteredFriends.forEach { person ->
                    val isPartner = currentUser.partnerId == person.uid
                    val isOnline = person.isEffectivelyOnline
                    val presencePrefix = when {
                        isOnline -> "online"
                        person.showOnlineStatus && person.lastSeenMs > 0L -> formatLastSeenLabel(person.lastSeenMs)
                        else -> "offline"
                    }
                    val statusSuffix = when {
                        isPartner -> "namorando com você 💜"
                        person.isDating -> "namorando ${person.partnerName}"
                        else -> "solteiro(a)"
                    }
                    FriendPersonRowCard(
                        person = person,
                        subtitle = "$presencePrefix • $statusSuffix",
                        showOnlineDot = isOnline,
                        onClick = { selected = person },
                        trailing = {
                            if (isPartner) {
                                SyncWaveCoralBadge(
                                    text = "Par",
                                    leadingIcon = Icons.Filled.Favorite
                                )
                            } else {
                                MiniPillButton(
                                    text = "Ver perfil",
                                    style = MiniButtonStyle.GHOST,
                                    onClick = { selected = person }
                                )
                            }
                        }
                    )
                }
            }

            // Pessoas para conhecer (com explicação breve da descoberta)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SectionHeaderRow(title = "Pessoas para conhecer")
                Text(
                    text = "Quem ativou a descoberta nas configurações aparece aqui para você adicionar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SyncWaveColors.Ink3
                )
            }

            if (discover.isEmpty()) {
                CinemaSurfaceCard(
                    level = CinemaSurfaceLevel.Base,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(
                        text = if (query.isBlank()) {
                            "Nenhuma pessoa nova disponível para descoberta agora. Toque em atualizar ou compartilhe o app com quem você quer assistir!"
                        } else {
                            "Nenhuma pessoa encontrada para \"$query\"."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SyncWaveColors.Ink3,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                discover.take(25).forEach { person ->
                    val friendPending = social.outgoingFriendRequests.any {
                        it.toId == person.uid && it.status == "pending"
                    }
                    val isOnline = person.isEffectivelyOnline
                    FriendPersonRowCard(
                        person = person,
                        subtitle = person.bio.ifBlank {
                            if (person.isDating) "namorando ${person.partnerName}" else "solteiro(a) no SyncWave"
                        },
                        showOnlineDot = isOnline,
                        onClick = { selected = person },
                        trailing = {
                            if (friendPending) {
                                SyncWaveVioletBadge(text = "Pendente")
                            } else {
                                MiniPillButton(
                                    text = "Adicionar",
                                    icon = Icons.Filled.Add,
                                    style = MiniButtonStyle.CTA,
                                    onClick = { onSendFriendRequest(person) }
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    selected?.let { person ->
        FriendProfileDatingDialog(
            person = person,
            currentUser = currentUser,
            social = social,
            onDismiss = { selected = null },
            onInviteToRoom = {
                selected = null
                onInviteToRoom()
            },
            onSendFriendRequest = {
                onSendFriendRequest(person)
                selected = null
            },
            onSendDatingRequest = {
                onSendDatingRequest(person)
                selected = null
            }
        )
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = Baloo2FontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = SyncWaveColors.Ink
        )
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
private fun PersonRequestCard(
    name: String,
    subtitle: String,
    avatarColorHex: String,
    photoBase64: String,
    isOnline: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(SyncWaveColors.Plum800)
            .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(22.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        UserAvatarCircle(
            name = name,
            avatarColorHex = avatarColorHex,
            photoBase64 = photoBase64,
            size = 42.dp,
            borderColorOverride = SyncWaveColors.Line,
            showOnlineDot = isOnline
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold),
                color = SyncWaveColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = SyncWaveColors.Ink3,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        MiniPillButton(
            text = "Aceitar",
            icon = Icons.Filled.Check,
            style = MiniButtonStyle.CTA,
            onClick = onAccept
        )
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(SyncWaveColors.Plum700)
                .clickable(onClick = onDecline),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Recusar",
                tint = SyncWaveColors.Ink2,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun FriendPersonRowCard(
    person: PublicUserProfile,
    subtitle: String,
    showOnlineDot: Boolean,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(SyncWaveColors.Plum800)
            .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 11.dp)
            .testTag("friend_card_${person.uid}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        UserAvatarCircle(
            name = person.username,
            avatarColorHex = person.avatarColor,
            photoBase64 = person.photoBase64,
            size = 42.dp,
            borderColorOverride = SyncWaveColors.Line,
            showOnlineDot = showOnlineDot
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = person.username,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold),
                color = SyncWaveColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = SyncWaveColors.Ink3,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailing()
    }
}

private enum class MiniButtonStyle { CTA, GHOST }

@Composable
private fun MiniPillButton(
    text: String,
    style: MiniButtonStyle,
    onClick: () -> Unit,
    icon: ImageVector? = null
) {
    Row(
        modifier = Modifier
            .height(38.dp)
            .then(
                if (style == MiniButtonStyle.CTA) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = SyncWaveColors.Coral.copy(alpha = 0.35f),
                        spotColor = SyncWaveColors.Coral.copy(alpha = 0.35f)
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .then(
                if (style == MiniButtonStyle.CTA) {
                    Modifier.background(SyncWaveColors.GradCta)
                } else {
                    Modifier.border(1.6.dp, SyncWaveColors.Violet, CircleShape)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (style == MiniButtonStyle.CTA) Color.White else SyncWaveColors.VioletSoft,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Black
            ),
            color = if (style == MiniButtonStyle.CTA) Color.White else SyncWaveColors.VioletSoft
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FriendProfileDatingDialog(
    person: PublicUserProfile,
    currentUser: UserProfile,
    social: SocialSnapshot,
    onDismiss: () -> Unit,
    onInviteToRoom: () -> Unit,
    onSendFriendRequest: () -> Unit,
    onSendDatingRequest: () -> Unit
) {
    val isFriend = person.uid in social.friendIds
    val isPartner = currentUser.partnerId == person.uid
    val isOnline = person.isEffectivelyOnline
    val datingPending = social.outgoingDatingRequests.any {
        it.toId == person.uid && it.status == "pending"
    }
    val friendPending = social.outgoingFriendRequests.any {
        it.toId == person.uid && it.status == "pending"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CinemaAmbientBackdrop(warmGlowAlpha = 0.16f, coolGlowAlpha = 0.16f) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SyncWaveRoomTopBar(
                    title = "Perfil",
                    onBackClick = onDismiss
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UserAvatarCircle(
                        name = person.username,
                        avatarColorHex = person.avatarColor,
                        photoBase64 = person.photoBase64,
                        size = 76.dp,
                        borderWidth = 3.dp,
                        borderColorOverride = if (isOnline) SyncWaveColors.Green else SyncWaveColors.Line,
                        showOnlineDot = isOnline
                    )
                    Text(
                        text = person.username,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = Baloo2FontFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = SyncWaveColors.Ink
                    )

                    // Presença online REAL (verde somente quando conectado e visível)
                    if (isOnline) {
                        CinemaPresenceChip(text = "Presente • online")
                    } else {
                        val offlineText = if (person.showOnlineStatus && person.lastSeenMs > 0L) {
                            formatLastSeenLabel(person.lastSeenMs)
                        } else {
                            "Offline"
                        }
                        SyncWaveVioletBadge(text = offlineText)
                    }

                    if (person.bio.isNotBlank()) {
                        Text(
                            text = person.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SyncWaveColors.Ink2,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 300.dp)
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isPartner) {
                            SyncWaveCoralBadge(
                                text = "Namorando com você",
                                leadingIcon = Icons.Filled.Favorite
                            )
                        } else if (person.isDating) {
                            SyncWaveCoralBadge(text = "Namorando ${person.partnerName}")
                        } else {
                            SyncWaveVioletBadge(text = "Solteiro(a)")
                        }
                        SyncWaveVioletBadge(text = "${formatDurationHoursMinutes(person.totalRoomSeconds)} em salas")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    StatPill(
                        label = "tempo total em salas",
                        value = formatDurationHoursMinutes(person.totalRoomSeconds),
                        modifier = Modifier.weight(1f)
                    )
                    StatPill(
                        label = "sessão mais longa",
                        value = formatDurationHoursMinutes(person.longestSessionSeconds),
                        modifier = Modifier.weight(1f)
                    )
                }

                CinemaSecondaryButton(
                    text = "Convidar para uma sala",
                    onClick = onInviteToRoom,
                    leadingIcon = Icons.Filled.PlayArrow,
                    modifier = Modifier.fillMaxWidth()
                )

                // Card contextual de vínculo / pedido de namoro
                when {
                    isPartner -> {
                        CinemaSurfaceCard(
                            level = CinemaSurfaceLevel.WarmHighlight,
                            cornerRadius = 24.dp,
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SyncWaveRobotTransparentImage(
                                    avatarColorHex = person.avatarColor,
                                    isSpeaking = true,
                                    modifier = Modifier.size(62.dp)
                                )
                                Text(
                                    text = "Vocês dois estão namorando 💜",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = SyncWaveColors.Ink,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "O tempo juntos dentro de salas continua contando automaticamente em Só vocês dois.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SyncWaveColors.Ink2,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    !isFriend -> {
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
                                    text = if (friendPending) "Pedido de amizade enviado" else "Adicione para se conectar",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SyncWaveColors.Ink
                                )
                                if (!friendPending) {
                                    CinemaPrimaryGradientButton(
                                        text = "Adicionar amigo",
                                        onClick = onSendFriendRequest,
                                        leadingIcon = Icons.Filled.Add,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Text(
                                    text = "Para pedir em namoro, primeiro adicione como amigo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SyncWaveColors.Ink3,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    !currentUser.isDating && !person.isDating -> {
                        CinemaSurfaceCard(
                            level = CinemaSurfaceLevel.WarmHighlight,
                            cornerRadius = 24.dp,
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SyncWaveRobotTransparentImage(
                                    avatarColorHex = person.avatarColor,
                                    isSpeaking = true,
                                    modifier = Modifier.size(62.dp)
                                )
                                Text(
                                    text = "Vocês já são amigos 💜",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = Baloo2FontFamily,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = SyncWaveColors.Ink,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = buildAnnotatedString {
                                        append("Se aceitar, o status dos dois muda para ")
                                        withStyle(SpanStyle(color = SyncWaveColors.Amber, fontWeight = FontWeight.Black)) {
                                            append("Namorando")
                                        }
                                        append(" e o tempo juntos começa a contar.")
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    color = SyncWaveColors.Ink2,
                                    textAlign = TextAlign.Center
                                )
                                if (datingPending) {
                                    SyncWaveCoralBadge(
                                        text = "Pedido de namoro enviado",
                                        leadingIcon = Icons.Filled.Favorite
                                    )
                                } else {
                                    CinemaPrimaryGradientButton(
                                        text = "Pedir em namoro",
                                        onClick = onSendDatingRequest,
                                        leadingIcon = Icons.Filled.Favorite,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        // Feedback contextual apenas quando um dos dois já está namorando
                        Text(
                            text = if (person.isDating) {
                                "${person.username} já está namorando no momento."
                            } else {
                                "Você já está namorando ${currentUser.partnerName}."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SyncWaveColors.Ink3,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
