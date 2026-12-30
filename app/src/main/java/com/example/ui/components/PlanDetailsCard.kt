package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.MoneyAndDates
import com.example.domain.PlanEntitlements
import com.example.domain.SubscriptionAccessStatus
import com.example.domain.SubscriptionEvaluation
import com.example.ui.theme.LocalSchoolAutoColors
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanDetailsHighlightCard(
    eval: SubscriptionEvaluation,
    activePlanCode: String,
    activePlanName: String,
    entitlements: PlanEntitlements?,
    onOpenSubscription: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    var liveNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(eval.expiryEpochMs, eval.isReadOnly) {
        if (!eval.isReadOnly && eval.expiryEpochMs != null) {
            while (true) {
                liveNowMs = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    val isExpiredOrLocked = eval.isReadOnly ||
        eval.status == SubscriptionAccessStatus.EXPIRED_READ_ONLY ||
        eval.status == SubscriptionAccessStatus.BLOCKED
    val isGraceOrExpiring = !isExpiredOrLocked && (
        eval.status == SubscriptionAccessStatus.GRACE ||
            eval.expiresSoon ||
            eval.daysRemaining <= 7L
        )
    val needsUpgradeHighlight = isExpiredOrLocked || eval.isTrial || isGraceOrExpiring

    val gradientBrush = when {
        isExpiredOrLocked -> Brush.linearGradient(
            colors = listOf(Color(0xFF471219), Color(0xFF280D12), Color(0xFF1A090D))
        )
        eval.isTrial || isGraceOrExpiring -> Brush.linearGradient(
            colors = listOf(c.emberDeep, Color(0xFF2D1910), c.heroBanner)
        )
        else -> Brush.linearGradient(
            colors = listOf(Color(0xFF0E2B22), c.heroBanner, Color(0xFF1C1726))
        )
    }

    val accentColor = when {
        isExpiredOrLocked -> Color(0xFFFF6B6B)
        eval.isTrial || isGraceOrExpiring -> Color(0xFFFFB74D)
        else -> Color(0xFF00E5A0)
    }

    val badgeLabel = when {
        eval.status == SubscriptionAccessStatus.BLOCKED -> "ACCOUNT BLOCKED"
        isExpiredOrLocked -> "PLAN EXPIRED"
        eval.status == SubscriptionAccessStatus.GRACE -> "GRACE PERIOD • RENEW"
        eval.isTrial -> "FREE TRIAL • UPGRADE"
        isGraceOrExpiring -> "EXPIRING SOON"
        else -> "ACTIVE PLAN"
    }

    val resolvedPlanTitle = when {
        isExpiredOrLocked -> "Subscription Expired"
        eval.isTrial -> "You're on Free Trial"
        activePlanName.isNotBlank() -> "${activePlanName.trim()} Plan"
        activePlanCode.isNotBlank() -> "${activePlanCode.replace('_', ' ').replaceFirstChar { it.uppercase() }} Plan"
        else -> "Active Membership"
    }

    val subtitleText = when {
        eval.status == SubscriptionAccessStatus.BLOCKED ->
            "Access restricted. Visit Subscription to check status or contact support."
        isExpiredOrLocked ->
            "Purchase a subscription to restore full edits, attendance, fee alerts & cloud sync."
        eval.isTrial ->
            "Trial includes full Pro access for ${eval.daysRemaining} more day(s). Purchase a plan before trial ends!"
        eval.status == SubscriptionAccessStatus.GRACE ->
            "Grace window active (${eval.daysRemaining} day(s) left). Renew now to avoid lock."
        isGraceOrExpiring ->
            "Your plan expires soon. Renew early so nothing stops."
        else ->
            "All features unlocked for your auto service. Manage or extend anytime."
    }

    val dateFormatted = eval.expiryEpochMs?.let {
        MoneyAndDates.formatTimestamp(it).substringBefore(',')
    }

    val timeRemainingFormatted = if (!isExpiredOrLocked && eval.expiryEpochMs != null) {
        val remMs = (eval.expiryEpochMs - liveNowMs).coerceAtLeast(0L)
        val d = remMs / 86_400_000L
        val h = (remMs % 86_400_000L) / 3_600_000L
        val m = (remMs % 3_600_000L) / 60_000L
        val sec = (remMs % 60_000L) / 1000L
        String.format(Locale.ENGLISH, "%dd %02dh %02dm %02ds", d, h, m, sec)
    } else if (isExpiredOrLocked) {
        "0d 00h 00m 00s"
    } else {
        "${eval.daysRemaining} day(s)"
    }

    val featureLabels = remember(entitlements, isExpiredOrLocked) {
        if (isExpiredOrLocked) {
            listOf("Read-only mode", "Records saved safely")
        } else if (entitlements == null) {
            listOf("Unlimited Students", "Cloud Sync", "Reports")
        } else {
            buildList {
                add(
                    if (entitlements.maxStudents <= 0 || entitlements.maxStudents >= 999) {
                        "Unlimited Students"
                    } else {
                        "Up to ${entitlements.maxStudents} Students"
                    }
                )
                if (entitlements.allowAi) add("AI Assistant")
                if (entitlements.allowRouteMap) add("Route Map")
                if (entitlements.allowQrShare) add("QR Share")
                if (entitlements.allowReports) add("PDF/CSV Reports")
                if (entitlements.allowCloudSync) add("Cloud Sync")
                if (entitlements.allowBackup) add("Cloud Backup")
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (needsUpgradeHighlight) 1.5.dp else 1.dp,
            color = accentColor.copy(alpha = if (needsUpgradeHighlight) 0.62f else 0.35f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("more_plan_details_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradientBrush)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.14f),
                            radius = size.width * 0.6f
                        ),
                        radius = size.width * 0.6f,
                        center = Offset(size.width * 0.88f, size.height * 0.14f)
                    )
                }
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(accentColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isExpiredOrLocked) Icons.Rounded.Lock else Icons.Rounded.WorkspacePremium,
                            contentDescription = "Current plan",
                            tint = accentColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accentColor.copy(alpha = 0.18f),
                            border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (!isExpiredOrLocked) {
                                    PulsingStatusDot(color = accentColor, size = 6.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = accentColor
                                )
                            }
                        }
                        Text(
                            text = resolvedPlanTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                }

                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.86f)
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.10f),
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isExpiredOrLocked) "STATUS" else "TIME REMAINING",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                            }
                            Text(
                                text = timeRemainingFormatted,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color.White
                            )
                        }
                        if (!dateFormatted.isNullOrBlank()) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (isExpiredOrLocked) "ENDED ON" else "VALID UNTIL",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = dateFormatted,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = accentColor
                                )
                            }
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    featureLabels.forEach { perk ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.11f)
                        ) {
                            Text(
                                text = "✓ $perk",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = Color.White.copy(alpha = 0.94f),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                val ctaContainerColor = if (needsUpgradeHighlight) accentColor else Color.White.copy(alpha = 0.14f)
                val ctaContentColor = if (needsUpgradeHighlight) Color(0xFF171005) else Color.White
                val ctaText = when {
                    isExpiredOrLocked -> "Purchase Subscription • Unlock App"
                    eval.isTrial -> "Purchase Subscription • Choose Plan"
                    isGraceOrExpiring -> "Renew Subscription Now"
                    else -> "Upgrade or Renew Plan"
                }

                Surface(
                    onClick = onOpenSubscription,
                    shape = RoundedCornerShape(16.dp),
                    color = ctaContainerColor,
                    border = if (needsUpgradeHighlight) null else BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag(
                            if (needsUpgradeHighlight) {
                                "more_upgrade_subscription_button"
                            } else {
                                "more_manage_subscription_button"
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = ctaContentColor,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = ctaText,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = ctaContentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = ctaContentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
