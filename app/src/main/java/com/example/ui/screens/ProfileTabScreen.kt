package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.auth.UserProfile
import com.example.data.PublicUserProfile
import com.example.media.ImageBase64Codec
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.components.CinemaSecondaryButton
import com.example.ui.components.CinemaSurfaceCard
import com.example.ui.components.CinemaSurfaceLevel
import com.example.ui.components.StatPill
import com.example.ui.components.SyncWaveCoralBadge
import com.example.ui.components.SyncWaveDangerButton
import com.example.ui.components.SyncWaveLabeledTextField
import com.example.ui.components.SyncWaveRoomTopBar
import com.example.ui.components.SyncWaveSwitch
import com.example.ui.components.SyncWaveVioletBadge
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.formatDurationHoursMinutes
import com.example.ui.theme.Baloo2FontFamily
import com.example.ui.theme.SyncWaveColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Perfil humano (sem customizador de robô):
 * - Engrenagem abre a tela real de Configurações (Privacidade, Ajuda/Tutorial, Conta)
 * - Botão Salvar só aparece quando há alterações reais
 * - Atalho rápido para a sala exclusiva do casal quando namorando
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileTabScreen(
    currentUser: UserProfile,
    partnerProfile: PublicUserProfile? = null,
    friendCount: Int = 0,
    onOpenFriends: () -> Unit = {},
    onOpenCoupleRoom: () -> Unit = {},
    isSaving: Boolean,
    onSaveProfile: (username: String, bio: String, avatarColor: String, photoBase64: String) -> Unit,
    onUpdatePrivacySettings: (showOnlineStatus: Boolean, discoverableInPeople: Boolean) -> Unit = { _, _ -> },
    onOpenTutorial: () -> Unit,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var showSettingsModal by remember { mutableStateOf(false) }

    var draftName by remember(currentUser.uid, currentUser.username) {
        mutableStateOf(currentUser.username)
    }
    var draftBio by remember(currentUser.uid, currentUser.bio) {
        mutableStateOf(currentUser.bio)
    }
    val draftColor = currentUser.avatarColor
    var draftPhotoBase64 by remember(currentUser.uid, currentUser.photoBase64) {
        mutableStateOf(currentUser.photoBase64)
    }
    var isProcessingPhoto by remember { mutableStateOf(false) }

    val hasChanges = draftName.trim() != currentUser.username ||
        draftBio.trim() != currentUser.bio ||
        draftPhotoBase64 != currentUser.photoBase64

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                val encoded = ImageBase64Codec.encodeProfilePhotoToBase64(context, uri)
                if (!encoded.isNullOrBlank()) {
                    draftPhotoBase64 = encoded
                }
                isProcessingPhoto = false
            }
        }
    }

    val sinceShortLabel = remember(currentUser.relationshipSinceMs) {
        if (currentUser.relationshipSinceMs > 0L) {
            SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
                .format(Date(currentUser.relationshipSinceMs))
        } else null
    }

    CinemaAmbientBackdrop(warmGlowAlpha = 0.14f, coolGlowAlpha = 0.16f, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(scrollState)
                .padding(contentPadding)
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Row: Seu perfil + Engrenagem (abre Configurações reais)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Seu perfil",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SyncWaveColors.Ink
                    )
                    Text(
                        text = "Suas informações, do seu jeito",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SyncWaveColors.Ink2
                    )
                }
                IconButton(
                    onClick = { showSettingsModal = true },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(SyncWaveColors.Plum800)
                        .border(1.5.dp, SyncWaveColors.Line, CircleShape)
                        .testTag("profile_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Configurações",
                        tint = SyncWaveColors.Ink2,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Human Profile Head
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    UserAvatarCircle(
                        name = draftName.ifBlank { currentUser.username },
                        avatarColorHex = draftColor,
                        photoBase64 = draftPhotoBase64,
                        size = 76.dp,
                        borderWidth = 3.dp,
                        borderColorOverride = if (currentUser.showOnlineStatus) SyncWaveColors.Green else SyncWaveColors.Line,
                        showOnlineDot = currentUser.showOnlineStatus
                    )
                    if (isProcessingPhoto) {
                        CircularProgressIndicator(
                            color = SyncWaveColors.Coral,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Text(
                    text = draftName.ifBlank { currentUser.username },
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = Baloo2FontFamily,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = SyncWaveColors.Ink
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (currentUser.isDating) {
                        SyncWaveCoralBadge(
                            text = "Namorando com ${currentUser.partnerName}",
                            leadingIcon = Icons.Filled.Favorite
                        )
                        if (sinceShortLabel != null) {
                            SyncWaveVioletBadge(text = "desde $sinceShortLabel")
                        }
                    } else {
                        SyncWaveVioletBadge(text = "Solteiro(a)")
                    }
                }
            }

            // Atalho rápido para falar / assistir com o par quando estiver namorando
            if (currentUser.isDating) {
                val partnerOnline = partnerProfile?.isEffectivelyOnline == true
                CinemaSurfaceCard(
                    level = CinemaSurfaceLevel.WarmHighlight,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    onClick = onOpenCoupleRoom
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        UserAvatarCircle(
                            name = currentUser.partnerName,
                            avatarColorHex = partnerProfile?.avatarColor ?: "#9B6BFF",
                            photoBase64 = partnerProfile?.photoBase64.orEmpty(),
                            size = 42.dp,
                            borderColorOverride = SyncWaveColors.Coral,
                            showOnlineDot = partnerOnline
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sala de vocês com ${currentUser.partnerName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = SyncWaveColors.Ink
                            )
                            Text(
                                text = if (partnerOnline) "Online agora • toque para entrar" else "Toque para abrir a sala do casal",
                                style = MaterialTheme.typography.labelSmall,
                                color = SyncWaveColors.Ink2
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Abrir sala do casal",
                            tint = SyncWaveColors.Coral,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Trocar foto
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CinemaSecondaryButton(
                    text = "Trocar foto",
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isProcessingPhoto,
                    leadingIcon = Icons.Filled.CameraAlt,
                    iconTint = SyncWaveColors.Amber,
                    height = 48.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_pick_photo_button")
                )
                if (draftPhotoBase64.isNotBlank()) {
                    IconButton(
                        onClick = { draftPhotoBase64 = "" },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(SyncWaveColors.Danger.copy(alpha = 0.10f))
                            .border(1.5.dp, SyncWaveColors.Danger.copy(alpha = 0.55f), CircleShape)
                            .testTag("profile_remove_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Remover foto",
                            tint = SyncWaveColors.DangerSoft,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Nome
            SyncWaveLabeledTextField(
                label = "Nome",
                value = draftName,
                onValueChange = { draftName = it.take(30) },
                placeholder = "Seu nome",
                leadingIcon = Icons.Filled.Person,
                modifier = Modifier.testTag("profile_username_input")
            )

            // Bio + contador
            SyncWaveLabeledTextField(
                label = "Bio",
                value = draftBio,
                onValueChange = { draftBio = it.take(180) },
                placeholder = "Conte um pouco sobre você e o que gosta de assistir",
                leadingIcon = Icons.Filled.Edit,
                singleLine = false,
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.testTag("profile_bio_input")
            )
            Text(
                text = "${draftBio.length}/180",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = SyncWaveColors.Ink3,
                modifier = Modifier.align(Alignment.End)
            )

            // Botão Salvar discretamente recolhido até existir edição real
            AnimatedVisibility(visible = hasChanges) {
                CinemaPrimaryGradientButton(
                    text = "Salvar alterações",
                    onClick = {
                        onSaveProfile(draftName, draftBio, draftColor, draftPhotoBase64)
                    },
                    enabled = !isSaving && !isProcessingPhoto && draftName.trim().length >= 2,
                    isLoading = isSaving,
                    height = 52.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_save_button")
                )
            }

            // 2x2 Real Stats Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                StatPill(
                    label = "amigos",
                    value = "$friendCount",
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenFriends)
                )
                StatPill(
                    label = "tempo juntos com seu par",
                    value = formatDurationHoursMinutes(currentUser.coupleTogetherSeconds),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                StatPill(
                    label = "tempo total em salas",
                    value = formatDurationHoursMinutes(currentUser.totalRoomSeconds),
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    label = "sessão mais longa",
                    value = formatDurationHoursMinutes(currentUser.longestSessionSeconds),
                    modifier = Modifier.weight(1f)
                )
            }

            SyncWaveDangerButton(
                text = "Sair da conta",
                onClick = onSignOut,
                leadingIcon = Icons.AutoMirrored.Filled.Logout,
                height = 50.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .testTag("profile_signout_button")
            )

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showSettingsModal) {
        ProfileSettingsDialog(
            currentUser = currentUser,
            onDismiss = { showSettingsModal = false },
            onToggleShowOnline = { enabled ->
                onUpdatePrivacySettings(enabled, currentUser.discoverableInPeople)
            },
            onToggleDiscoverable = { enabled ->
                onUpdatePrivacySettings(currentUser.showOnlineStatus, enabled)
            },
            onOpenTutorial = {
                showSettingsModal = false
                onOpenTutorial()
            },
            onSignOut = {
                showSettingsModal = false
                onSignOut()
            }
        )
    }
}

/**
 * Tela real de Configurações do Perfil (aberta pela engrenagem ⚙️):
 * - Privacidade: "Mostrar quando estou online" + "Aparecer em Pessoas para conhecer"
 * - Ajuda: "Como funciona / Tutorial"
 * - Conta: dados da conta + "Sair da conta"
 */
@Composable
private fun ProfileSettingsDialog(
    currentUser: UserProfile,
    onDismiss: () -> Unit,
    onToggleShowOnline: (Boolean) -> Unit,
    onToggleDiscoverable: (Boolean) -> Unit,
    onOpenTutorial: () -> Unit,
    onSignOut: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CinemaAmbientBackdrop(warmGlowAlpha = 0.14f, coolGlowAlpha = 0.15f) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SyncWaveRoomTopBar(
                    title = "Configurações",
                    onBackClick = onDismiss
                )

                Text(
                    text = "Privacidade",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = Baloo2FontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = SyncWaveColors.Ink
                )

                ProfilePrivacyRow(
                    title = "Mostrar quando estou online",
                    subtitle = "Quando desligado, outras pessoas veem você como offline",
                    checked = currentUser.showOnlineStatus,
                    onCheckedChange = onToggleShowOnline,
                    testTag = "privacy_show_online_switch"
                )

                ProfilePrivacyRow(
                    title = "Aparecer em Pessoas para conhecer",
                    subtitle = "Quando desligado, seu perfil fica oculto na lista de descoberta",
                    checked = currentUser.discoverableInPeople,
                    onCheckedChange = onToggleDiscoverable,
                    testTag = "privacy_discoverable_switch"
                )

                Text(
                    text = "Ajuda",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = Baloo2FontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = SyncWaveColors.Ink,
                    modifier = Modifier.padding(top = 4.dp)
                )

                CinemaSecondaryButton(
                    text = "Como funciona / Tutorial",
                    onClick = onOpenTutorial,
                    leadingIcon = Icons.AutoMirrored.Filled.HelpOutline,
                    iconTint = SyncWaveColors.Amber,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_open_tutorial_button")
                )

                Text(
                    text = "Conta",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = Baloo2FontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = SyncWaveColors.Ink,
                    modifier = Modifier.padding(top = 4.dp)
                )

                CinemaSurfaceCard(
                    level = CinemaSurfaceLevel.Base,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = currentUser.username,
                        style = MaterialTheme.typography.titleMedium,
                        color = SyncWaveColors.Ink
                    )
                    Text(
                        text = when {
                            currentUser.isAnonymous -> "Sessão rápida sem senha"
                            currentUser.email.isNotBlank() -> currentUser.email
                            else -> "Conta conectada"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SyncWaveColors.Ink3
                    )
                }

                SyncWaveDangerButton(
                    text = "Sair da conta",
                    onClick = onSignOut,
                    leadingIcon = Icons.AutoMirrored.Filled.Logout,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ProfilePrivacyRow(
    title: String,
    subtitle: String,
    checked: Boolean,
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
            modifier = Modifier.testTag(testTag)
        )
    }
}
