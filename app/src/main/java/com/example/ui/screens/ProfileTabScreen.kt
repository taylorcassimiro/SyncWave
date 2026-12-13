package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.auth.UserProfile
import com.example.media.ImageBase64Codec
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.components.CinemaSecondaryButton
import com.example.ui.components.CinemaSurfaceCard
import com.example.ui.components.CinemaSurfaceLevel
import com.example.ui.components.RobotAvatarState
import com.example.ui.components.RobotColorVariant
import com.example.ui.components.SyncWaveRobotAvatar
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.cinemaTextFieldColors
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaBorderSubtle
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaDanger
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaPlumVoid
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
import com.example.ui.theme.CinemaViolet
import kotlinx.coroutines.launch

@Composable
fun ProfileTabScreen(
    currentUser: UserProfile,
    isSaving: Boolean,
    onSaveProfile: (username: String, bio: String, avatarColor: String, photoBase64: String) -> Unit,
    onOpenTutorial: () -> Unit,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var draftName by remember(currentUser.uid, currentUser.username) {
        mutableStateOf(currentUser.username)
    }
    var draftBio by remember(currentUser.uid, currentUser.bio) {
        mutableStateOf(currentUser.bio)
    }
    var draftColor by remember(currentUser.uid, currentUser.avatarColor) {
        mutableStateOf(RobotColorVariant.fromHex(currentUser.avatarColor).hex)
    }
    var draftPhotoBase64 by remember(currentUser.uid, currentUser.photoBase64) {
        mutableStateOf(currentUser.photoBase64)
    }
    var isProcessingPhoto by remember { mutableStateOf(false) }

    val selectedVariant = remember(draftColor) { RobotColorVariant.fromHex(draftColor) }
    val hasChanges = draftName.trim() != currentUser.username ||
        draftBio.trim() != currentUser.bio ||
        !draftColor.equals(currentUser.avatarColor, ignoreCase = true) ||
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

    CinemaAmbientBackdrop(
        modifier = modifier
            .padding(contentPadding)
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
        warmGlowAlpha = 0.16f,
        coolGlowAlpha = 0.14f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Seu perfil",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CinemaTextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Personalize seu robozinho e seus dados",
                        style = MaterialTheme.typography.bodySmall,
                        color = CinemaTextSecondary
                    )
                }
                IconButton(
                    onClick = onOpenTutorial,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(CinemaPlumSurfaceRaised)
                        .border(1.dp, CinemaBorderSubtle, CircleShape)
                        .testTag("profile_tutorial_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = "Ver guia do SyncWave",
                        tint = CinemaAmber
                    )
                }
            }

            // "Avatar do robozinho" Interactive Preview Card (Matches Mockup #3 Right in Dark Plum!)
            CinemaSurfaceCard(
                level = CinemaSurfaceLevel.Raised,
                cornerRadius = 24.dp,
                borderColor = selectedVariant.color.copy(alpha = 0.45f),
                contentPadding = PaddingValues(18.dp)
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

                    Box(
                        modifier = Modifier.size(116.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        SyncWaveRobotAvatar(
                            colorHex = draftColor,
                            size = 112.dp,
                            state = RobotAvatarState.FELIZ,
                            showSparkles = true,
                            seedKey = "profile_robot_$draftColor"
                        )
                        if (isProcessingPhoto) {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .background(CinemaPlumVoid.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = CinemaCoral,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    // 5 Official Robot Color Swatches with Portuguese labels
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        RobotColorVariant.entries.forEach { variant ->
                            val isSelected = draftColor.equals(variant.hex, ignoreCase = true)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { draftColor = variant.hex }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .testTag("profile_color_${variant.hex}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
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
                                            contentDescription = "Cor selecionada",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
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

                    HorizontalDivider(color = CinemaBorderSubtle.copy(alpha = 0.45f))

                    // Optional custom photo picker row (preserves photo support cleanly!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        UserAvatarCircle(
                            name = draftName.ifBlank { currentUser.username },
                            avatarColorHex = draftColor,
                            photoBase64 = draftPhotoBase64,
                            size = 42.dp
                        )
                        CinemaSecondaryButton(
                            text = if (draftPhotoBase64.isBlank()) "Foto opcional" else "Trocar foto",
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessingPhoto,
                            leadingIcon = Icons.Filled.CameraAlt,
                            iconTint = CinemaAmber,
                            height = 42.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_pick_photo_button")
                        )
                        if (draftPhotoBase64.isNotBlank()) {
                            TextButton(
                                onClick = { draftPhotoBase64 = "" },
                                modifier = Modifier.testTag("profile_remove_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Remover foto",
                                    tint = CinemaDanger,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // "Seu perfil" Fields Card
            CinemaSurfaceCard(
                level = CinemaSurfaceLevel.Base,
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Seus dados",
                        style = MaterialTheme.typography.titleSmall,
                        color = CinemaTextPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it.take(30) },
                        singleLine = true,
                        label = { Text("Nome") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Nome",
                                tint = selectedVariant.color
                            )
                        },
                        colors = cinemaTextFieldColors(focusColor = selectedVariant.color),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_username_input")
                    )

                    OutlinedTextField(
                        value = draftBio,
                        onValueChange = { draftBio = it.take(180) },
                        minLines = 2,
                        maxLines = 4,
                        label = { Text("Bio") },
                        placeholder = { Text("Amante de sci-fi e pipoca ♡") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.EditNote,
                                contentDescription = "Bio",
                                tint = CinemaViolet
                            )
                        },
                        supportingText = {
                            Text(
                                text = "${draftBio.length}/180",
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaTextMuted
                            )
                        },
                        colors = cinemaTextFieldColors(focusColor = CinemaViolet),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_bio_input")
                    )

                    CinemaPrimaryGradientButton(
                        text = if (hasChanges) "Salvar alterações" else "Salvar alterações • sem mudanças",
                        onClick = {
                            onSaveProfile(draftName, draftBio, draftColor, draftPhotoBase64)
                        },
                        enabled = hasChanges && !isSaving && !isProcessingPhoto && draftName.trim().length >= 2,
                        isLoading = isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_save_button")
                    )
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, CinemaDanger.copy(alpha = 0.50f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CinemaDanger.copy(alpha = 0.10f),
                    contentColor = CinemaDanger
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_signout_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Sair da conta",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
