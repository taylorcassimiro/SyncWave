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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import com.example.auth.NeonAvatarPalette
import com.example.auth.UserProfile
import com.example.media.ImageBase64Codec
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.components.CinemaSecondaryButton
import com.example.ui.components.CinemaSurfaceCard
import com.example.ui.components.CinemaSurfaceLevel
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.cinemaTextFieldColors
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaBorderSubtle
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCoralAmberBrush
import com.example.ui.theme.CinemaDanger
import com.example.ui.theme.CinemaInkOnAccent
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaPlumVoid
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
import com.example.ui.theme.CinemaViolet
import kotlinx.coroutines.launch

@Composable
fun ProfileTabScreen(
    currentUser: UserProfile,
    isSaving: Boolean,
    onSaveProfile: (username: String, bio: String, avatarColor: String, photoBase64: String) -> Unit,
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
        mutableStateOf(currentUser.avatarColor)
    }
    var draftPhotoBase64 by remember(currentUser.uid, currentUser.photoBase64) {
        mutableStateOf(currentUser.photoBase64)
    }
    var isProcessingPhoto by remember { mutableStateOf(false) }

    val selectedColor = remember(draftColor) { parseAvatarColor(draftColor) }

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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Seu perfil",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CinemaTextPrimary
                )
                Text(
                    text = "Personalize como você aparece na sala para quem assiste com você.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CinemaTextSecondary
                )
            }

            // Avatar Photo Selector Card
            CinemaSurfaceCard(
                level = CinemaSurfaceLevel.Raised,
                cornerRadius = 24.dp,
                borderColor = selectedColor.copy(alpha = 0.42f),
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(114.dp)
                            .clickable(enabled = !isProcessingPhoto) {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("profile_photo_picker_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        UserAvatarCircle(
                            name = draftName.ifBlank { currentUser.username },
                            avatarColorHex = draftColor,
                            photoBase64 = draftPhotoBase64,
                            size = 104.dp,
                            borderWidth = 2.5.dp
                        )

                        if (isProcessingPhoto) {
                            Box(
                                modifier = Modifier
                                    .size(104.dp)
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

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(CinemaCoralAmberBrush)
                                .border(2.dp, CinemaPlumSurfaceRaised, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Escolher foto de perfil",
                                tint = CinemaInkOnAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = draftName.trim().ifBlank { currentUser.username },
                            style = MaterialTheme.typography.titleLarge,
                            color = CinemaTextPrimary
                        )
                        if (currentUser.email.isNotBlank()) {
                            Text(
                                text = currentUser.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = CinemaTextSecondary
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CinemaSecondaryButton(
                            text = if (draftPhotoBase64.isBlank()) "Escolher foto" else "Trocar foto",
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessingPhoto,
                            leadingIcon = Icons.Filled.CameraAlt,
                            iconTint = CinemaAmber,
                            height = 44.dp,
                            modifier = Modifier.testTag("profile_pick_photo_button")
                        )

                        if (draftPhotoBase64.isNotBlank()) {
                            TextButton(
                                onClick = { draftPhotoBase64 = "" },
                                modifier = Modifier.testTag("profile_remove_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = null,
                                    tint = CinemaDanger,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Remover", color = CinemaDanger)
                            }
                        }
                    }
                }
            }

            // Profile Details Editor Card
            CinemaSurfaceCard(
                level = CinemaSurfaceLevel.Base,
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it.take(30) },
                        singleLine = true,
                        label = { Text("Nome de usuário") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Nome de usuário",
                                tint = selectedColor
                            )
                        },
                        colors = cinemaTextFieldColors(focusColor = selectedColor),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_username_input")
                    )

                    OutlinedTextField(
                        value = draftBio,
                        onValueChange = { draftBio = it.take(180) },
                        minLines = 3,
                        maxLines = 4,
                        label = { Text("Biografia") },
                        placeholder = { Text("Seus filmes, séries ou gêneros favoritos para assistir junto...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.EditNote,
                                contentDescription = "Biografia",
                                tint = CinemaViolet
                            )
                        },
                        supportingText = {
                            Text(
                                text = "${draftBio.length}/180",
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaTextSecondary
                            )
                        },
                        colors = cinemaTextFieldColors(focusColor = CinemaViolet),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_bio_input")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Cor do avatar",
                            style = MaterialTheme.typography.labelLarge,
                            color = CinemaTextPrimary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(NeonAvatarPalette.colors) { hex ->
                                val swatchColor = parseAvatarColor(hex)
                                val isSelected = hex == draftColor
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { draftColor = hex }
                                        .testTag("profile_color_$hex"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isSelected) 38.dp else 32.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) CinemaTextPrimary else Color.Black.copy(alpha = 0.4f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Cor selecionada",
                                                tint = CinemaPlumVoid,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    CinemaPrimaryGradientButton(
                        text = "Salvar alterações",
                        onClick = {
                            onSaveProfile(draftName, draftBio, draftColor, draftPhotoBase64)
                        },
                        enabled = !isSaving && !isProcessingPhoto && draftName.trim().length >= 2,
                        isLoading = isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_save_button")
                    )
                }
            }

            HorizontalDivider(color = CinemaBorderSubtle.copy(alpha = 0.5f))

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CinemaDanger.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CinemaDanger.copy(alpha = 0.08f),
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

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
