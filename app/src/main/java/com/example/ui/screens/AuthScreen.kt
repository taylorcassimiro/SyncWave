package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.auth.NeonAvatarPalette
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.CinemaRoomCodeChip
import com.example.ui.components.RobotColorVariant
import com.example.ui.components.SyncWaveDashedCyanButton
import com.example.ui.components.SyncWaveLabeledTextField
import com.example.ui.components.SyncWaveRobotTransparentImage
import com.example.ui.components.SyncWaveWordmark
import com.example.ui.components.cinemaTextFieldColors
import com.example.ui.theme.Baloo2FontFamily
import com.example.ui.theme.SyncWaveColors

private enum class AuthScreenTab {
    SIGN_IN,
    SIGN_UP
}

@Composable
fun AuthScreen(
    isLoading: Boolean,
    errorMessage: String?,
    pendingRoomCode: String?,
    initialSavedEmail: String = "",
    onSignUp: (username: String, avatarColor: String, email: String, password: String) -> Unit,
    onSignIn: (email: String, password: String) -> Unit,
    onResetPassword: (email: String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onQuickGuestSignIn: (username: String, avatarColor: String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var activeTab by rememberSaveable { mutableStateOf(AuthScreenTab.SIGN_IN) }
    var username by rememberSaveable { mutableStateOf("") }
    var selectedColor by rememberSaveable { mutableStateOf(NeonAvatarPalette.DEFAULT_COLOR) }
    // Campos nascem vazios (só lembra e-mail se houver sessão salva anterior)
    var email by rememberSaveable(initialSavedEmail) { mutableStateOf(initialSavedEmail) }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    var showResetPasswordDialog by remember { mutableStateOf(false) }
    var resetEmailInput by remember { mutableStateOf("") }
    var showQuickGuestDialog by remember { mutableStateOf(false) }
    var quickGuestName by remember { mutableStateOf("") }

    CinemaAmbientBackdrop(warmGlowAlpha = 0.16f, coolGlowAlpha = 0.14f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SyncWaveWordmark(
                fontSize = 38.sp,
                showSparkles = true,
                modifier = Modifier.padding(top = 4.dp)
            )

            Image(
                painter = painterResource(id = R.drawable.img_auth_couple),
                contentDescription = "Casal de robozinhos coral e violeta segurando uma telinha com play",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(224.dp)
                    .height(138.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(24.dp))
            )

            if (!pendingRoomCode.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SyncWaveColors.Amber.copy(alpha = 0.14f),
                    border = BorderStroke(1.5.dp, SyncWaveColors.Amber.copy(alpha = 0.55f)),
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
                            color = SyncWaveColors.Ink
                        )
                    }
                }
            }

            // Pill switcher: Entrar | Criar conta
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(SyncWaveColors.Plum950.copy(alpha = 0.65f))
                    .border(1.5.dp, SyncWaveColors.Line, CircleShape)
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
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

            // Transição sequencial sem ghosting entre Entrar e Criar conta
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn(tween(110, delayMillis = 60)) togetherWith fadeOut(tween(60))
                },
                label = "auth_tab_content"
            ) { tab ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (tab == AuthScreenTab.SIGN_IN) {
                                "Bem-vindo de volta!"
                            } else {
                                "Vamos criar sua conta"
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = Baloo2FontFamily,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = SyncWaveColors.Ink,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (tab == AuthScreenTab.SIGN_IN) {
                                "Que bom te ver outra vez 💜"
                            } else {
                                "O mesmo play, na mesma hora, com quem você ama 💜"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = SyncWaveColors.VioletSoft,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (tab == AuthScreenTab.SIGN_UP) {
                        SyncWaveLabeledTextField(
                            label = "Nome",
                            value = username,
                            onValueChange = { username = it.take(30) },
                            placeholder = "Como seu par vai te ver",
                            leadingIcon = Icons.Filled.Person,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier.testTag("auth_username_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(SyncWaveColors.Plum800)
                                .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(18.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SyncWaveRobotTransparentImage(
                                avatarColorHex = selectedColor,
                                modifier = Modifier.size(46.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cor do seu robozinho na plateia",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = SyncWaveColors.Ink3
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
                    }

                    // E-mail (nasce vazio com placeholder real)
                    SyncWaveLabeledTextField(
                        label = "E-mail",
                        value = email,
                        onValueChange = { email = it.take(254) },
                        placeholder = "Digite seu e-mail",
                        leadingIcon = Icons.Filled.Email,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.testTag("auth_email_input")
                    )

                    // Senha (nasce vazia com placeholder real)
                    SyncWaveLabeledTextField(
                        label = "Senha",
                        value = password,
                        onValueChange = { password = it.take(64) },
                        placeholder = "Digite sua senha",
                        leadingIcon = Icons.Filled.Lock,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (!isLoading) {
                                    val trimmedEmail = email.trim()
                                    if (tab == AuthScreenTab.SIGN_UP) {
                                        onSignUp(username, selectedColor, trimmedEmail, password)
                                    } else {
                                        onSignIn(trimmedEmail, password)
                                    }
                                }
                            }
                        ),
                        trailingContent = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (passwordVisible) "Ocultar senha" else "Mostrar senha",
                                    tint = SyncWaveColors.VioletSoft,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        },
                        modifier = Modifier.testTag("auth_password_input")
                    )

                    if (tab == AuthScreenTab.SIGN_IN) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Esqueci minha senha",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textDecoration = TextDecoration.Underline
                                ),
                                color = SyncWaveColors.Amber,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .clickable(enabled = !isLoading) {
                                        resetEmailInput = email.trim()
                                        showResetPasswordDialog = true
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .testTag("auth_forgot_password_button")
                            )
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SyncWaveColors.Danger.copy(alpha = 0.15f),
                    border = BorderStroke(1.5.dp, SyncWaveColors.Danger.copy(alpha = 0.60f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = SyncWaveColors.DangerSoft,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Botão CTA principal com feedback explícito "Entrando..." / "Criando conta..."
            val primaryLabel = when {
                isLoading && activeTab == AuthScreenTab.SIGN_IN -> "Entrando..."
                isLoading && activeTab == AuthScreenTab.SIGN_UP -> "Criando conta..."
                activeTab == AuthScreenTab.SIGN_IN -> "Entrar"
                else -> "Criar conta"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .shadow(
                        elevation = 12.dp,
                        shape = CircleShape,
                        ambientColor = SyncWaveColors.Coral.copy(alpha = 0.42f),
                        spotColor = SyncWaveColors.Coral.copy(alpha = 0.42f)
                    )
                    .clip(CircleShape)
                    .background(SyncWaveColors.GradCta)
                    .clickable(enabled = !isLoading) {
                        val trimmedEmail = email.trim()
                        if (activeTab == AuthScreenTab.SIGN_UP) {
                            onSignUp(username, selectedColor, trimmedEmail, password)
                        } else {
                            onSignIn(trimmedEmail, password)
                        }
                    }
                    .testTag("auth_submit_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Text(
                        text = primaryLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White
                    )
                }
            }

            // Continuar com Google (.btn-ghost)
            OutlinedButton(
                onClick = onGoogleSignIn,
                enabled = !isLoading,
                shape = CircleShape,
                border = BorderStroke(1.8.dp, SyncWaveColors.Violet),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = SyncWaveColors.Violet.copy(alpha = 0.10f),
                    contentColor = SyncWaveColors.Ink
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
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
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        ),
                        color = Color(0xFF4285F4)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Continuar com Google",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Black
                    ),
                    color = SyncWaveColors.Ink
                )
            }

            // Entrada rápida tracejada ciano (.btn-dashed)
            SyncWaveDashedCyanButton(
                text = "Entrar rápido sem senha",
                onClick = {
                    quickGuestName = username
                    showQuickGuestDialog = true
                },
                enabled = !isLoading,
                leadingIcon = Icons.Filled.Bolt,
                modifier = Modifier.testTag("auth_guest_quick_button")
            )

            // Sem "Presença: você está online" antes da autenticação
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showResetPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showResetPasswordDialog = false },
            containerColor = SyncWaveColors.Plum800,
            titleContentColor = SyncWaveColors.Ink,
            textContentColor = SyncWaveColors.Ink2,
            title = {
                Text(
                    text = "Recuperar senha",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Digite o e-mail da sua conta para receber o link de redefinição.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SyncWaveColors.Ink2
                    )
                    OutlinedTextField(
                        value = resetEmailInput,
                        onValueChange = { resetEmailInput = it.take(254) },
                        label = { Text("E-mail") },
                        placeholder = { Text("Digite seu e-mail") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = cinemaTextFieldColors(focusColor = SyncWaveColors.Amber),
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
                    Text("Enviar link", color = SyncWaveColors.Amber, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetPasswordDialog = false }) {
                    Text("Cancelar", color = SyncWaveColors.Ink3)
                }
            }
        )
    }

    if (showQuickGuestDialog) {
        AlertDialog(
            onDismissRequest = { showQuickGuestDialog = false },
            containerColor = SyncWaveColors.Plum800,
            titleContentColor = SyncWaveColors.Ink,
            textContentColor = SyncWaveColors.Ink2,
            title = {
                Text(
                    text = "Entrar rápido sem senha",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SyncWaveRobotTransparentImage(
                        avatarColorHex = selectedColor,
                        modifier = Modifier.size(72.dp)
                    )
                    OutlinedTextField(
                        value = quickGuestName,
                        onValueChange = { quickGuestName = it.take(30) },
                        label = { Text("Seu apelido") },
                        placeholder = { Text("Como quer aparecer na sala") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = cinemaTextFieldColors(focusColor = SyncWaveColors.Coral),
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
                    Text("Entrar agora", color = SyncWaveColors.Coral, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickGuestDialog = false }) {
                    Text("Cancelar", color = SyncWaveColors.Ink3)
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
    Box(
        modifier = modifier
            .height(44.dp)
            .then(
                if (selected) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = SyncWaveColors.Coral.copy(alpha = 0.42f),
                        spotColor = SyncWaveColors.Coral.copy(alpha = 0.42f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(CircleShape)
            .background(
                if (selected) SyncWaveColors.GradCta
                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
            color = if (selected) Color.White else SyncWaveColors.Ink2
        )
    }
}

fun parseAvatarColor(hex: String): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrElse { SyncWaveColors.Coral }
}
