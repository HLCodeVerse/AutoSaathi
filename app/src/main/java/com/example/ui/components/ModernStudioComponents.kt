package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import java.time.LocalDate
import kotlin.math.sin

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

enum class HeaderSeason(val badgeLabel: String) {
    WINTER("Winter Season"),
    NEW_YEAR("Happy New Year"),
    SPRING_HOLI("Spring Festive"),
    SUMMER("Sunny Season"),
    MONSOON("Monsoon Drive"),
    FESTIVE_DIWALI("Festive Season")
}

fun currentHeaderSeason(today: LocalDate = LocalDate.now()): HeaderSeason {
    val m = today.monthValue
    val d = today.dayOfMonth
    return when {
        (m == 12 && d >= 28) || (m == 1 && d <= 5) -> HeaderSeason.NEW_YEAR
        m == 12 || m == 1 || m == 2 -> HeaderSeason.WINTER
        m == 3 -> HeaderSeason.SPRING_HOLI
        m in 4..6 -> HeaderSeason.SUMMER
        m in 7..9 -> HeaderSeason.MONSOON
        else -> HeaderSeason.FESTIVE_DIWALI
    }
}

/**
 * Live GPU-accelerated seasonal & festival animated header (like shopping apps):
 *  - WINTER / NEW_YEAR (Dec–Feb): Deep twilight pine sky, crescent moon, twinkling stars,
 *    drifting multi-depth snowfall with horizontal sway, and snow-dusted little pine trees!
 *  - SPRING_HOLI (Mar): Warm dusk berry sky with drifting pastel powder specks.
 *  - SUMMER (Apr–Jun): Warm amber sunset glow with soft floating golden light motes.
 *  - MONSOON (Jul–Sep): Cool slate rain sky with gentle slanted rain streaks & soft clouds.
 *  - FESTIVE_DIWALI (Oct–Nov): Deep indigo-plum festive sky with warm floating diya sparks.
 */
@Composable
fun SeasonalFestivalHeader(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    season: HeaderSeason = remember { currentHeaderSeason() },
    content: @Composable BoxScope.() -> Unit
) {
    val reduced = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "seasonalHeader")
    val animPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "seasonPhase"
    )
    val twinklePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinklePhase"
    )

    val phase = if (reduced) 0.25f else animPhase
    val twinkle = if (reduced) 0.6f else twinklePhase

    // Pre-seeded deterministic particle configs (zero allocation per frame)
    val flakes = remember {
        List(32) { idx ->
            val seed = (idx * 37 + 13) % 100
            val speed = 0.65f + ((idx * 17) % 10) * 0.14f
            Triple(
                seed / 100f,               // base X ratio
                ((idx * 53) % 100) / 100f, // base Y offset
                speed                      // fall speed multiplier
            )
        }
    }
    val stars = remember {
        List(16) { idx ->
            Triple(
                ((idx * 29 + 7) % 94 + 3) / 100f,
                ((idx * 19 + 5) % 44 + 4) / 100f,
                1.0f + (idx % 3) * 0.55f
            )
        }
    }

    val skyBrush = remember(season) {
        when (season) {
            HeaderSeason.WINTER, HeaderSeason.NEW_YEAR -> Brush.verticalGradient(
                listOf(Color(0xFF0C1826), Color(0xFF142738), Color(0xFF18222B))
            )
            HeaderSeason.SPRING_HOLI -> Brush.verticalGradient(
                listOf(Color(0xFF1F122B), Color(0xFF2B1B36), Color(0xFF1A1421))
            )
            HeaderSeason.SUMMER -> Brush.verticalGradient(
                listOf(Color(0xFF1E1712), Color(0xFF2A1D13), Color(0xFF171310))
            )
            HeaderSeason.MONSOON -> Brush.verticalGradient(
                listOf(Color(0xFF0E1B24), Color(0xFF162B38), Color(0xFF132029))
            )
            HeaderSeason.FESTIVE_DIWALI -> Brush.verticalGradient(
                listOf(Color(0xFF1A1026), Color(0xFF2B1626), Color(0xFF1C1317))
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = cornerRadius, bottomEnd = cornerRadius))
            .background(skyBrush)
            .drawBehind {
                val w = size.width
                val h = size.height

                when (season) {
                    HeaderSeason.WINTER, HeaderSeason.NEW_YEAR -> {
                        // Soft icy moonlight halo + crisp crescent moon top-right
                        val moonCenter = Offset(w * 0.77f, h * 0.24f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x38DCEEFF), Color.Transparent),
                                center = moonCenter,
                                radius = 58.dp.toPx()
                            ),
                            radius = 58.dp.toPx(),
                            center = moonCenter
                        )
                        drawCircle(
                            color = Color(0xFFEAF3FF).copy(alpha = 0.9f),
                            radius = 12.dp.toPx(),
                            center = moonCenter
                        )
                        drawCircle(
                            color = Color(0xFF112131),
                            radius = 10.5.dp.toPx(),
                            center = Offset(moonCenter.x - 4.dp.toPx(), moonCenter.y - 2.dp.toPx())
                        )

                        // Twinkling winter stars
                        stars.forEachIndexed { idx, (sx, sy, sr) ->
                            val localTwinkle = if (idx % 2 == 0) twinkle else 1f - twinkle
                            drawCircle(
                                color = Color.White.copy(alpha = 0.22f + 0.58f * localTwinkle),
                                radius = sr.dp.toPx() * 0.65f,
                                center = Offset(w * sx, h * sy)
                            )
                        }

                        // Gentle snowbank rolling silhouette along bottom edge
                        val hillPath = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h - 18.dp.toPx())
                            cubicTo(
                                w * 0.24f, h - 30.dp.toPx(),
                                w * 0.54f, h - 10.dp.toPx(),
                                w * 0.78f, h - 22.dp.toPx()
                            )
                            quadraticTo(w * 0.90f, h - 28.dp.toPx(), w, h - 14.dp.toPx())
                            lineTo(w, h)
                            close()
                        }
                        drawPath(path = hillPath, color = Color.White.copy(alpha = 0.14f))

                        // Little snow-dusted pine trees tucked cleanly on sides & horizon
                        val trees = listOf(
                            Triple(0.06f, 0.96f, 34f),
                            Triple(0.14f, 0.98f, 26f),
                            Triple(0.22f, 0.99f, 19f),
                            Triple(0.76f, 0.99f, 21f),
                            Triple(0.85f, 0.98f, 30f),
                            Triple(0.94f, 0.96f, 38f)
                        )
                        trees.forEachIndexed { i, (txRatio, tyRatio, treeHeightDp) ->
                            val tx = w * txRatio
                            val baseY = h * tyRatio
                            val th = treeHeightDp.dp.toPx()
                            val tw = th * 0.52f
                            val treeColor = if (i % 2 == 0) Color(0xFF0B2228) else Color(0xFF103038)
                            val capColor = Color(0xFFEFF7FF).copy(alpha = 0.52f)

                            // Trunk
                            drawLine(
                                color = Color(0xFF091318),
                                start = Offset(tx, baseY),
                                end = Offset(tx, baseY - th * 0.22f),
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            // Two layered pine triangles
                            val lower = Path().apply {
                                moveTo(tx, baseY - th * 0.78f)
                                lineTo(tx - tw * 0.62f, baseY - th * 0.14f)
                                lineTo(tx + tw * 0.62f, baseY - th * 0.14f)
                                close()
                            }
                            val upper = Path().apply {
                                moveTo(tx, baseY - th)
                                lineTo(tx - tw * 0.44f, baseY - th * 0.46f)
                                lineTo(tx + tw * 0.44f, baseY - th * 0.46f)
                                close()
                            }
                            val snowCap = Path().apply {
                                moveTo(tx, baseY - th)
                                lineTo(tx - tw * 0.22f, baseY - th * 0.73f)
                                lineTo(tx, baseY - th * 0.70f)
                                lineTo(tx + tw * 0.22f, baseY - th * 0.73f)
                                close()
                            }
                            drawPath(lower, treeColor)
                            drawPath(upper, treeColor)
                            drawPath(snowCap, capColor)
                        }

                        // Live drifting snowfall (multi-depth soft flakes with smooth sway)
                        flakes.forEachIndexed { idx, (baseX, baseY, speed) ->
                            val yNorm = (baseY + phase * speed) % 1f
                            val sway = sin((phase * 6.28318f * speed + idx * 0.7f).toDouble()).toFloat() * 12.dp.toPx()
                            val px = (w * baseX + sway + w) % w
                            val py = h * yNorm
                            val radius = (1.3f + (idx % 3) * 0.9f).dp.toPx()
                            val alpha = (0.28f + (idx % 4) * 0.16f) * (1f - (yNorm * 0.35f))
                            drawCircle(
                                color = Color.White.copy(alpha = alpha.coerceIn(0.15f, 0.85f)),
                                radius = radius,
                                center = Offset(px, py)
                            )
                        }
                    }

                    HeaderSeason.MONSOON -> {
                        val dropColor = Color(0xFFA8D8FF).copy(alpha = 0.28f)
                        flakes.take(26).forEachIndexed { idx, (bx, by, spd) ->
                            val yNorm = (by + phase * spd * 1.8f) % 1f
                            val px = (w * bx - yNorm * 22.dp.toPx() + w) % w
                            val py = h * yNorm
                            drawLine(
                                color = dropColor,
                                start = Offset(px, py),
                                end = Offset(px - 4.dp.toPx(), py + 12.dp.toPx()),
                                strokeWidth = 1.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    HeaderSeason.FESTIVE_DIWALI -> {
                        val sparkColors = listOf(Color(0xFFFFB74D), Color(0xFFFF7043), Color(0xFFFFE082))
                        flakes.take(24).forEachIndexed { idx, (bx, by, spd) ->
                            val yNorm = (1f - ((by + phase * spd * 0.7f) % 1f))
                            val sway = sin((phase * 6.28318f + idx).toDouble()).toFloat() * 8.dp.toPx()
                            drawCircle(
                                color = sparkColors[idx % sparkColors.size].copy(alpha = 0.25f + 0.45f * twinkle),
                                radius = (1.6f + (idx % 3) * 0.8f).dp.toPx(),
                                center = Offset((w * bx + sway + w) % w, h * yNorm)
                            )
                        }
                    }

                    HeaderSeason.SPRING_HOLI -> {
                        val colors = listOf(Color(0xFFFF6E9E), Color(0xFFFFC107), Color(0xFF4DD0E1), Color(0xFFBA68C8))
                        flakes.take(22).forEachIndexed { idx, (bx, by, spd) ->
                            val yNorm = (by + phase * spd * 0.6f) % 1f
                            val sway = sin((phase * 6.28318f + idx).toDouble()).toFloat() * 14.dp.toPx()
                            drawCircle(
                                color = colors[idx % colors.size].copy(alpha = 0.24f),
                                radius = (2.8f + (idx % 3) * 1.4f).dp.toPx(),
                                center = Offset((w * bx + sway + w) % w, h * yNorm)
                            )
                        }
                    }

                    HeaderSeason.SUMMER -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x38FFAE42), Color.Transparent),
                                center = Offset(w * 0.86f, h * 0.14f),
                                radius = w * 0.56f
                            ),
                            radius = w * 0.56f,
                            center = Offset(w * 0.86f, h * 0.14f)
                        )
                        flakes.take(18).forEachIndexed { idx, (bx, by, spd) ->
                            val yNorm = (by + phase * spd * 0.4f) % 1f
                            drawCircle(
                                color = Color(0xFFFFD54F).copy(alpha = 0.18f + 0.16f * twinkle),
                                radius = (1.5f + (idx % 3)).dp.toPx(),
                                center = Offset(w * bx, h * yNorm)
                            )
                        }
                    }
                }
            },
        content = content
    )
}

/**
 * Compact, vibrant Ember Gradient Hero Card inspired by the merchant dashboard reference.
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
            .clip(RoundedCornerShape(20.dp))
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
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1.15f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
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
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Text(
                        text = if (amountHidden) "₹ •••••" else amountText,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(2.dp))

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = trendPillText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                // Animated Glowing Bezier Sparkline
                Canvas(
                    modifier = Modifier
                        .weight(0.85f)
                        .height(64.dp)
                        .padding(start = 6.dp, top = 4.dp, bottom = 2.dp)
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
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.cardBorder),
        shadowElevation = if (c.isDark) 0.dp else 1.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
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
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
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
