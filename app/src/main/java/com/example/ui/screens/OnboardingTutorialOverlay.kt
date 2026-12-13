package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AcousticCyan
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SignalEmerald
import kotlinx.coroutines.launch

private data class TutorialCardData(
    val stepLabel: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accent: Color
)

private val TUTORIAL_CARDS = listOf(
    TutorialCardData(
        stepLabel = "1 de 4",
        title = "Crie ou Entre em Salas",
        description = "Crie uma sala pública ou privada como anfitrião, encontre salas abertas na pesquisa ou entre com o código de 6 dígitos e link de convite.",
        icon = Icons.Filled.Groups,
        accent = AcousticCyan
    ),
    TutorialCardData(
        stepLabel = "2 de 4",
        title = "Envie Vídeos da Aba Web",
        description = "Navegue normalmente na aba Web. Quando um vídeo for detectado na página, toque no botão flutuante de envio para assistir em sincronia no Player.",
        icon = Icons.Filled.Language,
        accent = SignalEmerald
    ),
    TutorialCardData(
        stepLabel = "3 de 4",
        title = "Avatares com Voz e Chat ao Vivo",
        description = "Segure o botão de microfone para falar com seus amigos — seu avatar animado reage em tempo real enquanto o Chat da Sessão guarda as mensagens.",
        icon = Icons.Filled.Mic,
        accent = Color(0xFFB388FF)
    ),
    TutorialCardData(
        stepLabel = "4 de 4",
        title = "Permissões e Chat Privado",
        description = "Na aba Sala, defina quem pode pausar, adicionar vídeos, falar ou digitar. Na aba Privado, converse e envie fotos 1-a-1 com qualquer participante.",
        icon = Icons.Filled.Shield,
        accent = Color(0xFFFFB300)
    )
)

/**
 * Clean, skippable 4-card onboarding tutorial shown automatically on first app launch
 * and replayable anytime via the `?` button in the Lobby top bar.
 */
@Composable
fun OnboardingTutorialOverlay(
    onFinish: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { TUTORIAL_CARDS.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == TUTORIAL_CARDS.lastIndex

    Dialog(
        onDismissRequest = onFinish,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .border(1.dp, ObsidianOutline, RoundedCornerShape(26.dp))
                    .testTag("onboarding_tutorial_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Bem-vindo ao SyncWave",
                            style = MaterialTheme.typography.labelLarge,
                            color = AcousticCyan,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = onFinish,
                            modifier = Modifier.testTag("onboarding_skip_button")
                        ) {
                            Text(
                                text = "Pular",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxWidth()
                    ) { page ->
                        val card = TUTORIAL_CARDS[page]
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            card.accent.copy(alpha = 0.14f),
                                            ObsidianSurfaceVariant
                                        )
                                    )
                                )
                                .border(1.dp, card.accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 20.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(CircleShape)
                                    .background(card.accent.copy(alpha = 0.18f))
                                    .border(1.5.dp, card.accent.copy(alpha = 0.7f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = card.icon,
                                    contentDescription = card.title,
                                    tint = card.accent,
                                    modifier = Modifier.size(34.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(ObsidianBackground.copy(alpha = 0.7f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = card.stepLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = card.accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = card.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = card.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Page indicator pills
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TUTORIAL_CARDS.forEachIndexed { index, card ->
                            val selected = index == pagerState.currentPage
                            val width by animateDpAsState(
                                targetValue = if (selected) 24.dp else 8.dp,
                                label = "tutorial_dot_w_$index"
                            )
                            val color by animateColorAsState(
                                targetValue = if (selected) card.accent else ObsidianOutline,
                                label = "tutorial_dot_c_$index"
                            )
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                    }

                    // Navigation buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (pagerState.currentPage > 0) {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                },
                                modifier = Modifier.testTag("onboarding_prev_button")
                            ) {
                                Text("Anterior", color = Color.White)
                            }
                        } else {
                            Spacer(modifier = Modifier.width(64.dp))
                        }

                        Button(
                            onClick = {
                                if (isLastPage) {
                                    onFinish()
                                } else {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AcousticCyan,
                                contentColor = ObsidianBackground
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("onboarding_next_button")
                        ) {
                            Text(
                                text = if (isLastPage) "Começar" else "Próximo",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
