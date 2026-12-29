package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.R
import com.example.data.local.DriverEntity
import com.example.data.local.PlanConfigEntity
import com.example.data.local.SubscriptionPaymentEntity
import com.example.data.local.SubscriptionPlanConfig
import com.example.data.local.SyncConflictEntity
import com.example.data.local.UserPrefs
import com.example.data.remote.AppUpdateInfo
import com.example.data.remote.GeminiAssistantService
import com.example.data.remote.UpdateUiState
import com.example.domain.AppLanguage
import com.example.domain.AppThemeStyle
import com.example.domain.BillingCycleMode
import com.example.domain.BiometricAuthHelper
import com.example.domain.CardStyle
import com.example.domain.IntentHelpers
import com.example.domain.MoneyAndDates
import com.example.domain.PlanEntitlements
import com.example.domain.SoundEffectsManager
import com.example.domain.SubscriptionAccessStatus
import com.example.domain.SubscriptionBilling
import com.example.domain.SubscriptionEvaluation
import com.example.domain.SyncStatusState
import com.example.domain.TemplateFormatter
import com.example.domain.TemplateType
import com.example.domain.ThemeMode
import com.example.ui.components.BigPrimaryButton
import com.example.ui.components.BouncyCard
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.LanguageSelectorChips
import com.example.ui.components.LiveAnnouncementBanner
import com.example.ui.components.PulsingStatusDot
import com.example.ui.components.StaggeredReveal
import com.example.ui.components.StatusPill
import com.example.ui.theme.AutoYellow
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalSoundEnabled
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.SaffronPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubscriptionScreen(
    planConfig: PlanConfigEntity,
    eval: SubscriptionEvaluation,
    payments: List<SubscriptionPaymentEntity>,
    onSubmitUtr: (
        utr: String,
        amountPaise: Long,
        planMonths: Int,
        planCode: String,
        receiptUri: Uri?,
        onDone: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, _, cb -> cb(false) },
    onRefreshSync: () -> Unit,
    onBack: () -> Unit,
    isLockedMode: Boolean = false,
    onLogout: (() -> Unit)? = null,
    availablePlans: List<SubscriptionPlanConfig> = emptyList(),
    activePlanCode: String = "premium",
    activePlanName: String = "",
    plansLoading: Boolean = false,
    plansError: String? = null,
    onRefreshPlans: () -> Unit = {},
    walletBalancePaise: Long = 0L,
    referralCode: String = "",
    directReferrals: Int = 0,
    razorpayBusy: Boolean = false,
    razorpayStatusText: String? = null,
    razorpayError: String? = null,
    razorpaySuccessMessage: String? = null,
    checkoutNotice: String? = null,
    razorpayProcessingPaymentId: String? = null,
    onStartRazorpayPayment: (planCode: String, useWallet: Boolean) -> Unit = { _, _ -> },
    onRetryVerifyPending: () -> Unit = {},
    onClearRazorpayError: () -> Unit = {},
    onOpenReferAndEarn: () -> Unit = {},
    onRefreshReferral: () -> Unit = {}
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val soundOn = LocalSoundEnabled.current
    val reduced = LocalReducedMotion.current
    val context = LocalContext.current
    val copyToClipboard: (String) -> Unit = { text ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("AutoSaathi", text))
    }

    var liveNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(eval.expiryEpochMs, eval.isReadOnly) {
        if (!eval.isReadOnly && eval.expiryEpochMs != null) {
            while (true) {
                liveNowMs = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    LaunchedEffect(Unit) {
        onRefreshPlans()
        onRefreshReferral()
    }

    var selectedPlanCode by remember(availablePlans, activePlanCode) {
        mutableStateOf(
            availablePlans.firstOrNull { it.code.equals(activePlanCode, ignoreCase = true) }?.code
                ?: availablePlans.firstOrNull()?.code.orEmpty()
        )
    }
    var useWalletBalance by remember(walletBalancePaise) {
        mutableStateOf(walletBalancePaise > 0L)
    }

    val selectedPlan = availablePlans.firstOrNull { it.code == selectedPlanCode } ?: availablePlans.firstOrNull()
    val billing = remember(selectedPlan?.pricePaise, selectedPlan?.durationDays, planConfig.gstPercent, planConfig.referralBonusDays) {
        SubscriptionBilling.calculateBreakdown(
            basePricePaise = selectedPlan?.pricePaise?.coerceAtLeast(100L) ?: 0L,
            gstPercent = planConfig.gstPercent,
            durationDays = selectedPlan?.durationDays ?: 30,
            referralBonusDays = planConfig.referralBonusDays
        )
    }
    val totalPaise = billing.totalPaise
    val walletAppliedPaise = if (useWalletBalance && walletBalancePaise > 0L) {
        minOf(walletBalancePaise, totalPaise)
    } else 0L
    val payableAfterWalletPaise = (totalPaise - walletAppliedPaise).coerceAtLeast(0L)
    val projectedEndDate = remember(selectedPlan?.durationDays) {
        val days = selectedPlan?.durationDays ?: 30
        LocalDate.now().plusDays(days.toLong())
            .format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
    }

    val approvedPayments = remember(payments) {
        payments.filter { it.status.equals("approved", ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (isLockedMode) Modifier.safeDrawingPadding() else Modifier)
    ) {
        EditorialTopBar(
            title = if (isLockedMode) "Unlock AutoSaathi" else s.subscription,
            subtitle = if (isLockedMode) "Choose a plan & pay online to continue" else "Simple plans • Instant online activation",
            onBack = if (!isLockedMode) onBack else null,
            trailing = {
                IconButton(
                    onClick = {
                        onRefreshPlans()
                        onRefreshSync()
                    },
                    modifier = Modifier.testTag("subscription_refresh_plans_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, c.cardBorder),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh plans", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (isLockedMode && onLogout != null) {
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = s.logout)
                    }
                }
            }
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (planConfig.announcementActive && planConfig.announcementText.isNotBlank()) {
                    item {
                        LiveAnnouncementBanner(text = planConfig.announcementText)
                    }
                }

                // Modern Ember / Obsidian Editorial Plan Hero Card
                item {
                    StaggeredReveal(index = 0) {
                        val isExpiredOrLocked = isLockedMode || eval.isReadOnly
                        val isGraceOrExpiring = !isExpiredOrLocked && (eval.status == SubscriptionAccessStatus.GRACE || eval.expiresSoon || eval.daysRemaining <= 7L)
                        val gradientBrush = when {
                            isExpiredOrLocked -> Brush.linearGradient(
                                colors = listOf(Color(0xFF471219), Color(0xFF280D12), Color(0xFF1A090D))
                            )
                            eval.isTrial || isGraceOrExpiring -> Brush.linearGradient(
                                colors = listOf(c.emberDeep, Color(0xFF2B1710), c.heroBanner)
                            )
                            else -> Brush.linearGradient(
                                colors = listOf(Color(0xFF0E2B22), c.heroBanner, Color(0xFF1C1726))
                            )
                        }
                        val accentBadgeColor = when {
                            isExpiredOrLocked -> Color(0xFFFF6B6B)
                            eval.isTrial || isGraceOrExpiring -> Color(0xFFFFB74D)
                            else -> Color(0xFF00E5A0)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(gradientBrush)
                                .drawBehind {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(accentBadgeColor.copy(alpha = 0.24f), Color.Transparent),
                                            center = Offset(size.width * 0.90f, size.height * 0.14f),
                                            radius = size.width * 0.56f
                                        ),
                                        radius = size.width * 0.56f,
                                        center = Offset(size.width * 0.90f, size.height * 0.14f)
                                    )
                                }
                                .padding(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.img_pro_crown_1797938749535),
                                        contentDescription = s.subscription,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        val resolvedTierName = when {
                                            isExpiredOrLocked -> "Plan Expired"
                                            eval.status == SubscriptionAccessStatus.GRACE -> "Grace Period"
                                            eval.isTrial -> "Free Trial"
                                            activePlanName.isNotBlank() -> activePlanName.trim()
                                            activePlanCode.isNotBlank() -> activePlanCode.replace('_', ' ').replaceFirstChar { it.uppercase() }
                                            else -> "Active Plan"
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = accentBadgeColor.copy(alpha = 0.18f),
                                            border = BorderStroke(0.8.dp, accentBadgeColor.copy(alpha = 0.45f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                if (!isExpiredOrLocked) {
                                                    PulsingStatusDot(color = accentBadgeColor, size = 6.dp)
                                                } else {
                                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = accentBadgeColor, modifier = Modifier.size(12.dp))
                                                }
                                                Text(
                                                    text = resolvedTierName.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        letterSpacing = 0.6.sp
                                                    ),
                                                    color = accentBadgeColor
                                                )
                                            }
                                        }
                                        Text(
                                            text = when {
                                                isExpiredOrLocked -> "Renew to Unlock App"
                                                eval.status == SubscriptionAccessStatus.GRACE -> "Grace Period Ending Soon"
                                                eval.isTrial -> "Upgrade to Keep All Tools"
                                                else -> "${activePlanName.ifBlank { "Pro" }} Membership Active"
                                            },
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color.White
                                        )
                                        val expiryLabel = eval.expiryEpochMs?.let {
                                            "Ends on ${MoneyAndDates.formatTimestamp(it).substringBefore(',')}"
                                        }
                                        Text(
                                            text = if (isExpiredOrLocked) {
                                                "All your students & fee records are safe. Pick a plan below to pay online and unlock immediately."
                                            } else {
                                                buildString {
                                                    append("${eval.daysRemaining} day(s) left")
                                                    if (!expiryLabel.isNullOrBlank()) append(" • $expiryLabel")
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.82f)
                                        )
                                    }
                                }

                                if (!isExpiredOrLocked && eval.expiryEpochMs != null) {
                                    val remMs = (eval.expiryEpochMs - liveNowMs).coerceAtLeast(0L)
                                    val d = remMs / 86_400_000L
                                    val h = (remMs % 86_400_000L) / 3_600_000L
                                    val m = (remMs % 3_600_000L) / 60_000L
                                    val sec = (remMs % 60_000L) / 1000L
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White.copy(alpha = 0.10f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Schedule,
                                                    contentDescription = null,
                                                    tint = accentBadgeColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Time remaining",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = Color.White.copy(alpha = 0.86f)
                                                )
                                            }
                                            Text(
                                                text = String.format(Locale.ENGLISH, "%dd %02dh %02dm %02ds", d, h, m, sec),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = Color.White
                                            )
                                        }
                                    }
                                }

                                if (selectedPlan != null) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White.copy(alpha = 0.12f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Selected: ${selectedPlan.name}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                            Text(
                                                text = "${MoneyAndDates.formatPaise(payableAfterWalletPaise)} / ${selectedPlan.durationDays}d",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = accentBadgeColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 1: Choose Plan
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "1. Choose Your Plan",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                "Tap a plan below to see total price & validity",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (plansLoading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                Text("Syncing...", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                if (availablePlans.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (plansError != null) c.redBg else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (plansError != null) c.red.copy(alpha = 0.3f) else c.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (plansLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(30.dp), strokeWidth = 3.dp)
                                    Text(
                                        "Loading live subscription plans...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.WorkspacePremium,
                                        contentDescription = null,
                                        tint = if (plansError != null) c.red else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = if (plansError != null) "Couldn't load plans" else "No active plans found",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = plansError
                                            ?: "Plans load live from the cloud. Connect to the internet and tap Retry.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            SoundEffectsManager.playTap(soundOn)
                                            onRefreshPlans()
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Retry Loading Plans")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            availablePlans.forEach { plan ->
                                val selected = selectedPlan?.code == plan.code
                                val isCurrent = !isLockedMode && !eval.isReadOnly && !eval.isTrial &&
                                    plan.code.equals(activePlanCode, ignoreCase = true)
                                val scale by animateFloatAsState(
                                    targetValue = if (selected && !reduced) 1.012f else 1f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "planScale"
                                )
                                val perMonthPaise = (plan.pricePaise * 30L) / plan.durationDays.coerceAtLeast(1)
                                val featureList = if (plan.features.isNotEmpty()) {
                                    plan.features
                                } else {
                                    buildList {
                                        add(if (plan.maxStudents <= 0 || plan.maxStudents >= 999) "Unlimited students" else "Up to ${plan.maxStudents} students")
                                        if (plan.allowRouteMap) add("Live Route Map")
                                        if (plan.allowQrShare) add("WhatsApp QR Share")
                                        if (plan.allowReports) add("PDF/CSV Reports")
                                        if (plan.allowBackup) add("Cloud Backup")
                                        if (plan.allowAi) add("AI Assistant")
                                    }
                                }
                                Surface(
                                    onClick = {
                                        SoundEffectsManager.playTap(soundOn)
                                        selectedPlanCode = plan.code
                                        onClearRazorpayError()
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) c.accent else c.cardBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                        .testTag("plan_card_${plan.code}")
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
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = plan.name,
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                                    )
                                                    if (plan.badge.isNotBlank()) {
                                                        Surface(shape = RoundedCornerShape(999.dp), color = c.greenBg) {
                                                            Text(
                                                                text = plan.badge,
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = c.green,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                    if (isCurrent) {
                                                        Surface(shape = RoundedCornerShape(999.dp), color = c.blueBg) {
                                                            Text(
                                                                text = "Current",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = c.blue,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = "${plan.durationDays} days validity • ~${MoneyAndDates.formatPaise(perMonthPaise)}/mo",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = MoneyAndDates.formatPaise(plan.pricePaise),
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = if (selected) c.accent else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = "Selected",
                                                        tint = c.accent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (plan.description.isNotBlank()) {
                                            Text(
                                                text = plan.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            featureList.forEach { feat ->
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                                ) {
                                                    Text(
                                                        text = "✓ $feat",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Price Breakdown, Wallet Balance & Single Unified Pay Online Section
                if (selectedPlan != null) {
                    if (planConfig.referralBonusDays > 0) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = c.greenBg,
                                border = BorderStroke(1.dp, c.green.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = c.green, modifier = Modifier.size(20.dp))
                                    Text(
                                        text = "Referral Reward: Earn +${planConfig.referralBonusDays} bonus day(s) when a fellow driver joins through you!",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = c.green,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Price & Wallet Summary Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Price Summary",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = c.accentSoft
                                    ) {
                                        Text(
                                            text = if (billing.hasGst) "TAX SUMMARY" else "SUMMARY",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = c.accent,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                SummaryLine("Plan", "${selectedPlan.name} (${selectedPlan.durationDays} days)")
                                SummaryLine("Plan Price", MoneyAndDates.formatPaise(billing.basePaise))
                                if (billing.hasGst) {
                                    SummaryLine("GST (${billing.gstLabel})", "+ ${MoneyAndDates.formatPaise(billing.gstPaise)}")
                                }
                                SummaryLine("Valid Until", projectedEndDate)
                                if (walletBalancePaise > 0L) {
                                    HorizontalDivider(color = c.cardBorder)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Use wallet balance",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Available: ${MoneyAndDates.formatPaise(walletBalancePaise)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.green
                                            )
                                        }
                                        Switch(
                                            checked = useWalletBalance,
                                            onCheckedChange = {
                                                useWalletBalance = it
                                                SoundEffectsManager.playTap(soundOn)
                                            },
                                            enabled = !razorpayBusy,
                                            modifier = Modifier.testTag("checkout_use_wallet_switch")
                                        )
                                    }
                                    if (walletAppliedPaise > 0L) {
                                        SummaryLine(
                                            "Wallet Discount",
                                            "- ${MoneyAndDates.formatPaise(walletAppliedPaise)}",
                                            c.green
                                        )
                                    }
                                }
                                HorizontalDivider(color = c.cardBorder)
                                SummaryLine(
                                    "Total Payable",
                                    MoneyAndDates.formatPaise(payableAfterWalletPaise),
                                    c.accent,
                                    bold = true
                                )
                            }
                        }
                    }

                    // Step 2: Single Unified Pay Online Card (UPI Apps, QR Code, Credit/Debit Card, Netbanking)
                    item {
                        Text(
                            "2. Pay Online",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = c.accentSoft.copy(alpha = 0.7f),
                                    border = BorderStroke(1.dp, c.accentBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(c.accent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Security,
                                                    contentDescription = "Instant online checkout",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "Pay Using Any Method",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Pick QR Code, GPay / PhonePe / Paytm, Card, or Netbanking inside checkout. Activates automatically on success.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            PayOptionChip(Icons.Rounded.QrCode2, "QR Code")
                                            PayOptionChip(Icons.Rounded.Smartphone, "Any UPI App")
                                            PayOptionChip(Icons.Rounded.CreditCard, "Credit / Debit Card")
                                            PayOptionChip(Icons.Rounded.AccountBalance, "Netbanking")
                                        }
                                    }
                                }

                                // 1. Success Banner (shown ONLY when payment is approved)
                                if (!razorpaySuccessMessage.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = c.greenBg,
                                        border = BorderStroke(1.dp, c.green.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth().testTag("checkout_success_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "Payment approved",
                                                tint = c.green,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = razorpaySuccessMessage,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = c.green,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                // 2. Calm Neutral Cancel Notice (never shows pending/error!)
                                if (!checkoutNotice.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                        border = BorderStroke(1.dp, c.cardBorder),
                                        modifier = Modifier.fillMaxWidth().testTag("checkout_cancel_notice")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Info,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = checkoutNotice,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                // 3. Genuine Processing / Confirmation Card (only if completed payment is still settling)
                                if (!razorpayProcessingPaymentId.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = c.amberBg,
                                        border = BorderStroke(1.dp, c.amber.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth().testTag("checkout_processing_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = c.amber, modifier = Modifier.size(18.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Confirming payment",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = c.amber
                                                    )
                                                    Text(
                                                        text = "Waiting for bank confirmation. Tap Retry to check status.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = c.amber.copy(alpha = 0.9f)
                                                    )
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    SoundEffectsManager.playTap(soundOn)
                                                    onRetryVerifyPending()
                                                },
                                                enabled = !razorpayBusy,
                                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("checkout_retry_verify_button")
                                            ) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Retry Confirmation")
                                            }
                                        }
                                    }
                                }

                                // 4. Live Request Progress Pill
                                if (!razorpayStatusText.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = c.blueBg,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = c.blue
                                            )
                                            Text(
                                                text = razorpayStatusText,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = c.blue
                                            )
                                        }
                                    }
                                }

                                // 5. Error Banner (never shown on cancellation)
                                if (!razorpayError.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = c.redBg,
                                        border = BorderStroke(1.dp, c.red.copy(alpha = 0.3f)),
                                        modifier = Modifier.fillMaxWidth().testTag("checkout_error_banner")
                                    ) {
                                        Text(
                                            text = razorpayError,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.red,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }

                                BigPrimaryButton(
                                    text = when {
                                        razorpayBusy -> "Processing..."
                                        walletAppliedPaise > 0L && payableAfterWalletPaise == 0L ->
                                            "Activate with Wallet Balance"
                                        walletAppliedPaise > 0L ->
                                            "Pay ${MoneyAndDates.formatPaise(payableAfterWalletPaise)} Online (Wallet −${MoneyAndDates.formatPaise(walletAppliedPaise)})"
                                        else ->
                                            "Pay ${MoneyAndDates.formatPaise(payableAfterWalletPaise)} Online"
                                    },
                                    icon = Icons.Rounded.CreditCard,
                                    loading = razorpayBusy,
                                    enabled = !razorpayBusy && selectedPlan.pricePaise >= 100L,
                                    onClick = {
                                        SoundEffectsManager.playTap(soundOn)
                                        onClearRazorpayError()
                                        onStartRazorpayPayment(
                                            selectedPlan.code,
                                            useWalletBalance && walletBalancePaise > 0L
                                        )
                                    },
                                    modifier = Modifier.testTag("checkout_pay_razorpay_button")
                                )

                                OutlinedButton(
                                    onClick = {
                                        SoundEffectsManager.playTap(soundOn)
                                        onOpenReferAndEarn()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("checkout_open_refer_button")
                                ) {
                                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (referralCode.isNotBlank()) "Refer & Earn Wallet Credit ($directReferrals joined)"
                                        else "Refer & Earn Wallet Credit"
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = c.green,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Online only • Encrypted checkout • Instant activation",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (approvedPayments.isNotEmpty()) {
                    item {
                        Text(
                            "Completed Payments",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    items(approvedPayments, key = { it.id }) { p ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = p.planCode.replace('_', ' ').replaceFirstChar { it.uppercase() }.ifBlank { "Subscription" },
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        "${MoneyAndDates.formatPaise(p.amountPaise)} • ${MoneyAndDates.formatTimestamp(p.submittedAtMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(s.statusApproved, Icons.Rounded.CheckCircle, c.green, c.greenBg)
                            }
                        }
                    }
                }

                val hasOwnerContact = planConfig.ownerPhone.isNotBlank() ||
                    planConfig.supportWhatsapp.isNotBlank() ||
                    planConfig.ownerEmail.isNotBlank()
                if (hasOwnerContact) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Need Help with Payment?",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = buildString {
                                            append("Contact ${planConfig.ownerName.ifBlank { "AutoSaathi Support" }}")
                                            if (planConfig.supportHours.isNotBlank()) append(" • ${planConfig.supportHours}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (planConfig.ownerPhone.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                SoundEffectsManager.playTap(soundOn)
                                                IntentHelpers.openDialer(context, planConfig.ownerPhone)
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("owner_call_support_button"),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Call", maxLines = 1)
                                        }
                                    }
                                    if (planConfig.supportWhatsapp.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                SoundEffectsManager.playTap(soundOn)
                                                IntentHelpers.openWhatsAppDraft(
                                                    context,
                                                    planConfig.supportWhatsapp,
                                                    "Hello ${planConfig.ownerName.ifBlank { "AutoSaathi" }}, I need help with my subscription payment."
                                                )
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("owner_whatsapp_support_button"),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("WhatsApp", maxLines = 1)
                                        }
                                    }
                                    if (planConfig.ownerEmail.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                SoundEffectsManager.playTap(soundOn)
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${planConfig.ownerEmail}")).apply {
                                                            putExtra(Intent.EXTRA_SUBJECT, "AutoSaathi Subscription Support")
                                                        }
                                                    )
                                                }.onFailure {
                                                    copyToClipboard(planConfig.ownerEmail)
                                                    Toast.makeText(context, "Email copied: ${planConfig.ownerEmail}", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("owner_email_support_button"),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Email", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                val hasPolicies = planConfig.privacyPolicyUrl.isNotBlank() || planConfig.termsUrl.isNotBlank()
                if (hasPolicies) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (planConfig.privacyPolicyUrl.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        SoundEffectsManager.playTap(soundOn)
                                        IntentHelpers.openExternalUrl(context, planConfig.privacyPolicyUrl)
                                    },
                                    modifier = Modifier.height(48.dp).testTag("subscription_privacy_policy_link")
                                ) {
                                    Icon(Icons.Rounded.Policy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Privacy Policy", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (planConfig.privacyPolicyUrl.isNotBlank() && planConfig.termsUrl.isNotBlank()) {
                                Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (planConfig.termsUrl.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        SoundEffectsManager.playTap(soundOn)
                                        IntentHelpers.openExternalUrl(context, planConfig.termsUrl)
                                    },
                                    modifier = Modifier.height(48.dp).testTag("subscription_terms_link")
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Terms of Service", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun PayOptionChip(
    icon: ImageVector,
    label: String
) {
    val c = LocalSchoolAutoColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = c.accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = if (bold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold) else MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = valueColor
        )
    }
}

@Composable
fun TemplatesScreen(
    language: AppLanguage,
    loadTemplate: suspend (TemplateType, AppLanguage) -> String,
    onSaveTemplate: (TemplateType, AppLanguage, String) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    var selectedLang by remember { mutableStateOf(language) }
    var selectedType by remember { mutableStateOf(TemplateType.REMINDER) }
    var body by remember { mutableStateOf("") }

    LaunchedEffect(selectedLang, selectedType) {
        body = loadTemplate(selectedType, selectedLang)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        EditorialTopBar(
            title = s.templates,
            subtitle = "Customize WhatsApp & SMS message text",
            onBack = onBack
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            item { LanguageSelectorChips(selected = selectedLang, onSelect = { selectedLang = it }) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TemplateType.entries.forEach { t ->
                        FilterChip(
                            selected = t == selectedType,
                            onClick = { selectedType = t },
                            label = { Text(t.code.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Template Text") },
                    supportingText = { Text("Placeholders: {parent} {student} {month} {due} {upi}") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                BigPrimaryButton(
                    text = s.save,
                    icon = Icons.Rounded.Save,
                    onClick = { onSaveTemplate(selectedType, selectedLang, body) }
                )
            }
            item {
                OutlinedButton(
                    onClick = { body = TemplateFormatter.defaultTemplate(selectedType, selectedLang) },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Reset Default") }
            }
        }
        }
    }
}

@Composable
fun ConflictsScreen(
    conflicts: List<SyncConflictEntity>,
    onKeepLocal: (SyncConflictEntity) -> Unit,
    onKeepServer: (SyncConflictEntity) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        EditorialTopBar(
            title = s.conflicts,
            subtitle = "Resolve cloud & device sync differences",
            countBadge = "${conflicts.size}",
            onBack = onBack
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            if (conflicts.isEmpty()) {
                item { Text("No pending conflicts.", style = MaterialTheme.typography.bodyMedium) }
            } else {
                items(conflicts, key = { it.id }) { conf ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, c.amber),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(conf.title, style = MaterialTheme.typography.titleMedium)
                            Text("Mine: ${conf.localSummary}", style = MaterialTheme.typography.bodyMedium)
                            Text("Cloud: ${conf.serverSummary}", style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onKeepLocal(conf) }, modifier = Modifier.weight(1f)) { Text(s.keepMine) }
                                OutlinedButton(onClick = { onKeepServer(conf) }, modifier = Modifier.weight(1f)) { Text(s.keepCloud) }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    driver: DriverEntity?,
    syncStatus: SyncStatusState,
    updateState: UpdateUiState,
    onSaveProfile: (name: String, phone: String, vehicleNo: String, upiId: String, silent: Boolean) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onSelectCardStyle: (CardStyle) -> Unit,
    onSetSoundEffects: (Boolean) -> Unit,
    onSetReducedMotion: (Boolean) -> Unit,
    onSetPin: (String?) -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onSaveReminders: (Boolean, Int, Int, Int, Int, Int) -> Unit,
    onSyncNow: () -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (AppUpdateInfo) -> Unit,
    onExportBackup: suspend () -> String?,
    onRestoreBackup: (android.net.Uri) -> Unit,
    onLogout: () -> Unit,
    onDeleteAccountData: () -> Unit,
    onBack: () -> Unit,
    onSaveGeminiConfig: (apiKey: String, model: String) -> Unit = { _, _ -> },
    onTestGeminiKey: (apiKey: String, model: String, onResult: (Boolean, String) -> Unit) -> Unit = { _, _, _ -> },
    onAddCustomModel: (String) -> Unit = {},
    onUseAdminDefaultModel: () -> Unit = {},
    onSetBillingCycleMode: (BillingCycleMode) -> Unit = {},
    onSetAiMenuEnabled: (Boolean) -> Unit = {},
    onOpenSyncSheet: () -> Unit = onSyncNow,
    onSaveCustomAppName: (String) -> Unit = {},
    referralCode: String = "",
    walletBalancePaise: Long = 0L,
    directReferrals: Int = 0,
    onOpenReferAndEarn: () -> Unit = {},
    subscriptionEval: SubscriptionEvaluation? = null,
    activePlanCode: String = "",
    activePlanName: String = "",
    entitlements: PlanEntitlements? = null,
    onOpenSubscription: () -> Unit = {}
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val soundOn = LocalSoundEnabled.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var liveNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(subscriptionEval?.expiryEpochMs, subscriptionEval?.isReadOnly) {
        if (subscriptionEval != null && !subscriptionEval.isReadOnly && subscriptionEval.expiryEpochMs != null) {
            while (true) {
                liveNowMs = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    var customAppName by remember(prefs.customAppName) { mutableStateOf(prefs.customAppName) }
    var name by remember(driver?.id) { mutableStateOf(driver?.name.orEmpty()) }
    var phone by remember(driver?.id) { mutableStateOf(driver?.phone.orEmpty()) }
    var vehicleNo by remember(driver?.id) { mutableStateOf(driver?.vehicleNo.orEmpty()) }
    var upiId by remember(driver?.id) { mutableStateOf(driver?.upiId.orEmpty()) }
    var savedBadgeVisible by remember { mutableStateOf(false) }
    var profileHydrated by remember(driver?.id) { mutableStateOf(false) }
    var upiWarning by remember { mutableStateOf(false) }

    LaunchedEffect(driver?.id, driver?.name, driver?.phone, driver?.vehicleNo, driver?.upiId) {
        if (!profileHydrated && driver != null) {
            name = driver.name
            phone = driver.phone
            vehicleNo = driver.vehicleNo
            upiId = driver.upiId
            profileHydrated = true
        }
    }

    // Auto-save profile & custom display name smoothly after 600ms debounce
    LaunchedEffect(customAppName, name, phone, vehicleNo, upiId) {
        if (!profileHydrated) return@LaunchedEffect
        val unchanged = customAppName == prefs.customAppName &&
            name == driver?.name.orEmpty() &&
            phone == driver?.phone.orEmpty() &&
            vehicleNo == driver?.vehicleNo.orEmpty() &&
            upiId == driver?.upiId.orEmpty()
        if (unchanged) return@LaunchedEffect
        upiWarning = upiId.isNotBlank() && !MoneyAndDates.isValidUpiId(upiId)
        if (upiWarning) return@LaunchedEffect
        delay(600L)
        if (customAppName != prefs.customAppName) onSaveCustomAppName(customAppName)
        onSaveProfile(name, phone, vehicleNo, upiId, true)
        savedBadgeVisible = true
        delay(2000L)
        savedBadgeVisible = false
    }

    val biometricAvailable = remember(context) { BiometricAuthHelper.isAvailable(context) }
    val biometricStatusText = remember(context) { BiometricAuthHelper.statusMessage(context) }

    var showPinDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onRestoreBackup(uri)
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
        onSaveReminders(true, prefs.morningReminderHour, prefs.morningReminderMinute, prefs.returnReminderHour, prefs.returnReminderMinute, prefs.feeReminderDay)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        EditorialTopBar(
            title = s.settings,
            subtitle = "Plan, branding, theme, reminders & backup",
            onBack = onBack,
            trailing = {
                AnimatedVisibility(visible = savedBadgeVisible, enter = fadeIn(), exit = fadeOut()) {
                    Surface(shape = RoundedCornerShape(999.dp), color = c.greenBg) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.green, modifier = Modifier.size(14.dp))
                            Text("Saved", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = c.green)
                        }
                    }
                }
            }
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

            // Highlighted Current Plan & Trial Upgrade Spotlight Card
            if (subscriptionEval != null) {
                item {
                    SettingsPlanHighlightCard(
                        eval = subscriptionEval,
                        liveNowMs = liveNowMs,
                        activePlanCode = activePlanCode,
                        activePlanName = activePlanName,
                        entitlements = entitlements,
                        onOpenSubscription = {
                            SoundEffectsManager.playTap(soundOn)
                            onOpenSubscription()
                        }
                    )
                }
            }

            // Refer & Earn + Wallet Card (Settings quick entry)
            item {
                com.example.ui.components.LiveReferralBannerCard(
                    referralCode = referralCode,
                    walletBalancePaise = walletBalancePaise,
                    directReferrals = directReferrals,
                    onOpenRefer = onOpenReferAndEarn,
                    modifier = Modifier.testTag("settings_referral_card")
                )
            }

            // Driver Profile (Auto-saves automatically!)
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Driver Profile & Branding", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text("Auto-saves", style = MaterialTheme.typography.labelSmall, color = c.green)
                        }
                        OutlinedTextField(
                            value = customAppName,
                            onValueChange = { customAppName = it.take(32) },
                            label = { Text("Business / App Display Name") },
                            placeholder = { Text("e.g. Maa Tarini Auto Service") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("settings_custom_app_name_input")
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Live Receipt / PDF / QR Preview",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${customAppName.trim().ifBlank { "AutoSaathi" }} • ${name.trim().ifBlank { "Driver Name" }} • AutoSaathi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(s.driverName) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = vehicleNo, onValueChange = { vehicleNo = it }, label = { Text("Auto Number (e.g. OD02AB1234)") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = upiId,
                            onValueChange = { upiId = it },
                            label = { Text("Your UPI ID (for parent QR)") },
                            isError = upiWarning,
                            supportingText = if (upiWarning) { { Text("Format: name@bank") } } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Language, Theme Mode, UI Style Palette, Card Style, Sound & Motion
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(s.language, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        LanguageSelectorChips(selected = prefs.language, onSelect = {
                            SoundEffectsManager.playTap(soundOn)
                            onSelectLanguage(it)
                        })

                        Text(s.theme, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = prefs.themeMode == mode,
                                    onClick = {
                                        SoundEffectsManager.playTap(soundOn)
                                        onSelectTheme(mode)
                                    },
                                    label = { Text(mode.code.replaceFirstChar { it.uppercase() }) }
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("UI Color Style", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppThemeStyle.entries.forEach { style ->
                                val swatch = when (style) {
                                    AppThemeStyle.CLASSIC_AUTO -> AutoYellow
                                    AppThemeStyle.EMERALD_MINT -> EmeraldPrimary
                                    AppThemeStyle.ROYAL_INDIGO -> IndigoPrimary
                                    AppThemeStyle.SUNSET_SAFFRON -> SaffronPrimary
                                }
                                val sel = prefs.themeStyle == style
                                BouncyCard(
                                    onClick = {
                                        SoundEffectsManager.playTap(soundOn)
                                        onSelectThemeStyle(style)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    containerColor = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) swatch else c.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(swatch)
                                        )
                                        Text(style.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium))
                                    }
                                }
                            }
                        }

                        Text("Card Look", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CardStyle.entries.forEach { cs ->
                                FilterChip(
                                    selected = prefs.cardStyle == cs,
                                    onClick = {
                                        SoundEffectsManager.playTap(soundOn)
                                        onSelectCardStyle(cs)
                                    },
                                    label = { Text(cs.label) }
                                )
                            }
                        }

                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Text("Sound effects", style = MaterialTheme.typography.bodyLarge)
                            }
                            Switch(checked = prefs.soundEffectsEnabled, onCheckedChange = { enabled ->
                                onSetSoundEffects(enabled)
                                if (enabled) SoundEffectsManager.playSave(true)
                            })
                        }

                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Reduced motion", style = MaterialTheme.typography.bodyLarge)
                            Switch(checked = prefs.reducedMotion, onCheckedChange = onSetReducedMotion)
                        }
                    }
                }
            }

            // Default Fee Billing Cycle Calculation
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Fee Due Calculation Mode", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = "Choose how monthly fee cycles are calculated by default. You can also override per student.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FilterChip(
                                selected = prefs.billingCycleMode == BillingCycleMode.CALENDAR_MONTH,
                                onClick = {
                                    SoundEffectsManager.playTap(soundOn)
                                    onSetBillingCycleMode(BillingCycleMode.CALENDAR_MONTH)
                                },
                                label = { Text("1st – End of Month") },
                                modifier = Modifier.weight(1f).testTag("billing_mode_calendar_chip")
                            )
                            FilterChip(
                                selected = prefs.billingCycleMode == BillingCycleMode.REGISTRATION_DATE,
                                onClick = {
                                    SoundEffectsManager.playTap(soundOn)
                                    onSetBillingCycleMode(BillingCycleMode.REGISTRATION_DATE)
                                },
                                label = { Text("From Join Date") },
                                modifier = Modifier.weight(1f).testTag("billing_mode_join_chip")
                            )
                        }
                    }
                }
            }

            // Security: PIN + Fingerprint Unlock + Reminders
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(s.pinLock, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(if (prefs.pinHash != null) "Enabled" else "Off", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = {
                                if (prefs.pinHash != null) onSetPin(null) else showPinDialog = true
                            }) { Text(if (prefs.pinHash != null) "Disable" else "Set PIN", fontWeight = FontWeight.Bold) }
                        }

                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Fingerprint Unlock", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = if (prefs.pinHash == null) "Set a 4-digit PIN first as backup" else biometricStatusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = prefs.biometricEnabled && biometricAvailable && prefs.pinHash != null,
                                enabled = biometricAvailable && prefs.pinHash != null,
                                onCheckedChange = { enabled ->
                                    SoundEffectsManager.playTap(soundOn)
                                    onSetBiometricEnabled(enabled)
                                }
                            )
                        }

                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(s.notifications, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text("Morning ${prefs.morningReminderHour}:00 • Return ${prefs.returnReminderHour}:30 • Due day ${prefs.feeReminderDay}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = prefs.remindersEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSaveReminders(enabled, prefs.morningReminderHour, prefs.morningReminderMinute, prefs.returnReminderHour, prefs.returnReminderMinute, prefs.feeReminderDay)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Gemini Free AI Key Setup (user-entered manually + Admin default + Custom model)
            item {
                var draftKey by remember(prefs.geminiApiKey) { mutableStateOf(prefs.geminiApiKey) }
                var draftModel by remember(prefs.geminiModel) { mutableStateOf(prefs.geminiModel) }
                var customModelInput by remember { mutableStateOf("") }
                var revealKey by remember { mutableStateOf(false) }
                var testing by remember { mutableStateOf(false) }
                var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

                val availableModels = remember(prefs.adminAiModels, prefs.driverCustomModels) {
                    GeminiAssistantService.buildAvailableModels(prefs.adminAiModels, prefs.driverCustomModels)
                }
                val adminDefaultId = prefs.adminAiModels.firstOrNull { it.isDefault }?.modelId
                    ?: GeminiAssistantService.DEFAULT_MODEL

                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.accent)
                                Column {
                                    Text("Gemini AI Assistant", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    val modeLabel = if (prefs.geminiUseManualModel) "Custom" else "Admin Default"
                                    Text(
                                        text = if (prefs.geminiApiKey.isNotBlank()) "Key set • ${prefs.geminiModel} ($modeLabel)" else "Add your free API key",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (prefs.geminiApiKey.isNotBlank()) c.green else c.amber
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")))
                                    }
                                }
                            ) {
                                Text("Get Key")
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Enable AI Menu", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                                Text(
                                    "Show & activate full-screen AI Assistant in More",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.aiMenuEnabled,
                                onCheckedChange = { enabled ->
                                    SoundEffectsManager.playTap(soundOn)
                                    onSetAiMenuEnabled(enabled)
                                }
                            )
                        }

                        OutlinedTextField(
                            value = draftKey,
                            onValueChange = { draftKey = it; testResult = null },
                            label = { Text("Gemini API Key") },
                            singleLine = true,
                            visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { revealKey = !revealKey }) {
                                    Icon(if (revealKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Toggle key")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("settings_gemini_key_input")
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            availableModels.forEach { (id, label) ->
                                FilterChip(
                                    selected = draftModel == id,
                                    onClick = { draftModel = id; testResult = null },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = customModelInput,
                                onValueChange = { customModelInput = it },
                                label = { Text("Add custom model name") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_custom_model_input")
                            )
                            OutlinedButton(
                                onClick = {
                                    val clean = customModelInput.trim().removePrefix("models/")
                                    if (clean.isNotEmpty()) {
                                        onAddCustomModel(clean)
                                        draftModel = clean
                                        customModelInput = ""
                                        testResult = null
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add")
                            }
                        }

                        if (prefs.geminiUseManualModel) {
                            TextButton(
                                onClick = {
                                    onUseAdminDefaultModel()
                                    draftModel = adminDefaultId
                                    testResult = null
                                }
                            ) {
                                Text("Follow Admin Default ($adminDefaultId)")
                            }
                        }

                        testResult?.let { (ok, msg) ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (ok) c.green else c.red
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    if (draftKey.trim().isEmpty()) {
                                        testResult = false to "Enter your API key first"
                                    } else {
                                        testing = true
                                        onTestGeminiKey(draftKey, draftModel) { ok, msg ->
                                            testing = false
                                            testResult = ok to msg
                                        }
                                    }
                                },
                                enabled = !testing,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(if (testing) "Testing..." else "Test Key")
                            }
                            Surface(
                                onClick = { onSaveGeminiConfig(draftKey, draftModel) },
                                shape = RoundedCornerShape(14.dp),
                                color = c.accent,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("Save Key", fontWeight = FontWeight.Bold, color = c.onAccent)
                                }
                            }
                        }
                    }
                }
            }

            // Permissions Center: Camera, Mic, Location, Notifications
            item {
                var permRefreshTick by remember { mutableIntStateOf(0) }
                val cameraGranted = remember(permRefreshTick) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                }
                val micGranted = remember(permRefreshTick) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                }
                val locGranted = remember(permRefreshTick) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                }
                val notifGranted = remember(permRefreshTick) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                    } else true
                }
                val multiPermLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { permRefreshTick++ }

                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Permissions", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            TextButton(onClick = {
                                val req = buildList {
                                    add(Manifest.permission.CAMERA)
                                    add(Manifest.permission.RECORD_AUDIO)
                                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                                    add(Manifest.permission.ACCESS_COARSE_LOCATION)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        add(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                                multiPermLauncher.launch(req.toTypedArray())
                            }) {
                                Text("Allow All", fontWeight = FontWeight.Bold)
                            }
                        }

                        PermissionStatusRow(Icons.Rounded.PhotoCamera, "Camera", "Student photos", cameraGranted) {
                            multiPermLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                        }
                        PermissionStatusRow(Icons.Rounded.Mic, "Microphone", "Voice questions for AI", micGranted) {
                            multiPermLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                        }
                        PermissionStatusRow(Icons.Rounded.LocationOn, "Location", "Live route map & GPS", locGranted) {
                            multiPermLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        }
                        PermissionStatusRow(Icons.Rounded.NotificationsActive, "Notifications", "Trip & fee reminders", notifGranted) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                multiPermLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Open App Permission Settings")
                        }
                    }
                }
            }

            // Sync / Backup / Restore
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, c.cardBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(s.backupRestore, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val jsonStr = onExportBackup() ?: return@launch
                                        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                                        val file = File(dir, "autosaathi_backup_${MoneyAndDates.todayIso()}.json")
                                        file.writeText(jsonStr)
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                        IntentHelpers.shareFile(context, uri, "application/json", "Export Backup")
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Export")
                            }
                            OutlinedButton(
                                onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Restore")
                            }
                        }
                        val syncNote = when {
                            syncStatus.isSyncing -> "Syncing with cloud now…"
                            !syncStatus.isOnline -> "Offline — saved locally on this phone"
                            syncStatus.pendingCount > 0 -> "${syncStatus.pendingCount} change(s) waiting to sync"
                            syncStatus.lastError != null -> "Saved safely on phone • Tap for sync details"
                            syncStatus.lastSyncedAtMs != null -> "Last synced ${MoneyAndDates.formatTimestamp(syncStatus.lastSyncedAtMs)}"
                            else -> "Ready to sync"
                        }
                        Text(
                            text = syncNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onOpenSyncSheet,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Cloud Sync & Status")
                        }
                    }
                }
            }

            // Clean App Updates Card (NO GitHub details exposed!)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("App Updates", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "Version ${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Auto-check for updates", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = prefs.autoCheckUpdates,
                                onCheckedChange = { enabled ->
                                    SoundEffectsManager.playTap(soundOn)
                                    onSetAutoCheckUpdates(enabled)
                                }
                            )
                        }
                        val statusText = when (updateState) {
                            UpdateUiState.Checking -> "Checking for updates..."
                            is UpdateUiState.UpToDate -> "You are up to date (v${updateState.versionName})"
                            is UpdateUiState.Available -> "Update available: v${updateState.info.versionName}"
                            is UpdateUiState.Downloading -> "Downloading v${updateState.info.versionName}: ${updateState.progressPercent}%"
                            is UpdateUiState.ReadyToInstall -> "Ready to install v${updateState.info.versionName}"
                            is UpdateUiState.Error -> updateState.message
                            UpdateUiState.Idle -> null
                        }
                        if (statusText != null) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium,
                                color = when (updateState) {
                                    is UpdateUiState.Error -> c.red
                                    is UpdateUiState.UpToDate, is UpdateUiState.ReadyToInstall -> c.green
                                    is UpdateUiState.Available -> c.amber
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (updateState is UpdateUiState.Available) {
                                    onDownloadUpdate(updateState.info)
                                } else {
                                    onCheckForUpdates()
                                }
                            },
                            enabled = updateState !is UpdateUiState.Checking && updateState !is UpdateUiState.Downloading,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(if (updateState is UpdateUiState.Available) "Update Now" else "Check for Updates")
                        }
                    }
                }
            }

            // Logout & Delete Account Data
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { showLogoutDialog = true }, modifier = Modifier.weight(1f).height(52.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.logout)
                    }
                    OutlinedButton(onClick = { showDeleteAllDialog = true }, modifier = Modifier.weight(1f).height(52.dp)) {
                        Icon(Icons.Rounded.DeleteForever, null, tint = c.red, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Clear Data", color = c.red)
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
        }
    }

    if (showPinDialog) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Set 4-Digit App PIN") },
            text = {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 4) newPin = it.filter(Char::isDigit) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPin.length == 4) {
                        SoundEffectsManager.playSave(soundOn)
                        onSetPin(newPin)
                        showPinDialog = false
                    }
                }) { Text(s.save, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text(s.cancel) } }
        )
    }

    if (showLogoutDialog) {
        val msg = if (syncStatus.pendingCount > 0) "${s.unsyncedLogoutWarning} (${syncStatus.pendingCount})" else "Logout from ${prefs.driverEmail.orEmpty()}?"
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(s.logout) },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    onLogout()
                }) { Text(s.logout, color = c.red) }
            },
            dismissButton = { TextButton(onClick = { showLogoutDialog = false }) { Text(s.cancel) } }
        )
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text("Delete Account Data") },
            text = { Text("This clears all local data on this phone and logs you out. Cloud data remains untouched until you delete your account.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteAllDialog = false
                    onDeleteAccountData()
                }) { Text(s.delete, color = c.red) }
            },
            dismissButton = { TextButton(onClick = { showDeleteAllDialog = false }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    val c = LocalSchoolAutoColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (granted) c.greenBg else c.amberBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (granted) c.green else c.amber,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (granted) {
            Surface(shape = RoundedCornerShape(999.dp), color = c.greenBg) {
                Text(
                    text = "Allowed",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = c.green,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        } else {
            Surface(
                onClick = onRequest,
                shape = RoundedCornerShape(999.dp),
                color = c.accent,
                modifier = Modifier.height(48.dp)
            ) {
                Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Allow",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.onAccent
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsPlanHighlightCard(
    eval: SubscriptionEvaluation,
    liveNowMs: Long,
    activePlanCode: String,
    activePlanName: String,
    entitlements: PlanEntitlements?,
    onOpenSubscription: () -> Unit
) {
    val c = LocalSchoolAutoColors.current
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
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_plan_highlight_card")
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

                // Live countdown + Expiry date tile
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

                // Plan entitlements chips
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

                // Highlighted Purchase / Manage Subscription CTA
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
                                "settings_upgrade_subscription_button"
                            } else {
                                "settings_manage_subscription_button"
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


