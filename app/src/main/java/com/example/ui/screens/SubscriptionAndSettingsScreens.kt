package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.CircularProgressIndicator
import coil.compose.AsyncImage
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Verified
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.data.remote.GeminiAssistantService
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import android.widget.Toast
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
import com.example.data.remote.UpdateUiState
import com.example.domain.AppLanguage
import com.example.domain.AppThemeStyle
import com.example.domain.BillingCycleMode
import com.example.domain.BiometricAuthHelper
import com.example.domain.CardStyle
import com.example.domain.IntentHelpers
import com.example.domain.MoneyAndDates
import com.example.domain.SoundEffectsManager
import com.example.domain.SubscriptionBilling
import com.example.domain.SubscriptionEvaluation
import com.example.domain.SyncStatusState
import com.example.domain.TemplateFormatter
import com.example.domain.TemplateType
import com.example.domain.ThemeMode
import com.example.domain.UpiQrGenerator
import com.example.ui.components.BigPrimaryButton
import com.example.ui.components.BouncyCard
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.LanguageSelectorChips
import com.example.ui.components.LiveAnnouncementBanner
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
    ) -> Unit,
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

    var liveNowMs by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(eval.expiryEpochMs, eval.isReadOnly) {
        if (!eval.isReadOnly && eval.expiryEpochMs != null) {
            while (true) {
                liveNowMs = System.currentTimeMillis()
                kotlinx.coroutines.delay(1000L)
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
    var payMethod by remember {
        mutableIntStateOf(0) // 0 = Razorpay Instant (autosaathi-pay), 1 = UPI App, 2 = Scan QR
    }
    var useWalletBalance by remember(walletBalancePaise) {
        mutableStateOf(walletBalancePaise > 0L)
    }
    var utrText by remember { mutableStateOf("") }
    var receiptUri by remember { mutableStateOf<Uri?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var submitError by remember { mutableStateOf<String?>(null) }
    var previewReceiptPayment by remember { mutableStateOf<SubscriptionPaymentEntity?>(null) }

    // Zero-permission Android Photo Picker for payment screenshot upload
    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { picked ->
        if (picked != null) {
            receiptUri = picked
            submitError = null
            SoundEffectsManager.playTap(soundOn)
        }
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
    val selectedMonths = selectedPlan?.let { ((it.durationDays + 15) / 30).coerceAtLeast(1) } ?: 1
    val projectedEndDate = remember(selectedPlan?.durationDays) {
        val days = selectedPlan?.durationDays ?: 30
        LocalDate.now().plusDays(days.toLong())
            .format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
    }

    val hasOwnerUpi = planConfig.ownerUpiId.isNotBlank()
    val qrPaymentNote = remember(planConfig.upiQrNote, selectedPlan?.name) {
        planConfig.upiQrNote.ifBlank { "AutoSaathi ${selectedPlan?.name.orEmpty()}".trim() }
    }
    val upiUri = remember(planConfig.ownerUpiId, planConfig.ownerName, totalPaise, qrPaymentNote, selectedPlan) {
        if (hasOwnerUpi && selectedPlan != null && totalPaise > 0L) {
            UpiQrGenerator.buildUpiUri(
                planConfig.ownerUpiId,
                planConfig.ownerName,
                totalPaise,
                qrPaymentNote
            )
        } else ""
    }
    val qrBitmap = remember(upiUri) {
        if (upiUri.isNotEmpty()) UpiQrGenerator.generateQrBitmap(upiUri, 520) else null
    }
    val latestPending = payments.firstOrNull { it.status.equals("pending", ignoreCase = true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (isLockedMode) Modifier.safeDrawingPadding() else Modifier)
    ) {
        EditorialTopBar(
            title = if (isLockedMode) "Unlock AutoSaathi" else s.subscription,
            subtitle = if (isLockedMode) "Select a plan, pay & upload receipt" else "Live plans synced from database",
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

            // Live DB-driven announcement banner (shown when enabled by owner in Settings Studio)
            if (planConfig.announcementActive && planConfig.announcementText.isNotBlank()) {
                item {
                    LiveAnnouncementBanner(text = planConfig.announcementText)
                }
            }

            // Status / Expiry Hero Card
            item {
                StaggeredReveal(index = 0) {
                    val isExpiredOrLocked = isLockedMode || eval.isReadOnly
                    val isExpiringSoon = !isExpiredOrLocked && (eval.expiresSoon || eval.daysRemaining <= 7L)
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = when {
                            isExpiredOrLocked -> c.redBg
                            isExpiringSoon -> c.amberBg
                            else -> c.heroBanner
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isExpiredOrLocked -> c.red.copy(alpha = 0.28f)
                                isExpiringSoon -> c.amber.copy(alpha = 0.35f)
                                else -> Color.Transparent
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val fgColor = when {
                            isExpiredOrLocked -> c.red
                            isExpiringSoon -> c.amber
                            else -> c.heroContent
                        }
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.img_pro_crown_1797938749535),
                                    contentDescription = s.subscription,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    val isPendingReview = eval.isTrial && latestPending != null
                                    val resolvedTierName = when {
                                        isExpiredOrLocked -> "Plan Expired"
                                        isPendingReview -> "Verification Pending"
                                        eval.isTrial -> "Trial User"
                                        activePlanName.isNotBlank() -> "${activePlanName.trim()} User"
                                        activePlanCode.isNotBlank() -> "${activePlanCode.replace('_', ' ').replaceFirstChar { it.uppercase() }} User"
                                        else -> "Active Member"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = fgColor.copy(alpha = 0.16f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isExpiredOrLocked) Icons.Rounded.Lock else Icons.Rounded.Verified,
                                                contentDescription = null,
                                                tint = fgColor,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = resolvedTierName.uppercase(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = fgColor
                                            )
                                        }
                                    }
                                    Text(
                                        text = when {
                                            isExpiredOrLocked -> "App Locked • Renew Now"
                                            isPendingReview -> "Payment Under Review"
                                            isExpiringSoon -> "Renewal Reminder"
                                            eval.isTrial -> "You are on Free Trial"
                                            else -> "You are a ${activePlanName.ifBlank { activePlanCode.replaceFirstChar { it.uppercase() } }} Member"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = fgColor
                                    )
                                    val expiryLabel = eval.expiryEpochMs?.let {
                                        "Ends on ${MoneyAndDates.formatTimestamp(it).substringBefore(',')}"
                                    }
                                    Text(
                                        text = if (isExpiredOrLocked) {
                                            "Your records are safe. Pay owner UPI & upload receipt to unlock."
                                        } else {
                                            buildString {
                                                append("${eval.daysRemaining} day(s) left")
                                                if (!expiryLabel.isNullOrBlank()) append(" • $expiryLabel")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = fgColor.copy(alpha = 0.9f)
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
                                    color = fgColor.copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Time remaining",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = fgColor.copy(alpha = 0.9f)
                                        )
                                        Text(
                                            text = String.format(java.util.Locale.ENGLISH, "%dd %02dh %02dm %02ds", d, h, m, sec),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = fgColor
                                        )
                                    }
                                }
                            }
                            if (selectedPlan != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = fgColor.copy(alpha = 0.12f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Selected: ${selectedPlan.name}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = fgColor
                                        )
                                        Text(
                                            text = if (billing.hasGst) {
                                                "${MoneyAndDates.formatPaise(totalPaise)} incl. ${billing.gstLabel} GST"
                                            } else {
                                                "${MoneyAndDates.formatPaise(totalPaise)} / ${selectedPlan.durationDays}d"
                                            },
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = fgColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Pending Verification Tracker
            if (latestPending != null) {
                item {
                    StaggeredReveal(index = 1) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = c.amberBg,
                            border = BorderStroke(1.2.dp, c.amber.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = c.amber)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Verification Pending",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = c.amber
                                        )
                                        Text(
                                            "Once verified, AutoSaathi unlocks automatically.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.amber.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    val thumbModel = latestPending.localReceiptPath?.takeIf { File(it).exists() }
                                    if (thumbModel != null) {
                                        AsyncImage(
                                            model = File(thumbModel),
                                            contentDescription = "Submitted payment receipt",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            "UTR: ${latestPending.utr}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = c.amber
                                        )
                                        Text(
                                            "${MoneyAndDates.formatPaise(latestPending.amountPaise)} • Plan: ${latestPending.planCode.replace('_', ' ').replaceFirstChar { it.uppercase() }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.amber.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        SoundEffectsManager.playTap(soundOn)
                                        onRefreshSync()
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Check Approval Status")
                                }
                            }
                        }
                    }
                }
            }

            // Step 1: Database-Driven Plans
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "1. Choose Plan",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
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
                                    "Loading live plans from database...",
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
                                        ?: "Subscription plans are loaded live from the database. Tap Retry once active plans are published.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (planConfig.monthlyPricePaise > 0L) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    ) {
                                        Text(
                                            text = "Standard rate: ${MoneyAndDates.formatPaise(planConfig.monthlyPricePaise)}/mo • ${planConfig.trialDays}d trial",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }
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
                            val isCurrent = !isLockedMode && !eval.isReadOnly && plan.code.equals(activePlanCode, ignoreCase = true)
                            val scale by animateFloatAsState(
                                targetValue = if (selected && !reduced) 1.015f else 1f,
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
                                },
                                shape = RoundedCornerShape(20.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else c.cardBorder),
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
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                                text = "${plan.durationDays} days • ~${MoneyAndDates.formatPaise(perMonthPaise)}/mo",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = MoneyAndDates.formatPaise(plan.pricePaise),
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                                            )
                                            if (selected) {
                                                Icon(Icons.Rounded.Verified, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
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

            // Steps 2 & 3 shown only when a real DB plan is selected
            if (selectedPlan != null) {
                // Referral Bonus callout when configured in Settings Studio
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
                                    "Billing Summary",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = if (billing.hasGst) "TAX INVOICE" else "INVOICE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            SummaryLine("Payee", planConfig.ownerName.ifBlank { "AutoSaathi" })
                            SummaryLine("Selected Plan", "${selectedPlan.name} (${selectedPlan.durationDays} days)")
                            SummaryLine("Base Price", MoneyAndDates.formatPaise(billing.basePaise))
                            if (billing.hasGst) {
                                SummaryLine("GST (${billing.gstLabel})", "+ ${MoneyAndDates.formatPaise(billing.gstPaise)}")
                            } else {
                                SummaryLine("Taxes", "Included / No GST")
                            }
                            SummaryLine("Valid Until (after approval)", projectedEndDate)
                            if (planConfig.graceDays > 0) {
                                SummaryLine("Grace Period", "${planConfig.graceDays} day(s)")
                            }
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
                                MaterialTheme.colorScheme.primary,
                                bold = true
                            )
                        }
                    }
                }

                // Step 2: Choose Payment Method (Razorpay Instant or Manual UPI / QR)
                item {
                    Text(
                        "2. Pay Securely",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, c.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FilterChip(
                                    selected = payMethod == 0,
                                    onClick = {
                                        payMethod = 0
                                        onClearRazorpayError()
                                        SoundEffectsManager.playTap(soundOn)
                                    },
                                    label = { Text("Razorpay") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.CreditCard, null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier.height(48.dp).testTag("payment_tab_razorpay")
                                )
                                FilterChip(
                                    selected = payMethod == 1,
                                    onClick = {
                                        payMethod = 1
                                        onClearRazorpayError()
                                        SoundEffectsManager.playTap(soundOn)
                                    },
                                    label = { Text("UPI App") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Payment, null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier.height(48.dp).testTag("payment_tab_upi")
                                )
                                FilterChip(
                                    selected = payMethod == 2,
                                    onClick = {
                                        payMethod = 2
                                        onClearRazorpayError()
                                        SoundEffectsManager.playTap(soundOn)
                                    },
                                    label = { Text("Scan QR") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier.height(48.dp).testTag("payment_tab_qr")
                                )
                            }

                            when (payMethod) {
                                0 -> {
                                    // Instant Razorpay Checkout (UPI / Cards / Netbanking / Wallets)
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Security,
                                                contentDescription = "Secured by Razorpay",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "Instant Activation via Razorpay",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Pay with GPay, PhonePe, Paytm, Cards, or Netbanking. Your plan unlocks automatically — no screenshot upload needed.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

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
                                                            text = "Payment processing",
                                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                            color = c.amber
                                                        )
                                                        Text(
                                                            text = "Checking confirmation with Razorpay. Tap Retry if you already completed payment.",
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
                                                    Text("Retry Verification")
                                                }
                                            }
                                        }
                                    }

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
                                                "Pay ${MoneyAndDates.formatPaise(payableAfterWalletPaise)} (Wallet −${MoneyAndDates.formatPaise(walletAppliedPaise)})"
                                            else ->
                                                "Pay ${MoneyAndDates.formatPaise(payableAfterWalletPaise)} with Razorpay"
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
                                            text = "Online only • Server-verified Razorpay checkout",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                else -> {
                                    // Manual Owner UPI / QR Fallback
                                    if (hasOwnerUpi) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = c.greenBg.copy(alpha = 0.72f),
                                            border = BorderStroke(1.dp, c.green.copy(alpha = 0.35f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Verified,
                                                    contentDescription = "Owner UPI",
                                                    tint = c.green,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Pay to Owner (${planConfig.ownerName.ifBlank { "AutoSaathi" }})",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = c.green
                                                    )
                                                    Text(
                                                        text = planConfig.ownerUpiId,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        copyToClipboard(planConfig.ownerUpiId)
                                                        Toast.makeText(context, "Owner UPI ID copied", Toast.LENGTH_SHORT).show()
                                                        SoundEffectsManager.playTap(soundOn)
                                                    },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("copy_owner_upi_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ContentCopy,
                                                        contentDescription = "Copy Owner UPI ID",
                                                        tint = c.green
                                                    )
                                                }
                                            }
                                        }

                                        if (payMethod == 2 && qrBitmap != null) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(18.dp),
                                                    color = Color.White,
                                                    border = BorderStroke(1.dp, c.cardBorder)
                                                ) {
                                                    Image(
                                                        bitmap = qrBitmap.asImageBitmap(),
                                                        contentDescription = "Checkout UPI QR",
                                                        modifier = Modifier.size(216.dp).padding(12.dp)
                                                    )
                                                }
                                                Text(
                                                    "Pay ${MoneyAndDates.formatPaise(totalPaise)} to ${planConfig.ownerUpiId}",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    "Note: $qrPaymentNote",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = "Pay ${MoneyAndDates.formatPaise(totalPaise)} using GPay, PhonePe, Paytm, or BHIM, then take a screenshot of the receipt.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            BigPrimaryButton(
                                                text = "Pay ${MoneyAndDates.formatPaise(totalPaise)} via UPI",
                                                icon = Icons.Rounded.Payment,
                                                onClick = {
                                                    SoundEffectsManager.playTap(soundOn)
                                                    IntentHelpers.openUpiApp(
                                                        context,
                                                        planConfig.ownerUpiId,
                                                        planConfig.ownerName,
                                                        totalPaise,
                                                        qrPaymentNote
                                                    )
                                                },
                                                modifier = Modifier.testTag("checkout_pay_upi_button")
                                            )
                                        }
                                        if (planConfig.paymentInstructions.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = planConfig.paymentInstructions,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Surface(shape = RoundedCornerShape(14.dp), color = c.amberBg, modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                "Owner UPI ID is not configured yet. Please contact the AutoSaathi owner or use Razorpay.",
                                                color = c.amber,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (payMethod != 0 && planConfig.bankAccountNo.isNotBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Text(
                                        "Or Pay via Bank Transfer",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                if (planConfig.bankAccountName.isNotBlank()) {
                                    SummaryLine("Account Holder", planConfig.bankAccountName)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Account Number", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(planConfig.bankAccountNo, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                    }
                                    IconButton(
                                        onClick = {
                                            copyToClipboard(planConfig.bankAccountNo)
                                            Toast.makeText(context, "Account number copied", Toast.LENGTH_SHORT).show()
                                            SoundEffectsManager.playTap(soundOn)
                                        },
                                        modifier = Modifier.size(48.dp).testTag("copy_bank_account_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy account number", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                if (planConfig.bankIfsc.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("IFSC Code", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(planConfig.bankIfsc, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                        }
                                        IconButton(
                                            onClick = {
                                                copyToClipboard(planConfig.bankIfsc)
                                                Toast.makeText(context, "IFSC code copied", Toast.LENGTH_SHORT).show()
                                                SoundEffectsManager.playTap(soundOn)
                                            },
                                            modifier = Modifier.size(48.dp).testTag("copy_bank_ifsc_button")
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy IFSC code", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val allDetails = buildString {
                                            appendLine("AutoSaathi Bank Transfer")
                                            if (planConfig.bankAccountName.isNotBlank()) appendLine("Account Holder: ${planConfig.bankAccountName}")
                                            appendLine("Account Number: ${planConfig.bankAccountNo}")
                                            if (planConfig.bankIfsc.isNotBlank()) appendLine("IFSC Code: ${planConfig.bankIfsc}")
                                            append("Amount: ${MoneyAndDates.formatPaise(totalPaise)}")
                                        }
                                        copyToClipboard(allDetails)
                                        Toast.makeText(context, "All bank details copied", Toast.LENGTH_SHORT).show()
                                        SoundEffectsManager.playTap(soundOn)
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("copy_all_bank_details_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy All Bank Details")
                                }
                            }
                        }
                    }
                }

                // Step 3: Upload Receipt Screenshot + Enter UTR (only for manual UPI/QR/Bank payments)
                if (payMethod != 0) item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, c.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "3. Upload Receipt & Enter UTR",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                "Upload your UPI payment screenshot and enter the 12-digit UTR / reference number for quick verification.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Receipt Picker Box (uses zero-permission Android Photo Picker)
                            if (receiptUri == null) {
                                Surface(
                                    onClick = {
                                        receiptPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(104.dp)
                                        .testTag("checkout_pick_receipt_button")
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PhotoCamera,
                                            contentDescription = "Upload receipt screenshot",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "Tap to upload payment receipt image",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = c.greenBg.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, c.green.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        AsyncImage(
                                            model = receiptUri,
                                            contentDescription = "Selected receipt preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(68.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.green, modifier = Modifier.size(16.dp))
                                                Text(
                                                    "Receipt attached",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = c.green
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                TextButton(
                                                    onClick = {
                                                        receiptPicker.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Text("Replace")
                                                }
                                                TextButton(
                                                    onClick = { receiptUri = null },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Text("Remove", color = c.red)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = utrText,
                                onValueChange = {
                                    utrText = it.uppercase()
                                    submitError = null
                                },
                                label = { Text(s.utrHint) },
                                placeholder = { Text("e.g. 435612345678") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkout_utr_input")
                            )

                            if (submitError != null) {
                                Text(
                                    text = submitError.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.red
                                )
                            }

                            BigPrimaryButton(
                                text = if (isSubmitting) "Uploading & Submitting..." else "Submit Receipt & UTR",
                                icon = Icons.Rounded.Upload,
                                loading = isSubmitting,
                                onClick = {
                                    val cleanUtr = utrText.trim()
                                    if (cleanUtr.length < 6) {
                                        submitError = "Enter a valid UTR reference (minimum 6 characters)"
                                        SoundEffectsManager.playError(soundOn)
                                        return@BigPrimaryButton
                                    }
                                    if (receiptUri == null) {
                                        submitError = "Please attach your payment receipt screenshot first"
                                        SoundEffectsManager.playError(soundOn)
                                        return@BigPrimaryButton
                                    }
                                    isSubmitting = true
                                    submitError = null
                                    onSubmitUtr(
                                        cleanUtr,
                                        totalPaise,
                                        selectedMonths,
                                        selectedPlan.code,
                                        receiptUri
                                    ) { ok ->
                                        isSubmitting = false
                                        if (ok) {
                                            SoundEffectsManager.playPayment(soundOn)
                                            utrText = ""
                                            receiptUri = null
                                        } else {
                                            SoundEffectsManager.playError(soundOn)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("checkout_submit_utr_button")
                            )

                            TextButton(
                                onClick = {
                                    SoundEffectsManager.playTap(soundOn)
                                    onRefreshSync()
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Refresh Verification Status")
                            }
                        }
                    }
                }
            }

            if (payments.isNotEmpty()) {
                item { Text("Payment History", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) }
                items(payments, key = { it.id }) { p ->
                    val label: String
                    val icon: ImageVector
                    val col: Color
                    val bg: Color
                    when (p.status.lowercase()) {
                        "approved" -> {
                            label = s.statusApproved; icon = Icons.Rounded.CheckCircle; col = c.green; bg = c.greenBg
                        }
                        "rejected" -> {
                            label = s.statusRejected; icon = Icons.Rounded.Schedule; col = c.red; bg = c.redBg
                        }
                        else -> {
                            label = s.statusPending; icon = Icons.Rounded.Schedule; col = c.amber; bg = c.amberBg
                        }
                    }
                    val hasLocalReceipt = !p.localReceiptPath.isNullOrBlank() && File(p.localReceiptPath).exists()
                    Surface(
                        onClick = { if (hasLocalReceipt) previewReceiptPayment = p },
                        enabled = hasLocalReceipt,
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
                            if (hasLocalReceipt) {
                                AsyncImage(
                                    model = File(p.localReceiptPath.orEmpty()),
                                    contentDescription = "Receipt thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("UTR: ${p.utr}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "${MoneyAndDates.formatPaise(p.amountPaise)} • ${p.planCode.replace('_', ' ').replaceFirstChar { it.uppercase() }} • ${MoneyAndDates.formatTimestamp(p.submittedAtMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (hasLocalReceipt) {
                                    Text(
                                        "Tap to view receipt",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else if (!p.receiptUrl.isNullOrBlank()) {
                                    Text(
                                        "Receipt uploaded to cloud",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.green
                                    )
                                }
                            }
                            StatusPill(label, icon, col, bg)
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
                                        append("Contact ${planConfig.ownerName.ifBlank { "AutoSaathi Owner" }}")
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

    previewReceiptPayment?.let { pay ->
        val localFile = pay.localReceiptPath?.let { File(it) }?.takeIf { it.exists() }
        if (localFile != null) {
            AlertDialog(
                onDismissRequest = { previewReceiptPayment = null },
                title = { Text("Payment Receipt", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AsyncImage(
                            model = localFile,
                            contentDescription = "Receipt image",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Text(
                            "UTR: ${pay.utr} • ${MoneyAndDates.formatPaise(pay.amountPaise)}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { previewReceiptPayment = null }) { Text("Close") }
                }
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
    onOpenReferAndEarn: () -> Unit = {}
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val soundOn = LocalSoundEnabled.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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
            subtitle = "Branding, theme, reminders & backup",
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

