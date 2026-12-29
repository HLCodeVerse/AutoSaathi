package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors

/**
 * Hardware-accelerated dark obsidian curved header with ultra-subtle diamond woven pattern.
 * Zero bitmap overhead — drawn crisply via GPU Canvas commands.
 */
@Composable
fun ObsidianPatternHeader(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val c = LocalSchoolAutoColors.current
    val baseColor = c.heroBanner
    val diamondColor = Color.White.copy(alpha = if (c.isDark) 0.03f else 0.038f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = cornerRadius, bottomEnd = cornerRadius))
            .background(baseColor)
            .drawBehind {
                val cell = 38.dp.toPx()
                val cols = (size.width / cell).toInt() + 2
                val rows = (size.height / cell).toInt() + 2
                val stroke = 1.dp.toPx()
                for (r in 0..rows) {
                    val y = r * cell
                    for (col in 0..cols) {
                        val x = col * cell + (if (r % 2 == 0) 0f else cell * 0.5f)
                        drawLine(
                            color = diamondColor,
                            start = Offset(x, y - cell * 0.42f),
                            end = Offset(x + cell * 0.42f, y),
                            strokeWidth = stroke
                        )
                        drawLine(
                            color = diamondColor,
                            start = Offset(x + cell * 0.42f, y),
                            end = Offset(x, y + cell * 0.42f),
                            strokeWidth = stroke
                        )
                    }
                }
                // Warm ember ambient glow tucked top-right
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(c.accent.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.12f),
                        radius = size.width * 0.58f
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.12f),
                    radius = size.width * 0.58f
                )
            },
        content = content
    )
}

/**
 * Signature Vibrant Ember Gradient Hero Card inspired by the merchant dashboard reference.
 * Features:
 *  - Smooth multi-stop diagonal orange gradient
 *  - Privacy eye toggle to hide/show rupee amount
 *  - Smooth GPU-animated white Bezier sparkline chart with glowing endpoint dot
 *  - Soft percentage pill badge
 *  - 3-column inline KPI row with translucent hairline vertical dividers
 */
@Composable
fun EmberGradientHeroCard(
    label: String,
    amountText: String,
    trendPillText: String,
    sparklinePoints: List<Float>,
    metrics: List<Triple<String, String, String?>>, // (value, caption, unused/optional)
    amountHidden: Boolean,
    onToggleHideAmount: () -> Unit,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current

    var drawTrigger by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { drawTrigger = true }
    val chartProgress by animateFloatAsState(
        targetValue = if (drawTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduced) 0 else 700, easing = FastOutSlowInEasing),
        label = "sparklineDraw"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "heroScale"
    )

    val normalizedPoints = remember(sparklinePoints) {
        if (sparklinePoints.size >= 2) {
            val minV = sparklinePoints.minOrNull() ?: 0f
            val maxV = sparklinePoints.maxOrNull() ?: 1f
            val span = (maxV - minV).coerceAtLeast(1f)
            sparklinePoints.map { ((it - minV) / span).coerceIn(0.08f, 0.96f) }
        } else {
            listOf(0.20f, 0.42f, 0.34f, 0.62f, 0.50f, 0.80f, 0.92f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(c.emberBright, c.accent, c.emberDeep),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 650f)
                )
            )
            .drawBehind {
                // Soft diagonal satin highlight across the card
                val sheen = Path().apply {
                    moveTo(size.width * 0.36f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, size.height * 0.68f)
                    lineTo(size.width * 0.08f, size.height)
                    close()
                }
                drawPath(
                    path = sheen,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                        start = Offset(size.width * 0.4f, 0f),
                        end = Offset(size.width * 0.8f, size.height)
                    )
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCardClick()
                }
            )
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleHideAmount()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (amountHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (amountHidden) "Show amount" else "Hide amount",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(
                        text = if (amountHidden) "₹ •••••" else amountText,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 34.sp,
                            lineHeight = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(4.dp))

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = trendPillText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Animated Glowing Bezier Sparkline
                Canvas(
                    modifier = Modifier
                        .weight(0.9f)
                        .height(86.dp)
                        .padding(start = 6.dp, top = 8.dp, bottom = 4.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val count = normalizedPoints.size
                    val stepX = w / (count - 1).coerceAtLeast(1)
                    val pts = normalizedPoints.mapIndexed { idx, v ->
                        Offset(idx * stepX, h - (v * h * 0.88f) - h * 0.06f)
                    }

                    val linePath = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        for (i in 1 until pts.size) {
                            val prev = pts[i - 1]
                            val curr = pts[i]
                            val midX = (prev.x + curr.x) * 0.5f
                            cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                        }
                    }

                    val clipRight = w * chartProgress
                    val areaPath = Path().apply {
                        addPath(linePath)
                        lineTo(pts.last().x, h)
                        lineTo(pts.first().x, h)
                        close()
                    }

                    // Area fill under curve
                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.30f * chartProgress),
                                Color.White.copy(alpha = 0.0f)
                            )
                        )
                    )

                    // Smooth crisp white sparkline stroke
                    drawPath(
                        path = linePath,
                        color = Color.White.copy(alpha = 0.96f),
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(
                                intervals = floatArrayOf(w * 2.2f * chartProgress.coerceAtLeast(0.01f), w * 3f),
                                phase = 0f
                            )
                        )
                    )

                    // Glowing endpoint dot once drawn
                    if (clipRight >= w * 0.85f) {
                        val endPt = pts.last()
                        drawCircle(
                            color = Color.White.copy(alpha = 0.32f),
                            radius = 10.dp.toPx(),
                            center = endPt
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 4.5.dp.toPx(),
                            center = endPt
                        )
                    }
                }
            }

            // Hairline translucent divider above 3-col inline KPI row
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.18f))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                metrics.forEachIndexed { idx, (value, caption, _) ->
                    if (idx > 0) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(28.dp)
                                .background(Color.White.copy(alpha = 0.24f))
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (amountHidden && value.startsWith("₹")) "₹•••" else value,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Live glowing status dot (e.g., green pulsing dot on Duty toggle or orange dot on Notifications).
 */
@Composable
fun PulsingStatusDot(
    color: Color,
    size: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val pulse = if (reduced) 0.5f else {
        val transition = rememberInfiniteTransition(label = "liveDot")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "liveDotAlpha"
        )
        value
    }

    Box(
        modifier = modifier.size(size * 2.2f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 2.2f)
                .graphicsLayer {
                    scaleX = 0.7f + pulse * 0.45f
                    scaleY = 0.7f + pulse * 0.45f
                    alpha = 0.36f * (1f - pulse * 0.35f)
                }
                .clip(CircleShape)
                .background(color)
        )
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Dashed orange timeline connector matching the shipment card aesthetic in the reference image.
 */
@Composable
fun TimelineRouteConnector(
    fromLabel: String,
    toLabel: String,
    badgeLabel: String,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.fillMaxWidth().height(24.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxWidth().height(16.dp).padding(horizontal = 8.dp)) {
                val midY = size.height / 2f
                drawLine(
                    color = c.accent.copy(alpha = 0.72f),
                    start = Offset(10f, midY),
                    end = Offset(size.width - 10f, midY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
                // Start orange node
                drawCircle(color = c.accent.copy(alpha = 0.22f), radius = 9.dp.toPx(), center = Offset(4f, midY))
                drawCircle(color = c.accent, radius = 4.5.dp.toPx(), center = Offset(4f, midY))
                // End obsidian ring node
                drawCircle(color = c.obsidian, radius = 6.dp.toPx(), center = Offset(size.width - 4f, midY), style = Stroke(width = 2.dp.toPx()))
                drawCircle(color = c.obsidian, radius = 2.2.dp.toPx(), center = Offset(size.width - 4f, midY))
            }
            if (badgeLabel.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = c.obsidian
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = fromLabel.ifBlank { "Pickup" },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = toLabel.ifBlank { "School" },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Pastel squircle icon tile matching the Quick Actions / Active Orders cards in the reference image.
 */
@Composable
fun QuickActionSquircleTile(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
) {
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "squircleScale"
    )

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.cardBorder),
        shadowElevation = if (c.isDark) 0.dp else 1.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = c.accent,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

/**
 * Full-width bold Obsidian pill button matching the Sign Out button in the reference profile screen.
 */
@Composable
fun ObsidianPillButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = LocalSchoolAutoColors.current.obsidian,
    contentColor: Color = Color.White
) {
    val reduced = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.97f else 1f,
        animationSpec = tween(durationMillis = if (reduced) 0 else 100),
        label = "obsidianBtnScale"
    )
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Sleek pill-shaped toggle switch styled after the vibrant orange "Open" switch in the reference image.
 */
@Composable
fun EmberStatusToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) c.accent else MaterialTheme.colorScheme.outline,
        animationSpec = tween(if (reduced) 0 else 200),
        label = "toggleTrack"
    )
    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "toggleThumb"
    )

    Box(
        modifier = modifier
            .size(width = 56.dp, height = 48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(!checked)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(54.dp)
                .height(31.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(trackColor)
                .padding(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(25.dp)
                    .graphicsLayer {
                        translationX = thumbProgress * 23.dp.toPx()
                    }
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}
