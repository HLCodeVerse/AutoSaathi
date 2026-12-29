package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.SplashAudioPlayer
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmberOrangeBright
import com.example.ui.theme.EmberOrangeDeep
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.OverrideSystemBarIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Minimal, hardware-accelerated 2.1s studio splash screen.
 * Obsidian dark canvas, radial ember glow, sweeping geometric emblem ring,
 * crisp wordmark reveal, and subtle bottom progress track.
 */
@Composable
fun SplashIntroScreen(
    soundEnabled: Boolean,
    onFinish: () -> Unit
) {
    OverrideSystemBarIcons(darkStatusIcons = false, darkNavIcons = false)
    val haptics = LocalHapticFeedback.current

    val ringSweep = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.72f) }
    val logoAlpha = remember { Animatable(0f) }
    val wordmarkOffsetY = remember { Animatable(24f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val barProgress = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        val audioJob = if (soundEnabled) {
            launch { SplashAudioPlayer.playSplashSoundtrack() }
        } else null
        try {
            // Stage 1: Emblem pops in with GPU spring + ring sweeps 360°
            launch {
                ringSweep.animateTo(
                    targetValue = 360f,
                    animationSpec = tween(durationMillis = 850, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
                )
            }
            launch {
                logoAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
            }
            launch {
                logoScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)
                )
            }
            delay(260L)
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)

            // Stage 2: Wordmark & tagline glide up smoothly
            launch {
                wordmarkAlpha.animateTo(1f, animationSpec = tween(460, easing = FastOutSlowInEasing))
            }
            launch {
                wordmarkOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(520, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
                )
            }
            // Stage 3: Minimal progress indicator fills smoothly to 100%
            barProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1280, easing = FastOutSlowInEasing)
            )
            delay(180L)
            // Smooth GPU fade out into main shell
            exitAlpha.animateTo(0f, animationSpec = tween(220, easing = FastOutSlowInEasing))
            onFinish()
        } finally {
            audioJob?.cancel()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exitAlpha.value }
            .background(ObsidianInk)
    ) {
        // Ultra-subtle geometric ambient glow & diamond grid (drawn on GPU Canvas)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.44f
            // Soft ember ambient radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EmberOrange.copy(alpha = 0.24f * logoAlpha.value),
                        EmberOrangeDeep.copy(alpha = 0.08f * logoAlpha.value),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.58f
                ),
                radius = size.minDimension * 0.58f,
                center = Offset(cx, cy)
            )

            // Ultra-faint circular orbital line framing the logo
            drawCircle(
                color = Color.White.copy(alpha = 0.055f * logoAlpha.value),
                radius = size.minDimension * 0.31f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.032f * logoAlpha.value),
                radius = size.minDimension * 0.44f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Center Studio Lockup
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Sweeping Orange Ring + Minimal Rounded Emblem
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        alpha = logoAlpha.value
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 3.5.dp.toPx()
                    val pad = strokeW * 0.5f
                    // Faint track circle
                    drawArc(
                        color = Color.White.copy(alpha = 0.12f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = Size(size.width - strokeW, size.height - strokeW),
                        style = Stroke(width = strokeW)
                    )
                    // Sweeping Ember gradient arc
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(EmberOrangeDeep, EmberOrange, EmberOrangeBright, EmberOrange)
                        ),
                        startAngle = -90f,
                        sweepAngle = ringSweep.value,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = Size(size.width - strokeW, size.height - strokeW),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(EmberOrangeBright, EmberOrange, EmberOrangeDeep)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsBus,
                        contentDescription = "AutoSaathi",
                        tint = Color.White,
                        modifier = Modifier.size(42.dp)
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            Column(
                modifier = Modifier.graphicsLayer {
                    alpha = wordmarkAlpha.value
                    translationY = wordmarkOffsetY.value
                },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Auto",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp
                        ),
                        color = Color.White
                    )
                    Text(
                        text = "Saathi",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp
                        ),
                        color = EmberOrangeBright
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Safe rides. Effortless fees.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        letterSpacing = 0.3.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = Color.White.copy(alpha = 0.62f)
                )
            }
        }

        // Minimal progress capsule at bottom safe area
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 44.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = barProgress.value.coerceIn(0f, 1f)
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                        }
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(listOf(EmberOrange, EmberOrangeBright))
                        )
                )
            }
            Text(
                text = "DRIVER STUDIO",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 2.4.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White.copy(alpha = 0.36f)
            )
        }

        // Minimal Skip pill top-right (48dp touch target)
        Surface(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onFinish()
            },
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.08f),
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
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
        }
    }
}
