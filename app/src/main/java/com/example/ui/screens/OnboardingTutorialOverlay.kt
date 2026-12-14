package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.theme.SyncWaveColors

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
        title = "Salas para assistir junto",
        description = "Na aba Salas, abra uma sala privada ou explore salas públicas. Quem receber o link ou o código entra direto na mesma sessão.",
        icon = Icons.Filled.Groups,
        accent = SyncWaveColors.Coral
    ),
    TutorialCardData(
        stepLabel = "2 de 4",
        title = "Player e aba Apps sincronizados",
        description = "No Player, escolha um Arquivo, cole um Link ou abra Apps (YouTube e Web) e toque em Tocar na sala para sincronizar para todos.",
        icon = Icons.Filled.Language,
        accent = SyncWaveColors.Cyan
    ),
    TutorialCardData(
        stepLabel = "3 de 4",
        title = "Conversa e voz ao vivo",
        description = "Na Conversa da sala, troque mensagens com seu robozinho na plateia e segure o botão de voz para comentar a cena em tempo real.",
        icon = Icons.Filled.Mic,
        accent = SyncWaveColors.Amber
    ),
    TutorialCardData(
        stepLabel = "4 de 4",
        title = "Amigos, Só vocês dois e Config.",
        description = "Adicione pessoas em Amigos, ative o espaço Só vocês dois com sala fixa do casal e ajuste permissões da sessão em Config.",
        icon = Icons.Filled.Favorite,
        accent = SyncWaveColors.VioletSoft
    )
)

/**
 * Onboarding exibido uma única vez no primeiro acesso (flag `hasSeenOnboarding`)
 * e reabrível manualmente em Perfil > Configurações > Como funciona / Tutorial.
 * Usa fundo sólido opaco + transição limpa para eliminar qualquer ghosting.
 */
@Composable
fun OnboardingTutorialOverlay(
    onFinish: () -> Unit
) {
    var currentPage by rememberSaveable { mutableIntStateOf(0) }
    val isLastPage = currentPage == TUTORIAL_CARDS.lastIndex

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
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = SyncWaveColors.Plum800),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(24.dp))
                    .testTag("onboarding_tutorial_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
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
                            color = SyncWaveColors.Ink3
                        )
                        TextButton(
                            onClick = onFinish,
                            modifier = Modifier.testTag("onboarding_skip_button")
                        ) {
                            Text("Pular", color = SyncWaveColors.Ink2, fontWeight = FontWeight.Black)
                        }
                    }

                    // Transição sequencial com container opaco para zero ghosting entre passos
                    AnimatedContent(
                        targetState = TUTORIAL_CARDS[currentPage],
                        transitionSpec = {
                            fadeIn(tween(110, delayMillis = 60)) togetherWith fadeOut(tween(60))
                        },
                        label = "onboarding_step_content"
                    ) { card ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(SyncWaveColors.Plum850)
                                .border(1.5.dp, SyncWaveColors.Line, RoundedCornerShape(20.dp))
                                .padding(horizontal = 18.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(card.accent.copy(alpha = 0.18f))
                                    .border(1.5.dp, card.accent.copy(alpha = 0.55f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = card.icon,
                                    contentDescription = card.title,
                                    tint = card.accent,
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(SyncWaveColors.Plum950)
                                    .border(1.dp, card.accent.copy(alpha = 0.40f), CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = card.stepLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = card.accent,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            Text(
                                text = card.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = SyncWaveColors.Ink,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = card.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SyncWaveColors.Ink2,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TUTORIAL_CARDS.forEachIndexed { index, card ->
                            val selected = index == currentPage
                            val width by animateDpAsState(
                                targetValue = if (selected) 24.dp else 8.dp,
                                label = "tutorial_dot_w_$index"
                            )
                            val color by animateColorAsState(
                                targetValue = if (selected) card.accent else SyncWaveColors.Line,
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentPage > 0) {
                            TextButton(
                                onClick = { currentPage = (currentPage - 1).coerceAtLeast(0) },
                                modifier = Modifier.testTag("onboarding_prev_button")
                            ) {
                                Text("Anterior", color = SyncWaveColors.Ink2, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Spacer(modifier = Modifier.width(64.dp))
                        }

                        CinemaPrimaryGradientButton(
                            text = if (isLastPage) "Começar" else "Próximo",
                            onClick = {
                                if (isLastPage) {
                                    onFinish()
                                } else {
                                    currentPage = (currentPage + 1).coerceAtMost(TUTORIAL_CARDS.lastIndex)
                                }
                            },
                            height = 48.dp,
                            shape = CircleShape,
                            modifier = Modifier
                                .widthIn(min = 136.dp)
                                .testTag("onboarding_next_button")
                        )
                    }
                }
            }
        }
    }
}
