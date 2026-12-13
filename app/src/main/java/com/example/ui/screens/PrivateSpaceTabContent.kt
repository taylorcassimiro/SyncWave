package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PrivateChatMessage
import com.example.data.RoomParticipant
import com.example.data.RoomState
import com.example.data.SharedReactionEvent
import com.example.data.buildPrivateChatId
import com.example.media.ImageBase64Codec
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaPresenceChip
import com.example.ui.components.CinemaSurfaceCard
import com.example.ui.components.CinemaSurfaceLevel
import com.example.ui.components.CinemaSyncChip
import com.example.ui.components.RobotColorVariant
import com.example.ui.components.SyncWaveCoupleSofaIllustration
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.cinemaTextFieldColors
import com.example.ui.theme.CinemaBorderMuted
import com.example.ui.theme.CinemaBorderSubtle
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCoralAmberBrush
import com.example.ui.theme.CinemaCoralContainer
import com.example.ui.theme.CinemaPlumBase
import com.example.ui.theme.CinemaPlumSurface
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaPlumVoid
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
import com.example.ui.theme.CinemaViolet
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PrivateSpaceTabContent(
    roomState: RoomState,
    daysTogetherCount: Int,
    sharedReactions: List<SharedReactionEvent>,
    privateChatThreads: Map<String, List<PrivateChatMessage>>,
    unreadCountsByChatId: Map<String, Int>,
    activePartnerId: String?,
    draftMessage: String,
    onOpenChat: (partnerId: String) -> Unit,
    onCloseChat: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onSendImageMessage: (imageBase64: String) -> Unit,
    onSendSharedReaction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val otherParticipants = remember(roomState.participants, roomState.localUserId) {
        roomState.participants.filterNot { it.id == roomState.localUserId }
    }

    val activePartner = remember(activePartnerId, otherParticipants) {
        activePartnerId?.let { id -> otherParticipants.firstOrNull { it.id == id } }
    }

    if (activePartner != null) {
        val chatId = buildPrivateChatId(roomState.localUserId, activePartner.id)
        val messages = privateChatThreads[chatId].orEmpty()

        PrivateChatThreadView(
            localUserId = roomState.localUserId,
            partner = activePartner,
            messages = messages,
            draftMessage = draftMessage,
            onBack = onCloseChat,
            onDraftChange = onDraftChange,
            onSendMessage = onSendMessage,
            onSendImageMessage = onSendImageMessage,
            modifier = modifier
        )
    } else {
        PrivateSpaceOverviewView(
            roomState = roomState,
            daysTogetherCount = daysTogetherCount,
            sharedReactions = sharedReactions,
            otherParticipants = otherParticipants,
            privateChatThreads = privateChatThreads,
            unreadCountsByChatId = unreadCountsByChatId,
            onOpenChat = onOpenChat,
            onSendSharedReaction = onSendSharedReaction,
            modifier = modifier
        )
    }
}

@Composable
private fun PrivateSpaceOverviewView(
    roomState: RoomState,
    daysTogetherCount: Int,
    sharedReactions: List<SharedReactionEvent>,
    otherParticipants: List<RoomParticipant>,
    privateChatThreads: Map<String, List<PrivateChatMessage>>,
    unreadCountsByChatId: Map<String, Int>,
    onOpenChat: (String) -> Unit,
    onSendSharedReaction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val localColor = roomState.localParticipant?.avatarColor ?: RobotColorVariant.CORAL.hex
    val primaryPartner = otherParticipants.firstOrNull()
    val partnerColor = primaryPartner?.avatarColor ?: if (
        localColor.equals(RobotColorVariant.VIOLETA.hex, ignoreCase = true)
    ) {
        RobotColorVariant.CORAL.hex
    } else {
        RobotColorVariant.VIOLETA.hex
    }

    CinemaAmbientBackdrop(
        modifier = modifier.fillMaxSize(),
        warmGlowAlpha = 0.14f,
        coolGlowAlpha = 0.16f
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header ("Só vocês dois 🔒" / "espaço privado • sincronizado" / cyan "Sincronizado • agora")
            item {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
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
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Text(
                        text = "espaço privado • sincronizado",
                        style = MaterialTheme.typography.bodySmall,
                        color = CinemaTextSecondary
                    )
                    CinemaSyncChip(text = "Sincronizado • agora")
                }
            }

            // Warm Coral -> Amber milestone pill
            item {
                val daysLabel = if (daysTogetherCount == 1) {
                    "1 dia assistindo juntos ♡"
                } else {
                    "$daysTogetherCount dias assistindo juntos ♡"
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(CinemaCoralAmberBrush)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = daysLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Cozy couple sofa illustration card
            item {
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
                            leftColorHex = localColor,
                            rightColorHex = partnerColor,
                            height = 152.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (primaryPartner != null) {
                            "Você e ${primaryPartner.name} — juntos agora"
                        } else {
                            "Esperando seu par entrar na sala"
                        },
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
                        CinemaPresenceChip(
                            text = if (primaryPartner != null) "Presente • online" else "Você está online"
                        )
                    }
                }
            }

            // "Mensagens privadas" section header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChatBubble,
                        contentDescription = null,
                        tint = CinemaCoral,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Mensagens privadas",
                        style = MaterialTheme.typography.titleMedium,
                        color = CinemaTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (otherParticipants.isEmpty()) {
                item {
                    CinemaSurfaceCard(
                        level = CinemaSurfaceLevel.Base,
                        cornerRadius = 18.dp,
                        borderColor = CinemaCoral.copy(alpha = 0.35f),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Text(
                            text = "Ainda não há mensagens",
                            style = MaterialTheme.typography.titleSmall,
                            color = CinemaTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Quando seu par entrar na sala, toque no nome para trocar mensagens e fotos só entre vocês dois.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CinemaTextSecondary
                        )
                    }
                }
            } else {
                items(otherParticipants, key = { it.id }) { partner ->
                    val chatId = buildPrivateChatId(roomState.localUserId, partner.id)
                    val messages = privateChatThreads[chatId].orEmpty()
                    val lastMessage = messages.lastOrNull()
                    val unreadCount = unreadCountsByChatId[chatId] ?: 0

                    CinemaSurfaceCard(
                        level = if (unreadCount > 0) CinemaSurfaceLevel.Raised else CinemaSurfaceLevel.Base,
                        cornerRadius = 20.dp,
                        borderColor = if (unreadCount > 0) CinemaCoral.copy(alpha = 0.65f) else CinemaBorderSubtle,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        onClick = { onOpenChat(partner.id) },
                        modifier = Modifier.testTag("private_chat_partner_${partner.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            UserAvatarCircle(
                                name = partner.name,
                                avatarColorHex = partner.avatarColor,
                                photoBase64 = partner.photoBase64,
                                size = 48.dp
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = partner.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CinemaTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (lastMessage != null) {
                                        Text(
                                            text = formatMessageTime(lastMessage.timestamp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (unreadCount > 0) CinemaCoral else CinemaTextMuted
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val previewText = lastMessage?.let { msg ->
                                        val body = if (msg.type == PrivateChatMessage.TYPE_IMAGE) {
                                            "Foto compartilhada"
                                        } else {
                                            msg.text
                                        }
                                        if (msg.senderId == roomState.localUserId) "Você: $body" else body
                                    } ?: "Envie um coração ou foto para começar a conversa"

                                    Text(
                                        text = previewText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CinemaTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    if (unreadCount > 0) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(CinemaCoral),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (unreadCount > 9) "9+" else "$unreadCount",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // "Reações compartilhadas" interactive bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = CinemaViolet,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Reações compartilhadas",
                            style = MaterialTheme.typography.titleMedium,
                            color = CinemaTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    CinemaSurfaceCard(
                        level = CinemaSurfaceLevel.Base,
                        cornerRadius = 20.dp,
                        borderColor = CinemaViolet.copy(alpha = 0.42f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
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
                                        .size(46.dp)
                                        .clickable { onSendSharedReaction(emoji) }
                                        .testTag("shared_reaction_$emoji")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(text = emoji, fontSize = 20.sp)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (sharedReactions.isEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = CinemaViolet,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Nenhuma reação ainda — reajam juntos ao filme para aparecer aqui",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CinemaTextSecondary
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                sharedReactions.take(4).forEach { reaction ->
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

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PrivateChatThreadView(
    localUserId: String,
    partner: RoomParticipant,
    messages: List<PrivateChatMessage>,
    draftMessage: String,
    onBack: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onSendImageMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var isEncodingImage by remember { mutableStateOf(false) }
    var fullScreenImageBase64 by remember { mutableStateOf<String?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isEncodingImage = true
                val encoded = ImageBase64Codec.encodeChatImageToBase64(context, uri)
                isEncodingImage = false
                if (!encoded.isNullOrBlank()) {
                    onSendImageMessage(encoded)
                }
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Scaffold(
        containerColor = CinemaPlumBase,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CinemaPlumSurface)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("private_chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = CinemaTextPrimary
                        )
                    }

                    UserAvatarCircle(
                        name = partner.name,
                        avatarColorHex = partner.avatarColor,
                        photoBase64 = partner.photoBase64,
                        size = 40.dp
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = partner.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = CinemaTextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Só vocês dois • ${partner.role.displayBadge}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CinemaViolet
                        )
                    }
                }
                HorizontalDivider(color = CinemaBorderMuted)
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = CinemaBorderMuted)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CinemaPlumSurface)
                        .imePadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            imagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isEncodingImage,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("private_chat_pick_image_button")
                    ) {
                        if (isEncodingImage) {
                            CircularProgressIndicator(
                                color = CinemaViolet,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = "Enviar imagem",
                                tint = CinemaViolet
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draftMessage,
                        onValueChange = { onDraftChange(it.take(320)) },
                        singleLine = true,
                        placeholder = { Text("Mensagem para ${partner.name}...") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (draftMessage.isNotBlank()) onSendMessage()
                        }),
                        colors = cinemaTextFieldColors(focusColor = CinemaViolet),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("private_chat_input")
                    )

                    val canSend = draftMessage.isNotBlank()
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .then(
                                if (canSend) Modifier.background(CinemaCoralAmberBrush)
                                else Modifier.background(CinemaPlumSurfaceRaised)
                            )
                            .clickable(enabled = canSend, onClick = onSendMessage)
                            .testTag("private_chat_send_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar mensagem privada",
                            tint = if (canSend) Color.White else CinemaTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { scaffoldPadding ->
        CinemaAmbientBackdrop(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding),
            warmGlowAlpha = 0.10f,
            coolGlowAlpha = 0.15f
        ) {
            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nenhuma mensagem ainda. Diga oi ou envie uma foto para ${partner.name}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CinemaTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val isMine = msg.senderId == localUserId
                        val bubbleShape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isMine) 18.dp else 4.dp,
                            bottomEnd = if (isMine) 4.dp else 18.dp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                        ) {
                            Column(
                                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                                modifier = Modifier
                                    .widthIn(max = 290.dp)
                                    .clip(bubbleShape)
                                    .background(
                                        if (isMine) CinemaCoralContainer
                                        else CinemaPlumSurfaceRaised
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isMine) CinemaCoral.copy(alpha = 0.55f)
                                        else CinemaViolet.copy(alpha = 0.42f),
                                        shape = bubbleShape
                                    )
                                    .padding(
                                        horizontal = if (msg.type == PrivateChatMessage.TYPE_IMAGE) 6.dp else 13.dp,
                                        vertical = if (msg.type == PrivateChatMessage.TYPE_IMAGE) 6.dp else 9.dp
                                    )
                            ) {
                                if (msg.type == PrivateChatMessage.TYPE_IMAGE && msg.imageBase64.isNotBlank()) {
                                    val imageBitmap = remember(msg.imageBase64) {
                                        ImageBase64Codec.decodeBase64ToImageBitmap(msg.imageBase64)
                                    }
                                    if (imageBitmap != null) {
                                        Image(
                                            bitmap = imageBitmap,
                                            contentDescription = "Imagem enviada no chat privado",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .widthIn(min = 160.dp, max = 240.dp)
                                                .heightIn(min = 120.dp, max = 240.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { fullScreenImageBase64 = msg.imageBase64 }
                                                .testTag("private_chat_image_${msg.id}")
                                        )
                                    } else {
                                        Text(
                                            text = "Não foi possível carregar a imagem",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CinemaTextSecondary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CinemaTextPrimary
                                    )
                                }

                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = formatMessageTime(msg.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CinemaTextMuted,
                                    modifier = if (msg.type == PrivateChatMessage.TYPE_IMAGE) {
                                        Modifier.padding(horizontal = 6.dp)
                                    } else {
                                        Modifier
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val previewBase64 = fullScreenImageBase64
    if (!previewBase64.isNullOrBlank()) {
        val fullBitmap = remember(previewBase64) {
            ImageBase64Codec.decodeBase64ToImageBitmap(previewBase64)
        }
        Dialog(
            onDismissRequest = { fullScreenImageBase64 = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CinemaPlumVoid.copy(alpha = 0.96f))
                    .clickable { fullScreenImageBase64 = null },
                contentAlignment = Alignment.Center
            ) {
                if (fullBitmap != null) {
                    Image(
                        bitmap = fullBitmap,
                        contentDescription = "Visualização da imagem",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    )
                }
                IconButton(
                    onClick = { fullScreenImageBase64 = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(18.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(CinemaPlumSurfaceRaised.copy(alpha = 0.85f))
                        .testTag("close_fullscreen_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Fechar imagem",
                        tint = CinemaTextPrimary
                    )
                }
            }
        }
    }
}

private fun formatMessageTime(timestampMs: Long): String {
    val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    return formatter.format(Date(timestampMs))
}
