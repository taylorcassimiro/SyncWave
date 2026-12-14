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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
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
    val artworkRes = when (variant) {
        RobotColorVariant.CORAL -> R.drawable.img_robot_coral
        RobotColorVariant.VIOLETA -> R.drawable.img_robot_violeta
        RobotColorVariant.AMBAR -> R.drawable.img_robot_ambar
        RobotColorVariant.CIANO -> R.drawable.img_robot_ciano
        RobotColorVariant.MINT -> R.drawable.img_robot_mint
    }
    val targetSpeech = if (state == RobotAvatarState.FALANDO) speechLevel.coerceIn(0.22f, 1f) else 0f
    val animatedSpeech by animateFloatAsState(
        targetValue = targetSpeech,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
        label = "robot_speech_$seedKey"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "robot_art_anim_$seedKey")
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "robot_pulse_$seedKey"
    )
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "robot_orbit_$seedKey"
    )
    val shape = RoundedCornerShape(percent = 30)
    val borderColor = when (state) {
        RobotAvatarState.FALANDO -> CinemaAmber.copy(alpha = 0.55f + animatedSpeech * 0.45f)
        RobotAvatarState.EM_SINCRONIA -> CinemaSyncCyanBright.copy(alpha = 0.85f * pulseGlow)
        RobotAvatarState.CARREGANDO -> CinemaSyncCyanBright.copy(alpha = 0.55f)
        else -> variant.color.copy(alpha = 0.38f)
    }
    Box(
        modifier = modifier
            .size(size)
            .scale(1f + animatedSpeech * 0.045f)
            .clip(shape)
            .background(Color(0xFF2B1838))
            .border(width = if (state == RobotAvatarState.FELIZ) 1.dp else 2.dp, color = borderColor, shape = shape)
    ) {
        Image(
            painter = painterResource(id = artworkRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            when (state) {
                RobotAvatarState.FALANDO -> {
                    for (i in 0..2) {
                        val radius = w * (0.30f + i * 0.11f + animatedSpeech * 0.05f)
                        drawArc(
                            color = CinemaAmber.copy(alpha = (0.85f - i * 0.22f) * (0.45f + animatedSpeech * 0.55f)),
                            startAngle = -42f,
                            sweepAngle = 84f,
                            useCenter = false,
                            topLeft = Offset(w * 0.52f - radius * 0.42f, h * 0.54f - radius),
                            size = Size(radius * 1.5f, radius * 2f),
                            style = Stroke(width = (w * 0.035f).coerceAtLeast(2f), cap = StrokeCap.Round)
                        )
                    }
                }
                RobotAvatarState.EM_SINCRONIA -> {
                    drawArc(
                        color = CinemaSyncCyanBright.copy(alpha = 0.9f * pulseGlow),
                        startAngle = 145f,
                        sweepAngle = 250f,
                        useCenter = false,
                        topLeft = Offset(w * 0.045f, h * 0.045f),
                        size = Size(w * 0.91f, h * 0.91f),
                        style = Stroke(width = (w * 0.04f).coerceAtLeast(2f), cap = StrokeCap.Round)
                    )
                }
                RobotAvatarState.PAUSADO -> {
                    val barW = w * 0.085f
                    val barH = h * 0.30f
                    val top = h * 0.38f
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.92f),
                        topLeft = Offset(w * 0.40f, top),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.92f),
                        topLeft = Offset(w * 0.545f, top),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
                RobotAvatarState.CARREGANDO -> {
                    for (i in 0 until 8) {
                        val angle = Math.toRadians((orbitAngle + i * 45f).toDouble())
                        val cx = w * 0.5f + cos(angle).toFloat() * w * 0.42f
                        val cy = h * 0.5f + sin(angle).toFloat() * h * 0.42f
                        drawCircle(
                            color = CinemaSyncCyanBright.copy(alpha = 0.25f + i * 0.09f),
                            radius = w * 0.028f,
                            center = Offset(cx, cy)
                        )
                    }
                }
                RobotAvatarState.FELIZ -> {
                    if (showSparkles) {
                        drawTinySparkle(Offset(w * 0.14f, h * 0.18f), w * 0.055f * pulseGlow, CinemaAmber)
                        drawTinySparkle(Offset(w * 0.87f, h * 0.14f), w * 0.045f, Color.White.copy(alpha = 0.9f))
                    }
                }
            }
        }
    }
}

@Composable
fun SyncWaveAuthCoupleIllustration(
    modifier: Modifier = Modifier,
    width: Dp = 210.dp,
    height: Dp = 126.dp
) {
    Image(
        painter = painterResource(id = R.drawable.img_auth_couple),
        contentDescription = "Dois robozinhos assistindo juntos",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, CinemaAmber.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
    )
}

@Composable
fun SyncWaveCoupleSofaIllustration(
    leftColorHex: String = RobotColorVariant.CORAL.hex,
    rightColorHex: String = RobotColorVariant.VIOLETA.hex,
    modifier: Modifier = Modifier,
    height: Dp = 152.dp
) {
    Image(
        painter = painterResource(id = R.drawable.img_couple_sofa),
        contentDescription = "Robozinhos juntos no sofá",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .aspectRatio(454f / 254f)
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, CinemaAmber.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
    )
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
