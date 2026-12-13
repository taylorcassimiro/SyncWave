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
import com.example.ui.components.CinemaPrimaryGradientButton
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaBorderSubtle
import com.example.ui.theme.CinemaBorderWarm
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaPlumSurface
import com.example.ui.theme.CinemaPlumSurfaceRaised
import com.example.ui.theme.CinemaPlumVoid
import com.example.ui.theme.CinemaSyncCyan
import com.example.ui.theme.CinemaTextPrimary
import com.example.ui.theme.CinemaTextSecondary
import com.example.ui.theme.CinemaViolet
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
        title = "Abram a sala de vocês",
        description = "Crie uma sala pública ou reservada como anfitrião, encontre sessões abertas ou entre com o código de 6 dígitos e o link de convite.",
        icon = Icons.Filled.Groups,
        accent = CinemaCoral
    ),
    TutorialCardData(
        stepLabel = "2 de 4",
        title = "Traga vídeos da aba Web",
        description = "Navegue normalmente na aba Web. Assim que um vídeo for encontrado, toque para enviar e assistir na mesma hora com todo mundo.",
        icon = Icons.Filled.Language,
        accent = CinemaSyncCyan
    ),
    TutorialCardData(
        stepLabel = "3 de 4",
        title = "Voz ao vivo e conversa da sessão",
        description = "Segure o microfone para comentar a cena em tempo real — seu avatar reage enquanto você fala e as mensagens ficam guardadas na sessão.",
        icon = Icons.Filled.Mic,
        accent = CinemaAmber
    ),
    TutorialCardData(
        stepLabel = "4 de 4",
        title = "Só vocês dois e controle da sala",
        description = "Na aba Sala, escolha quem pode fazer o quê. Na aba Privado, converse e compartilhe fotos só entre vocês dois.",
        icon = Icons.Filled.Shield,
        accent = CinemaViolet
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
                colors = CardDefaults.cardColors(containerColor = CinemaPlumSurface),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .border(1.dp, CinemaBorderWarm, RoundedCornerShape(28.dp))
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            com.example.ui.components.SyncWaveOfficialLogoMark(
                                size = 30.dp,
                                cornerRadius = 9.dp,
                                showGlowRing = false
                            )
                            Text(
                                text = "Boas-vindas ao SyncWave",
                                style = MaterialTheme.typography.labelLarge,
                                color = CinemaAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = onFinish,
                            modifier = Modifier.testTag("onboarding_skip_button")
                        ) {
                            Text(
                                text = "Pular",
                                color = CinemaTextSecondary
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
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            card.accent.copy(alpha = 0.17f),
                                            CinemaPlumSurfaceRaised
                                        )
                                    )
                                )
                                .border(1.dp, card.accent.copy(alpha = 0.36f), RoundedCornerShape(22.dp))
                                .padding(horizontal = 20.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(card.accent.copy(alpha = 0.18f))
                                    .border(1.5.dp, card.accent.copy(alpha = 0.72f), CircleShape),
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
                                    .background(CinemaPlumVoid.copy(alpha = 0.72f))
                                    .border(1.dp, card.accent.copy(alpha = 0.32f), RoundedCornerShape(50))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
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
                                style = MaterialTheme.typography.headlineSmall,
                                color = CinemaTextPrimary,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = card.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CinemaTextSecondary,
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
                                targetValue = if (selected) card.accent else CinemaBorderSubtle,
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
                                Text("Anterior", color = CinemaTextPrimary)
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
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                }
                            },
                            height = 48.dp,
                            shape = RoundedCornerShape(16.dp),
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
