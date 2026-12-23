package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.CardStyle
import com.example.ui.theme.LocalCardStyle
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reusable 24dp soft-shadow surface card following AutoSaathi design system (no heavy borders).
 * Supports optional spring press feedback (scale 0.97).
 */
@Composable
fun AutoSaathiCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    cornerRadius: Dp = 24.dp,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val c = LocalSchoolAutoColors.current
    val cardStyle = LocalCardStyle.current
    val reduced = LocalReducedMotion.current

    val effectiveRadius = when (cardStyle) {
        CardStyle.CRISP_OUTLINED -> (cornerRadius - 6.dp).coerceAtLeast(12.dp)
        else -> cornerRadius
    }
    val effectiveShape = RoundedCornerShape(effectiveRadius)
    val effectiveBorder = when {
        border != null -> border
        cardStyle == CardStyle.CRISP_OUTLINED -> BorderStroke(1.dp, c.cardBorder)
        else -> null
    }
    val effectiveShadow = when {
        c.isDark -> 0.dp
        cardStyle == CardStyle.ELEVATED_MODERN -> 6.dp
        cardStyle == CardStyle.CRISP_OUTLINED -> 0.dp
        else -> 3.dp
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && onClick != null && !reduced) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "autoCardScale"
    )

    val clickMod = if (onClick != null) {
        Modifier
            .clip(effectiveShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                enabled = enabled,
                onClick = onClick
            )
    } else Modifier

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(clickMod),
        shape = effectiveShape,
        color = containerColor,
        border = effectiveBorder,
        shadowElevation = effectiveShadow
    ) {
        Box(content = content)
    }
}

/**
 * Lightweight shimmer loading placeholder honoring reduced-motion preference.
 */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp)
) {
    val reduced = LocalReducedMotion.current
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surface
    if (reduced) {
        Box(modifier = modifier.clip(shape).background(base))
        return
    }
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight.copy(alpha = 0.7f), base),
        start = Offset(shift, 0f),
        end = Offset(shift + 300f, 120f)
    )
    Box(modifier = modifier.clip(shape).background(brush))
}

/**
 * Simple animated auto-rickshaw empty state illustration drawn in Compose Canvas.
 */
@Composable
fun AnimatedAutoIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 116.dp
) {
    val reduced = LocalReducedMotion.current
    val c = LocalSchoolAutoColors.current
    val transition = rememberInfiniteTransition(label = "autoIdle")
    val bounce by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "autoBounce"
    )
    val roadOffset by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "roadScroll"
    )
    val yOff = if (reduced) 0f else bounce * 3f
    val wheelPhase = if (reduced) 0f else roadOffset

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Ground shadow + dashed road line
        val roadY = h * 0.78f
        drawRoundRect(
            color = c.cardBorder,
            topLeft = Offset(w * 0.08f, roadY),
            size = Size(w * 0.84f, h * 0.045f),
            cornerRadius = CornerRadius(h * 0.03f)
        )
        val dashW = w * 0.12f
        val dashGap = w * 0.10f
        val period = dashW + dashGap
        var x = w * 0.10f - (wheelPhase * period)
        while (x < w * 0.90f) {
            val sx = x.coerceAtLeast(w * 0.08f)
            val ex = (x + dashW).coerceAtMost(w * 0.92f)
            if (ex > sx) {
                drawLine(
                    color = c.accent.copy(alpha = 0.75f),
                    start = Offset(sx, roadY + h * 0.022f),
                    end = Offset(ex, roadY + h * 0.022f),
                    strokeWidth = h * 0.014f,
                    cap = StrokeCap.Round
                )
            }
            x += period
        }

        // Auto body (green bottom + dynamic accent canopy)
        val bodyLeft = w * 0.16f
        val bodyTop = h * 0.25f - yOff
        val bodyW = w * 0.68f
        val bodyH = h * 0.43f

        // Canopy / Roof
        drawRoundRect(
            color = c.accent,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW * 0.92f, bodyH * 0.56f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )
        // Lower green hull
        drawRoundRect(
            color = c.green,
            topLeft = Offset(bodyLeft, bodyTop + bodyH * 0.46f),
            size = Size(bodyW, bodyH * 0.52f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        // Windshield (front right)
        drawRoundRect(
            color = Color(0xFFDCEEFB),
            topLeft = Offset(bodyLeft + bodyW * 0.56f, bodyTop + bodyH * 0.14f),
            size = Size(bodyW * 0.29f, bodyH * 0.30f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        // Side passenger window
        drawRoundRect(
            color = Color(0xFF17191F).copy(alpha = 0.18f),
            topLeft = Offset(bodyLeft + bodyW * 0.12f, bodyTop + bodyH * 0.14f),
            size = Size(bodyW * 0.36f, bodyH * 0.30f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        // Headlight glow
        drawCircle(
            color = c.accent,
            radius = w * 0.045f,
            center = Offset(bodyLeft + bodyW * 0.97f, bodyTop + bodyH * 0.72f)
        )

        // Wheels
        val wheelR = w * 0.095f
        val wheelY = roadY - wheelR * 0.42f
        listOf(bodyLeft + bodyW * 0.22f, bodyLeft + bodyW * 0.78f).forEach { wx ->
            drawCircle(color = Color(0xFF17191F), radius = wheelR, center = Offset(wx, wheelY))
            drawCircle(color = c.accent, radius = wheelR * 0.42f, center = Offset(wx, wheelY))
        }
    }
}

@Composable
fun AnimatedAutoEmptyState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    AutoSaathiCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedAutoIllustration(size = 112.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(20.dp))
                BigPrimaryButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

/**
 * Celebratory checkmark draw-in with short confetti burst for payment success and trip complete.
 */
@Composable
fun CheckmarkConfettiOverlay(
    visible: Boolean,
    label: String,
    onFinished: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    var started by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        started = true
        delay(if (reduced) 900L else 1550L)
        onFinished()
    }

    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = if (reduced) tween(0) else tween(850, easing = FastOutSlowInEasing),
        label = "confettiProgress"
    )
    val checkProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = if (reduced) tween(0) else tween(480, easing = FastOutSlowInEasing),
        label = "checkDraw"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f * progress)),
        contentAlignment = Alignment.Center
    ) {
        if (!reduced) {
            Canvas(modifier = Modifier.size(220.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val palette = listOf(c.accent, c.green, c.blue, c.red, Color(0xFFFF8A00))
                val count = 18
                for (i in 0 until count) {
                    val angle = (i * (360.0 / count)) * Math.PI / 180.0
                    val dist = (28f + 92f * progress) * (0.75f + (i % 3) * 0.18f)
                    val px = center.x + (cos(angle) * dist).toFloat()
                    val py = center.y + (sin(angle) * dist).toFloat() + (progress * progress * 34f)
                    val alpha = (1f - progress * 0.9f).coerceIn(0f, 1f)
                    drawCircle(
                        color = palette[i % palette.size].copy(alpha = alpha),
                        radius = (6f - progress * 2.5f).coerceAtLeast(2.5f),
                        center = Offset(px, py)
                    )
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Canvas(modifier = Modifier.size(64.dp)) {
                    drawCircle(color = c.greenBg, radius = size.minDimension / 2f)
                    val path = Path().apply {
                        moveTo(size.width * 0.27f, size.height * 0.52f)
                        lineTo(size.width * 0.44f, size.height * 0.68f)
                        lineTo(size.width * 0.75f, size.height * 0.35f)
                    }
                    val out = Path()
                    val pm = PathMeasure()
                    pm.setPath(path, false)
                    pm.getSegment(0f, pm.length * checkProgress, out, true)
                    drawPath(
                        path = out,
                        color = c.green,
                        style = Stroke(
                            width = 7.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
