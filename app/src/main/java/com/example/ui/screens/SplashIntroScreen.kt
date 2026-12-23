package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.Paint as NativePaint
import android.graphics.Typeface
import androidx.compose.ui.graphics.nativeCanvas
import com.example.domain.SplashAudioPlayer
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Strict requested Auto Sathi brand palette
private val BrandYellow = Color(0xFFFFB800)
private val BrandBlack = Color(0xFF17191F)
private val BrandWhite = Color(0xFFFFFFFF)
private val BrandGreen = Color(0xFF0E8A4F)

// Soft natural tones only for skin, hair & gentle shadows
private val SkinTone = Color(0xFFE3A77C)
private val HairTone = Color(0xFF231F20)
private val SoftShadow = Color(0x2817191F)

private val EaseOutBack = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
private val EaseOutCubic = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val EaseInOutCubic = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

/**
 * 8-second vertical 9:16 2D/2.5D cartoon animated splash screen:
 * - 0–2s: White screen -> yellow circle expands -> road draws in -> 3-layer Odisha town pops up
 * - 2–4s: Cute yellow Auto Sathi auto-rickshaw drives in with bouncing body, spinning wheels,
 *         dust puffs, blinking headlight, friendly driver & 3 safely seated school kids
 * - 4–6s: Auto stops smoothly at school gate; 3 kids step out on pavement side and wave;
 *         driver waves back; green check icons pop above each child
 * - 6–8s: Camera pulls back to solid yellow; auto settles center; "AUTO SATHI" bounces in
 *         with white outline + green underline swipe; "Safe Ride. Happy Parents." tagline holds 1s
 */
@Composable
fun SplashIntroScreen(
    soundEnabled: Boolean,
    onFinish: () -> Unit
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        val audioJob = if (soundEnabled) {
            launch { SplashAudioPlayer.playSplashSoundtrack() }
        } else null
        try {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 8000, easing = LinearEasing)
            )
            onFinish()
        } finally {
            audioJob?.cancel()
        }
    }

    val t = progress.value // 0f .. 1f corresponds to 0.0s .. 8.0s

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (t > 0.78f) BrandYellow else BrandWhite)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Segment helper (normalized 0..1 within [start, end])
            fun seg(start: Float, end: Float): Float = ((t - start) / (end - start)).coerceIn(0f, 1f)

            // Phase progress values
            val circleP = EaseOutCubic.transform(seg(0.00f, 0.14f))
            val roadP = EaseOutCubic.transform(seg(0.06f, 0.20f))
            val bgTownP = EaseOutBack.transform(seg(0.09f, 0.23f))
            val midTownP = EaseOutBack.transform(seg(0.12f, 0.25f))
            val schoolP = EaseOutBack.transform(seg(0.15f, 0.27f))

            val driveP = EaseInOutCubic.transform(seg(0.24f, 0.54f))
            val parallaxScroll = driveP * w * 0.42f

            // Subtle camera push-in (0-2s) and pull-back (6-7s)
            val pushIn = 1f + 0.06f * EaseOutCubic.transform(seg(0.05f, 0.25f)) -
                0.06f * EaseInOutCubic.transform(seg(0.75f, 0.88f))

            // Transition to solid yellow logo screen (6.0s -> 6.55s)
            val yellowWash = EaseInOutCubic.transform(seg(0.74f, 0.82f))

            // Background sky
            drawRect(color = BrandWhite)

            // Expanding yellow morning sun/backdrop circle (0-1.2s)
            val maxR = kotlin.math.hypot(w, h) * 0.65f
            if (circleP > 0f) {
                val r = if (t < 0.74f) {
                    (minOf(w, h) * 0.44f) * circleP
                } else {
                    (minOf(w, h) * 0.44f) + maxR * yellowWash
                }
                val cy = if (t < 0.74f) h * 0.36f else h * (0.36f + 0.14f * yellowWash)
                drawCircle(
                    color = BrandYellow,
                    radius = r,
                    center = Offset(w * 0.5f, cy)
                )
            }

            val sceneAlpha = (1f - yellowWash * 1.15f).coerceIn(0f, 1f)
            val roadY = h * 0.67f
            val roadHeight = h * 0.16f

            if (sceneAlpha > 0.01f) {
                withTransform({
                    scale(pushIn, pushIn, Offset(w * 0.5f, h * 0.55f))
                }) {
                    // Layer 1: Parallax clouds (white with crisp outline)
                    if (bgTownP > 0f) {
                        val cloudShift = parallaxScroll * 0.22f
                        drawCartoonCloud(w * 0.26f - cloudShift * 0.4f, h * 0.20f, w * 0.16f * bgTownP, sceneAlpha)
                        drawCartoonCloud(w * 0.76f - cloudShift * 0.35f, h * 0.16f, w * 0.19f * bgTownP, sceneAlpha)
                        drawCartoonCloud(w * 1.05f - cloudShift * 0.4f, h * 0.24f, w * 0.14f * bgTownP, sceneAlpha)
                    }

                    // Layer 2: Distant Odisha town rounded houses & coconut trees
                    if (midTownP > 0f) {
                        val shift = parallaxScroll * 0.48f
                        val horizonY = roadY
                        drawOdishaHouse(w * 0.18f - shift, horizonY, w * 0.20f, h * 0.105f, midTownP, sceneAlpha)
                        drawCoconutTree(w * 0.36f - shift, horizonY, h * 0.16f * midTownP, t, sceneAlpha)
                        drawOdishaHouse(w * 0.50f - shift, horizonY, w * 0.17f, h * 0.09f, midTownP, sceneAlpha)
                        drawCoconutTree(w * 0.96f - shift, horizonY, h * 0.15f * midTownP, t + 0.2f, sceneAlpha)
                        drawOdishaHouse(w * 1.12f - shift, horizonY, w * 0.21f, h * 0.10f, midTownP, sceneAlpha)
                    }

                    // Layer 3: School building with arched gate & green bushes (slides into final stop at ~0.54)
                    if (schoolP > 0f) {
                        val gateX = w * (0.98f - 0.27f * driveP)
                        drawSchoolWithGate(gateX, roadY, w * 0.38f, h * 0.20f, schoolP, sceneAlpha)
                    }

                    // Green bushes along pavement
                    if (midTownP > 0f) {
                        val bShift = parallaxScroll * 0.65f
                        drawBushCluster(w * 0.14f - bShift, roadY, w * 0.11f * midTownP, sceneAlpha)
                        drawBushCluster(w * 0.42f - bShift, roadY, w * 0.09f * midTownP, sceneAlpha)
                        drawBushCluster(w * 0.88f - bShift * 0.3f, roadY, w * 0.10f * midTownP, sceneAlpha)
                    }

                    // Road (draws left-to-right during 0-2s)
                    if (roadP > 0f) {
                        // Pavement strip
                        drawRect(
                            color = BrandWhite.copy(alpha = sceneAlpha),
                            topLeft = Offset(0f, roadY - h * 0.025f),
                            size = Size(w * roadP, h * 0.025f)
                        )
                        drawLine(
                            color = BrandBlack.copy(alpha = sceneAlpha),
                            start = Offset(0f, roadY - h * 0.025f),
                            end = Offset(w * roadP, roadY - h * 0.025f),
                            strokeWidth = 4.dp.toPx()
                        )
                        // Asphalt black road
                        drawRect(
                            color = BrandBlack.copy(alpha = sceneAlpha),
                            topLeft = Offset(0f, roadY),
                            size = Size(w * roadP, roadHeight)
                        )
                        // White dashed lane marks
                        val dashW = w * 0.11f
                        val dashGap = w * 0.08f
                        val step = dashW + dashGap
                        val dashOffset = -(parallaxScroll * 1.15f) % step
                        var x = dashOffset - step
                        while (x < w * roadP) {
                            val clampedStart = x.coerceAtLeast(0f)
                            val clampedEnd = (x + dashW).coerceAtMost(w * roadP)
                            if (clampedEnd > clampedStart) {
                                drawRoundRect(
                                    color = BrandWhite.copy(alpha = sceneAlpha),
                                    topLeft = Offset(clampedStart, roadY + roadHeight * 0.46f),
                                    size = Size(clampedEnd - clampedStart, roadHeight * 0.09f),
                                    cornerRadius = CornerRadius(8f, 8f)
                                )
                            }
                            x += step
                        }
                        // Bottom green grass strip
                        drawRect(
                            color = BrandGreen.copy(alpha = sceneAlpha),
                            topLeft = Offset(0f, roadY + roadHeight),
                            size = Size(w * roadP, h - (roadY + roadHeight))
                        )
                    }
                }
            }

            // Kids stepping out onto pavement side (4.35s -> 6.0s)
            val exitP = EaseOutCubic.transform(seg(0.54f, 0.65f))
            val waveActive = t in 0.57f..0.77f
            val waveAngle = if (waveActive) sin((t - 0.57f) * 36.0).toFloat() * 24f else 0f
            val checksP = seg(0.63f, 0.72f)

            if (exitP > 0f && sceneAlpha > 0.05f) {
                val baseX = w * 0.62f
                val spacing = w * 0.082f
                val footY = roadY - h * 0.008f
                for (k in 0..2) {
                    val delayStart = k * 0.09f
                    val kp = ((exitP - delayStart) / (1f - delayStart)).coerceIn(0f, 1f)
                    val childX = baseX + k * spacing * kp - (1f - kp) * w * 0.14f
                    val hopY = sin(kp * PI).toFloat() * h * 0.018f
                    drawSchoolKidStanding(
                        cx = childX,
                        footY = footY - hopY,
                        unit = w * 0.068f,
                        waveAngle = waveAngle,
                        alpha = kp * sceneAlpha,
                        tieSide = if (k == 1) 1 else -1
                    )
                    // Green check icon pop above each child
                    val cp = EaseOutBack.transform(((checksP - k * 0.12f) / 0.65f).coerceIn(0f, 1f))
                    if (cp > 0f) {
                        drawGreenCheckBadge(
                            center = Offset(childX, footY - w * 0.185f - hopY),
                            radius = w * 0.029f * cp,
                            alpha = sceneAlpha
                        )
                    }
                }
            }

            // Cute Yellow Auto-Rickshaw (stays visible across scenes 2..8s, settles center in finale)
            val autoVisible = t >= 0.24f
            if (autoVisible) {
                val autoWidth = (w * 0.56f) * (1f + 0.08f * EaseInOutCubic.transform(seg(0.75f, 0.86f)))
                val autoHeight = autoWidth * 0.64f
                val autoCenterX = when {
                    t < 0.54f -> -autoWidth * 0.6f + (w * 0.37f + autoWidth * 0.6f) * driveP
                    t < 0.75f -> w * 0.37f
                    else -> w * (0.37f + 0.13f * EaseInOutCubic.transform(seg(0.75f, 0.86f)))
                }
                val driving = t in 0.24f..0.53f
                val bounce = if (driving) kotlin.math.abs(sin(t * 48.0)).toFloat() * (autoHeight * 0.03f) else 0f
                val wheelAngle = if (driving) (t - 0.24f) * 3200f else 0f
                val autoBottomY = if (t < 0.75f) {
                    roadY + roadHeight * 0.44f - bounce
                } else {
                    val finP = EaseInOutCubic.transform(seg(0.75f, 0.86f))
                    val startY = roadY + roadHeight * 0.44f
                    val endY = h * 0.60f
                    startY + (endY - startY) * finP
                }

                // Dust puffs while driving
                if (driving) {
                    drawDustPuffs(
                        origin = Offset(autoCenterX - autoWidth * 0.45f, autoBottomY),
                        t = t,
                        scale = autoWidth * 0.09f,
                        alpha = sceneAlpha
                    )
                }

                // Headlight blinks twice during 2.6s..3.7s
                val headlightOn = (t in 0.31f..0.35f) || (t in 0.40f..0.44f)
                val kidsInsideCount = if (t < 0.54f) 3 else (3 - (exitP * 3f).toInt()).coerceAtLeast(0)
                val driverWaves = t in 0.58f..0.75f

                drawAutoRickshaw(
                    centerX = autoCenterX,
                    bottomY = autoBottomY,
                    width = autoWidth,
                    height = autoHeight,
                    wheelDeg = wheelAngle,
                    headlightBlink = headlightOn,
                    kidsInside = if (t >= 0.75f) 3 else kidsInsideCount, // Final brand pose shows happy family ride
                    driverWaveAngle = if (driverWaves) waveAngle else 0f,
                    driverWaving = driverWaves
                )
            }

            // Final Logo Lockup (6.15s -> 8.0s, held crisp for final 1s)
            if (t >= 0.77f) {
                val logoP = EaseOutBack.transform(seg(0.78f, 0.875f))
                val underlineP = EaseOutCubic.transform(seg(0.84f, 0.91f))
                val taglineP = EaseOutCubic.transform(seg(0.86f, 0.93f))

                // Safe area: central 80% width, top >= 10%, bottom <= 85%
                val titleY = h * 0.27f - (1f - logoP.coerceAtMost(1.1f)) * h * 0.04f
                val fontSizePx = (w * 0.145f).coerceAtMost(168f)

                val outlinePaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                    textAlign = NativePaint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = fontSizePx * logoP.coerceAtLeast(0.01f)
                    style = NativePaint.Style.STROKE
                    strokeWidth = fontSizePx * 0.14f
                    strokeJoin = NativePaint.Join.ROUND
                    color = android.graphics.Color.WHITE
                }
                val fillPaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                    textAlign = NativePaint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = fontSizePx * logoP.coerceAtLeast(0.01f)
                    style = NativePaint.Style.FILL
                    color = android.graphics.Color.parseColor("#17191F")
                }

                // White outline + heavy rounded black lettering
                drawContext.canvas.nativeCanvas.drawText("AUTO SATHI", w * 0.5f, titleY, outlinePaint)
                drawContext.canvas.nativeCanvas.drawText("AUTO SATHI", w * 0.5f, titleY, fillPaint)

                // Green underline swipe
                if (underlineP > 0f) {
                    val lineW = w * 0.58f * underlineP
                    val startX = w * 0.5f - w * 0.29f
                    drawLine(
                        color = BrandGreen,
                        start = Offset(startX, titleY + fontSizePx * 0.28f),
                        end = Offset(startX + lineW, titleY + fontSizePx * 0.28f),
                        strokeWidth = fontSizePx * 0.12f,
                        cap = StrokeCap.Round
                    )
                }

                // Tagline below auto: "Safe Ride. Happy Parents."
                if (taglineP > 0f) {
                    val tagY = h * 0.70f + (1f - taglineP) * h * 0.025f
                    val tagPaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                        textAlign = NativePaint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textSize = (w * 0.056f).coerceAtMost(64f)
                        alpha = (taglineP * 255).toInt().coerceIn(0, 255)
                        color = android.graphics.Color.parseColor("#17191F")
                    }
                    drawContext.canvas.nativeCanvas.drawText("Safe Ride. Happy Parents.", w * 0.5f, tagY, tagPaint)

                    // Tiny green safety dots flanking tagline
                    val dotAlpha = taglineP
                    drawCircle(BrandGreen.copy(alpha = dotAlpha), w * 0.012f, Offset(w * 0.14f, tagY - tagPaint.textSize * 0.34f))
                    drawCircle(BrandGreen.copy(alpha = dotAlpha), w * 0.012f, Offset(w * 0.86f, tagY - tagPaint.textSize * 0.34f))
                }
            }
        }

        // Subtle Skip button inside top-right safe area (min 48dp touch target)
        Surface(
            onClick = onFinish,
            shape = RoundedCornerShape(999.dp),
            color = BrandWhite.copy(alpha = 0.88f),
            border = BorderStroke(1.5.dp, BrandBlack.copy(alpha = 0.15f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(top = 12.dp, end = 16.dp)
                .height(48.dp)
                .testTag("splash_skip_button")
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Skip",
                    color = BrandBlack,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

private fun DrawScope.drawCartoonCloud(cx: Float, cy: Float, radius: Float, alpha: Float) {
    val outline = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val cWhite = BrandWhite.copy(alpha = alpha)
    val cBlack = BrandBlack.copy(alpha = alpha * 0.7f)
    drawCircle(cWhite, radius * 0.52f, Offset(cx - radius * 0.45f, cy + radius * 0.12f))
    drawCircle(cWhite, radius * 0.65f, Offset(cx, cy))
    drawCircle(cWhite, radius * 0.48f, Offset(cx + radius * 0.48f, cy + radius * 0.14f))
    drawRoundRect(
        color = cWhite,
        topLeft = Offset(cx - radius * 0.75f, cy + radius * 0.1f),
        size = Size(radius * 1.5f, radius * 0.52f),
        cornerRadius = CornerRadius(radius * 0.25f, radius * 0.25f)
    )
    drawLine(cBlack, Offset(cx - radius * 0.68f, cy + radius * 0.6f), Offset(cx + radius * 0.68f, cy + radius * 0.6f), outline.width, cap = StrokeCap.Round)
}

private fun DrawScope.drawOdishaHouse(
    cx: Float,
    groundY: Float,
    width: Float,
    height: Float,
    scaleP: Float,
    alpha: Float
) {
    val hw = width * scaleP
    val hh = height * scaleP
    if (hw < 4f) return
    val left = cx - hw / 2f
    val top = groundY - hh
    val strokeW = 3.2.dp.toPx()

    // House body
    drawRoundRect(
        color = BrandWhite.copy(alpha = alpha),
        topLeft = Offset(left, top + hh * 0.30f),
        size = Size(hw, hh * 0.70f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(left, top + hh * 0.30f),
        size = Size(hw, hh * 0.70f),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(strokeW)
    )

    // Sloped roof
    val roof = Path().apply {
        moveTo(left - hw * 0.1f, top + hh * 0.36f)
        lineTo(cx, top)
        lineTo(left + hw * 1.1f, top + hh * 0.36f)
        close()
    }
    drawPath(roof, color = BrandYellow.copy(alpha = alpha))
    drawPath(roof, color = BrandBlack.copy(alpha = alpha), style = Stroke(strokeW, join = StrokeJoin.Round))

    // Door & window
    drawRoundRect(
        color = BrandGreen.copy(alpha = alpha),
        topLeft = Offset(cx - hw * 0.15f, groundY - hh * 0.38f),
        size = Size(hw * 0.30f, hh * 0.38f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(cx - hw * 0.15f, groundY - hh * 0.38f),
        size = Size(hw * 0.30f, hh * 0.38f),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(strokeW * 0.75f)
    )
}

private fun DrawScope.drawCoconutTree(
    baseX: Float,
    groundY: Float,
    height: Float,
    t: Float,
    alpha: Float
) {
    if (height < 8f) return
    val sway = sin(t * 5.0).toFloat() * height * 0.035f
    val topX = baseX + height * 0.12f + sway
    val topY = groundY - height
    val trunk = Path().apply {
        moveTo(baseX - height * 0.045f, groundY)
        quadraticTo(baseX + height * 0.08f, groundY - height * 0.5f, topX - height * 0.025f, topY)
        lineTo(topX + height * 0.025f, topY)
        quadraticTo(baseX + height * 0.14f, groundY - height * 0.5f, baseX + height * 0.045f, groundY)
        close()
    }
    drawPath(trunk, color = BrandBlack.copy(alpha = alpha))

    // Green fronds
    val frondAngles = listOf(-145f, -105f, -55f, -15f, 20f)
    for (ang in frondAngles) {
        val rad = (ang + sway * 0.4f) * PI / 180.0
        val fx = topX + cos(rad).toFloat() * height * 0.34f
        val fy = topY + sin(rad).toFloat() * height * 0.25f
        val leaf = Path().apply {
            moveTo(topX, topY)
            quadraticTo((topX + fx) * 0.5f, (topY + fy) * 0.5f - height * 0.08f, fx, fy + height * 0.06f)
            quadraticTo((topX + fx) * 0.5f, (topY + fy) * 0.5f + height * 0.03f, topX, topY)
            close()
        }
        drawPath(leaf, color = BrandGreen.copy(alpha = alpha))
        drawPath(leaf, color = BrandBlack.copy(alpha = alpha), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawSchoolWithGate(
    cx: Float,
    groundY: Float,
    width: Float,
    height: Float,
    scaleP: Float,
    alpha: Float
) {
    val sw = width * scaleP
    val sh = height * scaleP
    if (sw < 10f) return
    val left = cx - sw * 0.5f
    val top = groundY - sh
    val strokeW = 3.5.dp.toPx()

    // Main school building
    drawRoundRect(
        color = BrandWhite.copy(alpha = alpha),
        topLeft = Offset(left, top + sh * 0.16f),
        size = Size(sw, sh * 0.84f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(left, top + sh * 0.16f),
        size = Size(sw, sh * 0.84f),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(strokeW)
    )

    // Green roof band
    drawRoundRect(
        color = BrandGreen.copy(alpha = alpha),
        topLeft = Offset(left - sw * 0.04f, top + sh * 0.12f),
        size = Size(sw * 1.08f, sh * 0.14f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(left - sw * 0.04f, top + sh * 0.12f),
        size = Size(sw * 1.08f, sh * 0.14f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(strokeW)
    )

    // Flagpole & green flag
    drawLine(BrandBlack.copy(alpha = alpha), Offset(cx, top + sh * 0.12f), Offset(cx, top - sh * 0.12f), strokeW)
    val flag = Path().apply {
        moveTo(cx, top - sh * 0.12f)
        lineTo(cx + sw * 0.14f, top - sh * 0.06f)
        lineTo(cx, top)
        close()
    }
    drawPath(flag, color = BrandYellow.copy(alpha = alpha))
    drawPath(flag, color = BrandBlack.copy(alpha = alpha), style = Stroke(2.4.dp.toPx()))

    // Windows
    for (col in listOf(0.18f, 0.72f)) {
        drawRoundRect(
            color = BrandYellow.copy(alpha = alpha * 0.85f),
            topLeft = Offset(left + sw * col, top + sh * 0.36f),
            size = Size(sw * 0.16f, sh * 0.18f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = BrandBlack.copy(alpha = alpha),
            topLeft = Offset(left + sw * col, top + sh * 0.36f),
            size = Size(sw * 0.16f, sh * 0.18f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(2.5.dp.toPx())
        )
    }

    // Arched School Gate
    val gateW = sw * 0.32f
    val gateH = sh * 0.48f
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(cx - gateW * 0.5f, groundY - gateH),
        size = Size(gateW, gateH),
        cornerRadius = CornerRadius(gateW * 0.45f, gateW * 0.45f)
    )
    drawRoundRect(
        color = BrandYellow.copy(alpha = alpha),
        topLeft = Offset(cx - gateW * 0.40f, groundY - gateH * 0.86f),
        size = Size(gateW * 0.80f, gateH * 0.86f),
        cornerRadius = CornerRadius(gateW * 0.36f, gateW * 0.36f)
    )
    // "SCHOOL" sign bar
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(cx - sw * 0.25f, top + sh * 0.34f),
        size = Size(sw * 0.50f, sh * 0.12f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    val signPaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
        textAlign = NativePaint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = (sh * 0.08f).coerceAtLeast(10f)
        this.alpha = (alpha * 255).toInt()
        color = android.graphics.Color.WHITE
    }
    drawContext.canvas.nativeCanvas.drawText("SCHOOL", cx, top + sh * 0.43f, signPaint)
}

private fun DrawScope.drawBushCluster(cx: Float, groundY: Float, radius: Float, alpha: Float) {
    if (radius < 4f) return
    val strokeW = 2.6.dp.toPx()
    val g = BrandGreen.copy(alpha = alpha)
    val b = BrandBlack.copy(alpha = alpha)
    drawCircle(g, radius * 0.58f, Offset(cx - radius * 0.5f, groundY - radius * 0.25f))
    drawCircle(g, radius * 0.72f, Offset(cx, groundY - radius * 0.38f))
    drawCircle(g, radius * 0.54f, Offset(cx + radius * 0.5f, groundY - radius * 0.25f))
    drawCircle(b, radius * 0.58f, Offset(cx - radius * 0.5f, groundY - radius * 0.25f), style = Stroke(strokeW))
    drawCircle(b, radius * 0.72f, Offset(cx, groundY - radius * 0.38f), style = Stroke(strokeW))
    drawCircle(b, radius * 0.54f, Offset(cx + radius * 0.5f, groundY - radius * 0.25f), style = Stroke(strokeW))
}

private fun DrawScope.drawDustPuffs(origin: Offset, t: Float, scale: Float, alpha: Float) {
    for (i in 0..2) {
        val cycle = ((t * 4.5f + i * 0.33f) % 1f)
        val px = origin.x - cycle * scale * 2.8f
        val py = origin.y - cycle * scale * 0.9f
        val pr = scale * (0.45f + cycle * 0.75f)
        drawCircle(BrandWhite.copy(alpha = (1f - cycle) * 0.8f * alpha), pr, Offset(px, py))
    }
}

private fun DrawScope.drawAutoRickshaw(
    centerX: Float,
    bottomY: Float,
    width: Float,
    height: Float,
    wheelDeg: Float,
    headlightBlink: Boolean,
    kidsInside: Int,
    driverWaveAngle: Float,
    driverWaving: Boolean
) {
    val left = centerX - width * 0.5f
    val top = bottomY - height
    val strokeW = 4.dp.toPx()

    // Soft ground shadow
    drawOval(
        color = SoftShadow,
        topLeft = Offset(left + width * 0.04f, bottomY - height * 0.06f),
        size = Size(width * 0.92f, height * 0.14f)
    )

    // Back canopy (rounded black top)
    val canopyPath = Path().apply {
        moveTo(left + width * 0.08f, top + height * 0.42f)
        quadraticTo(left + width * 0.07f, top + height * 0.04f, left + width * 0.34f, top + height * 0.04f)
        lineTo(left + width * 0.66f, top + height * 0.04f)
        quadraticTo(left + width * 0.84f, top + height * 0.05f, left + width * 0.86f, top + height * 0.36f)
        lineTo(left + width * 0.08f, top + height * 0.42f)
        close()
    }
    drawPath(canopyPath, BrandBlack)

    // White interior window backing so kids & driver pop cleanly
    drawRoundRect(
        color = BrandWhite,
        topLeft = Offset(left + width * 0.15f, top + height * 0.14f),
        size = Size(width * 0.62f, height * 0.38f),
        cornerRadius = CornerRadius(width * 0.06f, width * 0.06f)
    )

    // Small school kids seated safely fully inside the back seat
    val kidRadius = height * 0.075f
    val kidsCount = kidsInside.coerceIn(0, 3)
    for (k in 0 until kidsCount) {
        val kx = left + width * (0.24f + k * 0.115f)
        val ky = top + height * 0.33f
        // White uniform shoulder
        drawRoundRect(
            color = BrandWhite,
            topLeft = Offset(kx - kidRadius * 0.95f, ky + kidRadius * 0.55f),
            size = Size(kidRadius * 1.9f, kidRadius * 1.3f),
            cornerRadius = CornerRadius(kidRadius * 0.5f, kidRadius * 0.5f)
        )
        drawRoundRect(
            color = BrandBlack,
            topLeft = Offset(kx - kidRadius * 0.95f, ky + kidRadius * 0.55f),
            size = Size(kidRadius * 1.9f, kidRadius * 1.3f),
            cornerRadius = CornerRadius(kidRadius * 0.5f, kidRadius * 0.5f),
            style = Stroke(2.dp.toPx())
        )
        // Green school tie
        drawLine(
            color = BrandGreen,
            start = Offset(kx, ky + kidRadius * 0.72f),
            end = Offset(kx, ky + kidRadius * 1.35f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Head + hair + smile
        drawCircle(SkinTone, kidRadius, Offset(kx, ky))
        drawArc(HairTone, startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = Offset(kx - kidRadius, ky - kidRadius), size = Size(kidRadius * 2f, kidRadius * 1.45f))
        drawCircle(BrandBlack, kidRadius, Offset(kx, ky), style = Stroke(2.dp.toPx()))
        drawCircle(BrandBlack, kidRadius * 0.14f, Offset(kx + kidRadius * 0.30f, ky + kidRadius * 0.05f))
        drawArc(BrandBlack, startAngle = 20f, sweepAngle = 130f, useCenter = false, topLeft = Offset(kx - kidRadius * 0.1f, ky + kidRadius * 0.1f), size = Size(kidRadius * 0.7f, kidRadius * 0.5f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    }

    // Friendly Indian driver in white shirt on right side
    val dx = left + width * 0.67f
    val dy = top + height * 0.30f
    val dr = height * 0.088f
    drawRoundRect(
        color = BrandWhite,
        topLeft = Offset(dx - dr * 1.0f, dy + dr * 0.55f),
        size = Size(dr * 2.0f, dr * 1.4f),
        cornerRadius = CornerRadius(dr * 0.45f, dr * 0.45f)
    )
    drawCircle(SkinTone, dr, Offset(dx, dy))
    drawArc(HairTone, startAngle = 175f, sweepAngle = 190f, useCenter = true, topLeft = Offset(dx - dr, dy - dr), size = Size(dr * 2f, dr * 1.4f))
    drawCircle(BrandBlack, dr, Offset(dx, dy), style = Stroke(2.2.dp.toPx()))
    drawCircle(BrandBlack, dr * 0.14f, Offset(dx + dr * 0.32f, dy + dr * 0.02f))
    drawArc(BrandBlack, startAngle = 10f, sweepAngle = 150f, useCenter = false, topLeft = Offset(dx - dr * 0.1f, dy + dr * 0.1f), size = Size(dr * 0.8f, dr * 0.55f), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))

    // Driver arm waving or resting cleanly on handlebar
    if (driverWaving) {
        rotate(driverWaveAngle, pivot = Offset(dx + dr * 0.6f, dy + dr * 0.9f)) {
            drawLine(SkinTone, Offset(dx + dr * 0.6f, dy + dr * 0.9f), Offset(dx + dr * 1.4f, dy - dr * 0.45f), 6.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(SkinTone, dr * 0.32f, Offset(dx + dr * 1.45f, dy - dr * 0.5f))
        }
    } else {
        drawLine(SkinTone, Offset(dx + dr * 0.45f, dy + dr * 1.05f), Offset(dx + dr * 1.15f, dy + dr * 1.35f), 5.dp.toPx(), cap = StrokeCap.Round)
    }

    // Yellow rounded lower body
    val bodyPath = Path().apply {
        moveTo(left + width * 0.06f, top + height * 0.42f)
        lineTo(left + width * 0.78f, top + height * 0.42f)
        quadraticTo(left + width * 0.93f, top + height * 0.44f, left + width * 0.94f, top + height * 0.64f)
        lineTo(left + width * 0.94f, bottomY - height * 0.14f)
        lineTo(left + width * 0.06f, bottomY - height * 0.14f)
        close()
    }
    drawPath(bodyPath, BrandYellow)

    // Crisp white trim stripe + green brand stripe
    drawRect(
        color = BrandWhite,
        topLeft = Offset(left + width * 0.06f, top + height * 0.54f),
        size = Size(width * 0.87f, height * 0.065f)
    )
    drawRect(
        color = BrandGreen,
        topLeft = Offset(left + width * 0.06f, top + height * 0.605f),
        size = Size(width * 0.87f, height * 0.075f)
    )

    // Side panel outline
    drawPath(bodyPath, BrandBlack, style = Stroke(strokeW, join = StrokeJoin.Round))

    // Center canopy divider bar
    drawLine(
        color = BrandBlack,
        start = Offset(left + width * 0.55f, top + height * 0.08f),
        end = Offset(left + width * 0.55f, top + height * 0.46f),
        strokeWidth = 3.5.dp.toPx()
    )

    // "AUTO SATHI" lettering cleanly on yellow side panel
    val sidePaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
        textAlign = NativePaint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = (height * 0.115f).coerceAtLeast(10f)
        color = android.graphics.Color.parseColor("#17191F")
    }
    drawContext.canvas.nativeCanvas.drawText(
        "AUTO SATHI",
        left + width * 0.44f,
        top + height * 0.80f,
        sidePaint
    )

    // Round front headlight + optional cheerful blink glow
    val hlCenter = Offset(left + width * 0.93f, top + height * 0.56f)
    if (headlightBlink) {
        drawCircle(BrandWhite.copy(alpha = 0.72f), height * 0.16f, hlCenter)
        drawCircle(BrandYellow.copy(alpha = 0.50f), height * 0.24f, hlCenter)
    }
    drawCircle(BrandWhite, height * 0.068f, hlCenter)
    drawCircle(BrandBlack, height * 0.068f, hlCenter, style = Stroke(3.dp.toPx()))

    // Wheels (back & front) with spinning hub spokes
    val wheelR = height * 0.155f
    drawAutoWheel(Offset(left + width * 0.23f, bottomY - wheelR), wheelR, wheelDeg)
    drawAutoWheel(Offset(left + width * 0.77f, bottomY - wheelR), wheelR, wheelDeg)
}

private fun DrawScope.drawAutoWheel(center: Offset, radius: Float, deg: Float) {
    drawCircle(BrandBlack, radius, center)
    drawCircle(BrandWhite, radius * 0.52f, center)
    rotate(deg, center) {
        for (a in listOf(0f, 90f, 180f, 270f)) {
            rotate(a, center) {
                drawLine(
                    color = BrandBlack,
                    start = Offset(center.x, center.y - radius * 0.46f),
                    end = Offset(center.x, center.y + radius * 0.46f),
                    strokeWidth = 2.4.dp.toPx()
                )
            }
        }
    }
    drawCircle(BrandYellow, radius * 0.20f, center)
    drawCircle(BrandBlack, radius * 0.20f, center, style = Stroke(2.dp.toPx()))
}

private fun DrawScope.drawSchoolKidStanding(
    cx: Float,
    footY: Float,
    unit: Float,
    waveAngle: Float,
    alpha: Float,
    tieSide: Int
) {
    val headR = unit * 0.34f
    val torsoTop = footY - unit * 1.45f
    val headCenterY = torsoTop - headR * 0.92f

    // Yellow-black backpack behind torso
    drawRoundRect(
        color = BrandYellow.copy(alpha = alpha),
        topLeft = Offset(cx - headR * (0.95f * tieSide + 0.1f), torsoTop + unit * 0.08f),
        size = Size(unit * 0.45f, unit * 0.62f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(cx - headR * (0.95f * tieSide + 0.1f), torsoTop + unit * 0.08f),
        size = Size(unit * 0.45f, unit * 0.62f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(2.2.dp.toPx())
    )

    // Legs
    drawLine(BrandBlack.copy(alpha = alpha), Offset(cx - unit * 0.15f, torsoTop + unit * 0.85f), Offset(cx - unit * 0.18f, footY), 4.dp.toPx(), cap = StrokeCap.Round)
    drawLine(BrandBlack.copy(alpha = alpha), Offset(cx + unit * 0.15f, torsoTop + unit * 0.85f), Offset(cx + unit * 0.18f, footY), 4.dp.toPx(), cap = StrokeCap.Round)

    // White uniform shirt
    drawRoundRect(
        color = BrandWhite.copy(alpha = alpha),
        topLeft = Offset(cx - unit * 0.32f, torsoTop),
        size = Size(unit * 0.64f, unit * 0.88f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(cx - unit * 0.32f, torsoTop),
        size = Size(unit * 0.64f, unit * 0.88f),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(2.4.dp.toPx())
    )

    // Green tie
    drawLine(
        color = BrandGreen.copy(alpha = alpha),
        start = Offset(cx, torsoTop + unit * 0.08f),
        end = Offset(cx, torsoTop + unit * 0.48f),
        strokeWidth = 3.5.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Waving hand toward driver (left)
    rotate(waveAngle, pivot = Offset(cx - unit * 0.30f, torsoTop + unit * 0.22f)) {
        drawLine(
            color = SkinTone.copy(alpha = alpha),
            start = Offset(cx - unit * 0.30f, torsoTop + unit * 0.22f),
            end = Offset(cx - unit * 0.56f, torsoTop - unit * 0.26f),
            strokeWidth = 4.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(SkinTone.copy(alpha = alpha), unit * 0.11f, Offset(cx - unit * 0.56f, torsoTop - unit * 0.28f))
    }

    // Head, hair & cheerful face
    drawCircle(SkinTone.copy(alpha = alpha), headR, Offset(cx, headCenterY))
    drawArc(
        color = HairTone.copy(alpha = alpha),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(cx - headR, headCenterY - headR),
        size = Size(headR * 2f, headR * 1.38f)
    )
    drawCircle(BrandBlack.copy(alpha = alpha), headR, Offset(cx, headCenterY), style = Stroke(2.4.dp.toPx()))
    drawCircle(BrandBlack.copy(alpha = alpha), headR * 0.14f, Offset(cx - headR * 0.26f, headCenterY + headR * 0.05f))
    drawCircle(BrandBlack.copy(alpha = alpha), headR * 0.14f, Offset(cx + headR * 0.26f, headCenterY + headR * 0.05f))
    drawArc(
        color = BrandBlack.copy(alpha = alpha),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(cx - headR * 0.32f, headCenterY + headR * 0.10f),
        size = Size(headR * 0.64f, headR * 0.45f),
        style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawGreenCheckBadge(center: Offset, radius: Float, alpha: Float) {
    if (radius < 2f) return
    drawCircle(BrandWhite.copy(alpha = alpha), radius * 1.18f, center)
    drawCircle(BrandGreen.copy(alpha = alpha), radius, center)
    drawCircle(BrandBlack.copy(alpha = alpha), radius, center, style = Stroke(2.2.dp.toPx()))
    val check = Path().apply {
        moveTo(center.x - radius * 0.42f, center.y + radius * 0.02f)
        lineTo(center.x - radius * 0.10f, center.y + radius * 0.34f)
        lineTo(center.x + radius * 0.45f, center.y - radius * 0.30f)
    }
    drawPath(check, BrandWhite.copy(alpha = alpha), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}
