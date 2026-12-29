package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.SplashAudioPlayer
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.OverrideSystemBarIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Editorial opening splash screen showcasing the official AutoSaathi applogo
 * inside a sculpted deep-obsidian contrast stage with animated golden-ember ring
 * and hairline route motion, ensuring crisp legibility on every light/dark screen.
 */
@Composable
fun SplashIntroScreen(
    soundEnabled: Boolean,
    onFinish: () -> Unit
) {
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current

    OverrideSystemBarIcons(darkStatusIcons = false, darkNavIcons = false)

    val bgColor = Color(0xFF0C0F17)
    val inkColor = Color.White
    val mutedColor = Color(0xFF9EABB8)
    val hairlineArcColor = Color.White.copy(alpha = 0.05f)

    val ringSweep = remember { Animatable(if (reduced) 360f else 0f) }
    val routeProgress = remember { Animatable(if (reduced) 1f else 0f) }
    val logoScale = remember { Animatable(if (reduced) 1f else 0.80f) }
    val logoAlpha = remember { Animatable(if (reduced) 1f else 0f) }
    val wordmarkOffsetY = remember { Animatable(if (reduced) 0f else 18f) }
    val wordmarkAlpha = remember { Animatable(if (reduced) 1f else 0f) }
    val barProgress = remember { Animatable(if (reduced) 1f else 0f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        val audioJob = if (soundEnabled) {
            launch { SplashAudioPlayer.playSplashSoundtrack() }
        } else null
        try {
            if (!reduced) {
                // Stage 1: Emblem settles with crisp GPU spring, precision arc + dashed route draw
                launch {
                    ringSweep.animateTo(
                        targetValue = 360f,
                        animationSpec = tween(780, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
                    )
                }
                launch {
                    routeProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(1050, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
                    )
                }
                launch {
                    logoAlpha.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
                }
                launch {
                    logoScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                    )
                }
                delay(220L)
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                // Stage 2: Clean typographic tagline glides in
                launch {
                    wordmarkAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
                }
                launch {
                    wordmarkOffsetY.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(460, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
                    )
                }

                // Stage 3: Minimal progress track completes smoothly
                barProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(1180, easing = FastOutSlowInEasing)
                )
                delay(140L)
                exitAlpha.animateTo(0f, tween(200, easing = FastOutSlowInEasing))
            } else {
                delay(650L)
            }
            onFinish()
        } finally {
            audioJob?.cancel()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exitAlpha.value }
            .background(bgColor)
    ) {
        // Minimal editorial geometric arcs, subtle dashed route path, and corner obsidian poise
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top-left faint geometric hairline arc
            drawCircle(
                color = hairlineArcColor,
                radius = size.minDimension * 0.24f,
                center = Offset(-size.width * 0.06f, size.height * 0.14f),
                style = Stroke(width = 1.4.dp.toPx())
            )
            // Mid-right delicate Ember Orange hairline arc
            drawCircle(
                color = c.accent.copy(alpha = if (c.isDark) 0.26f else 0.28f),
                radius = size.minDimension * 0.21f,
                center = Offset(size.width * 1.04f, size.height * 0.56f),
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Signature ultra-subtle dashed route arc sweeping behind emblem
            val fullRoute = Path().apply {
                moveTo(size.width * 0.08f, size.height * 0.62f)
                cubicTo(
                    size.width * 0.32f, size.height * 0.42f,
                    size.width * 0.66f, size.height * 0.40f,
                    size.width * 0.90f, size.height * 0.28f
                )
            }
            val pm = PathMeasure()
            pm.setPath(fullRoute, false)
            val segment = Path()
            pm.getSegment(0f, pm.length * routeProgress.value, segment, true)

            drawPath(
                path = segment,
                color = c.accent.copy(alpha = if (c.isDark) 0.28f else 0.22f),
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                )
            )
            // Route start & end minimal nodes
            if (routeProgress.value > 0.08f) {
                val startPos = pm.getPosition(0f)
                drawCircle(
                    color = c.accent.copy(alpha = 0.55f),
                    radius = 3.5.dp.toPx(),
                    center = startPos
                )
            }
            if (routeProgress.value > 0.96f) {
                val endPos = pm.getPosition(pm.length)
                drawCircle(
                    color = bgColor,
                    radius = 5.dp.toPx(),
                    center = endPos
                )
                drawCircle(
                    color = c.accent,
                    radius = 5.dp.toPx(),
                    center = endPos,
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }

            // Minimal bottom-right obsidian architectural corner arc
            drawCircle(
                color = if (c.isDark) Color.White.copy(alpha = 0.06f) else c.obsidian,
                radius = 58.dp.toPx(),
                center = Offset(size.width - 4.dp.toPx(), size.height + 6.dp.toPx())
            )
        }

        // Center Brand Lockup showcasing user's transparent PNG logo with ZERO borders
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        alpha = logoAlpha.value
                    },
                contentAlignment = Alignment.Center
            ) {
                // Borderless, diffuse ambient warmth behind the transparent PNG logo
                Canvas(modifier = Modifier.size(300.dp, 200.dp)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFC400).copy(alpha = 0.16f),
                                c.accent.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        ),
                        radius = size.maxDimension * 0.52f,
                        center = center
                    )
                }

                // Pure transparent PNG logo with ZERO borders, strokes, or enclosing cards
                Image(
                    painter = painterResource(id = R.drawable.app_logo_brand),
                    contentDescription = "AutoSaathi",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .widthIn(max = 280.dp)
                        .fillMaxWidth(0.72f)
                        .testTag("splash_app_logo")
                )
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = "Safe rides. Effortless fees.",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.3.sp
                ),
                color = Color(0xFF9EABB8),
                modifier = Modifier.graphicsLayer {
                    alpha = wordmarkAlpha.value
                    translationY = wordmarkOffsetY.value
                }
            )
        }

        // Bottom minimal progress capsule
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 42.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (c.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFE8E8E4))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = barProgress.value.coerceIn(0f, 1f)
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(inkColor, c.accent)))
                )
            }
            Text(
                text = "DRIVER CONSOLE",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 2.2.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = mutedColor.copy(alpha = 0.72f)
            )
        }

        // Minimal top-right Skip pill (48dp touch target)
        Surface(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onFinish()
            },
            shape = CircleShape,
            color = if (c.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF6F6F4),
            border = BorderStroke(
                1.dp,
                if (c.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFE6E6E2)
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(top = 12.dp, end = 16.dp)
                .height(48.dp)
                .testTag("splash_skip_button")
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = inkColor.copy(alpha = 0.85f)
                )
            }
        }
    }
}

/**
 * Minimal bespoke geometric brand mark combining an auto-rickshaw silhouette arch
 * with a clean forward route path and ember dot. Crisp at every DPI via GPU Canvas.
 */
@Composable
fun AutoSaathiMark(
    primaryColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.105f

        // Stylized minimal 'A' / road arch rising smoothly
        val archPath = Path().apply {
            moveTo(w * 0.18f, h * 0.82f)
            lineTo(w * 0.44f, h * 0.22f)
            quadraticTo(w * 0.50f, h * 0.12f, w * 0.56f, h * 0.22f)
            lineTo(w * 0.82f, h * 0.82f)
        }
        drawPath(
            path = archPath,
            color = primaryColor,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Small rounded road dash crossbar inside the arch
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(w * 0.34f, h * 0.58f),
            size = Size(w * 0.32f, stroke * 0.92f),
            cornerRadius = CornerRadius(stroke * 0.5f, stroke * 0.5f)
        )

        // Precision waypoint dot perched cleanly at the right shoulder
        drawCircle(
            color = accentColor,
            radius = stroke * 0.62f,
            center = Offset(w * 0.80f, h * 0.24f)
        )
    }
}
