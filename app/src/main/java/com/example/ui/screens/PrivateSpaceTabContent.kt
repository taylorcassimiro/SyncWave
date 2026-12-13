package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PrivateChatMessage
import com.example.data.RoomParticipant
import com.example.data.RoomState
import com.example.data.buildPrivateChatId
import com.example.media.ImageBase64Codec
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SignalEmerald
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Private 1-on-1 Direct Message chat tab between participants currently in the room,
 * with full text & compressed image sharing and clean keyboard IME pinning.
 */
@Composable
fun PrivateSpaceTabContent(
    roomState: RoomState,
    privateChatThreads: Map<String, List<PrivateChatMessage>>,
    unreadCountsByChatId: Map<String, Int>,
    activePartnerId: String?,
    draftMessage: String,
    onOpenChat: (partnerId: String) -> Unit,
    onCloseChat: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onSendImageMessage: (imageBase64: String) -> Unit,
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
        PrivateChatListView(
            localUserId = roomState.localUserId,
            otherParticipants = otherParticipants,
            privateChatThreads = privateChatThreads,
            unreadCountsByChatId = unreadCountsByChatId,
            onOpenChat = onOpenChat,
            modifier = modifier
        )
    }
}

@Composable
private fun PrivateChatListView(
    localUserId: String,
    otherParticipants: List<RoomParticipant>,
    privateChatThreads: Map<String, List<PrivateChatMessage>>,
    unreadCountsByChatId: Map<String, Int>,
    onOpenChat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Chat Privado",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Escolha alguém da sala para conversar ou enviar fotos em privado.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (otherParticipants.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianOutline.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forum,
                            contentDescription = null,
                            tint = AcousticCyan,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Nenhum outro participante na sala",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Compartilhe o link ou código da sala para iniciar conversas privadas com seus amigos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(otherParticipants, key = { it.id }) { partner ->
                val chatId = buildPrivateChatId(localUserId, partner.id)
                val messages = privateChatThreads[chatId].orEmpty()
                val lastMessage = messages.lastOrNull()
                val unreadCount = unreadCountsByChatId[chatId] ?: 0

                Card(
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (unreadCount > 0) AcousticCyan.copy(alpha = 0.65f)
                            else ObsidianOutline.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { onOpenChat(partner.id) }
                        .testTag("private_chat_partner_${partner.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        UserAvatarCircle(
                            name = partner.name,
                            avatarColorHex = partner.avatarColor,
                            photoBase64 = partner.photoBase64,
                            size = 44.dp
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
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (lastMessage != null) {
                                    Text(
                                        text = formatMessageTime(lastMessage.timestamp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (unreadCount > 0) AcousticCyan else MaterialTheme.colorScheme.onSurfaceVariant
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
                                        "Foto"
                                    } else {
                                        msg.text
                                    }
                                    if (msg.senderId == localUserId) "Você: $body" else body
                                } ?: "${partner.role.displayBadge} • Toque para conversar"

                                Text(
                                    text = previewText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                            .background(SignalEmerald),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (unreadCount > 9) "9+" else "$unreadCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ObsidianBackground,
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

        item {
            Spacer(modifier = Modifier.height(84.dp))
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
    val partnerColor = remember(partner.avatarColor) { parseAvatarColor(partner.avatarColor) }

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
        containerColor = ObsidianBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianSurface)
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
                            contentDescription = "Voltar para lista de conversas",
                            tint = Color.White
                        )
                    }

                    UserAvatarCircle(
                        name = partner.name,
                        avatarColorHex = partner.avatarColor,
                        photoBase64 = partner.photoBase64,
                        size = 38.dp
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = partner.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Conversa privada • ${partner.role.displayBadge}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.5f))
            }
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianOutline.copy(alpha = 0.4f))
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
                            color = AcousticCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = "Enviar imagem",
                            tint = AcousticCyan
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
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AcousticCyan,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedContainerColor = ObsidianBackground,
                        unfocusedContainerColor = ObsidianBackground
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("private_chat_input")
                )

                FilledIconButton(
                    onClick = onSendMessage,
                    enabled = draftMessage.isNotBlank(),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = AcousticCyan,
                        contentColor = ObsidianBackground,
                        disabledContainerColor = ObsidianSurfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("private_chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Enviar mensagem privada"
                    )
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { scaffoldPadding ->
        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(scaffoldPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Nenhuma mensagem ainda. Diga olá ou envie uma imagem para ${partner.name}!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(scaffoldPadding),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == localUserId
                    val bubbleShape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isMine) 16.dp else 4.dp,
                        bottomEnd = if (isMine) 4.dp else 16.dp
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
                                    if (isMine) AcousticCyan.copy(alpha = 0.20f)
                                    else ObsidianSurfaceVariant
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isMine) AcousticCyan.copy(alpha = 0.52f)
                                    else partnerColor.copy(alpha = 0.35f),
                                    shape = bubbleShape
                                )
                                .padding(
                                    horizontal = if (msg.type == PrivateChatMessage.TYPE_IMAGE) 6.dp else 12.dp,
                                    vertical = if (msg.type == PrivateChatMessage.TYPE_IMAGE) 6.dp else 8.dp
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
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { fullScreenImageBase64 = msg.imageBase64 }
                                            .testTag("private_chat_image_${msg.id}")
                                    )
                                } else {
                                    Text(
                                        text = "Não foi possível carregar a imagem",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )
                            }

                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = formatMessageTime(msg.timestamp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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

    // Full-screen clickable image viewer dialog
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
                    .background(Color.Black.copy(alpha = 0.94f))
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
                        .background(Color.Black.copy(alpha = 0.65f))
                        .testTag("close_fullscreen_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Fechar imagem",
                        tint = Color.White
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
