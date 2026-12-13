package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auth.NeonAvatarPalette
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.components.CinemaRoomCodeChip
import com.example.ui.components.RobotAvatarState
import com.example.ui.components.RobotColorVariant
import com.example.ui.components.SyncWaveAuthCoupleIllustration
import com.example.ui.components.SyncWaveOfficialLogoMark
import com.example.ui.components.SyncWaveRobotAvatar
import com.example.ui.components.SyncWaveWordmark
import com.example.ui.components.cinemaTextFieldColors
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaAmberContainer
import com.example.ui.theme.CinemaBorderSubtle
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCoralAmberBrush
import com.example.ui.theme.CinemaDanger
import com.example.ui.theme.CinemaDangerContainer
import com.example.ui.theme.CinemaDangerOnContainer
import com.example.ui.theme.CinemaPlumSurface
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaPresenceGreen
import com.example.ui.theme.CinemaSyncCyan
import com.example.ui.theme.CinemaTextMuted
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
import com.example.ui.theme.CinemaViolet

private enum class AuthScreenTab {
    SIGN_IN,
    SIGN_UP
}

@Composable
fun AuthScreen(
    isLoading: Boolean,
    errorMessage: String?,
    pendingRoomCode: String?,
    onSignUp: (username: String, avatarColor: String, email: String, password: String) -> Unit,
    onSignIn: (email: String, password: String) -> Unit,
    onResetPassword: (email: String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onQuickGuestSignIn: (username: String, avatarColor: String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    // Defaults to Entrar (SIGN_IN) per design mockup #1
    var activeTab by rememberSaveable { mutableStateOf(AuthScreenTab.SIGN_IN) }
    var username by rememberSaveable { mutableStateOf("") }
    var selectedColor by rememberSaveable { mutableStateOf(NeonAvatarPalette.DEFAULT_COLOR) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    var showResetPasswordDialog by remember { mutableStateOf(false) }
    var resetEmailInput by remember { mutableStateOf("") }
    var showQuickGuestDialog by remember { mutableStateOf(false) }
    var quickGuestName by remember { mutableStateOf("") }

    CinemaAmbientBackdrop(warmGlowAlpha = 0.20f, coolGlowAlpha = 0.14f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .imePadding()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Brand header: Official logo emblem + stylized SyncWave wordmark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SyncWaveOfficialLogoMark(size = 44.dp, cornerRadius = 13.dp)
                SyncWaveWordmark(fontSize = 31.sp, showSparkles = true)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Coral & Violet cute robots holding glowing Play screen
            SyncWaveAuthCoupleIllustration(
                width = 210.dp,
                height = 118.dp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Deep link invite callout if user opened an invite link before signing in
            if (!pendingRoomCode.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CinemaAmberContainer.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, CinemaAmber.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CinemaRoomCodeChip(roomCode = pendingRoomCode)
                        Text(
                            text = "Entre para ir direto para a sala do convite.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CinemaTextPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Segmented pill switcher: Entrar (default) | Criar conta
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(CinemaPlumSurface)
                    .border(1.dp, CinemaBorderSubtle, RoundedCornerShape(28.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AuthSegmentPill(
                    label = "Entrar",
                    selected = activeTab == AuthScreenTab.SIGN_IN,
                    onClick = { activeTab = AuthScreenTab.SIGN_IN },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auth_mode_login")
                )
                AuthSegmentPill(
                    label = "Criar conta",
                    selected = activeTab == AuthScreenTab.SIGN_UP,
                    onClick = { activeTab = AuthScreenTab.SIGN_UP },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auth_mode_signup")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Welcoming greeting copy
            Text(
                text = if (activeTab == AuthScreenTab.SIGN_IN) {
                    "Bem-vindo de volta!"
                } else {
                    "Vamos criar sua conta"
                },
                style = MaterialTheme.typography.titleLarge,
                color = CinemaTextPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = if (activeTab == AuthScreenTab.SIGN_IN) {
                    "Que bom te ver outra vez 💜"
                } else {
                    "O mesmo play, na mesma hora, com quem você ama 💜"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = CinemaTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Sign-up extra fields: Nome + Robot color selector
            AnimatedVisibility(visible = activeTab == AuthScreenTab.SIGN_UP) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.take(30) },
                        label = { Text("Nome") },
                        placeholder = { Text("Como seu par vai te ver") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = CinemaViolet
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = cinemaTextFieldColors(focusColor = CinemaCoral),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_username_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(CinemaPlumSurface)
                            .border(1.dp, CinemaBorderSubtle, RoundedCornerShape(18.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SyncWaveRobotAvatar(
                            colorHex = selectedColor,
                            size = 46.dp,
                            state = RobotAvatarState.FELIZ,
                            seedKey = "signup_preview_$selectedColor"
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cor do seu robozinho",
                                style = MaterialTheme.typography.labelMedium,
                                color = CinemaTextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                RobotColorVariant.entries.forEach { variant ->
                                    val isSelected = selectedColor.equals(variant.hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(variant.color)
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                                                shape = CircleShape
                                            )
                                            .clickable { selectedColor = variant.hex }
                                            .testTag("auth_color_${variant.hex}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selecionado",
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }

            // Email field (up to 254 chars, trimmed on submit)
            OutlinedTextField(
                value = email,
                onValueChange = { email = it.take(254) },
                label = { Text("E-mail") },
                placeholder = { Text("seuemail@email.com") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Email,
                        contentDescription = null,
                        tint = CinemaViolet
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = cinemaTextFieldColors(focusColor = CinemaCoral),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_email_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Password field with visibility eye toggle
            OutlinedTextField(
                value = password,
                onValueChange = { password = it.take(72) },
                label = { Text("Senha") },
                placeholder = { Text("••••••••") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = CinemaViolet
                    )
                },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) {
                                Icons.Filled.VisibilityOff
                            } else {
                                Icons.Filled.Visibility
                            },
                            contentDescription = if (passwordVisible) "Ocultar senha" else "Mostrar senha",
                            tint = CinemaTextSecondary
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = cinemaTextFieldColors(focusColor = CinemaCoral),
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (!isLoading) {
                            val trimmedEmail = email.trim()
                            if (activeTab == AuthScreenTab.SIGN_UP) {
                                onSignUp(username, selectedColor, trimmedEmail, password)
                            } else {
                                onSignIn(trimmedEmail, password)
                            }
                        }
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_password_input")
            )

            // Working "Esqueci minha senha" link on Sign In tab
            if (activeTab == AuthScreenTab.SIGN_IN) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = "Esqueci minha senha",
                        style = MaterialTheme.typography.bodySmall.copy(
                            textDecoration = TextDecoration.Underline
                        ),
                        color = CinemaTextSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !isLoading) {
                                resetEmailInput = email.trim()
                                showResetPasswordDialog = true
                            }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("auth_forgot_password")
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CinemaDangerContainer,
                    border = BorderStroke(1.dp, CinemaDanger.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = CinemaDangerOnContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Coral -> Amber CTA
            CinemaPrimaryGradientButton(
                text = if (activeTab == AuthScreenTab.SIGN_IN) "Entrar" else "Criar conta",
                onClick = {
                    val trimmedEmail = email.trim()
                    if (activeTab == AuthScreenTab.SIGN_UP) {
                        onSignUp(username, selectedColor, trimmedEmail, password)
                    } else {
                        onSignIn(trimmedEmail, password)
                    }
                },
                enabled = !isLoading,
                isLoading = isLoading,
                height = 54.dp,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_submit_button")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // "Continuar com Google" pill button
            OutlinedButton(
                onClick = onGoogleSignIn,
                enabled = !isLoading,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, CinemaViolet.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CinemaPlumSurfaceRaised.copy(alpha = 0.72f),
                    contentColor = CinemaTextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("auth_google_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "G",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF4285F4),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Continuar com Google",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaTextPrimary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Dashed "⚡ Entrar rápido sem senha" pill button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(CinemaPlumSurface.copy(alpha = 0.75f))
                    .clickable(enabled = !isLoading) {
                        quickGuestName = username
                        showQuickGuestDialog = true
                    }
                    .testTag("auth_guest_quick_button"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = CinemaSyncCyan.copy(alpha = 0.65f),
                        cornerRadius = CornerRadius(28.dp.toPx(), 28.dp.toPx()),
                        style = Stroke(
                            width = 1.3.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                        )
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = CinemaSyncCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Entrar rápido sem senha",
                        style = MaterialTheme.typography.labelLarge,
                        color = CinemaTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Bottom emerald presence line
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(CinemaPresenceGreen)
                )
                Text(
                    text = "Presença: você está online",
                    style = MaterialTheme.typography.labelSmall,
                    color = CinemaTextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showResetPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showResetPasswordDialog = false },
            containerColor = CinemaPlumSurface,
            titleContentColor = CinemaTextPrimary,
            textContentColor = CinemaTextSecondary,
            title = {
                Text(
                    text = "Redefinir senha",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Informe seu e-mail cadastrado e enviaremos um link para criar uma nova senha.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CinemaTextSecondary
                    )
                    OutlinedTextField(
                        value = resetEmailInput,
                        onValueChange = { resetEmailInput = it.take(254) },
                        label = { Text("E-mail") },
                        placeholder = { Text("seuemail@email.com") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = cinemaTextFieldColors(focusColor = CinemaCoral),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetPasswordDialog = false
                        onResetPassword(resetEmailInput.trim())
                    }
                ) {
                    Text("Enviar link", color = CinemaCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetPasswordDialog = false }) {
                    Text("Cancelar", color = CinemaTextMuted)
                }
            }
        )
    }

    if (showQuickGuestDialog) {
        AlertDialog(
            onDismissRequest = { showQuickGuestDialog = false },
            containerColor = CinemaPlumSurface,
            titleContentColor = CinemaTextPrimary,
            textContentColor = CinemaTextSecondary,
            title = {
                Text(
                    text = "Entrar rápido sem senha",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SyncWaveRobotAvatar(
                        colorHex = selectedColor,
                        size = 76.dp,
                        state = RobotAvatarState.FELIZ,
                        showSparkles = true,
                        seedKey = "quick_guest_$selectedColor"
                    )
                    OutlinedTextField(
                        value = quickGuestName,
                        onValueChange = { quickGuestName = it.take(30) },
                        label = { Text("Seu apelido") },
                        placeholder = { Text("Ex: Taylor ou Amor") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = cinemaTextFieldColors(focusColor = CinemaCoral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_guest_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        RobotColorVariant.entries.forEach { variant ->
                            val isSelected = selectedColor.equals(variant.hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(variant.color)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = variant.hex },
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
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showQuickGuestDialog = false
                        onQuickGuestSignIn(
                            quickGuestName.trim().ifBlank { "Convidado" },
                            selectedColor
                        )
                    }
                ) {
                    Text("Entrar agora", color = CinemaCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickGuestDialog = false }) {
                    Text("Cancelar", color = CinemaTextMuted)
                }
            }
        )
    }
}

@Composable
private fun AuthSegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(
                if (selected) {
                    CinemaCoralAmberBrush
                } else {
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else CinemaTextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

fun parseAvatarColor(hex: String): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrElse { CinemaCoral }
}
