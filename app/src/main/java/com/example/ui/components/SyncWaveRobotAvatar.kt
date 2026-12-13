package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaSyncCyanBright
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.RobotAmber
import com.example.ui.theme.RobotCoral
import com.example.ui.theme.RobotCyan
import com.example.ui.theme.RobotMint
import com.example.ui.theme.RobotViolet
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 5 Official SyncWave Robot Avatar color variants from the mascot family design sheet.
 */
enum class RobotColorVariant(
    val label: String,
    val hex: String,
    val color: Color,
    val antennaShape: RobotAntennaShape
) {
    CORAL("Coral", "#FF7A59", RobotCoral, RobotAntennaShape.HEART),
    VIOLETA("Violeta", "#9B6BFF", RobotViolet, RobotAntennaShape.STAR),
    AMBAR("Âmbar", "#FBBF24", RobotAmber, RobotAntennaShape.HEART),
    CIANO("Ciano", "#38BDF8", RobotCyan, RobotAntennaShape.STAR),
    MINT("Mint", "#34D399", RobotMint, RobotAntennaShape.HEART);

    companion object {
        fun fromHex(hex: String): RobotColorVariant {
            val clean = hex.trim().uppercase()
            return entries.firstOrNull { it.hex.equals(clean, ignoreCase = true) }
                ?: when (clean) {
                    "#FF5252", "#FF5D6C", "#FF2E93" -> CORAL
                    "#B388FF", "#A98BFF", "#8B5CF6", "#A78BFA" -> VIOLETA
                    "#FFB300", "#FFB55A", "#FFB36B" -> AMBAR
                    "#00E5FF", "#448AFF", "#3CE3F2", "#22D3EE" -> CIANO
                    "#00E676", "#C6FF00", "#3DE396", "#10B981" -> MINT
                    else -> CORAL
                }
        }
    }
}

enum class RobotAntennaShape {
    HEART,
    STAR
}

/**
 * 6 Live reactive robot avatar expressions (Juntos is rendered via SyncWaveCoupleSofaIllustration).
 */
enum class RobotAvatarState {
    FELIZ,
    FALANDO,
    EM_SINCRONIA,
    PAUSADO,
    CARREGANDO
}

/**
 * Cute chubby pill-shaped SyncWave robot mascot drawn cleanly in Compose Canvas:
 * - Soft glossy pill body with stubby arms & feet
 * - Dark rounded-rectangle visor (#120B18)
 * - Glowing heart or star antenna with soft ambient halo
 * - Reactive states: Feliz, Falando (mouth synced to speechLevel + golden sound waves),
 *   Em sincronia (cyan circular aura + link icons), Pausado (|| eyes), Carregando (orbital halo)
 */
@Composable
fun SyncWaveRobotAvatar(
    colorHex: String,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    state: RobotAvatarState = RobotAvatarState.FELIZ,
    speechLevel: Float = 0f,
    seedKey: String = colorHex,
    showSparkles: Boolean = false
) {
    val variant = remember(colorHex) { RobotColorVariant.fromHex(colorHex) }
    val baseColor = variant.color

    val targetSpeech = if (state == RobotAvatarState.FALANDO) {
        speechLevel.coerceIn(0.22f, 1f)
    } else {
        0f
    }
    val animatedSpeech by animateFloatAsState(
        targetValue = targetSpeech,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
        label = "robot_speech_$seedKey"
    )

    var isBlinking by remember(seedKey) { mutableStateOf(false) }
    LaunchedEffect(seedKey, state) {
        if (state == RobotAvatarState.PAUSADO) {
            isBlinking = false
            return@LaunchedEffect
        }
        val rng = Random(seedKey.hashCode() xor 0x3C7A)
        delay(rng.nextLong(700L, 2_300L))
        while (true) {
            delay(rng.nextLong(2_400L, 5_000L))
            isBlinking = true
            delay(110L)
            isBlinking = false
            if (rng.nextFloat() < 0.2f) {
                delay(120L)
                isBlinking = true
                delay(95L)
                isBlinking = false
            }
        }
    }

    val eyeOpenness by animateFloatAsState(
        targetValue = if (isBlinking) 0.10f else 1f,
        animationSpec = tween(durationMillis = if (isBlinking) 70 else 105),
        label = "robot_blink_$seedKey"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "robot_anim_$seedKey")
    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "robot_breath_$seedKey"
    )
    val talkBouncePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "robot_talk_$seedKey"
    )
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "robot_orbit_$seedKey"
    )
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "robot_pulse_$seedKey"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Ambient state effects behind robot
        when (state) {
            RobotAvatarState.FALANDO -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFBBF24).copy(alpha = 0.34f + animatedSpeech * 0.22f),
                            baseColor.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.55f),
                        radius = w * 0.52f
                    ),
                    radius = w * 0.52f,
                    center = Offset(w * 0.5f, h * 0.55f)
                )
                // Animated golden sound-wave arcs to the right
                for (i in 0..2) {
                    val waveProgress = ((talkBouncePhase / (2f * PI.toFloat())) + i * 0.33f) % 1f
                    val arcRadius = w * (0.34f + waveProgress * 0.18f)
                    val arcAlpha = (1f - waveProgress) * (0.45f + animatedSpeech * 0.45f)
                    drawArc(
                        color = CinemaAmber.copy(alpha = arcAlpha.coerceIn(0f, 0.9f)),
                        startAngle = -38f,
                        sweepAngle = 76f,
                        useCenter = false,
                        topLeft = Offset(w * 0.52f - arcRadius * 0.35f, h * 0.56f - arcRadius),
                        size = Size(arcRadius * 1.45f, arcRadius * 2f),
                        style = Stroke(width = (w * 0.025f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
                    )
                }
            }

            RobotAvatarState.EM_SINCRONIA -> {
                // Cyan circular sync aura ring
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CinemaSyncCyanBright.copy(alpha = 0.24f * pulseGlow),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.56f),
                        radius = w * 0.50f
                    ),
                    radius = w * 0.50f,
                    center = Offset(w * 0.5f, h * 0.56f)
                )
                drawArc(
                    color = CinemaSyncCyanBright.copy(alpha = 0.78f * pulseGlow),
                    startAngle = 150f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = Offset(w * 0.06f, h * 0.14f),
                    size = Size(w * 0.88f, h * 0.82f),
                    style = Stroke(width = (w * 0.032f).coerceAtLeast(2f), cap = StrokeCap.Round)
                )
            }

            else -> {
                if (showSparkles) {
                    drawTinySparkle(
                        center = Offset(w * 0.15f, h * 0.30f),
                        radius = w * 0.055f * pulseGlow,
                        color = CinemaAmber.copy(alpha = 0.85f)
                    )
                    drawTinySparkle(
                        center = Offset(w * 0.86f, h * 0.26f),
                        radius = w * 0.045f * (1.3f - pulseGlow * 0.3f),
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        val idleBob = sin(breathPhase.toDouble()).toFloat() * (h * 0.018f)
        val talkBob = if (animatedSpeech > 0.04f) {
            -kotlin.math.abs(sin(talkBouncePhase.toDouble()).toFloat()) * (h * 0.055f) * animatedSpeech
        } else {
            0f
        }

        drawChubbyRobotFigure(
            centerX = w * 0.5f,
            bottomY = h * 0.94f + idleBob + talkBob,
            figureWidth = w * 0.64f,
            figureHeight = h * 0.78f,
            bodyColor = baseColor,
            antennaShape = variant.antennaShape,
            state = state,
            speechLevel = animatedSpeech,
            eyeOpenness = eyeOpenness,
            glowPulse = pulseGlow,
            orbitAngleDeg = orbitAngle
        )
    }
}

/**
 * Coral & Violet robots sitting side-by-side holding a glowing golden Play screen
 * — matches the Auth/Login header hero mockup.
 */
@Composable
fun SyncWaveAuthCoupleIllustration(
    modifier: Modifier = Modifier,
    width: Dp = 210.dp,
    height: Dp = 126.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "auth_couple_anim")
    val floatPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auth_float"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auth_glow"
    )

    Canvas(modifier = modifier.size(width = width, height = height)) {
        val w = size.width
        val h = size.height
        val bobLeft = sin(floatPhase.toDouble()).toFloat() * (h * 0.016f)
        val bobRight = sin(floatPhase.toDouble() + 0.9).toFloat() * (h * 0.016f)

        // Warm ambient backlight behind the couple
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CinemaCoral.copy(alpha = 0.28f * glowPulse),
                    CinemaViolet.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.56f),
                radius = w * 0.50f
            ),
            radius = w * 0.50f,
            center = Offset(w * 0.5f, h * 0.56f)
        )

        // Cozy dark plum stage pedestal ellipse
        drawOval(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFF39234B).copy(alpha = 0.75f),
                    Color(0xFF563268).copy(alpha = 0.92f),
                    Color(0xFF39234B).copy(alpha = 0.75f)
                )
            ),
            topLeft = Offset(w * 0.14f, h * 0.80f),
            size = Size(w * 0.72f, h * 0.17f)
        )

        // Left Coral robot
        drawChubbyRobotFigure(
            centerX = w * 0.34f,
            bottomY = h * 0.87f + bobLeft,
            figureWidth = w * 0.32f,
            figureHeight = h * 0.72f,
            bodyColor = RobotCoral,
            antennaShape = RobotAntennaShape.HEART,
            state = RobotAvatarState.FELIZ,
            speechLevel = 0f,
            eyeOpenness = 1f,
            glowPulse = glowPulse,
            orbitAngleDeg = 0f
        )

        // Right Violet robot
        drawChubbyRobotFigure(
            centerX = w * 0.66f,
            bottomY = h * 0.87f + bobRight,
            figureWidth = w * 0.32f,
            figureHeight = h * 0.72f,
            bodyColor = RobotViolet,
            antennaShape = RobotAntennaShape.STAR,
            state = RobotAvatarState.FELIZ,
            speechLevel = 0f,
            eyeOpenness = 1f,
            glowPulse = glowPulse,
            orbitAngleDeg = 0f
        )

        // Glowing golden play-button tablet held together in the center
        val screenW = w * 0.25f
        val screenH = h * 0.28f
        val screenLeft = (w - screenW) * 0.5f
        val screenTop = h * 0.54f + (bobLeft + bobRight) * 0.5f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CinemaAmber.copy(alpha = 0.50f * glowPulse),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, screenTop + screenH * 0.5f),
                radius = screenW * 0.95f
            ),
            radius = screenW * 0.95f,
            center = Offset(w * 0.5f, screenTop + screenH * 0.5f)
        )

        drawRoundRect(
            color = Color(0xFF2B1838),
            topLeft = Offset(screenLeft - 3f, screenTop - 3f),
            size = Size(screenW + 6f, screenH + 6f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFD89B),
                    CinemaAmber,
                    CinemaCoral
                ),
                start = Offset(screenLeft, screenTop),
                end = Offset(screenLeft + screenW, screenTop + screenH)
            ),
            topLeft = Offset(screenLeft, screenTop),
            size = Size(screenW, screenH),
            cornerRadius = CornerRadius(10f, 10f)
        )

        // Crisp white play triangle
        val playPath = Path().apply {
            val cx = w * 0.5f
            val cy = screenTop + screenH * 0.5f
            val r = screenH * 0.26f
            moveTo(cx - r * 0.55f, cy - r * 0.85f)
            lineTo(cx + r * 0.95f, cy)
            lineTo(cx - r * 0.55f, cy + r * 0.85f)
            close()
        }
        drawPath(path = playPath, color = Color.White)

        // Tiny glowing sparkles
        drawTinySparkle(Offset(w * 0.16f, h * 0.22f), w * 0.025f * glowPulse, CinemaAmber)
        drawTinySparkle(Offset(w * 0.84f, h * 0.20f), w * 0.028f * glowPulse, CinemaSyncCyanBright)
    }
}

/**
 * Cozy "Juntos" dual-robot sofa illustration with striped popcorn bucket & floating hearts
 * — matches Mockup #3 (Só vocês dois) & Mockup #4 (Juntos state).
 */
@Composable
fun SyncWaveCoupleSofaIllustration(
    leftColorHex: String = RobotColorVariant.CORAL.hex,
    rightColorHex: String = RobotColorVariant.VIOLETA.hex,
    modifier: Modifier = Modifier,
    height: Dp = 152.dp
) {
    val leftVariant = remember(leftColorHex) { RobotColorVariant.fromHex(leftColorHex) }
    val rightVariant = remember(rightColorHex) { RobotColorVariant.fromHex(rightColorHex) }
    val infiniteTransition = rememberInfiniteTransition(label = "sofa_couple_anim")
    val heartPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sofa_hearts"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sofa_glow"
    )

    Canvas(modifier = modifier.size(width = 300.dp, height = height)) {
        val w = size.width
        val h = size.height

        // Warm cozy lamp light glow behind the sofa
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    CinemaAmber.copy(alpha = 0.28f),
                    CinemaCoral.copy(alpha = 0.14f),
                    Color(0xFF1F112B)
                ),
                center = Offset(w * 0.5f, h * 0.36f),
                radius = w * 0.65f
            )
        )

        // Plush sofa backrest
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF4E2D59), Color(0xFF341B40))
            ),
            topLeft = Offset(w * 0.10f, h * 0.34f),
            size = Size(w * 0.80f, h * 0.44f),
            cornerRadius = CornerRadius(h * 0.16f, h * 0.16f)
        )

        // Left & right plush cushions / armrests
        drawRoundRect(
            color = Color(0xFF5B3669),
            topLeft = Offset(w * 0.06f, h * 0.52f),
            size = Size(w * 0.13f, h * 0.38f),
            cornerRadius = CornerRadius(h * 0.10f, h * 0.10f)
        )
        drawRoundRect(
            color = Color(0xFF5B3669),
            topLeft = Offset(w * 0.81f, h * 0.52f),
            size = Size(w * 0.13f, h * 0.38f),
            cornerRadius = CornerRadius(h * 0.10f, h * 0.10f)
        )

        // Sofa seat base
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF442652), Color(0xFF2A1536))
            ),
            topLeft = Offset(w * 0.12f, h * 0.72f),
            size = Size(w * 0.76f, h * 0.22f),
            cornerRadius = CornerRadius(h * 0.09f, h * 0.09f)
        )

        val bob1 = sin(heartPhase.toDouble()).toFloat() * (h * 0.012f)
        val bob2 = sin(heartPhase.toDouble() + 1.1).toFloat() * (h * 0.012f)

        // Left robot seated on sofa
        drawChubbyRobotFigure(
            centerX = w * 0.34f,
            bottomY = h * 0.86f + bob1,
            figureWidth = w * 0.27f,
            figureHeight = h * 0.66f,
            bodyColor = leftVariant.color,
            antennaShape = leftVariant.antennaShape,
            state = RobotAvatarState.FELIZ,
            speechLevel = 0f,
            eyeOpenness = 1f,
            glowPulse = glowPulse,
            orbitAngleDeg = 0f
        )

        // Right robot seated on sofa
        drawChubbyRobotFigure(
            centerX = w * 0.66f,
            bottomY = h * 0.86f + bob2,
            figureWidth = w * 0.27f,
            figureHeight = h * 0.66f,
            bodyColor = rightVariant.color,
            antennaShape = rightVariant.antennaShape,
            state = RobotAvatarState.FELIZ,
            speechLevel = 0f,
            eyeOpenness = 1f,
            glowPulse = glowPulse,
            orbitAngleDeg = 0f
        )

        // Striped cinema popcorn bucket nestled between them
        val bucketW = w * 0.15f
        val bucketH = h * 0.24f
        val bucketLeft = (w - bucketW) * 0.5f
        val bucketTop = h * 0.66f
        val bucketPath = Path().apply {
            moveTo(bucketLeft, bucketTop)
            lineTo(bucketLeft + bucketW, bucketTop)
            lineTo(bucketLeft + bucketW * 0.88f, bucketTop + bucketH)
            lineTo(bucketLeft + bucketW * 0.12f, bucketTop + bucketH)
            close()
        }
        drawPath(bucketPath, color = Color(0xFFFFF4E6))
        // Red stripes
        for (stripe in 0..2) {
            val sx = bucketLeft + bucketW * (0.18f + stripe * 0.28f)
            drawLine(
                color = CinemaCoral,
                start = Offset(sx, bucketTop + 2f),
                end = Offset(sx + (if (stripe == 0) 2f else if (stripe == 2) -2f else 0f), bucketTop + bucketH - 2f),
                strokeWidth = bucketW * 0.14f
            )
        }
        // Fluffy popcorn puffs on top
        val puffPositions = listOf(
            Offset(w * 0.45f, bucketTop - 2f),
            Offset(w * 0.50f, bucketTop - 6f),
            Offset(w * 0.55f, bucketTop - 2f),
            Offset(w * 0.475f, bucketTop - 1f),
            Offset(w * 0.525f, bucketTop - 1f)
        )
        puffPositions.forEach { pt ->
            drawCircle(
                color = Color(0xFFFFE4A3),
                radius = bucketW * 0.17f,
                center = pt
            )
        }

        // Floating glowing hearts above them
        val heartLift = sin(heartPhase.toDouble()).toFloat() * (h * 0.03f)
        drawMiniHeart(
            center = Offset(w * 0.50f, h * 0.20f + heartLift),
            size = h * 0.11f,
            color = CinemaCoral.copy(alpha = 0.90f * glowPulse)
        )
        drawMiniHeart(
            center = Offset(w * 0.19f, h * 0.25f - heartLift * 0.7f),
            size = h * 0.075f,
            color = CinemaAmber.copy(alpha = 0.78f)
        )
        drawMiniHeart(
            center = Offset(w * 0.82f, h * 0.23f + heartLift * 0.8f),
            size = h * 0.08f,
            color = CinemaAmber.copy(alpha = 0.82f)
        )
    }
}

private fun DrawScope.drawChubbyRobotFigure(
    centerX: Float,
    bottomY: Float,
    figureWidth: Float,
    figureHeight: Float,
    bodyColor: Color,
    antennaShape: RobotAntennaShape,
    state: RobotAvatarState,
    speechLevel: Float,
    eyeOpenness: Float,
    glowPulse: Float,
    orbitAngleDeg: Float
) {
    val bodyW = figureWidth
    val bodyH = figureHeight * 0.74f
    val bodyLeft = centerX - bodyW * 0.5f
    val bodyTop = bottomY - bodyH - figureHeight * 0.05f

    val highlightColor = Color(
        red = (bodyColor.red + (1f - bodyColor.red) * 0.34f).coerceIn(0f, 1f),
        green = (bodyColor.green + (1f - bodyColor.green) * 0.34f).coerceIn(0f, 1f),
        blue = (bodyColor.blue + (1f - bodyColor.blue) * 0.34f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val shadeColor = Color(
        red = (bodyColor.red * 0.72f).coerceIn(0f, 1f),
        green = (bodyColor.green * 0.72f).coerceIn(0f, 1f),
        blue = (bodyColor.blue * 0.72f).coerceIn(0f, 1f),
        alpha = 1f
    )

    // Soft ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(centerX - bodyW * 0.38f, bottomY - figureHeight * 0.05f),
        size = Size(bodyW * 0.76f, figureHeight * 0.08f)
    )

    // Antenna stem
    val antennaBaseY = bodyTop + bodyH * 0.04f
    val antennaTopY = bodyTop - figureHeight * 0.14f
    drawLine(
        color = highlightColor,
        start = Offset(centerX, antennaBaseY),
        end = Offset(centerX, antennaTopY),
        strokeWidth = (bodyW * 0.055f).coerceAtLeast(2f),
        cap = StrokeCap.Round
    )

    // Carregando rotating glowing halo ring around antenna
    if (state == RobotAvatarState.CARREGANDO) {
        val haloRx = bodyW * 0.42f
        val haloRy = bodyH * 0.13f
        val haloCenter = Offset(centerX, bodyTop - figureHeight * 0.02f)
        drawOval(
            color = CinemaAmber.copy(alpha = 0.55f),
            topLeft = Offset(haloCenter.x - haloRx, haloCenter.y - haloRy),
            size = Size(haloRx * 2f, haloRy * 2f),
            style = Stroke(width = (bodyW * 0.04f).coerceAtLeast(1.8f))
        )
        val rad = Math.toRadians(orbitAngleDeg.toDouble())
        val dotX = haloCenter.x + cos(rad).toFloat() * haloRx
        val dotY = haloCenter.y + sin(rad).toFloat() * haloRy
        drawCircle(
            color = Color.White,
            radius = (bodyW * 0.055f).coerceAtLeast(2.5f),
            center = Offset(dotX, dotY)
        )
    }

    // Glowing antenna topper (Heart or Star)
    val topperCenter = Offset(centerX, antennaTopY - figureHeight * 0.03f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                highlightColor.copy(alpha = 0.65f * glowPulse),
                Color.Transparent
            ),
            center = topperCenter,
            radius = bodyW * 0.22f
        ),
        radius = bodyW * 0.22f,
        center = topperCenter
    )
    if (antennaShape == RobotAntennaShape.HEART) {
        drawMiniHeart(
            center = topperCenter,
            size = bodyW * 0.22f,
            color = highlightColor
        )
    } else {
        drawMiniStar(
            center = topperCenter,
            outerRadius = bodyW * 0.13f,
            color = highlightColor
        )
    }

    // Tiny stubby feet
    val footW = bodyW * 0.17f
    val footH = figureHeight * 0.085f
    drawOval(
        color = shadeColor,
        topLeft = Offset(centerX - bodyW * 0.27f, bottomY - footH * 1.05f),
        size = Size(footW, footH)
    )
    drawOval(
        color = shadeColor,
        topLeft = Offset(centerX + bodyW * 0.10f, bottomY - footH * 1.05f),
        size = Size(footW, footH)
    )

    // Stubby chubby arms (lift slightly when talking or excited)
    val armLift = if (state == RobotAvatarState.FALANDO) -22f - speechLevel * 18f else 0f
    val armW = bodyW * 0.16f
    val armH = bodyH * 0.28f
    val armY = bodyTop + bodyH * 0.48f

    withTransform({
        rotate(degrees = 24f - armLift, pivot = Offset(bodyLeft + armW * 0.4f, armY))
    }) {
        drawOval(
            brush = Brush.verticalGradient(listOf(bodyColor, shadeColor)),
            topLeft = Offset(bodyLeft - armW * 0.68f, armY),
            size = Size(armW, armH)
        )
    }
    withTransform({
        rotate(degrees = -24f + armLift, pivot = Offset(bodyLeft + bodyW - armW * 0.4f, armY))
    }) {
        drawOval(
            brush = Brush.verticalGradient(listOf(bodyColor, shadeColor)),
            topLeft = Offset(bodyLeft + bodyW - armW * 0.32f, armY),
            size = Size(armW, armH)
        )
    }

    // Main chubby pill body
    val bodyCorner = bodyW * 0.44f
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(highlightColor, bodyColor, shadeColor),
            startY = bodyTop,
            endY = bodyTop + bodyH
        ),
        topLeft = Offset(bodyLeft, bodyTop),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(bodyCorner, bodyCorner)
    )

    // Soft glossy specular sheen on top-left
    drawOval(
        color = Color.White.copy(alpha = 0.26f),
        topLeft = Offset(bodyLeft + bodyW * 0.20f, bodyTop + bodyH * 0.06f),
        size = Size(bodyW * 0.36f, bodyH * 0.12f)
    )

    // Dark rounded-rectangle face visor (#120B18)
    val visorW = bodyW * 0.68f
    val visorH = bodyH * 0.44f
    val visorLeft = centerX - visorW * 0.5f
    val visorTop = bodyTop + bodyH * 0.19f
    val visorRadius = visorH * 0.38f

    drawRoundRect(
        color = Color(0xFF120B18),
        topLeft = Offset(visorLeft, visorTop),
        size = Size(visorW, visorH),
        cornerRadius = CornerRadius(visorRadius, visorRadius)
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.14f),
        topLeft = Offset(visorLeft, visorTop),
        size = Size(visorW, visorH),
        cornerRadius = CornerRadius(visorRadius, visorRadius),
        style = Stroke(width = (bodyW * 0.022f).coerceAtLeast(1f))
    )

    // Expressive visor content per state
    val visorCenterY = visorTop + visorH * 0.50f
    if (state == RobotAvatarState.PAUSADO) {
        // Crisp glowing white || pause bars
        val barW = visorW * 0.11f
        val barH = visorH * 0.44f
        val gap = visorW * 0.12f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(centerX - gap * 0.5f - barW, visorCenterY - barH * 0.5f),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(centerX + gap * 0.5f, visorCenterY - barH * 0.5f),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
        )
    } else {
        // Cute glowing eyes with natural blink
        val eyeRadius = visorH * 0.16f
        val leftEye = Offset(centerX - visorW * 0.23f, visorTop + visorH * 0.46f)
        val rightEye = Offset(centerX + visorW * 0.23f, visorTop + visorH * 0.46f)

        listOf(leftEye, rightEye).forEach { center ->
            withTransform({
                scale(scaleX = 1f, scaleY = eyeOpenness.coerceIn(0.12f, 1f), pivot = center)
            }) {
                drawCircle(color = Color.White, radius = eyeRadius, center = center)
                if (eyeOpenness > 0.3f) {
                    drawCircle(
                        color = Color(0xFF1A1024),
                        radius = eyeRadius * 0.54f,
                        center = Offset(center.x + eyeRadius * 0.10f, center.y + eyeRadius * 0.05f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = eyeRadius * 0.24f,
                        center = Offset(center.x - eyeRadius * 0.22f, center.y - eyeRadius * 0.24f)
                    )
                }
            }
        }

        // Cute warm rosy blush cheeks
        drawOval(
            color = CinemaCoral.copy(alpha = 0.42f),
            topLeft = Offset(visorLeft + visorW * 0.10f, visorTop + visorH * 0.62f),
            size = Size(visorW * 0.13f, visorH * 0.11f)
        )
        drawOval(
            color = CinemaCoral.copy(alpha = 0.42f),
            topLeft = Offset(visorLeft + visorW * 0.77f, visorTop + visorH * 0.62f),
            size = Size(visorW * 0.13f, visorH * 0.11f)
        )

        // Smile or expressive talking mouth
        if (state == RobotAvatarState.FALANDO && speechLevel > 0.05f) {
            val mouthW = visorW * (0.18f + speechLevel * 0.10f)
            val mouthH = visorH * (0.13f + speechLevel * 0.18f)
            drawOval(
                color = CinemaCoralSoftFallback,
                topLeft = Offset(centerX - mouthW * 0.5f, visorTop + visorH * 0.58f),
                size = Size(mouthW, mouthH)
            )
        } else {
            val smilePath = Path().apply {
                val mw = visorW * 0.16f
                val my = visorTop + visorH * 0.64f
                moveTo(centerX - mw * 0.5f, my)
                quadraticBezierTo(centerX, my + visorH * 0.14f, centerX + mw * 0.5f, my)
            }
            drawPath(
                path = smilePath,
                color = Color.White.copy(alpha = 0.92f),
                style = Stroke(
                    width = (bodyW * 0.032f).coerceAtLeast(1.4f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

private val CinemaCoralSoftFallback = Color(0xFFFF9A8B)

private fun DrawScope.drawMiniHeart(
    center: Offset,
    size: Float,
    color: Color
) {
    val half = size * 0.5f
    val path = Path().apply {
        moveTo(center.x, center.y + half * 0.75f)
        cubicTo(
            center.x - half * 1.15f, center.y + half * 0.05f,
            center.x - half * 0.95f, center.y - half * 0.85f,
            center.x, center.y - half * 0.25f
        )
        cubicTo(
            center.x + half * 0.95f, center.y - half * 0.85f,
            center.x + half * 1.15f, center.y + half * 0.05f,
            center.x, center.y + half * 0.75f
        )
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawMiniStar(
    center: Offset,
    outerRadius: Float,
    color: Color
) {
    val innerRadius = outerRadius * 0.48f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = Math.toRadians((i * 36.0) - 90.0)
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

private fun DrawScope.drawTinySparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.24f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}
