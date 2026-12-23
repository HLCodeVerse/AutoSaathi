package com.example.ui.screens

import android.graphics.Paint as NativePaint
import android.graphics.Typeface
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.SplashAudioPlayer
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// Strict Auto Sathi brand palette
private val BrandYellow = Color(0xFFFFB800)
private val BrandBlack = Color(0xFF17191F)
private val BrandWhite = Color(0xFFFFFFFF)
private val BrandGreen = Color(0xFF0E8A4F)

// Soft natural tones strictly for skin, hair, and subtle contact shadows
private val SkinTone = Color(0xFFE3A77C)
private val SkinShade = Color(0xFFC98B62)
private val HairTone = Color(0xFF231F20)
private val SoftShadow = Color(0x2817191F)

private val EaseOutBack = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
private val EaseOutCubic = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val EaseInOutCubic = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
private val EaseOutQuint = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * 8-second vertical 9:16 2D/2.5D cartoon animated splash screen aligned to SplashAudioPlayer:
 * - 0.0–2.0s: White sky -> centered yellow circle -> road draws in -> 3-layer Odisha town pops up
 * - 2.0–4.0s: Auto Sathi rickshaw drives in with bouncing body, spinning spoked wheels,
 *             dust puffs, horn-synced headlight blinks, driver & 3 kids safely seated inside
 * - 4.0–6.0s: Auto brakes smoothly beside the school gate; 3 kids step continuously out of
 *             the auto doorway onto the pavement, wave; driver waves back; green checks pop
 * - 6.0–8.0s: Smooth yellow wash -> auto glides center -> "AUTO SATHI" bounces in with
 *             crisp white outline, sparkles & green underline -> tagline -> holds steady 1s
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

    val t = progress.value // 0f..1f maps directly to 0.0s..8.0s

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (t > 0.80f) BrandYellow else BrandWhite)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun seg(start: Float, end: Float): Float = ((t - start) / (end - start)).coerceIn(0f, 1f)

            // Phase timings
            val circleP = EaseOutCubic.transform(seg(0.00f, 0.14f))
            val roadP = EaseOutCubic.transform(seg(0.05f, 0.19f))
            val bgTownP = EaseOutBack.transform(seg(0.08f, 0.21f))
            val midTownP = EaseOutBack.transform(seg(0.11f, 0.23f))
            val schoolP = EaseOutBack.transform(seg(0.14f, 0.25f))

            // Smooth driving motion (1.92s -> 4.16s) with gentle deceleration into gate stop
            val driveP = EaseOutQuint.transform(seg(0.24f, 0.52f))
            val parallaxScroll = driveP * w * 0.44f

            // Camera push-in (0-2s) and pull-back (6-6.8s)
            val pushIn = 1f + 0.045f * EaseOutCubic.transform(seg(0.04f, 0.24f)) -
                0.045f * EaseInOutCubic.transform(seg(0.74f, 0.85f))

            // Yellow studio wash transition (6.0s -> 6.55s)
            val yellowWash = EaseInOutCubic.transform(seg(0.745f, 0.815f))
            val sceneAlpha = (1f - yellowWash * 1.18f).coerceIn(0f, 1f)

            // Unified world geometry inside the camera transform (prevents wheel/foot sliding)
            val roadY = h * 0.65f
            val roadHeight = h * 0.14f
            val pavementTopY = roadY - h * 0.032f
            val curbLineY = roadY

            // Auto geometry shared between street stop & stepping-out kids
            val streetAutoW = w * 0.54f
            val streetAutoH = streetAutoW * 0.64f
            val stopAutoCenterX = w * 0.36f
            val autoCenterXStreet = -streetAutoW * 0.65f + (stopAutoCenterX + streetAutoW * 0.65f) * driveP
            val autoGroundYStreet = roadY + roadHeight * 0.48f

            // Sky
            drawRect(color = BrandWhite)

            // Expanding morning sun / backdrop circle -> expands cleanly into solid BrandYellow
            val maxR = hypot(w, h) * 0.62f
            if (circleP > 0f && yellowWash < 1f) {
                val baseR = minOf(w, h) * 0.36f * circleP
                val cy = h * 0.34f
                drawCircle(
                    color = BrandYellow,
                    radius = baseR,
                    center = Offset(w * 0.5f, cy)
                )
            }

            // World-space street scene (all layers share pushIn transform so nothing slips!)
            if (sceneAlpha > 0.01f) {
                withTransform({
                    scale(pushIn, pushIn, Offset(w * 0.5f, roadY - h * 0.05f))
                }) {
                    // Layer 1: Clouds (slowest parallax)
                    if (bgTownP > 0f) {
                        val cShift = parallaxScroll * 0.18f
                        drawCartoonCloud(w * 0.24f - cShift * 0.5f, h * 0.19f, w * 0.13f * bgTownP, sceneAlpha)
                        drawCartoonCloud(w * 0.78f - cShift * 0.4f, h * 0.15f, w * 0.15f * bgTownP, sceneAlpha)
                        drawCartoonCloud(w * 1.06f - cShift * 0.45f, h * 0.24f, w * 0.11f * bgTownP, sceneAlpha)
                    }

                    // Layer 2: Distant Odisha houses & gracefully arching coconut trees
                    if (midTownP > 0f) {
                        val mShift = parallaxScroll * 0.44f
                        drawCoconutTree(w * 0.14f - mShift, pavementTopY, h * 0.155f * midTownP, t, sceneAlpha)
                        drawOdishaHouse(w * 0.29f - mShift, pavementTopY, w * 0.19f, h * 0.095f, midTownP, sceneAlpha)
                        drawOdishaHouse(w * 0.52f - mShift, pavementTopY, w * 0.17f, h * 0.088f, midTownP, sceneAlpha)
                        drawCoconutTree(w * 0.66f - mShift, pavementTopY, h * 0.14f * midTownP, t + 0.35f, sceneAlpha)
                        drawCoconutTree(w * 1.04f - mShift, pavementTopY, h * 0.16f * midTownP, t + 0.65f, sceneAlpha)
                    }

                    // Layer 3: School building with arched gate (stops cleanly right of auto at ~0.73w)
                    val schoolTargetX = w * 0.74f
                    val schoolX = w * (1.02f - 0.28f * driveP)
                    val bellRing = if (t in 0.58f..0.68f) sin((t - 0.58f) * 85.0).toFloat() else 0f
                    if (schoolP > 0f) {
                        drawSchoolWithGate(
                            cx = schoolX.coerceAtLeast(schoolTargetX),
                            groundY = pavementTopY,
                            width = w * 0.39f,
                            height = h * 0.21f,
                            scaleP = schoolP,
                            bellShake = bellRing,
                            t = t,
                            alpha = sceneAlpha
                        )
                    }

                    // Lush green roadside bushes
                    if (midTownP > 0f) {
                        val bShift = parallaxScroll * 0.62f
                        drawBushCluster(w * 0.09f - bShift, pavementTopY, w * 0.085f * midTownP, sceneAlpha)
                        drawBushCluster(w * 0.44f - bShift, pavementTopY, w * 0.072f * midTownP, sceneAlpha)
                        drawBushCluster(schoolX + w * 0.20f, pavementTopY, w * 0.068f * schoolP, sceneAlpha)
                    }

                    // Pavement & black road drawn left-to-right during 0-2s
                    if (roadP > 0f) {
                        val drawW = w * roadP
                        // Raised white sidewalk
                        drawRect(
                            color = BrandWhite.copy(alpha = sceneAlpha),
                            topLeft = Offset(0f, pavementTopY),
                            size = Size(drawW, curbLineY - pavementTopY)
                        )
                        drawLine(
                            color = BrandBlack.copy(alpha = sceneAlpha),
                            start = Offset(0f, pavementTopY),
                            end = Offset(drawW, pavementTopY),
                            strokeWidth = 3.dp.toPx()
                        )
                        drawLine(
                            color = BrandBlack.copy(alpha = sceneAlpha),
                            start = Offset(0f, curbLineY),
                            end = Offset(drawW, curbLineY),
                            strokeWidth = 3.5.dp.toPx()
                        )
                        // Asphalt black road
                        drawRect(
                            color = BrandBlack.copy(alpha = sceneAlpha),
                            topLeft = Offset(0f, curbLineY),
                            size = Size(drawW, roadHeight)
                        )
                        // Crisp white dashed lane marks
                        val dashW = w * 0.11f
                        val dashGap = w * 0.085f
                        val step = dashW + dashGap
                        val dashOffset = -(parallaxScroll * 1.15f) % step
                        var x = dashOffset - step
                        while (x < drawW) {
                            val cs = x.coerceAtLeast(0f)
                            val ce = (x + dashW).coerceAtMost(drawW)
                            if (ce > cs) {
                                drawRoundRect(
                                    color = BrandWhite.copy(alpha = sceneAlpha),
                                    topLeft = Offset(cs, curbLineY + roadHeight * 0.47f),
                                    size = Size(ce - cs, roadHeight * 0.09f),
                                    cornerRadius = CornerRadius(8f, 8f)
                                )
                            }
                            x += step
                        }
                        // Foreground green grass band
                        drawRect(
                            color = BrandGreen.copy(alpha = sceneAlpha),
                            topLeft = Offset(0f, curbLineY + roadHeight),
                            size = Size(drawW, h - (curbLineY + roadHeight))
                        )
                    }

                    // Compute each kid's smooth exit progress (k = 0 exits first, rightmost -> closest to gate)
                    val exitTimings = listOf(0.525f to 0.585f, 0.555f to 0.615f, 0.585f to 0.645f)
                    val kidExitPs = exitTimings.map { (s, e) -> EaseOutCubic.transform(seg(s, e)) }
                    val kidsStillSeated = kidExitPs.count { it <= 0.02f }

                    // Subtle dust puffs trailing behind wheels while driving
                    val driving = t in 0.24f..0.51f
                    if (driving) {
                        val fadeOut = if (t > 0.45f) (0.51f - t) / 0.06f else 1f
                        drawDustPuffs(
                            origin = Offset(autoCenterXStreet - streetAutoW * 0.46f, autoGroundYStreet),
                            t = t,
                            scale = streetAutoW * 0.085f,
                            alpha = sceneAlpha * fadeOut
                        )
                    }

                    // Draw the auto in street-space while the scene is visible (zero slip with road!)
                    val bounce = if (driving) abs(sin(t * 52.0)).toFloat() * (streetAutoH * 0.026f) else 0f
                    val brakeDip = when {
                        t in 0.47f..0.515f -> sin(((t - 0.47f) / 0.045f) * PI).toFloat() * 2.4f
                        else -> 0f
                    }
                    val wheelDeg = driveP * 1120f
                    val headlightOn = (t in 0.400f..0.422f) || (t in 0.432f..0.456f)
                    val waveActive = t in 0.59f..0.75f
                    val waveAngle = if (waveActive) sin((t - 0.59f) * 34.0).toFloat() * 24f else 0f
                    val driverWaves = t in 0.60f..0.75f

                    if (t >= 0.24f && t < 0.75f) {
                        drawAutoRickshaw(
                            centerX = autoCenterXStreet,
                            bottomY = autoGroundYStreet - bounce,
                            width = streetAutoW,
                            height = streetAutoH,
                            wheelDeg = wheelDeg,
                            bodyTiltDeg = brakeDip,
                            headlightBlink = headlightOn,
                            kidsInsideAlpha = listOf(
                                if (kidExitPs[2] <= 0.02f) 1f else 0f,
                                if (kidExitPs[1] <= 0.02f) 1f else 0f,
                                if (kidExitPs[0] <= 0.02f) 1f else 0f
                            ),
                            driverWaveAngle = if (driverWaves) waveAngle else 0f,
                            driverWaving = driverWaves,
                            showShadow = true,
                            shadowAlpha = sceneAlpha,
                            blinkEyes = t in 0.675f..0.692f
                        )
                    }

                    // Kids stepping smoothly along a continuous arc from the auto's side opening
                    // onto the pavement right beside the school gate (zero teleporting!)
                    val doorOriginX = stopAutoCenterX + streetAutoW * 0.02f
                    val doorOriginY = autoGroundYStreet - streetAutoH * 0.16f
                    val landingBaseX = w * 0.64f
                    val landingSpacing = w * 0.078f
                    val footLandingY = pavementTopY + (curbLineY - pavementTopY) * 0.62f
                    val checkStart = 0.645f

                    for (k in 0..2) {
                        val kp = kidExitPs[k]
                        if (kp > 0.02f) {
                            val targetX = landingBaseX + (2 - k) * landingSpacing
                            val arcX = doorOriginX + (targetX - doorOriginX) * kp
                            val hopLift = sin(kp * PI).toFloat() * h * 0.028f
                            val arcY = doorOriginY + (footLandingY - doorOriginY) * kp - hopLift
                            val scaleKid = 0.72f + 0.28f * kp
                            val kidWaving = waveActive && kp > 0.85f
                            val kWave = if (kidWaving) sin((t - 0.59f) * 34.0 + k * 0.7).toFloat() * 26f else 0f
                            val eyeBlink = t in (0.68f + k * 0.015f)..(0.696f + k * 0.015f)

                            drawSchoolKidStanding(
                                cx = arcX,
                                footY = arcY,
                                unit = w * 0.066f * scaleKid,
                                waveAngle = kWave,
                                isWaving = kidWaving,
                                hairStyle = k,
                                alpha = (kp * 3.5f).coerceAtMost(1f) * sceneAlpha,
                                blinkEyes = eyeBlink
                            )

                            // Crisp green check badge popping above each child
                            val cpRaw = ((t - (checkStart + k * 0.032f)) / 0.055f).coerceIn(0f, 1f)
                            val cp = EaseOutBack.transform(cpRaw)
                            if (cp > 0f) {
                                drawGreenCheckBadge(
                                    center = Offset(targetX, footLandingY - w * 0.168f),
                                    radius = w * 0.028f * cp,
                                    alpha = sceneAlpha
                                )
                            }
                        }
                    }

                    // Prevent unused variable warning while keeping exit count clear
                    @Suppress("UNUSED_EXPRESSION")
                    kidsStillSeated
                }
            }

            // Smooth centered yellow wash expanding to cover the whole frame (6.0s -> 6.52s)
            if (yellowWash > 0f) {
                drawCircle(
                    color = BrandYellow,
                    radius = maxR * (0.28f + 0.92f * yellowWash),
                    center = Offset(w * 0.5f, h * 0.5f)
                )
            }

            // Finale hero auto gliding seamlessly from its street position to dead center
            if (t >= 0.75f) {
                val finP = EaseInOutCubic.transform(seg(0.75f, 0.855f))
                val heroAutoW = streetAutoW + (w * 0.62f - streetAutoW) * finP
                val heroAutoH = heroAutoW * 0.64f
                val heroCX = stopAutoCenterX + (w * 0.5f - stopAutoCenterX) * finP
                val heroBottomY = autoGroundYStreet + (h * 0.605f - autoGroundYStreet) * finP
                val kidsFadeIn = EaseOutCubic.transform(seg(0.79f, 0.855f))

                // Soft yellow-scene contact oval beneath auto
                drawOval(
                    color = BrandBlack.copy(alpha = 0.16f * finP),
                    topLeft = Offset(heroCX - heroAutoW * 0.42f, heroBottomY - heroAutoH * 0.05f),
                    size = Size(heroAutoW * 0.84f, heroAutoH * 0.11f)
                )

                drawAutoRickshaw(
                    centerX = heroCX,
                    bottomY = heroBottomY,
                    width = heroAutoW,
                    height = heroAutoH,
                    wheelDeg = 1120f,
                    bodyTiltDeg = 0f,
                    headlightBlink = false,
                    kidsInsideAlpha = listOf(kidsFadeIn, kidsFadeIn, kidsFadeIn),
                    driverWaveAngle = 0f,
                    driverWaving = false,
                    showShadow = false,
                    shadowAlpha = 0f,
                    blinkEyes = false
                )
            }

            // Finale Logo Lockup (6.24s -> 7.0s, held 100% crisp steady from 7.0s -> 8.0s)
            if (t >= 0.78f) {
                val logoP = EaseOutBack.transform(seg(0.785f, 0.86f))
                val underlineP = EaseOutCubic.transform(seg(0.825f, 0.87f))
                val taglineP = EaseOutCubic.transform(seg(0.835f, 0.875f))
                val sparkleP = seg(0.795f, 0.875f)

                // Safe area strictly within central 80% width, top >= 10%, bottom <= 85%
                val titleY = h * 0.275f - (1f - logoP.coerceAtMost(1.06f)) * h * 0.035f
                val fontSizePx = (w * 0.132f).coerceAtMost(156f)
                val scaledTextSize = fontSizePx * logoP.coerceAtLeast(0.01f)

                val outlinePaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                    textAlign = NativePaint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = scaledTextSize
                    letterSpacing = 0.03f
                    style = NativePaint.Style.STROKE
                    strokeWidth = scaledTextSize * 0.22f
                    strokeCap = NativePaint.Cap.ROUND
                    strokeJoin = NativePaint.Join.ROUND
                    color = android.graphics.Color.WHITE
                }
                val fillPaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                    textAlign = NativePaint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = scaledTextSize
                    letterSpacing = 0.03f
                    style = NativePaint.Style.FILL
                    color = android.graphics.Color.parseColor("#17191F")
                }

                // Crisp thick white outline first, solid heavy rounded black letters on top
                drawContext.canvas.nativeCanvas.drawText("AUTO SATHI", w * 0.5f, titleY, outlinePaint)
                drawContext.canvas.nativeCanvas.drawText("AUTO SATHI", w * 0.5f, titleY, fillPaint)

                // Animated sparkle stars synced with sparkle chime (6.3–7.0s)
                if (sparkleP > 0f) {
                    val starAlpha = (1f - (sparkleP - 0.65f).coerceAtLeast(0f) / 0.35f * 0.25f).coerceIn(0f, 1f)
                    val s1 = EaseOutBack.transform((sparkleP / 0.55f).coerceIn(0f, 1f))
                    val s2 = EaseOutBack.transform(((sparkleP - 0.18f) / 0.55f).coerceIn(0f, 1f))
                    drawSparkleStar(Offset(w * 0.15f, titleY - fontSizePx * 0.85f), w * 0.034f * s1, BrandWhite.copy(alpha = starAlpha))
                    drawSparkleStar(Offset(w * 0.86f, titleY - fontSizePx * 0.72f), w * 0.030f * s2, BrandWhite.copy(alpha = starAlpha))
                    drawSparkleStar(Offset(w * 0.83f, titleY + fontSizePx * 0.12f), w * 0.021f * s1, BrandGreen.copy(alpha = starAlpha))
                    drawSparkleStar(Offset(w * 0.19f, titleY + fontSizePx * 0.22f), w * 0.020f * s2, BrandGreen.copy(alpha = starAlpha))
                }

                // Green underline swipe left-to-right
                if (underlineP > 0f) {
                    val totalW = w * 0.56f
                    val startX = w * 0.5f - totalW * 0.5f
                    val lineY = titleY + fontSizePx * 0.29f
                    drawLine(
                        color = BrandGreen,
                        start = Offset(startX, lineY),
                        end = Offset(startX + totalW * underlineP, lineY),
                        strokeWidth = fontSizePx * 0.115f,
                        cap = StrokeCap.Round
                    )
                }

                // Tagline below auto: "Safe Ride. Happy Parents."
                if (taglineP > 0f) {
                    val tagY = h * 0.705f + (1f - taglineP) * h * 0.024f
                    val tagSize = (w * 0.054f).coerceAtMost(58f)
                    val tagPaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                        textAlign = NativePaint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textSize = tagSize
                        alpha = (taglineP * 255).toInt().coerceIn(0, 255)
                        color = android.graphics.Color.parseColor("#17191F")
                    }
                    drawContext.canvas.nativeCanvas.drawText("Safe Ride. Happy Parents.", w * 0.5f, tagY, tagPaint)

                    // Tiny green safety accents flanking tagline inside central 80% safe width
                    drawCircle(BrandGreen.copy(alpha = taglineP), w * 0.011f, Offset(w * 0.135f, tagY - tagSize * 0.34f))
                    drawCircle(BrandGreen.copy(alpha = taglineP), w * 0.011f, Offset(w * 0.865f, tagY - tagSize * 0.34f))
                }
            }
        }

        // Skip button inside top-right safe area (48dp min touch target)
        Surface(
            onClick = onFinish,
            shape = RoundedCornerShape(999.dp),
            color = BrandWhite.copy(alpha = 0.9f),
            border = BorderStroke(1.5.dp, BrandBlack.copy(alpha = 0.14f)),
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
    if (radius < 4f) return
    val cWhite = BrandWhite.copy(alpha = alpha)
    val cBlack = BrandBlack.copy(alpha = alpha * 0.6f)
    drawCircle(cWhite, radius * 0.50f, Offset(cx - radius * 0.44f, cy + radius * 0.14f))
    drawCircle(cWhite, radius * 0.64f, Offset(cx, cy))
    drawCircle(cWhite, radius * 0.46f, Offset(cx + radius * 0.46f, cy + radius * 0.15f))
    drawRoundRect(
        color = cWhite,
        topLeft = Offset(cx - radius * 0.72f, cy + radius * 0.12f),
        size = Size(radius * 1.44f, radius * 0.48f),
        cornerRadius = CornerRadius(radius * 0.24f, radius * 0.24f)
    )
    drawLine(
        color = cBlack,
        start = Offset(cx - radius * 0.66f, cy + radius * 0.6f),
        end = Offset(cx + radius * 0.66f, cy + radius * 0.6f),
        strokeWidth = 2.6.dp.toPx(),
        cap = StrokeCap.Round
    )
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
    if (hw < 6f) return
    val left = cx - hw / 2f
    val top = groundY - hh
    val strokeW = 3.dp.toPx()

    // Front wall
    drawRoundRect(
        color = BrandWhite.copy(alpha = alpha),
        topLeft = Offset(left, top + hh * 0.32f),
        size = Size(hw, hh * 0.68f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(left, top + hh * 0.32f),
        size = Size(hw, hh * 0.68f),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(strokeW)
    )

    // Pitched yellow roof with overhanging eaves
    val roof = Path().apply {
        moveTo(left - hw * 0.11f, top + hh * 0.38f)
        lineTo(cx, top)
        lineTo(left + hw * 1.11f, top + hh * 0.38f)
        close()
    }
    drawPath(roof, color = BrandYellow.copy(alpha = alpha))
    drawPath(roof, color = BrandBlack.copy(alpha = alpha), style = Stroke(strokeW, join = StrokeJoin.Round))

    // Green door
    drawRoundRect(
        color = BrandGreen.copy(alpha = alpha),
        topLeft = Offset(left + hw * 0.20f, groundY - hh * 0.38f),
        size = Size(hw * 0.26f, hh * 0.38f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(left + hw * 0.20f, groundY - hh * 0.38f),
        size = Size(hw * 0.26f, hh * 0.38f),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(strokeW * 0.72f)
    )

    // Cozy square window
    val wx = left + hw * 0.58f
    val wy = groundY - hh * 0.44f
    val ws = hw * 0.22f
    drawRoundRect(BrandYellow.copy(alpha = alpha * 0.9f), Offset(wx, wy), Size(ws, ws), CornerRadius(4f, 4f))
    drawRoundRect(BrandBlack.copy(alpha = alpha), Offset(wx, wy), Size(ws, ws), CornerRadius(4f, 4f), style = Stroke(strokeW * 0.65f))
    drawLine(BrandBlack.copy(alpha = alpha), Offset(wx + ws * 0.5f, wy), Offset(wx + ws * 0.5f, wy + ws), strokeW * 0.55f)
    drawLine(BrandBlack.copy(alpha = alpha), Offset(wx, wy + ws * 0.5f), Offset(wx + ws, wy + ws * 0.5f), strokeW * 0.55f)
}

private fun DrawScope.drawCoconutTree(
    baseX: Float,
    groundY: Float,
    height: Float,
    t: Float,
    alpha: Float
) {
    if (height < 10f) return
    val sway = sin(t * 4.2).toFloat() * height * 0.025f
    val topX = baseX + height * 0.08f + sway
    val topY = groundY - height

    // Gently curving tapered trunk
    val trunk = Path().apply {
        moveTo(baseX - height * 0.048f, groundY)
        quadraticTo(baseX + height * 0.07f, groundY - height * 0.52f, topX - height * 0.022f, topY)
        lineTo(topX + height * 0.022f, topY)
        quadraticTo(baseX + height * 0.13f, groundY - height * 0.52f, baseX + height * 0.048f, groundY)
        close()
    }
    drawPath(trunk, color = BrandBlack.copy(alpha = alpha))

    // Gracefully arching symmetric palm fronds radiating left & right
    val frondSpecs = listOf(
        // (horizontal reach fraction, lift fraction, droop fraction)
        Triple(-0.34f, -0.10f, 0.12f),
        Triple(-0.28f, -0.22f, 0.02f),
        Triple(-0.14f, -0.25f, -0.05f),
        Triple(0.14f, -0.25f, -0.05f),
        Triple(0.28f, -0.22f, 0.02f),
        Triple(0.34f, -0.10f, 0.12f)
    )
    for ((dxFrac, midLiftFrac, tipDroopFrac) in frondSpecs) {
        val tipX = topX + height * dxFrac + sway * 0.5f
        val tipY = topY + height * tipDroopFrac
        val ctrlX = topX + height * dxFrac * 0.58f
        val ctrlY = topY + height * midLiftFrac
        val leaf = Path().apply {
            moveTo(topX, topY)
            quadraticTo(ctrlX, ctrlY, tipX, tipY)
            quadraticTo(ctrlX, ctrlY + height * 0.095f, topX, topY + height * 0.02f)
            close()
        }
        drawPath(leaf, color = BrandGreen.copy(alpha = alpha))
        drawPath(leaf, color = BrandBlack.copy(alpha = alpha), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
    }

    // Small cluster of 3 coconuts tucked beneath crown
    val cr = height * 0.036f
    drawCircle(BrandBlack.copy(alpha = alpha), cr, Offset(topX - cr * 0.7f, topY + cr * 0.8f))
    drawCircle(BrandBlack.copy(alpha = alpha), cr, Offset(topX + cr * 0.7f, topY + cr * 0.8f))
    drawCircle(BrandYellow.copy(alpha = alpha * 0.85f), cr * 0.9f, Offset(topX, topY + cr * 1.15f))
    drawCircle(BrandBlack.copy(alpha = alpha), cr * 0.9f, Offset(topX, topY + cr * 1.15f), style = Stroke(2.dp.toPx()))
}

private fun DrawScope.drawSchoolWithGate(
    cx: Float,
    groundY: Float,
    width: Float,
    height: Float,
    scaleP: Float,
    bellShake: Float,
    t: Float,
    alpha: Float
) {
    val sw = width * scaleP
    val sh = height * scaleP
    if (sw < 12f) return
    val left = cx - sw * 0.5f
    val top = groundY - sh
    val strokeW = 3.2.dp.toPx()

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

    // Green roof cornice
    drawRoundRect(
        color = BrandGreen.copy(alpha = alpha),
        topLeft = Offset(left - sw * 0.04f, top + sh * 0.12f),
        size = Size(sw * 1.08f, sh * 0.13f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(left - sw * 0.04f, top + sh * 0.12f),
        size = Size(sw * 1.08f, sh * 0.13f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(strokeW)
    )

    // Gently waving yellow flag on top
    val poleTopY = top - sh * 0.14f
    drawLine(BrandBlack.copy(alpha = alpha), Offset(cx, top + sh * 0.12f), Offset(cx, poleTopY), strokeW)
    val flagWave = sin(t * 7.5).toFloat() * sh * 0.015f
    val flag = Path().apply {
        moveTo(cx, poleTopY)
        lineTo(cx + sw * 0.15f, poleTopY + sh * 0.06f + flagWave)
        lineTo(cx, poleTopY + sh * 0.12f)
        close()
    }
    drawPath(flag, color = BrandYellow.copy(alpha = alpha))
    drawPath(flag, color = BrandBlack.copy(alpha = alpha), style = Stroke(2.2.dp.toPx(), join = StrokeJoin.Round))

    // Classroom windows
    for (col in listOf(0.11f, 0.74f)) {
        drawRoundRect(
            color = BrandYellow.copy(alpha = alpha * 0.85f),
            topLeft = Offset(left + sw * col, top + sh * 0.36f),
            size = Size(sw * 0.15f, sh * 0.19f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = BrandBlack.copy(alpha = alpha),
            topLeft = Offset(left + sw * col, top + sh * 0.36f),
            size = Size(sw * 0.15f, sh * 0.19f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(2.2.dp.toPx())
        )
    }

    // "SCHOOL" plaque above the arched gate
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(cx - sw * 0.27f, top + sh * 0.33f),
        size = Size(sw * 0.54f, sh * 0.13f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    val signPaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
        textAlign = NativePaint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = (sh * 0.082f).coerceAtLeast(10f)
        this.alpha = (alpha * 255).toInt()
        color = android.graphics.Color.WHITE
    }
    drawContext.canvas.nativeCanvas.drawText("SCHOOL", cx, top + sh * 0.425f, signPaint)

    // Arched open gate entrance with two neat pillars
    val gateW = sw * 0.34f
    val gateH = sh * 0.46f
    val gateLeft = cx - gateW * 0.5f
    drawRoundRect(
        color = BrandYellow.copy(alpha = alpha * 0.9f),
        topLeft = Offset(gateLeft, groundY - gateH),
        size = Size(gateW, gateH),
        cornerRadius = CornerRadius(gateW * 0.45f, gateW * 0.45f)
    )
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(gateLeft, groundY - gateH),
        size = Size(gateW, gateH),
        cornerRadius = CornerRadius(gateW * 0.45f, gateW * 0.45f),
        style = Stroke(3.dp.toPx())
    )
    // Open iron gate vertical bars on edges
    for (barX in listOf(gateLeft + gateW * 0.14f, gateLeft + gateW * 0.86f)) {
        drawLine(BrandBlack.copy(alpha = alpha), Offset(barX, groundY - gateH * 0.72f), Offset(barX, groundY), 2.2.dp.toPx())
    }

    // Cute swinging school bell above gate right corner during 4.65-5.45s
    val bellPivot = Offset(left + sw * 0.24f, top + sh * 0.62f)
    rotate(bellShake * 22f, bellPivot) {
        drawCircle(BrandYellow.copy(alpha = alpha), sh * 0.036f, Offset(bellPivot.x, bellPivot.y + sh * 0.028f))
        drawCircle(BrandBlack.copy(alpha = alpha), sh * 0.036f, Offset(bellPivot.x, bellPivot.y + sh * 0.028f), style = Stroke(2.dp.toPx()))
    }
}

private fun DrawScope.drawBushCluster(cx: Float, groundY: Float, radius: Float, alpha: Float) {
    if (radius < 4f) return
    val strokeW = 2.4.dp.toPx()
    val g = BrandGreen.copy(alpha = alpha)
    val b = BrandBlack.copy(alpha = alpha)
    drawCircle(g, radius * 0.56f, Offset(cx - radius * 0.48f, groundY - radius * 0.24f))
    drawCircle(g, radius * 0.72f, Offset(cx, groundY - radius * 0.36f))
    drawCircle(g, radius * 0.52f, Offset(cx + radius * 0.48f, groundY - radius * 0.24f))
    drawCircle(b, radius * 0.56f, Offset(cx - radius * 0.48f, groundY - radius * 0.24f), style = Stroke(strokeW))
    drawCircle(b, radius * 0.72f, Offset(cx, groundY - radius * 0.36f), style = Stroke(strokeW))
    drawCircle(b, radius * 0.52f, Offset(cx + radius * 0.48f, groundY - radius * 0.24f), style = Stroke(strokeW))
}

private fun DrawScope.drawDustPuffs(origin: Offset, t: Float, scale: Float, alpha: Float) {
    if (alpha <= 0.02f) return
    for (i in 0..2) {
        val cycle = ((t * 4.8f + i * 0.33f) % 1f)
        val px = origin.x - cycle * scale * 2.9f
        val py = origin.y - cycle * scale * 0.85f - scale * 0.2f
        val pr = scale * (0.42f + cycle * 0.68f)
        drawCircle(BrandWhite.copy(alpha = (1f - cycle) * 0.82f * alpha), pr, Offset(px, py))
    }
}

private fun DrawScope.drawSparkleStar(center: Offset, radius: Float, color: Color) {
    if (radius < 2f) return
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner * 0.35f, center.y - inner * 0.35f, center.x + radius, center.y)
        quadraticTo(center.x + inner * 0.35f, center.y + inner * 0.35f, center.x, center.y + radius)
        quadraticTo(center.x - inner * 0.35f, center.y + inner * 0.35f, center.x - radius, center.y)
        quadraticTo(center.x - inner * 0.35f, center.y - inner * 0.35f, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawAutoRickshaw(
    centerX: Float,
    bottomY: Float,
    width: Float,
    height: Float,
    wheelDeg: Float,
    bodyTiltDeg: Float,
    headlightBlink: Boolean,
    kidsInsideAlpha: List<Float>,
    driverWaveAngle: Float,
    driverWaving: Boolean,
    showShadow: Boolean,
    shadowAlpha: Float,
    blinkEyes: Boolean
) {
    val left = centerX - width * 0.5f
    val top = bottomY - height
    val strokeW = 3.8.dp.toPx()

    // Road contact shadow (stays anchored flat on the road even when body bounces/tilts)
    if (showShadow && shadowAlpha > 0.01f) {
        drawOval(
            color = SoftShadow.copy(alpha = 0.24f * shadowAlpha),
            topLeft = Offset(left + width * 0.06f, bottomY - height * 0.045f),
            size = Size(width * 0.88f, height * 0.12f)
        )
    }

    val wheelR = height * 0.155f
    val rearWheelCenter = Offset(left + width * 0.24f, bottomY - wheelR)
    val frontWheelCenter = Offset(left + width * 0.77f, bottomY - wheelR)

    // Body pivots slightly around the front wheel during gentle braking
    rotate(bodyTiltDeg, pivot = frontWheelCenter) {
        // Black rounded canopy shell
        val canopyPath = Path().apply {
            moveTo(left + width * 0.08f, top + height * 0.44f)
            quadraticTo(left + width * 0.06f, top + height * 0.04f, left + width * 0.32f, top + height * 0.04f)
            lineTo(left + width * 0.65f, top + height * 0.04f)
            quadraticTo(left + width * 0.85f, top + height * 0.05f, left + width * 0.89f, top + height * 0.40f)
            lineTo(left + width * 0.08f, top + height * 0.44f)
            close()
        }
        drawPath(canopyPath, BrandBlack)

        // Bright white interior cutout so passengers & driver read cleanly
        drawRoundRect(
            color = BrandWhite,
            topLeft = Offset(left + width * 0.14f, top + height * 0.13f),
            size = Size(width * 0.65f, height * 0.35f),
            cornerRadius = CornerRadius(width * 0.06f, width * 0.06f)
        )
        // Subtle white roof piping trim
        drawLine(
            color = BrandWhite,
            start = Offset(left + width * 0.28f, top + height * 0.075f),
            end = Offset(left + width * 0.68f, top + height * 0.075f),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round
        )

        // 3 school kids seated safely fully inside the rear bench
        val kidRadius = height * 0.072f
        for (k in 0..2) {
            val ka = kidsInsideAlpha.getOrElse(k) { 0f }
            if (ka <= 0.01f) continue
            val kx = left + width * (0.23f + k * 0.112f)
            val ky = top + height * 0.31f

            // Yellow-black backpack peeking neatly behind each child's seat
            drawRoundRect(
                color = BrandYellow.copy(alpha = ka),
                topLeft = Offset(kx - kidRadius * 0.92f, ky + kidRadius * 0.42f),
                size = Size(kidRadius * 0.72f, kidRadius * 0.96f),
                cornerRadius = CornerRadius(kidRadius * 0.2f, kidRadius * 0.2f)
            )
            drawRoundRect(
                color = BrandBlack.copy(alpha = ka),
                topLeft = Offset(kx - kidRadius * 0.92f, ky + kidRadius * 0.42f),
                size = Size(kidRadius * 0.72f, kidRadius * 0.96f),
                cornerRadius = CornerRadius(kidRadius * 0.2f, kidRadius * 0.2f),
                style = Stroke(1.8.dp.toPx())
            )

            // White uniform shoulders + green tie
            drawRoundRect(
                color = BrandWhite.copy(alpha = ka),
                topLeft = Offset(kx - kidRadius * 0.85f, ky + kidRadius * 0.60f),
                size = Size(kidRadius * 1.7f, kidRadius * 1.25f),
                cornerRadius = CornerRadius(kidRadius * 0.45f, kidRadius * 0.45f)
            )
            drawRoundRect(
                color = BrandBlack.copy(alpha = ka),
                topLeft = Offset(kx - kidRadius * 0.85f, ky + kidRadius * 0.60f),
                size = Size(kidRadius * 1.7f, kidRadius * 1.25f),
                cornerRadius = CornerRadius(kidRadius * 0.45f, kidRadius * 0.45f),
                style = Stroke(2.dp.toPx())
            )
            drawLine(
                color = BrandGreen.copy(alpha = ka),
                start = Offset(kx + kidRadius * 0.1f, ky + kidRadius * 0.72f),
                end = Offset(kx + kidRadius * 0.1f, ky + kidRadius * 1.32f),
                strokeWidth = 2.8.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Head + hair + smile
            drawCircle(SkinTone.copy(alpha = ka), kidRadius, Offset(kx, ky))
            drawArc(
                HairTone.copy(alpha = ka),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(kx - kidRadius, ky - kidRadius),
                size = Size(kidRadius * 2f, kidRadius * 1.42f)
            )
            drawCircle(BrandBlack.copy(alpha = ka), kidRadius, Offset(kx, ky), style = Stroke(2.dp.toPx()))
            if (blinkEyes) {
                drawLine(BrandBlack.copy(alpha = ka), Offset(kx + kidRadius * 0.16f, ky + kidRadius * 0.05f), Offset(kx + kidRadius * 0.42f, ky + kidRadius * 0.05f), 2.dp.toPx(), cap = StrokeCap.Round)
            } else {
                drawCircle(BrandBlack.copy(alpha = ka), kidRadius * 0.14f, Offset(kx + kidRadius * 0.30f, ky + kidRadius * 0.04f))
            }
            drawArc(
                BrandBlack.copy(alpha = ka),
                startAngle = 20f,
                sweepAngle = 135f,
                useCenter = false,
                topLeft = Offset(kx - kidRadius * 0.05f, ky + kidRadius * 0.14f),
                size = Size(kidRadius * 0.65f, kidRadius * 0.44f),
                style = Stroke(1.9.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Handlebar post + black grip cleanly in front of driver
        val handleBase = Offset(left + width * 0.77f, top + height * 0.48f)
        val handleGrip = Offset(left + width * 0.74f, top + height * 0.35f)
        drawLine(BrandBlack, handleBase, handleGrip, 4.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(BrandBlack, height * 0.022f, handleGrip)

        // Friendly Indian driver in crisp white shirt
        val dx = left + width * 0.64f
        val dy = top + height * 0.28f
        val dr = height * 0.086f
        drawRoundRect(
            color = BrandWhite,
            topLeft = Offset(dx - dr * 0.95f, dy + dr * 0.56f),
            size = Size(dr * 1.9f, dr * 1.45f),
            cornerRadius = CornerRadius(dr * 0.45f, dr * 0.45f)
        )
        drawRoundRect(
            color = BrandBlack,
            topLeft = Offset(dx - dr * 0.95f, dy + dr * 0.56f),
            size = Size(dr * 1.9f, dr * 1.45f),
            cornerRadius = CornerRadius(dr * 0.45f, dr * 0.45f),
            style = Stroke(2.dp.toPx())
        )
        drawCircle(SkinTone, dr, Offset(dx, dy))
        drawArc(HairTone, startAngle = 175f, sweepAngle = 190f, useCenter = true, topLeft = Offset(dx - dr, dy - dr), size = Size(dr * 2f, dr * 1.38f))
        drawCircle(BrandBlack, dr, Offset(dx, dy), style = Stroke(2.2.dp.toPx()))
        if (blinkEyes) {
            drawLine(BrandBlack, Offset(dx + dr * 0.18f, dy + dr * 0.04f), Offset(dx + dr * 0.46f, dy + dr * 0.04f), 2.2.dp.toPx(), cap = StrokeCap.Round)
        } else {
            drawCircle(BrandBlack, dr * 0.14f, Offset(dx + dr * 0.34f, dy + dr * 0.03f))
        }
        drawArc(BrandBlack, startAngle = 10f, sweepAngle = 150f, useCenter = false, topLeft = Offset(dx - dr * 0.05f, dy + dr * 0.14f), size = Size(dr * 0.72f, dr * 0.48f), style = Stroke(2.1.dp.toPx(), cap = StrokeCap.Round))

        // Driver arms: both hands on handlebar while driving; one hand waves warmly when stopped
        val shoulder = Offset(dx + dr * 0.45f, dy + dr * 0.92f)
        if (driverWaving) {
            // Far arm keeps steady on handlebar
            drawLine(SkinShade, shoulder, handleGrip, 5.dp.toPx(), cap = StrokeCap.Round)
            // Near arm waves happily toward the school kids
            rotate(driverWaveAngle, pivot = shoulder) {
                drawLine(SkinTone, shoulder, Offset(dx + dr * 1.38f, dy - dr * 0.42f), 6.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(SkinTone, dr * 0.30f, Offset(dx + dr * 1.42f, dy - dr * 0.46f))
            }
        } else {
            drawLine(SkinShade, Offset(dx + dr * 0.25f, dy + dr * 0.95f), handleGrip + Offset(-2f, -3f), 4.6.dp.toPx(), cap = StrokeCap.Round)
            drawLine(SkinTone, shoulder, handleGrip, 5.4.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(SkinTone, dr * 0.24f, handleGrip)
        }

        // Slanted center canopy pillar dividing passenger cab from driver
        drawLine(
            color = BrandBlack,
            start = Offset(left + width * 0.54f, top + height * 0.06f),
            end = Offset(left + width * 0.53f, top + height * 0.44f),
            strokeWidth = 3.6.dp.toPx()
        )
        // Curved windshield bar on front nose
        drawLine(
            color = BrandBlack,
            start = Offset(left + width * 0.77f, top + height * 0.12f),
            end = Offset(left + width * 0.87f, top + height * 0.42f),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Yellow lower body with smooth Indian auto-rickshaw silhouette
        val bodyPath = Path().apply {
            moveTo(left + width * 0.06f, top + height * 0.42f)
            lineTo(left + width * 0.79f, top + height * 0.42f)
            quadraticTo(left + width * 0.93f, top + height * 0.45f, left + width * 0.94f, top + height * 0.65f)
            lineTo(left + width * 0.93f, bottomY - wheelR * 0.95f)
            lineTo(left + width * 0.06f, bottomY - wheelR * 0.95f)
            close()
        }
        drawPath(bodyPath, BrandYellow)

        // White trim band + green brand stripe
        drawRect(
            color = BrandWhite,
            topLeft = Offset(left + width * 0.06f, top + height * 0.525f),
            size = Size(width * 0.87f, height * 0.06f)
        )
        drawRect(
            color = BrandGreen,
            topLeft = Offset(left + width * 0.06f, top + height * 0.585f),
            size = Size(width * 0.87f, height * 0.072f)
        )

        // Bold outer black cartoon outline
        drawPath(bodyPath, BrandBlack, style = Stroke(strokeW, join = StrokeJoin.Round))

        // Black rear mudguard arch & front fender flare so wheels never clip awkwardly
        drawArc(
            color = BrandBlack,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(rearWheelCenter.x - wheelR * 1.24f, rearWheelCenter.y - wheelR * 1.24f),
            size = Size(wheelR * 2.48f, wheelR * 2.48f),
            style = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = BrandBlack,
            startAngle = 195f,
            sweepAngle = 155f,
            useCenter = false,
            topLeft = Offset(frontWheelCenter.x - wheelR * 1.24f, frontWheelCenter.y - wheelR * 1.24f),
            size = Size(wheelR * 2.48f, wheelR * 2.48f),
            style = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
        )

        // "AUTO SATHI" lettering cleanly centered on lower yellow side panel
        val sidePaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
            textAlign = NativePaint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = (height * 0.105f).coerceAtLeast(10f)
            letterSpacing = 0.03f
            color = android.graphics.Color.parseColor("#17191F")
        }
        drawContext.canvas.nativeCanvas.drawText(
            "AUTO SATHI",
            left + width * 0.50f,
            top + height * 0.785f,
            sidePaint
        )

        // Cute round headlight + double blink beam synced to the two horn beeps!
        val hlCenter = Offset(left + width * 0.93f, top + height * 0.55f)
        if (headlightBlink) {
            val beam = Path().apply {
                moveTo(hlCenter.x, hlCenter.y - height * 0.05f)
                lineTo(hlCenter.x + width * 0.18f, hlCenter.y - height * 0.18f)
                lineTo(hlCenter.x + width * 0.18f, hlCenter.y + height * 0.14f)
                lineTo(hlCenter.x, hlCenter.y + height * 0.05f)
                close()
            }
            drawPath(beam, BrandWhite.copy(alpha = 0.65f))
            drawCircle(BrandYellow.copy(alpha = 0.55f), height * 0.17f, hlCenter)
        }
        drawCircle(BrandWhite, height * 0.068f, hlCenter)
        drawCircle(BrandBlack, height * 0.068f, hlCenter, style = Stroke(2.8.dp.toPx()))
    }

    // Spinning spoked wheels anchored directly on the road line
    drawAutoWheel(rearWheelCenter, wheelR, wheelDeg)
    drawAutoWheel(frontWheelCenter, wheelR, wheelDeg)
}

private fun DrawScope.drawAutoWheel(center: Offset, radius: Float, deg: Float) {
    drawCircle(BrandBlack, radius, center)
    drawCircle(BrandWhite, radius * 0.54f, center)
    rotate(deg, center) {
        // 5 spokes + tiny yellow tread notch so rotation speed reads immediately
        for (i in 0 until 5) {
            rotate(i * 72f, center) {
                drawLine(
                    color = BrandBlack,
                    start = center,
                    end = Offset(center.x, center.y - radius * 0.50f),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        drawCircle(BrandYellow, radius * 0.13f, Offset(center.x, center.y - radius * 0.78f))
    }
    drawCircle(BrandYellow, radius * 0.22f, center)
    drawCircle(BrandBlack, radius * 0.22f, center, style = Stroke(2.dp.toPx()))
}

private fun DrawScope.drawSchoolKidStanding(
    cx: Float,
    footY: Float,
    unit: Float,
    waveAngle: Float,
    isWaving: Boolean,
    hairStyle: Int,
    alpha: Float,
    blinkEyes: Boolean
) {
    if (alpha <= 0.01f) return
    val headR = unit * 0.34f
    val torsoTop = footY - unit * 1.42f
    val headCenterY = torsoTop - headR * 0.90f

    // Centered yellow-black school backpack peeking neatly behind torso shoulders
    val packW = unit * 0.76f
    val packH = unit * 0.64f
    val packLeft = cx - packW * 0.5f
    val packTop = torsoTop + unit * 0.08f
    drawRoundRect(
        color = BrandYellow.copy(alpha = alpha),
        topLeft = Offset(packLeft, packTop),
        size = Size(packW, packH),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(packLeft, packTop),
        size = Size(packW, packH * 0.38f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(packLeft, packTop),
        size = Size(packW, packH),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(2.2.dp.toPx())
    )

    // Legs & cute rounded shoes
    drawLine(BrandBlack.copy(alpha = alpha), Offset(cx - unit * 0.14f, torsoTop + unit * 0.84f), Offset(cx - unit * 0.16f, footY - unit * 0.06f), 4.dp.toPx(), cap = StrokeCap.Round)
    drawLine(BrandBlack.copy(alpha = alpha), Offset(cx + unit * 0.14f, torsoTop + unit * 0.84f), Offset(cx + unit * 0.16f, footY - unit * 0.06f), 4.dp.toPx(), cap = StrokeCap.Round)
    drawOval(BrandBlack.copy(alpha = alpha), Offset(cx - unit * 0.27f, footY - unit * 0.13f), Size(unit * 0.22f, unit * 0.13f))
    drawOval(BrandBlack.copy(alpha = alpha), Offset(cx + unit * 0.05f, footY - unit * 0.13f), Size(unit * 0.22f, unit * 0.13f))

    // White school uniform shirt
    drawRoundRect(
        color = BrandWhite.copy(alpha = alpha),
        topLeft = Offset(cx - unit * 0.30f, torsoTop),
        size = Size(unit * 0.60f, unit * 0.86f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = BrandBlack.copy(alpha = alpha),
        topLeft = Offset(cx - unit * 0.30f, torsoTop),
        size = Size(unit * 0.60f, unit * 0.86f),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(2.2.dp.toPx())
    )

    // Backpack straps peeking cleanly over front shirt shoulders
    drawLine(BrandBlack.copy(alpha = alpha), Offset(cx - unit * 0.18f, torsoTop + unit * 0.04f), Offset(cx - unit * 0.20f, torsoTop + unit * 0.45f), 2.4.dp.toPx(), cap = StrokeCap.Round)
    drawLine(BrandBlack.copy(alpha = alpha), Offset(cx + unit * 0.18f, torsoTop + unit * 0.04f), Offset(cx + unit * 0.20f, torsoTop + unit * 0.45f), 2.4.dp.toPx(), cap = StrokeCap.Round)

    // Green tie
    drawLine(
        color = BrandGreen.copy(alpha = alpha),
        start = Offset(cx, torsoTop + unit * 0.06f),
        end = Offset(cx, torsoTop + unit * 0.48f),
        strokeWidth = 3.5.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Right arm resting comfortably at side
    drawLine(
        color = SkinTone.copy(alpha = alpha),
        start = Offset(cx + unit * 0.29f, torsoTop + unit * 0.22f),
        end = Offset(cx + unit * 0.38f, torsoTop + unit * 0.62f),
        strokeWidth = 4.2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawCircle(SkinTone.copy(alpha = alpha), unit * 0.095f, Offset(cx + unit * 0.38f, torsoTop + unit * 0.64f))

    // Left arm waving happily toward the driver
    val leftShoulder = Offset(cx - unit * 0.28f, torsoTop + unit * 0.22f)
    if (isWaving) {
        rotate(waveAngle, pivot = leftShoulder) {
            drawLine(
                color = SkinTone.copy(alpha = alpha),
                start = leftShoulder,
                end = Offset(cx - unit * 0.56f, torsoTop - unit * 0.24f),
                strokeWidth = 4.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(SkinTone.copy(alpha = alpha), unit * 0.105f, Offset(cx - unit * 0.57f, torsoTop - unit * 0.26f))
        }
    } else {
        drawLine(
            color = SkinTone.copy(alpha = alpha),
            start = leftShoulder,
            end = Offset(cx - unit * 0.38f, torsoTop + unit * 0.62f),
            strokeWidth = 4.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(SkinTone.copy(alpha = alpha), unit * 0.095f, Offset(cx - unit * 0.38f, torsoTop + unit * 0.64f))
    }

    // Twin pigtails for middle child to give natural friendly variety
    if (hairStyle == 1) {
        drawCircle(HairTone.copy(alpha = alpha), headR * 0.34f, Offset(cx - headR * 1.05f, headCenterY - headR * 0.05f))
        drawCircle(HairTone.copy(alpha = alpha), headR * 0.34f, Offset(cx + headR * 1.05f, headCenterY - headR * 0.05f))
        drawCircle(BrandGreen.copy(alpha = alpha), headR * 0.12f, Offset(cx - headR * 0.85f, headCenterY - headR * 0.05f))
        drawCircle(BrandGreen.copy(alpha = alpha), headR * 0.12f, Offset(cx + headR * 0.85f, headCenterY - headR * 0.05f))
    }

    // Head, hair & warm smiling face
    drawCircle(SkinTone.copy(alpha = alpha), headR, Offset(cx, headCenterY))
    drawArc(
        color = HairTone.copy(alpha = alpha),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(cx - headR, headCenterY - headR),
        size = Size(headR * 2f, headR * 1.34f)
    )
    drawCircle(BrandBlack.copy(alpha = alpha), headR, Offset(cx, headCenterY), style = Stroke(2.2.dp.toPx()))
    if (blinkEyes) {
        drawLine(BrandBlack.copy(alpha = alpha), Offset(cx - headR * 0.36f, headCenterY + headR * 0.05f), Offset(cx - headR * 0.14f, headCenterY + headR * 0.05f), 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(BrandBlack.copy(alpha = alpha), Offset(cx + headR * 0.14f, headCenterY + headR * 0.05f), Offset(cx + headR * 0.36f, headCenterY + headR * 0.05f), 2.dp.toPx(), cap = StrokeCap.Round)
    } else {
        drawCircle(BrandBlack.copy(alpha = alpha), headR * 0.135f, Offset(cx - headR * 0.26f, headCenterY + headR * 0.05f))
        drawCircle(BrandBlack.copy(alpha = alpha), headR * 0.135f, Offset(cx + headR * 0.26f, headCenterY + headR * 0.05f))
    }
    drawArc(
        color = BrandBlack.copy(alpha = alpha),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(cx - headR * 0.30f, headCenterY + headR * 0.10f),
        size = Size(headR * 0.60f, headR * 0.42f),
        style = Stroke(2.1.dp.toPx(), cap = StrokeCap.Round)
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
    drawPath(check, BrandWhite.copy(alpha = alpha), style = Stroke(2.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}
