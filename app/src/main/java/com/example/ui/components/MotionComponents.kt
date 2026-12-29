package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.CardStyle
import com.example.domain.MoneyAndDates
import com.example.ui.theme.LocalCardStyle
import com.example.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import kotlin.math.roundToLong

/**
 * Instant, delay-free wrapper kept for compatibility across screens.
 * Spec forbids artificial staggered delays that make the app feel slow.
 */
@Composable
fun StaggeredReveal(
    index: Int,
    modifier: Modifier = Modifier,
    baseDelayMs: Int = 0,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        content()
    }
}

/**
 * Smooth odometer-style animated integer readout with tabular numerals.
 */
@Composable
fun AnimatedCountText(
    target: Int,
    style: TextStyle,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    formatter: (Int) -> String = { it.toString() }
) {
    val reduced = LocalReducedMotion.current
    val animated by animateIntAsState(
        targetValue = target,
        animationSpec = if (reduced) tween(0) else tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "countOdometer"
    )
    Text(
        text = formatter(animated),
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        modifier = modifier,
        maxLines = 1
    )
}

/**
 * Smooth odometer-style animated Rupee currency readout.
 */
@Composable
fun AnimatedMoneyText(
    amountPaise: Long,
    style: TextStyle,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val targetFloat = amountPaise.toFloat()
    val animated by animateFloatAsState(
        targetValue = targetFloat,
        animationSpec = if (reduced) tween(0) else tween(durationMillis = 760, easing = FastOutSlowInEasing),
        label = "moneyOdometer"
    )
    val displayPaise = if (amountPaise == 0L) 0L else animated.roundToLong()
    Text(
        text = MoneyAndDates.formatPaise(displayPaise),
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        modifier = modifier,
        maxLines = 1
    )
}

/**
 * Tactile Surface card with 12dp default radius and crisp 100ms scale-to-0.97 press feedback.
 */
@Composable
fun BouncyCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    border: BorderStroke? = null,
    shadowElevation: Dp = 0.dp,
    pressedScale: Float = 0.97f,
    content: @Composable BoxScope.() -> Unit
) {
    val reduced = LocalReducedMotion.current
    val cardStyle = LocalCardStyle.current
    val effectiveBorder = when {
        border != null -> border
        cardStyle == CardStyle.CRISP_OUTLINED -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    val effectiveElevation = when {
        shadowElevation > 0.dp -> shadowElevation
        cardStyle == CardStyle.ELEVATED_MODERN -> 2.dp
        else -> 0.dp
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduced) pressedScale else 1f,
        animationSpec = tween(durationMillis = if (reduced) 0 else 100, easing = FastOutSlowInEasing),
        label = "cardPressScale"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                enabled = enabled,
                onClick = onClick
            ),
        shape = shape,
        color = containerColor,
        border = effectiveBorder,
        shadowElevation = effectiveElevation
    ) {
        Box(content = content)
    }
}

/**
 * Animated rounded-cap donut gauge showing Morning/Return trip attendance breakdown.
 */
@Composable
fun CircularTripRing(
    present: Int,
    absent: Int,
    leave: Int = 0,
    total: Int,
    presentColor: Color,
    absentColor: Color,
    leaveColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 66.dp,
    strokeWidth: Dp = 7.dp,
    centerContent: @Composable BoxScope.() -> Unit = {}
) {
    val reduced = LocalReducedMotion.current
    val denom = total.coerceAtLeast(1).toFloat()
    val pTarget = (present / denom).coerceIn(0f, 1f)
    val aTarget = (absent / denom).coerceIn(0f, 1f)
    val lTarget = (leave / denom).coerceIn(0f, 1f)

    val pAnim by animateFloatAsState(pTarget, if (reduced) tween(0) else tween(760, easing = FastOutSlowInEasing), label = "ringP")
    val aAnim by animateFloatAsState(aTarget, if (reduced) tween(0) else tween(760, easing = FastOutSlowInEasing), label = "ringA")
    val lAnim by animateFloatAsState(lTarget, if (reduced) tween(0) else tween(760, easing = FastOutSlowInEasing), label = "ringL")

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)
            val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)

            // Full track ring
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = stroke
            )

            var startAngle = -90f
            if (pAnim > 0.005f) {
                val sweep = (pAnim * 360f).coerceAtMost(360f)
                drawArc(
                    color = presentColor,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke
                )
                startAngle += sweep
            }
            if (aAnim > 0.005f) {
                val sweep = (aAnim * 360f).coerceAtMost(360f - (startAngle + 90f))
                if (sweep > 0.5f) {
                    drawArc(
                        color = absentColor,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = stroke
                    )
                    startAngle += sweep
                }
            }
            if (lAnim > 0.005f) {
                val sweep = (lAnim * 360f).coerceAtMost(360f - (startAngle + 90f))
                if (sweep > 0.5f) {
                    drawArc(
                        color = leaveColor,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = stroke
                    )
                }
            }
        }
        centerContent()
    }
}

/**
 * Animated organic single-bar progress pill.
 */
@Composable
fun AnimatedLinearProgressBar(
    fraction: Float,
    fillColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp
) {
    val reduced = LocalReducedMotion.current
    val animFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (reduced) 0 else 400, easing = FastOutSlowInEasing),
        label = "linearFill"
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
    ) {
        drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f)
        )
        if (animFraction > 0.005f) {
            drawRoundRect(
                color = fillColor,
                size = Size(width = (size.width * animFraction).coerceAtLeast(size.height), height = size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f)
            )
        }
    }
}

/**
 * Animated multi-segment horizontal bar (Present / Absent / Leave / Unmarked).
 */
@Composable
fun SegmentedProgressBar(
    segments: List<Pair<Int, Color>>,
    total: Int,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp
) {
    val reduced = LocalReducedMotion.current
    val denom = total.coerceAtLeast(1).toFloat()
    val animatedFractions = segments.mapIndexed { idx, (count, _) ->
        val f by animateFloatAsState(
            targetValue = (count / denom).coerceIn(0f, 1f),
            animationSpec = if (reduced) tween(0) else tween(durationMillis = 560, easing = FastOutSlowInEasing),
            label = "seg_$idx"
        )
        f
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
    ) {
        drawRect(color = trackColor, size = size)
        var x = 0f
        animatedFractions.forEachIndexed { idx, frac ->
            val w = size.width * frac
            if (w > 0.5f) {
                drawRect(
                    color = segments[idx].second,
                    topLeft = Offset(x, 0f),
                    size = Size(w.coerceAtMost(size.width - x), size.height)
                )
                x += w
            }
        }
    }
}

/**
 * Gently breathing status indicator dot (live sync / online feel).
 */
@Composable
fun PulsingLiveDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 9.dp
) {
    val reduced = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "liveDot")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 2.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.48f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    Box(modifier = modifier.size(size * 2.2f), contentAlignment = Alignment.Center) {
        if (!reduced) {
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        scaleX = pulse
                        scaleY = pulse
                        alpha = pulseAlpha
                    }
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Layered flowing organic wave curves + softly breathing translucent circles
 * used behind the AutoSaathi hero banner.
 */
@Composable
fun OrganicWaveBackdrop(
    waveColor: Color,
    accentOrbColor: Color,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "organicWave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wavePhase"
    )
    val drift = if (reduced) 0.5f else phase

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Soft glowing organic orbs drifting gently
        drawCircle(
            color = accentOrbColor,
            radius = h * (0.58f + drift * 0.08f),
            center = Offset(w * (0.94f - drift * 0.04f), h * (0.08f + drift * 0.08f))
        )
        drawCircle(
            color = waveColor,
            radius = h * (0.34f - drift * 0.04f),
            center = Offset(w * (0.08f + drift * 0.05f), h * 0.92f)
        )

        // Flowing lower bezier wave 1
        val wave1 = Path().apply {
            moveTo(0f, h * (0.64f + drift * 0.06f))
            cubicTo(
                w * 0.28f, h * (0.48f - drift * 0.08f),
                w * 0.62f, h * (0.86f + drift * 0.05f),
                w, h * (0.56f - drift * 0.05f)
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(wave1, color = waveColor)

        // Flowing lower bezier wave 2
        val wave2 = Path().apply {
            moveTo(0f, h * (0.78f - drift * 0.05f))
            cubicTo(
                w * 0.35f, h * (0.92f + drift * 0.04f),
                w * 0.68f, h * (0.60f - drift * 0.06f),
                w, h * (0.76f + drift * 0.05f)
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(wave2, color = accentOrbColor)
    }
}

/**
 * Celebratory spring pop badge (e.g., all attendance marked for a trip).
 */
@Composable
fun AnimatedCheckBadge(
    icon: ImageVector,
    tint: Color,
    bgColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val reduced = LocalReducedMotion.current
    var popped by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { popped = true }
    val scale by animateFloatAsState(
        targetValue = if (popped) 1f else 0.4f,
        animationSpec = if (reduced) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "checkPop"
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

/**
 * Shared compact percentage pill with tabular figures.
 */
@Composable
fun PercentPill(
    percent: Int,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        AnimatedCountText(
            target = percent.coerceIn(0, 100),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            formatter = { "$it%" },
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

/**
 * Payment success checkmark that draws itself once over 500ms.
 */
@Composable
fun ReceiptTickMark(
    tint: Color,
    bgColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp
) {
    val reduced = LocalReducedMotion.current
    var started by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { started = true }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduced) 0 else 500, easing = FastOutSlowInEasing),
        label = "receiptTickDraw"
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.52f)) {
            val w = this.size.width
            val h = this.size.height
            val p1 = Offset(w * 0.14f, h * 0.54f)
            val p2 = Offset(w * 0.40f, h * 0.78f)
            val p3 = Offset(w * 0.88f, h * 0.24f)

            val stroke = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
            val path = Path().apply {
                if (progress <= 0.45f) {
                    val seg = (progress / 0.45f).coerceIn(0f, 1f)
                    moveTo(p1.x, p1.y)
                    lineTo(p1.x + (p2.x - p1.x) * seg, p1.y + (p2.y - p1.y) * seg)
                } else {
                    val seg = ((progress - 0.45f) / 0.55f).coerceIn(0f, 1f)
                    moveTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    lineTo(p2.x + (p3.x - p2.x) * seg, p2.y + (p3.y - p2.y) * seg)
                }
            }
            if (progress > 0.01f) {
                drawPath(path, color = tint, style = stroke)
            }
        }
    }
}

/**
 * Slow skeleton shimmer block for first load / restore only.
 */
@Composable
fun ShimmerSkeletonBlock(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp)
) {
    val reduced = LocalReducedMotion.current
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surface
    val alpha = if (reduced) {
        0.7f
    } else {
        val transition = rememberInfiniteTransition(label = "slowShimmer")
        transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.92f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shimmerAlpha"
        ).value
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(androidx.compose.ui.graphics.lerp(base, highlight, alpha))
    )
}

/**
 * Shows skeleton only after a 200ms loading delay and keeps it visible for at least 400ms
 * to avoid harsh flicker on fast cached Room loads.
 */
@Composable
fun DelayedSkeletonGate(
    isLoading: Boolean,
    skeleton: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    var showSkeleton by remember { mutableStateOf(false) }
    var shownAtMs by remember { mutableStateOf(0L) }

    LaunchedEffect(isLoading) {
        if (isLoading) {
            delay(200L)
            shownAtMs = System.currentTimeMillis()
            showSkeleton = true
        } else if (showSkeleton) {
            val elapsed = System.currentTimeMillis() - shownAtMs
            val remaining = (400L - elapsed).coerceAtLeast(0L)
            if (remaining > 0L) delay(remaining)
            showSkeleton = false
        }
    }

    if (showSkeleton) skeleton() else content()
}

/**
 * Subtle non-blocking chip indicating offline or local-only save state.
 */
@Composable
fun SavedOnPhoneChip(
    label: String,
    isOffline: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = com.example.ui.theme.LocalSchoolAutoColors.current
    val bg = if (isOffline) c.amberBg else c.greenBg
    val fg = if (isOffline) c.amber else c.green
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1
            )
        }
    }
}

