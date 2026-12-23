package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TrendingUp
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.MoneyAndDates
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors

data class ChartSlice(
    val label: String,
    val value: Float,
    val color: Color,
    val valueText: String
)

data class DayBarPoint(
    val label: String,
    val fraction: Float, // 0f..1f
    val displayText: String
)

@Composable
fun IncomeExpenseBarChart(
    incomePaise: Long,
    expensePaise: Long,
    incomeLabel: String = "Income",
    expenseLabel: String = "Expense",
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    var triggered by remember { mutableStateOf(false) }
    LaunchedEffect(incomePaise, expensePaise) { triggered = true }

    val animProgress by animateFloatAsState(
        targetValue = if (triggered) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduced) 0 else 700, easing = FastOutSlowInEasing),
        label = "incomeExpenseBars"
    )
    val maxVal = maxOf(incomePaise, expensePaise, 1L).toFloat()
    val net = incomePaise - expensePaise

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$incomeLabel vs $expenseLabel",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (net >= 0) c.greenBg else c.redBg
                ) {
                    Text(
                        text = if (net >= 0) "+${MoneyAndDates.formatPaise(net)}" else "-${MoneyAndDates.formatPaise(-net)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (net >= 0) c.green else c.red,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = incomeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.24f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Canvas(
                    modifier = Modifier
                        .weight(0.50f)
                        .height(22.dp)
                ) {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(color = trackColor, size = size, cornerRadius = corner)
                    val w = (incomePaise / maxVal).coerceIn(0f, 1f) * size.width * animProgress
                    if (w > 2f) {
                        drawRoundRect(color = c.green, size = Size(w, size.height), cornerRadius = corner)
                    }
                }
                Text(
                    text = MoneyAndDates.formatPaise(incomePaise),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.green,
                    modifier = Modifier.weight(0.26f),
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = expenseLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.24f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Canvas(
                    modifier = Modifier
                        .weight(0.50f)
                        .height(22.dp)
                ) {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(color = trackColor, size = size, cornerRadius = corner)
                    val w = (expensePaise / maxVal).coerceIn(0f, 1f) * size.width * animProgress
                    if (w > 2f) {
                        drawRoundRect(color = c.red, size = Size(w, size.height), cornerRadius = corner)
                    }
                }
                Text(
                    text = MoneyAndDates.formatPaise(expensePaise),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = c.red,
                    modifier = Modifier.weight(0.26f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun AttendanceTrendChart(
    points: List<DayBarPoint>,
    title: String = "Last 7 Days Attendance",
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    var triggered by remember { mutableStateOf(false) }
    LaunchedEffect(points) { triggered = true }

    val animProgress by animateFloatAsState(
        targetValue = if (triggered) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduced) 0 else 750, easing = FastOutSlowInEasing),
        label = "attendanceTrend"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
                val avgPct = if (points.any { it.fraction > 0f }) {
                    (points.filter { it.fraction > 0f }.map { it.fraction }.average() * 100).toInt()
                } else 0
                PercentPill(
                    percent = avgPct,
                    fg = if (avgPct >= 80) c.green else if (avgPct >= 50) c.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                    bg = if (avgPct >= 80) c.greenBg else if (avgPct >= 50) c.amberBg else trackColor
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                if (points.isEmpty()) return@Canvas
                val slotW = size.width / points.size
                val barW = (slotW * 0.56f).coerceAtMost(32.dp.toPx())
                val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())

                points.forEachIndexed { idx, pt ->
                    val left = idx * slotW + (slotW - barW) / 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = corner
                    )
                    val h = (pt.fraction.coerceIn(0f, 1f)) * size.height * animProgress
                    if (h > 2f) {
                        val barColor = when {
                            pt.fraction >= 0.8f -> c.green
                            pt.fraction >= 0.5f -> c.amber
                            else -> c.red
                        }
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, size.height - h),
                            size = Size(barW, h),
                            cornerRadius = corner
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { pt ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = pt.displayText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (pt.fraction > 0f) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DonutBreakdownChart(
    title: String,
    centerLabel: String,
    centerValue: String,
    slices: List<ChartSlice>,
    donutSize: Dp = 128.dp,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    var triggered by remember { mutableStateOf(false) }
    LaunchedEffect(slices) { triggered = true }

    val animProgress by animateFloatAsState(
        targetValue = if (triggered) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduced) 0 else 800, easing = FastOutSlowInEasing),
        label = "donutBreakdown"
    )
    val total = slices.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(0.001f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeSlices = slices.filter { it.value > 0f }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(donutSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(donutSize)) {
                        val strokeW = 16.dp.toPx()
                        val pad = strokeW / 2f
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                        val topLeft = Offset(pad, pad)
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW)
                        )
                        if (activeSlices.isNotEmpty()) {
                            var start = -90f
                            val gap = if (activeSlices.size > 1) 4f else 0f
                            activeSlices.forEach { sl ->
                                val sweep = (sl.value / total) * 360f * animProgress
                                val drawSweep = (sweep - gap).coerceAtLeast(1f)
                                drawArc(
                                    color = sl.color,
                                    startAngle = start + gap / 2f,
                                    sweepAngle = drawSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                                start += sweep
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = centerValue,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1
                        )
                        Text(
                            text = centerLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (activeSlices.isEmpty()) {
                        Text(
                            text = "No data yet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        activeSlices.forEach { sl ->
                            val pct = ((sl.value / total) * 100f).toInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(sl.color)
                                )
                                Text(
                                    text = sl.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${sl.valueText} ($pct%)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (activeSlices.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    activeSlices.forEach { sl ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = sl.color.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${sl.label} • ${((sl.value / total) * 100f).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = sl.color,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MiniSparkBarsCard(
    title: String,
    points: List<DayBarPoint>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    var triggered by remember { mutableStateOf(false) }
    LaunchedEffect(points) { triggered = true }

    val anim by animateFloatAsState(
        targetValue = if (triggered) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduced) 0 else 650, easing = FastOutSlowInEasing),
        label = "sparkBars"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val avgPct = if (points.any { it.fraction > 0f }) {
        (points.filter { it.fraction > 0f }.map { it.fraction }.average() * 100).toInt()
    } else 0

    BouncyCard(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                PercentPill(
                    percent = avgPct,
                    fg = if (avgPct >= 80) c.green else if (avgPct >= 50) c.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                    bg = if (avgPct >= 80) c.greenBg else if (avgPct >= 50) c.amberBg else trackColor
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                if (points.isEmpty()) return@Canvas
                val slot = size.width / points.size
                val barW = (slot * 0.50f).coerceAtMost(24.dp.toPx())
                val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                points.forEachIndexed { i, pt ->
                    val left = i * slot + (slot - barW) / 2f
                    drawRoundRect(trackColor, Offset(left, 0f), Size(barW, size.height), corner)
                    val h = pt.fraction.coerceIn(0f, 1f) * size.height * anim
                    if (h > 2f) {
                        val col = when {
                            pt.fraction >= 0.8f -> c.green
                            pt.fraction >= 0.5f -> c.amber
                            else -> c.red
                        }
                        drawRoundRect(col, Offset(left, size.height - h), Size(barW, h), corner)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { pt ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(0.dp))
        }
    }
}
