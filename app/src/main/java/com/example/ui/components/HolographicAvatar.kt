package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.AvatarMotionState
import com.example.core.LocalAvatarMotionController
import com.example.core.LocalAvatarMotionState
import com.example.core.LocalAvatarMotionStateHolder
import com.example.core.MotionMath
import kotlinx.coroutines.delay
import kotlin.math.max

private val HoloCyan = Color(0xFF22D3EE)
private val HoloIndigo = Color(0xFF6366F1)
private val HoloPrismPink = Color(0xFFA855F7)

internal fun outfitThemeColors(outfitTheme: String): Triple<Color, Color, Color> = when (outfitTheme) {
    "Cyber Cyan" -> Triple(Color(0xFF06B6D4), Color(0xFF38BDF8), Color(0xFF2DD4BF))
    "Scholarly Obsidian" -> Triple(Color(0xFF94A3B8), Color(0xFF475569), Color(0xFF38BDF8))
    "Amber Gold Crest" -> Triple(Color(0xFFF59E0B), Color(0xFFFBBF24), Color(0xFFFB7185))
    else -> Triple(HoloCyan, HoloIndigo, HoloPrismPink)
}

@Composable
fun HolographicMentorAvatar(
    customPhotoKey: String?,
    @DrawableRes fallbackResId: Int,
    contentDescription: String?,
    visualMode: String,
    modifier: Modifier = Modifier,
    outfitTheme: String = "Electric Indigo",
    shape: Shape = CircleShape,
    compact: Boolean = false,
    ringPadding: Dp = if (compact) 2.dp else 6.dp,
    enableTouchDrag: Boolean = false,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val (auraPrimary, auraSecondary, auraPrism) = outfitThemeColors(outfitTheme)
    val holoActive = MotionMath.isHolographicMode(visualMode)
    val intenseVignette = visualMode == "Classic Intense Vignette"
    val motionStateHolder = LocalAvatarMotionStateHolder.current
    val fallbackMotion = LocalAvatarMotionState.current
    val motionController = LocalAvatarMotionController.current
    val inspectionMode = LocalInspectionMode.current

    fun currentMotion(): AvatarMotionState = motionStateHolder?.value ?: fallbackMotion

    var animActive by remember(holoActive, inspectionMode) { mutableStateOf(false) }
    LaunchedEffect(holoActive, inspectionMode) {
        if (holoActive && !inspectionMode) {
            withFrameNanos { }
            withFrameNanos { }
            delay(480L)
            animActive = true
        } else {
            animActive = false
        }
    }

    val transition = if (animActive && holoActive && !inspectionMode) {
        rememberInfiniteTransition(label = "hologram_anim")
    } else {
        null
    }

    val scanSweepState = transition?.animateFloat(
        initialValue = -0.15f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "scan_sweep",
    )

    val idlePulseState = transition?.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "idle_pulse",
    )

    val haloColors = remember(auraPrimary, auraSecondary) {
        listOf(
            auraPrimary.copy(alpha = 0.24f),
            auraSecondary.copy(alpha = 0.10f),
            Color.Transparent,
        )
    }
    val beamColors = remember(auraPrimary) {
        listOf(
            Color.Transparent,
            auraPrimary.copy(alpha = 0.24f),
            Color.Transparent,
        )
    }
    val prismColors = remember(auraPrimary, auraSecondary, auraPrism) {
        listOf(
            Color.Transparent,
            auraSecondary.copy(alpha = 0.14f),
            auraPrimary.copy(alpha = 0.20f),
            auraPrism.copy(alpha = 0.14f),
            Color.Transparent,
        )
    }

    val gestureModifier = if (enableTouchDrag && holoActive && motionController != null) {
        Modifier.pointerInput(motionController) {
            detectDragGestures(
                onDragEnd = { motionController.releaseTouchDrag() },
                onDragCancel = { motionController.releaseTouchDrag() },
            ) { change, dragAmount ->
                change.consume()
                motionController.updateTouchDrag(
                    yawDegDelta = dragAmount.x * 0.16f,
                    pitchDegDelta = -dragAmount.y * 0.16f,
                )
            }
        }
    } else {
        Modifier
    }

    val tiltModifier = if (holoActive && !compact) {
        Modifier.graphicsLayer {
            val m = currentMotion()
            if (m.yawDeg != 0f || m.pitchDeg != 0f) {
                rotationY = m.yawDeg
                rotationX = -m.pitchDeg
                cameraDistance = 14f * density
                translationX = (m.yawDeg / 18f) * 4f
                translationY = (-m.pitchDeg / 18f) * 4f
            }
        }
    } else {
        Modifier
    }

    val rimColor = when {
        intenseVignette && !holoActive -> Color(0xFFD93848)
        holoActive -> auraPrimary
        else -> auraSecondary
    }

    Box(
        modifier = modifier
            .then(gestureModifier)
            .then(tiltModifier),
        contentAlignment = Alignment.Center,
    ) {
        if (holoActive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val m = currentMotion()
                val scanSweep = scanSweepState?.value ?: 0.35f
                val idlePulse = idlePulseState?.value ?: 0.35f
                val pulseLevel = max(idlePulse * 0.45f, m.voicePulse).coerceIn(0f, 1f)

                val radius = size.minDimension / 2f
                val outerStroke = (if (compact) 1.4.dp else 2.2.dp).toPx()
                val glowAlpha = 0.28f + pulseLevel * 0.55f

                if (!compact) {
                    // Outer holographic bloom halo synced to voice amplitude
                    drawCircle(
                        brush = Brush.radialGradient(colors = haloColors),
                        radius = radius * (0.94f + pulseLevel * 0.08f),
                    )
                }

                // Primary animated HUD ring
                drawCircle(
                    color = auraPrimary.copy(alpha = glowAlpha),
                    radius = radius - outerStroke,
                    style = Stroke(width = outerStroke),
                )

                if (!compact) {
                    val arcInset = outerStroke * 2.2f
                    val arcSize = androidx.compose.ui.geometry.Size(
                        width = (size.width - arcInset * 2f).coerceAtLeast(1f),
                        height = (size.height - arcInset * 2f).coerceAtLeast(1f),
                    )
                    val topLeft = Offset(arcInset, arcInset)
                    val sweepStart = (m.yawDeg * 4f + scanSweep * 180f) % 360f
                    drawArc(
                        color = auraPrism.copy(alpha = 0.45f + pulseLevel * 0.4f),
                        startAngle = sweepStart,
                        sweepAngle = 68f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = auraPrimary.copy(alpha = 0.65f + pulseLevel * 0.35f),
                        startAngle = sweepStart + 180f,
                        sweepAngle = 82f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
        }

        val hologramOverlayModifier = if (holoActive) {
            Modifier.drawWithContent {
                drawContent()

                val m = currentMotion()
                val scanSweep = scanSweepState?.value ?: 0.35f
                val idlePulse = idlePulseState?.value ?: 0.35f
                val pulseLevel = max(idlePulse * 0.45f, m.voicePulse).coerceIn(0f, 1f)

                // 1. Subtle hologram tint matched to outfit aura
                drawRect(
                    color = auraPrimary.copy(alpha = if (compact) 0.08f else 0.09f),
                )

                if (!compact) {
                    // 2. Crisp horizontal scanlines
                    val lineStep = 7.dp.toPx().coerceAtLeast(4f)
                    val lineAlpha = 0.13f + pulseLevel * 0.08f
                    var y = 0f
                    while (y < size.height) {
                        drawLine(
                            color = auraPrimary.copy(alpha = lineAlpha),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f,
                        )
                        y += lineStep
                    }

                    // 3. Sweeping horizontal scan beam
                    val beamCenterY = scanSweep * size.height
                    val beamHeight = size.height * 0.24f
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = beamColors,
                            startY = beamCenterY - beamHeight,
                            endY = beamCenterY + beamHeight,
                        ),
                    )

                    // 4. Tilt-reactive prismatic shimmer shifted by sensor / camera head angle
                    val shiftX = (m.highlightX - 0.5f) * size.width * 1.4f
                    val shiftY = (m.highlightY - 0.5f) * size.height * 1.4f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = prismColors,
                            start = Offset(shiftX - size.width * 0.25f, shiftY - size.height * 0.25f),
                            end = Offset(size.width + shiftX, size.height + shiftY),
                        ),
                    )
                }
            }
        } else {
            Modifier
        }

        AsyncAvatarImage(
            customPhotoKey = customPhotoKey,
            fallbackResId = fallbackResId,
            contentDescription = contentDescription,
            contentScale = contentScale,
            classicIntenseVignette = intenseVignette,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (holoActive) ringPadding else 0.dp)
                .clip(shape)
                .border(
                    width = if (compact) 1.2.dp else 1.8.dp,
                    color = rimColor.copy(alpha = if (holoActive) 0.85f else 1f),
                    shape = shape,
                )
                .then(hologramOverlayModifier),
        )
    }
}
