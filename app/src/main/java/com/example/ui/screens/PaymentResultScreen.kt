package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.MoneyAndDates
import com.example.ui.PaymentOutcomeKind
import com.example.ui.PaymentOutcomeState
import com.example.ui.components.PulsingStatusDot
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import kotlinx.coroutines.delay
import kotlin.math.sin

private data class ConfettiSpec(
    val xFrac: Float,
    val yOffset: Float,
    val speed: Float,
    val sizeDp: Float,
    val drift: Float,
    val color: Color,
    val isCircle: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentResultScreen(
    outcome: PaymentOutcomeState,
    onGoHome: () -> Unit,
    onRetry: () -> Unit,
    onBackToPlans: () -> Unit
) {
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current

    BackHandler {
        if (outcome.kind == PaymentOutcomeKind.SUCCESS) onGoHome() else onBackToPlans()
    }

    val autoRedirectSecondsTotal = 6
    var secondsRemaining by remember(outcome.timestampMs, outcome.kind) {
        mutableIntStateOf(autoRedirectSecondsTotal)
    }

    if (outcome.kind == PaymentOutcomeKind.SUCCESS) {
        LaunchedEffect(outcome.timestampMs, outcome.kind) {
            for (sec in autoRedirectSecondsTotal downTo 1) {
                secondsRemaining = sec
                delay(1000L)
            }
            secondsRemaining = 0
            onGoHome()
        }
    }

    // Entrance spring + subtle error shake / success celebration check draw
    val badgeScale = remember(outcome.timestampMs, outcome.kind) { Animatable(if (reduced) 1f else 0.55f) }
    val checkProgress = remember(outcome.timestampMs, outcome.kind) { Animatable(if (reduced) 1f else 0f) }
    val cardSlideY = remember(outcome.timestampMs, outcome.kind) { Animatable(if (reduced) 0f else 48f) }
    val cardAlpha = remember(outcome.timestampMs, outcome.kind) { Animatable(if (reduced) 1f else 0f) }
    val shakeOffset = remember(outcome.timestampMs, outcome.kind) { Animatable(0f) }

    LaunchedEffect(outcome.timestampMs, outcome.kind, reduced) {
        if (!reduced) {
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            cardAlpha.animateTo(1f, animationSpec = tween(320, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(outcome.timestampMs, outcome.kind, reduced) {
        if (!reduced) {
            cardSlideY.animateTo(0f, animationSpec = tween(380, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(outcome.timestampMs, outcome.kind, reduced) {
        if (!reduced && outcome.kind == PaymentOutcomeKind.SUCCESS) {
            delay(140L)
            checkProgress.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
        } else if (!reduced && outcome.kind == PaymentOutcomeKind.FAILED) {
            val hops = listOf(-14f, 12f, -9f, 6f, -3f, 0f)
            for (h in hops) {
                shakeOffset.animateTo(h, tween(45))
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "paymentResultPulse")
    val haloPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloPulse"
    )
    val confettiFall by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confettiFall"
    )

    val confettiParticles = remember {
        val palette = listOf(
            Color(0xFF00E5A0),
            Color(0xFFFFB74D),
            Color(0xFFFF5E1A),
            Color(0xFF60A5FA),
            Color(0xFFFDE047),
            Color(0xFFA7F3D0)
        )
        List(26) { i ->
            ConfettiSpec(
                xFrac = ((i * 37 + 11) % 96) / 100f + 0.02f,
                yOffset = ((i * 23) % 100) / 100f,
                speed = 0.7f + (i % 4) * 0.25f,
                sizeDp = 5f + (i % 4) * 2.2f,
                drift = ((i % 5) - 2) * 14f,
                color = palette[i % palette.size],
                isCircle = i % 3 == 0
            )
        }
    }

    val accentColor = when (outcome.kind) {
        PaymentOutcomeKind.SUCCESS -> Color(0xFF00E5A0)
        PaymentOutcomeKind.CANCELLED -> Color(0xFFFFB74D)
        PaymentOutcomeKind.FAILED -> Color(0xFFFF6B6B)
    }
    val secondaryGlow = when (outcome.kind) {
        PaymentOutcomeKind.SUCCESS -> Color(0xFFFFB74D)
        PaymentOutcomeKind.CANCELLED -> c.accent
        PaymentOutcomeKind.FAILED -> Color(0xFFFF3B30)
    }
    val backgroundBrush = when (outcome.kind) {
        PaymentOutcomeKind.SUCCESS -> Brush.verticalGradient(
            colors = listOf(Color(0xFF07231A), Color(0xFF0E141C), Color(0xFF0D0E12))
        )
        PaymentOutcomeKind.CANCELLED -> Brush.verticalGradient(
            colors = listOf(Color(0xFF231910), Color(0xFF141318), Color(0xFF0D0E12))
        )
        PaymentOutcomeKind.FAILED -> Brush.verticalGradient(
            colors = listOf(Color(0xFF2E0D14), Color(0xFF171116), Color(0xFF0D0E12))
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .testTag(
                when (outcome.kind) {
                    PaymentOutcomeKind.SUCCESS -> "payment_success_screen"
                    PaymentOutcomeKind.CANCELLED -> "payment_cancelled_screen"
                    PaymentOutcomeKind.FAILED -> "payment_failed_screen"
                }
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        // Confetti & radial glow atmosphere on success
        if (outcome.kind == PaymentOutcomeKind.SUCCESS && !reduced) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.16f),
                        radius = size.width * 0.65f
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.16f),
                    radius = size.width * 0.65f
                )
                confettiParticles.forEachIndexed { idx, p ->
                    val progress = (confettiFall * p.speed + p.yOffset) % 1f
                    val y = progress * size.height * 0.65f
                    val x = (p.xFrac * size.width) + sin((progress * 6.28f + idx).toDouble()).toFloat() * p.drift
                    val alpha = (1f - (progress / 0.65f).coerceIn(0f, 1f)) * 0.8f
                    val px = p.sizeDp.dp.toPx()
                    if (p.isCircle) {
                        drawCircle(
                            color = p.color.copy(alpha = alpha),
                            radius = px * 0.45f,
                            center = Offset(x, y)
                        )
                    } else {
                        rotate(degrees = progress * 360f + idx * 24f, pivot = Offset(x, y)) {
                            drawRect(
                                color = p.color.copy(alpha = alpha),
                                topLeft = Offset(x - px * 0.5f, y - px * 0.28f),
                                size = Size(px, px * 0.56f)
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Minimal Top Action Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        if (outcome.kind == PaymentOutcomeKind.SUCCESS) onGoHome() else onBackToPlans()
                    },
                    modifier = Modifier.testTag("payment_result_close_button")
                ) {
                    Icon(
                        imageVector = if (outcome.kind == PaymentOutcomeKind.SUCCESS) {
                            Icons.Rounded.Close
                        } else {
                            Icons.AutoMirrored.Rounded.ArrowBack
                        },
                        contentDescription = "Back",
                        tint = Color.White.copy(alpha = 0.85f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PulsingStatusDot(color = accentColor, size = 7.dp)
                        Text(
                            text = when (outcome.kind) {
                                PaymentOutcomeKind.SUCCESS -> "PAYMENT CONFIRMED"
                                PaymentOutcomeKind.CANCELLED -> "CHECKOUT CANCELLED"
                                PaymentOutcomeKind.FAILED -> "PAYMENT NOT COMPLETED"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = accentColor
                        )
                    }
                }

                Spacer(Modifier.size(48.dp))
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = cardSlideY.value
                        alpha = cardAlpha.value
                    },
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Animated Hero Medallion & Headline
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .graphicsLayer {
                                    scaleX = badgeScale.value
                                    scaleY = badgeScale.value
                                    translationX = shakeOffset.value
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            val pulseScale = if (reduced) 1f else haloPulse
                            Box(
                                modifier = Modifier
                                    .size((98 * pulseScale).dp)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.14f))
                            )
                            Box(
                                modifier = Modifier
                                    .size(86.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(accentColor, secondaryGlow)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when (outcome.kind) {
                                    PaymentOutcomeKind.SUCCESS -> {
                                        Canvas(modifier = Modifier.size(44.dp)) {
                                            val p = checkProgress.value.coerceIn(0f, 1f)
                                            val start = Offset(size.width * 0.18f, size.height * 0.52f)
                                            val mid = Offset(size.width * 0.42f, size.height * 0.76f)
                                            val end = Offset(size.width * 0.84f, size.height * 0.26f)
                                            val path = Path().apply {
                                                moveTo(start.x, start.y)
                                                if (p <= 0.4f) {
                                                    val t = p / 0.4f
                                                    lineTo(
                                                        start.x + (mid.x - start.x) * t,
                                                        start.y + (mid.y - start.y) * t
                                                    )
                                                } else {
                                                    lineTo(mid.x, mid.y)
                                                    val t = ((p - 0.4f) / 0.6f).coerceIn(0f, 1f)
                                                    lineTo(
                                                        mid.x + (end.x - mid.x) * t,
                                                        mid.y + (end.y - mid.y) * t
                                                    )
                                                }
                                            }
                                            drawPath(
                                                path = path,
                                                color = Color(0xFF041C14),
                                                style = Stroke(
                                                    width = 5.5.dp.toPx(),
                                                    cap = StrokeCap.Round,
                                                    join = StrokeJoin.Round
                                                )
                                            )
                                        }
                                    }
                                    PaymentOutcomeKind.CANCELLED -> {
                                        Icon(
                                            imageVector = Icons.Rounded.Info,
                                            contentDescription = "Payment cancelled",
                                            tint = Color(0xFF1E1302),
                                            modifier = Modifier.size(44.dp)
                                        )
                                    }
                                    PaymentOutcomeKind.FAILED -> {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = "Payment failed",
                                            tint = Color.White,
                                            modifier = Modifier.size(44.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = outcome.headline.ifBlank {
                                when (outcome.kind) {
                                    PaymentOutcomeKind.SUCCESS -> "Congratulations!"
                                    PaymentOutcomeKind.CANCELLED -> "Payment Cancelled"
                                    PaymentOutcomeKind.FAILED -> "Payment Failed"
                                }
                            },
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = outcome.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.84f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }

                if (outcome.kind == PaymentOutcomeKind.SUCCESS) {
                    // Welcome Note & Congratulations Banner Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(Color(0xFFFFB74D).copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFFFFB74D),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Welcome to AutoSaathi ${outcome.planName}!",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Thank you for upgrading${if (outcome.driverName.isNotBlank()) ", ${outcome.driverName}" else ""}. Your trial limits are gone — your permanent ${outcome.planName} subscription is synced to the cloud and ready for every morning & return trip.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                }
                            }
                        }
                    }

                    // Permanent Upgraded Plan Details Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.5.dp, Color(0xFFFFB74D).copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("payment_success_upgraded_plan_card")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF103528), Color(0xFF192132), Color(0xFF1E1728))
                                        )
                                    )
                                    .drawBehind {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(Color(0xFFFFB74D).copy(alpha = 0.22f), Color.Transparent),
                                                center = Offset(size.width * 0.88f, size.height * 0.16f),
                                                radius = size.width * 0.55f
                                            ),
                                            center = Offset(size.width * 0.88f, size.height * 0.16f),
                                            radius = size.width * 0.55f
                                        )
                                    }
                                    .padding(18.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(13.dp))
                                                    .background(Color(0xFFFFB74D).copy(alpha = 0.18f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.WorkspacePremium,
                                                    contentDescription = "Upgraded Plan",
                                                    tint = Color(0xFFFFB74D),
                                                    modifier = Modifier.size(26.dp)
                                                )
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "PERMANENT UPGRADED PLAN",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        letterSpacing = 0.6.sp
                                                    ),
                                                    color = Color(0xFFFFB74D)
                                                )
                                                Text(
                                                    text = "${outcome.planName} Plan",
                                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = accentColor.copy(alpha = 0.2f),
                                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = "ACTIVE",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = accentColor,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = 0.09f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "VALIDITY ADDED",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White.copy(alpha = 0.7f)
                                                )
                                                Text(
                                                    text = "+${outcome.durationDays} Days Full Access",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = Color.White
                                                )
                                            }
                                            outcome.validUntilMs?.let { expiry ->
                                                Column(
                                                    horizontalAlignment = Alignment.End,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = "VALID UNTIL",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = Color.White.copy(alpha = 0.7f)
                                                    )
                                                    Text(
                                                        text = MoneyAndDates.formatTimestamp(expiry).substringBefore(','),
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = accentColor
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (outcome.features.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            outcome.features.forEach { perk ->
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = Color.White.copy(alpha = 0.12f)
                                                ) {
                                                    Text(
                                                        text = "✓ $perk",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Payment Receipt Breakdown Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color.White.copy(alpha = 0.07f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("payment_success_receipt_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Payment Receipt",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Approved",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = accentColor
                                        )
                                    }
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                                if (outcome.totalPlanValuePaise > 0L) {
                                    ReceiptRow("Plan Amount", MoneyAndDates.formatPaise(outcome.totalPlanValuePaise))
                                }
                                if (outcome.walletUsedPaise > 0L) {
                                    ReceiptRow(
                                        "Wallet Credit Applied",
                                        "- ${MoneyAndDates.formatPaise(outcome.walletUsedPaise)}",
                                        valueColor = accentColor
                                    )
                                }
                                ReceiptRow(
                                    "Paid Online",
                                    MoneyAndDates.formatPaise(outcome.amountPaidPaise),
                                    valueColor = Color.White,
                                    bold = true
                                )
                                val refId = outcome.gatewayPaymentId.ifBlank { outcome.paymentId }
                                if (refId.isNotBlank()) {
                                    ReceiptRow("Reference ID", refId)
                                }
                                ReceiptRow("Date & Time", MoneyAndDates.formatTimestamp(outcome.timestampMs))
                            }
                        }
                    }
                } else {
                    // Failed or Cancelled Summary & Helpful Details Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (outcome.kind == PaymentOutcomeKind.CANCELLED) {
                                        "Checkout Summary"
                                    } else {
                                        "Attempt Details"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                                ReceiptRow("Selected Plan", "${outcome.planName} (${outcome.durationDays} days)")
                                if (outcome.walletUsedPaise > 0L) {
                                    ReceiptRow(
                                        "Wallet Applied",
                                        "- ${MoneyAndDates.formatPaise(outcome.walletUsedPaise)}",
                                        valueColor = Color(0xFF00E5A0)
                                    )
                                }
                                ReceiptRow(
                                    "Payable Amount",
                                    MoneyAndDates.formatPaise(outcome.amountPaidPaise),
                                    bold = true
                                )
                                if (outcome.paymentId.isNotBlank()) {
                                    ReceiptRow("Reference", outcome.paymentId)
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (outcome.kind == PaymentOutcomeKind.CANCELLED) {
                                            "No amount was deducted from your bank or wallet."
                                        } else {
                                            "If any amount was debited by your bank, it refunds automatically within 3–5 business days."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(8.dp)) }
            }

            // Bottom Pinned Action Bar (Redirect to Home on success; Retry on Failed / Cancelled)
            Surface(
                color = Color(0xFF0D0E12).copy(alpha = 0.94f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (outcome.kind == PaymentOutcomeKind.SUCCESS) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Taking you to Home...",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Text(
                                    text = "${secondsRemaining}s",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = accentColor
                                )
                            }
                            LinearProgressIndicator(
                                progress = {
                                    ((autoRedirectSecondsTotal - secondsRemaining).toFloat() / autoRedirectSecondsTotal.toFloat())
                                        .coerceIn(0f, 1f)
                                },
                                color = accentColor,
                                trackColor = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                        Button(
                            onClick = onGoHome,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = Color(0xFF042016)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("payment_success_home_button")
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Continue to Home",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Button(
                            onClick = onRetry,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.accent,
                                contentColor = c.onAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("payment_outcome_retry_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Retry Payment",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                        OutlinedButton(
                            onClick = onBackToPlans,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("payment_outcome_back_button")
                        ) {
                            Text(
                                text = "Choose Another Plan",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    value: String,
    valueColor: Color = Color.White.copy(alpha = 0.92f),
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.68f)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = if (bold) {
                MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                )
            } else {
                MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                )
            },
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
