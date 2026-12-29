package com.example.ui.components

import android.content.Intent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.MoneyAndDates
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SparkleSeed(
    val xFrac: Float,
    val baseY: Float,
    val speed: Float,
    val phase: Float,
    val radiusDp: Float,
    val isGold: Boolean
)

/**
 * Compact, alive, GPU-accelerated animated Referral & Wallet spotlight card for Home.
 * Features a flowing metallic shimmer sweep, pulsing radial aura, floating sparkle coins,
 * rotating soft light rays, live wallet balance pill, and one-tap native share.
 */
@Composable
fun LiveReferralBannerCard(
    referralCode: String,
    walletBalancePaise: Long,
    directReferrals: Int,
    hideAmounts: Boolean = false,
    onOpenRefer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current

    val seeds = remember {
        listOf(
            SparkleSeed(0.08f, 0.85f, 1.0f, 0.0f, 2.2f, true),
            SparkleSeed(0.22f, 0.60f, 0.8f, 0.35f, 1.6f, false),
            SparkleSeed(0.41f, 0.90f, 1.2f, 0.70f, 2.6f, true),
            SparkleSeed(0.58f, 0.72f, 0.9f, 0.15f, 1.8f, false),
            SparkleSeed(0.73f, 0.88f, 1.1f, 0.55f, 2.8f, true),
            SparkleSeed(0.84f, 0.50f, 0.75f, 0.82f, 2.0f, true),
            SparkleSeed(0.92f, 0.78f, 1.05f, 0.28f, 1.7f, false),
            SparkleSeed(0.33f, 0.35f, 0.65f, 0.91f, 1.5f, true),
            SparkleSeed(0.66f, 0.30f, 0.70f, 0.44f, 1.9f, false),
            SparkleSeed(0.16f, 0.42f, 0.95f, 0.62f, 2.1f, true)
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "referralLiveMotion")
    val shimmerProgress by infiniteTransition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerSweep"
    )
    val particleClock by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particleFloat"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "giftPulse"
    )
    val glowRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auraRotate"
    )

    val effShimmer = if (reduced) 0.4f else shimmerProgress
    val effClock = if (reduced) 0.25f else particleClock
    val effPulse = if (reduced) 1f else pulse
    val effRot = if (reduced) 20f else glowRotation

    val shareText = if (referralCode.isNotBlank()) {
        "Join me on AutoSaathi — manage school auto attendance, fees & routes effortlessly! Use my referral code $referralCode when you sign up."
    } else {
        "Manage school auto attendance, fees & routes effortlessly with AutoSaathi!"
    }

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onOpenRefer()
        },
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF17131C),
        border = BorderStroke(1.dp, Color(0xFFFF7A3D).copy(alpha = 0.35f)),
        shadowElevation = if (c.isDark) 0.dp else 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_referral_live_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF16131E),
                            Color(0xFF281726),
                            Color(0xFF3E1C14)
                        )
                    )
                )
        ) {
            // GPU-accelerated Canvas animation layer
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height

                // Breathing radial Ember & Gold nebula in top-right
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFF5E1A).copy(alpha = 0.38f * effPulse),
                            Color(0xFFFFB74D).copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.88f, h * 0.25f),
                        radius = h * 1.15f
                    ),
                    radius = h * 1.15f,
                    center = Offset(w * 0.88f, h * 0.25f)
                )

                // Soft rotating geometric rays behind left emblem
                val rayCenter = Offset(34.dp.toPx(), h * 0.5f)
                rotate(degrees = effRot, pivot = rayCenter) {
                    val rayLen = 46.dp.toPx()
                    for (i in 0 until 6) {
                        val angle = (i * 60.0) * (PI / 180.0)
                        val p = Path().apply {
                            moveTo(rayCenter.x, rayCenter.y)
                            lineTo(
                                rayCenter.x + (cos(angle - 0.18) * rayLen).toFloat(),
                                rayCenter.y + (sin(angle - 0.18) * rayLen).toFloat()
                            )
                            lineTo(
                                rayCenter.x + (cos(angle + 0.18) * rayLen).toFloat(),
                                rayCenter.y + (sin(angle + 0.18) * rayLen).toFloat()
                            )
                            close()
                        }
                        drawPath(p, color = Color(0xFFFFD54F).copy(alpha = 0.08f))
                    }
                }

                // Floating golden & ember sparkle particles
                seeds.forEach { seed ->
                    val t = (effClock * seed.speed + seed.phase) % 1f
                    val y = h * (1.08f - t * 1.2f)
                    val sway = sin((t * 2f * PI).toFloat()) * 6.dp.toPx()
                    val x = w * seed.xFrac + sway
                    val alpha = sin((t * PI).toFloat()).coerceIn(0f, 1f) * 0.82f
                    val color = if (seed.isGold) Color(0xFFFFD54F) else Color(0xFFFF7A3D)
                    drawCircle(
                        color = color.copy(alpha = alpha),
                        radius = seed.radiusDp.dp.toPx(),
                        center = Offset(x, y)
                    )
                }

                // Flowing diagonal metallic shimmer sweep
                val sweepX = w * effShimmer
                val band = w * 0.34f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.11f),
                            Color(0xFFFFD54F).copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        start = Offset(sweepX - band, 0f),
                        end = Offset(sweepX + band, h)
                    )
                )
            }

            // Foreground content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    // Pulsing glowing gift badge
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .graphicsLayer {
                                scaleX = effPulse
                                scaleY = effPulse
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFFFF6E2E), Color(0xFFFFB300))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Refer and earn",
                            tint = Color.White,
                            modifier = Modifier.size(23.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Refer & Earn",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = Color.White,
                                maxLines = 1
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFF00E5A0).copy(alpha = 0.2f),
                                border = BorderStroke(0.6.dp, Color(0xFF00E5A0).copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF00E5A0))
                                    )
                                    Text(
                                        text = "LIVE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.6.sp
                                        ),
                                        color = Color(0xFF7FFFD4)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (referralCode.isNotBlank()) {
                                "Code $referralCode • Invite drivers & save on plans"
                            } else {
                                "Invite fellow drivers & earn wallet rewards"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Native one-tap share button with 48dp touch target
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            runCatching {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share referral code"))
                            }
                        },
                        modifier = Modifier.testTag("home_referral_share_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share referral code",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Compact live stats bar: Wallet Balance + Direct Referrals + Open CTA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.11f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (hideAmounts) "₹ ••" else MoneyAndDates.formatPaise(walletBalancePaise),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = "wallet",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.11f)
                    ) {
                        Text(
                            text = "$directReferrals joined",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color(0xFF7FFFD4),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            maxLines = 1
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFFF5E1A)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Open",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
