package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SyncProblem
import androidx.compose.material.icons.rounded.SystemUpdate
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.domain.MoneyAndDates
import kotlinx.coroutines.delay
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DriverEntity
import com.example.data.remote.UpdateUiState
import com.example.domain.SubscriptionEvaluation
import com.example.domain.SyncStatusState
import com.example.ui.components.AutoSaathiCard
import com.example.ui.components.DriverProfileEditDialog
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.ObsidianPillButton
import com.example.ui.components.StaggeredReveal
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import com.example.domain.IntentHelpers
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings

@Composable
fun MoreScreen(
    driver: DriverEntity?,
    driverEmail: String? = null,
    hasPin: Boolean = false,
    syncStatus: SyncStatusState,
    subscriptionEval: SubscriptionEvaluation,
    updateState: UpdateUiState,
    onSyncNow: () -> Unit,
    onSaveProfile: (name: String, phone: String, vehicleNo: String, upiId: String) -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSchools: () -> Unit = {},
    onOpenExpenses: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenConflicts: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRouteMap: () -> Unit = {},
    onReplayWalkthrough: () -> Unit = {},
    onVerifyPin: (String) -> Boolean = { true },
    onSetPin: (String?) -> Unit = {},
    onChangePassword: (String, (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(false, "Unavailable") },
    onLogout: () -> Unit = {},
    aiMenuEnabled: Boolean = true,
    aiChatsCount: Int = 0,
    onToggleAiMenu: (Boolean) -> Unit = {},
    onOpenAiAssistant: () -> Unit = {},
    onOpenSyncSheet: () -> Unit = onSyncNow,
    customAppName: String = "",
    onSaveCustomAppName: (String) -> Unit = {},
    activePlanName: String = "",
    activePlanCode: String = "trial",
    onReplaySplash: () -> Unit = {},
    ownerName: String = "AutoSaathi",
    ownerEmail: String = "",
    ownerPhone: String = "",
    supportWhatsapp: String = "",
    supportHours: String = "",
    privacyPolicyUrl: String = "",
    termsUrl: String = "",
    referralBonusDays: Int = 0,
    hasPendingSubscriptionPayment: Boolean = false,
    onOpenAttendance: () -> Unit = {}
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showEditProfile by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var liveNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(subscriptionEval.expiryEpochMs, subscriptionEval.isReadOnly) {
        if (!subscriptionEval.isReadOnly && subscriptionEval.expiryEpochMs != null) {
            while (true) {
                liveNowMs = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EditorialTopBar(
                title = s.navMore,
                subtitle = "Profile, membership & preferences",
                showBrandDot = true
            )
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Driver Header Card
                item {
                    StaggeredReveal(index = 0) {
                        AutoSaathiCard(
                            onClick = { showEditProfile = true },
                            containerColor = MaterialTheme.colorScheme.surface,
                            cornerRadius = 22.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .background(c.accentSoft)
                                    .padding(2.5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(c.accent)
                                        .padding(2.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.dvr),
                                        contentDescription = s.profileTitle,
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.TopCenter,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                val cleanCustom = customAppName.trim()
                                val hasCustom = cleanCustom.isNotEmpty() && !cleanCustom.equals(s.appName, ignoreCase = true)
                                Text(
                                    text = if (hasCustom) cleanCustom else (driver?.name?.ifBlank { s.appName } ?: s.appName),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val meta = listOfNotNull(
                                    if (hasCustom) driver?.name?.takeIf { it.isNotBlank() } else null,
                                    driver?.vehicleNo?.takeIf { it.isNotBlank() },
                                    driver?.phone?.takeIf { it.isNotBlank() },
                                    if (hasCustom) s.appName else null
                                ).joinToString(" • ").ifBlank { driverEmail.orEmpty() }
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = s.edit,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Membership Tier & Live Countdown Timer Card
            item {
                StaggeredReveal(index = 1) {
                    val isExpired = subscriptionEval.isReadOnly
                    val isWarning = !isExpired && (subscriptionEval.expiresSoon || subscriptionEval.daysRemaining <= 7L)
                    val cardBg = when {
                        isExpired -> c.redBg
                        isWarning -> c.amberBg
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val isPendingApproval = !isExpired && subscriptionEval.isTrial && hasPendingSubscriptionPayment
                    val accentColor = when {
                        isExpired -> c.red
                        isPendingApproval -> c.amber
                        isWarning -> c.amber
                        subscriptionEval.isTrial -> c.blue
                        else -> c.green
                    }
                    val userTypeText = when {
                        isExpired -> "Plan Expired"
                        isPendingApproval -> "Verification Pending"
                        subscriptionEval.isTrial -> "Trial User"
                        activePlanName.isNotBlank() -> "${activePlanName.trim()} User"
                        activePlanCode.isNotBlank() -> "${activePlanCode.replace('_', ' ').replaceFirstChar { it.uppercase() }} User"
                        else -> "Active Member"
                    }
                    val remainingMs = subscriptionEval.expiryEpochMs?.let { (it - liveNowMs).coerceAtLeast(0L) }
                    val d = (remainingMs ?: 0L) / 86_400_000L
                    val h = ((remainingMs ?: 0L) % 86_400_000L) / 3_600_000L
                    val m = ((remainingMs ?: 0L) % 3_600_000L) / 60_000L
                    val sec = ((remainingMs ?: 0L) % 60_000L) / 1000L

                    AutoSaathiCard(
                        onClick = onOpenSubscription,
                        containerColor = cardBg,
                        cornerRadius = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("more_plan_timer_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(accentColor.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = userTypeText,
                                            tint = accentColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = userTypeText,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val expiryText = subscriptionEval.expiryEpochMs?.let {
                                            "Valid till ${MoneyAndDates.formatTimestamp(it).substringBefore(',')}"
                                        } ?: if (isExpired) "Tap to renew" else "Active plan"
                                        Text(
                                            text = expiryText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = accentColor.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = if (isExpired) "Renew" else "${subscriptionEval.daysRemaining.coerceAtLeast(0)}d left",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = accentColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            if (!isExpired && remainingMs != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TimerUnitChip(value = String.format(Locale.ENGLISH, "%02d", d), unit = "DAYS", tint = accentColor, modifier = Modifier.weight(1f))
                                    TimerUnitChip(value = String.format(Locale.ENGLISH, "%02d", h), unit = "HRS", tint = accentColor, modifier = Modifier.weight(1f))
                                    TimerUnitChip(value = String.format(Locale.ENGLISH, "%02d", m), unit = "MIN", tint = accentColor, modifier = Modifier.weight(1f))
                                    TimerUnitChip(value = String.format(Locale.ENGLISH, "%02d", sec), unit = "SEC", tint = accentColor, modifier = Modifier.weight(1f))
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = accentColor.copy(alpha = 0.12f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "Renew your plan via Owner UPI to continue using all features.",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = accentColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Dedicated Activatable AI Assistant Menu Section
            item {
                StaggeredReveal(index = 1) {
                    GroupedSection(title = "AI Assistant") {
                        Surface(
                            onClick = {
                                if (!aiMenuEnabled) onToggleAiMenu(true)
                                onOpenAiAssistant()
                            },
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("more_ai_menu_row")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (aiMenuEnabled) c.accent else MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "AI Assistant",
                                        tint = if (aiMenuEnabled) c.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "AutoSaathi AI",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            !aiMenuEnabled -> "Tap switch to activate full-screen AI"
                                            aiChatsCount > 0 -> "Full screen • $aiChatsCount saved chat(s)"
                                            else -> "Full screen chat & history ready"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = aiMenuEnabled,
                                    onCheckedChange = onToggleAiMenu,
                                    modifier = Modifier.testTag("more_ai_activate_switch")
                                )
                            }
                        }
                    }
                }
            }

            if (updateState is UpdateUiState.Available || updateState is UpdateUiState.ReadyToInstall) {
                item {
                    val label = when (updateState) {
                        is UpdateUiState.Available -> "v${updateState.info.versionName} Available"
                        is UpdateUiState.ReadyToInstall -> "Install v${updateState.info.versionName}"
                        else -> ""
                    }
                    AutoSaathiCard(
                        onClick = onCheckUpdates,
                        containerColor = c.greenBg,
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GroupRowItem(
                            title = label,
                            icon = Icons.Rounded.SystemUpdate,
                            tint = c.green,
                            tintBg = Color.White.copy(alpha = 0.7f),
                            badgeCount = 1,
                            onClick = onCheckUpdates
                        )
                    }
                }
            }

            // Group 1: Account
            item {
                StaggeredReveal(index = 1) {
                    GroupedSection(title = s.groupAccount) {
                        GroupRowItem(
                            title = s.profileTitle,
                            subtitle = driverEmail?.takeIf { it.isNotBlank() },
                            icon = Icons.Rounded.Person,
                            tint = c.onAccent,
                            tintBg = c.accent,
                            onClick = { showEditProfile = true }
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.subscription,
                            subtitle = if (subscriptionEval.isReadOnly) "Expired • Tap to renew"
                            else {
                                val tier = when {
                                    subscriptionEval.isTrial -> "Trial User"
                                    activePlanName.isNotBlank() -> "$activePlanName User"
                                    else -> "Active Member"
                                }
                                "$tier • ${s.planDaysLeftFmt.format(subscriptionEval.daysRemaining.coerceAtLeast(0))}"
                            },
                            icon = Icons.Rounded.WorkspacePremium,
                            tint = c.amber,
                            tintBg = c.amberBg,
                            badgeCount = if (subscriptionEval.expiresSoon) 1 else 0,
                            onClick = onOpenSubscription
                        )
                    }
                }
            }

            // Group 2: Tools
            item {
                StaggeredReveal(index = 2) {
                    GroupedSection(title = s.groupTools) {
                        GroupRowItem(
                            title = "Attendance",
                            subtitle = "Daily morning & return roll call",
                            icon = Icons.Rounded.FactCheck,
                            tint = c.green,
                            tintBg = c.greenBg,
                            onClick = onOpenAttendance,
                            modifier = Modifier.testTag("more_attendance_row")
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.routeMapTitle,
                            icon = Icons.Rounded.Map,
                            tint = c.blue,
                            tintBg = c.blueBg,
                            onClick = onOpenRouteMap
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.templates,
                            icon = Icons.Rounded.EditNote,
                            tint = c.green,
                            tintBg = c.greenBg,
                            onClick = onOpenTemplates
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.reports,
                            icon = Icons.Rounded.Assessment,
                            tint = c.blue,
                            tintBg = c.blueBg,
                            onClick = onOpenReports
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.expensesAndProfit,
                            icon = Icons.Rounded.LocalGasStation,
                            tint = c.red,
                            tintBg = c.redBg,
                            onClick = onOpenExpenses
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.schools,
                            icon = Icons.Rounded.School,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            tintBg = MaterialTheme.colorScheme.primaryContainer,
                            onClick = onOpenSchools
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.reminders,
                            icon = Icons.Rounded.NotificationsActive,
                            tint = c.amber,
                            tintBg = c.amberBg,
                            onClick = onOpenReminders
                        )
                        if (syncStatus.conflictCount > 0) {
                            SectionDivider()
                            GroupRowItem(
                                title = s.conflicts,
                                icon = Icons.Rounded.SyncProblem,
                                tint = c.red,
                                tintBg = c.redBg,
                                badgeCount = syncStatus.conflictCount,
                                onClick = onOpenConflicts
                            )
                        }
                    }
                }
            }

            // Group 3: App Preferences (explicit Settings option!)
            item {
                StaggeredReveal(index = 3) {
                    GroupedSection(title = s.groupPreferences) {
                        GroupRowItem(
                            title = "Settings",
                            subtitle = "Language, theme, billing & backup",
                            icon = Icons.Rounded.Settings,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            tintBg = MaterialTheme.colorScheme.primaryContainer,
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("more_settings_row")
                        )
                        SectionDivider()
                        val syncSubtitle = when {
                            syncStatus.isSyncing -> "Syncing now…"
                            !syncStatus.isOnline -> "Offline • saved safely on phone"
                            syncStatus.pendingCount > 0 -> "${syncStatus.pendingCount} pending change(s)"
                            syncStatus.lastError != null -> "Saved locally • tap for status"
                            else -> "Synced & backed up"
                        }
                        val syncIcon = when {
                            !syncStatus.isOnline -> Icons.Rounded.CloudOff
                            syncStatus.pendingCount > 0 || syncStatus.lastError != null -> Icons.Rounded.CloudQueue
                            else -> Icons.Rounded.CloudDone
                        }
                        val syncTint = when {
                            !syncStatus.isOnline -> MaterialTheme.colorScheme.onSurfaceVariant
                            syncStatus.pendingCount > 0 || syncStatus.lastError != null -> c.amber
                            else -> c.green
                        }
                        val syncBg = when {
                            !syncStatus.isOnline -> MaterialTheme.colorScheme.surfaceVariant
                            syncStatus.pendingCount > 0 || syncStatus.lastError != null -> c.amberBg
                            else -> c.greenBg
                        }
                        GroupRowItem(
                            title = "Cloud Sync",
                            subtitle = syncSubtitle,
                            icon = syncIcon,
                            tint = syncTint,
                            tintBg = syncBg,
                            onClick = onOpenSyncSheet,
                            modifier = Modifier.testTag("more_sync_status_row")
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.replayWalkthrough,
                            icon = Icons.Rounded.Explore,
                            tint = c.blue,
                            tintBg = c.blueBg,
                            onClick = onReplayWalkthrough
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = "Replay Intro Animation",
                            subtitle = "Watch the 8-second Auto Sathi splash",
                            icon = Icons.Rounded.PlayCircle,
                            tint = c.amber,
                            tintBg = c.amberBg,
                            onClick = onReplaySplash
                        )
                    }
                }
            }

            // Group 4: Security (Change PIN, Change Password)
            item {
                StaggeredReveal(index = 3) {
                    GroupedSection(title = "Security") {
                        GroupRowItem(
                            title = if (hasPin) "Change PIN Lock" else "Set PIN Lock",
                            subtitle = if (hasPin) "4-digit PIN is active" else "Protect app with a 4-digit PIN",
                            icon = Icons.Rounded.Pin,
                            tint = c.green,
                            tintBg = c.greenBg,
                            onClick = { showPinDialog = true },
                            modifier = Modifier.testTag("more_change_pin_row")
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = "Change Password",
                            subtitle = "Update your account login password",
                            icon = Icons.Rounded.LockReset,
                            tint = c.amber,
                            tintBg = c.amberBg,
                            onClick = { showPasswordDialog = true },
                            modifier = Modifier.testTag("more_change_password_row")
                        )
                    }
                }
            }

            val hasSupportOrLegal = ownerPhone.isNotBlank() ||
                supportWhatsapp.isNotBlank() ||
                ownerEmail.isNotBlank() ||
                privacyPolicyUrl.isNotBlank() ||
                termsUrl.isNotBlank() ||
                referralBonusDays > 0
            if (hasSupportOrLegal) {
                item {
                    StaggeredReveal(index = 4) {
                        GroupedSection(
                            title = if (supportHours.isNotBlank()) "Support & Legal • $supportHours" else "Support & Legal"
                        ) {
                            var addedRow = false
                            if (referralBonusDays > 0) {
                                GroupRowItem(
                                    title = "Referral Bonus Active",
                                    subtitle = "Earn +$referralBonusDays bonus day(s) per driver referral",
                                    icon = Icons.Rounded.CardGiftcard,
                                    tint = c.green,
                                    tintBg = c.greenBg,
                                    onClick = onOpenSubscription
                                )
                                addedRow = true
                            }
                            if (ownerPhone.isNotBlank()) {
                                if (addedRow) SectionDivider()
                                GroupRowItem(
                                    title = "Call Support",
                                    subtitle = ownerPhone,
                                    icon = Icons.Rounded.Phone,
                                    tint = c.green,
                                    tintBg = c.greenBg,
                                    onClick = { IntentHelpers.openDialer(context, ownerPhone) }
                                )
                                addedRow = true
                            }
                            if (supportWhatsapp.isNotBlank()) {
                                if (addedRow) SectionDivider()
                                GroupRowItem(
                                    title = "WhatsApp Support",
                                    subtitle = supportWhatsapp,
                                    icon = Icons.Rounded.Chat,
                                    tint = c.green,
                                    tintBg = c.greenBg,
                                    onClick = {
                                        IntentHelpers.openWhatsAppDraft(
                                            context,
                                            supportWhatsapp,
                                            "Hello ${ownerName.ifBlank { "AutoSaathi" }}, I need support with AutoSaathi."
                                        )
                                    }
                                )
                                addedRow = true
                            }
                            if (ownerEmail.isNotBlank()) {
                                if (addedRow) SectionDivider()
                                GroupRowItem(
                                    title = "Email Support",
                                    subtitle = ownerEmail,
                                    icon = Icons.Rounded.Email,
                                    tint = c.blue,
                                    tintBg = c.blueBg,
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$ownerEmail")).apply {
                                                    putExtra(Intent.EXTRA_SUBJECT, "AutoSaathi Support")
                                                }
                                            )
                                        }.onFailure {
                                            clipboard.setText(AnnotatedString(ownerEmail))
                                            Toast.makeText(context, "Email copied: $ownerEmail", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                                addedRow = true
                            }
                            if (privacyPolicyUrl.isNotBlank()) {
                                if (addedRow) SectionDivider()
                                GroupRowItem(
                                    title = "Privacy Policy",
                                    subtitle = "View privacy & data policy",
                                    icon = Icons.Rounded.Policy,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    tintBg = MaterialTheme.colorScheme.primaryContainer,
                                    onClick = { IntentHelpers.openExternalUrl(context, privacyPolicyUrl) }
                                )
                                addedRow = true
                            }
                            if (termsUrl.isNotBlank()) {
                                if (addedRow) SectionDivider()
                                GroupRowItem(
                                    title = "Terms of Service",
                                    subtitle = "View subscription & usage terms",
                                    icon = Icons.Rounded.Description,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    tintBg = MaterialTheme.colorScheme.primaryContainer,
                                    onClick = { IntentHelpers.openExternalUrl(context, termsUrl) }
                                )
                            }
                        }
                    }
                }
            }

            // Signature Bold Obsidian Sign Out Pill Button (Reference Image 1)
            item {
                ObsidianPillButton(
                    text = "Sign Out",
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    onClick = { showLogoutDialog = true },
                    modifier = Modifier.testTag("more_logout_button")
                )
            }

            item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }

    if (showEditProfile) {
        DriverProfileEditDialog(
            currentName = driver?.name.orEmpty(),
            currentPhone = driver?.phone.orEmpty(),
            currentVehicleNo = driver?.vehicleNo.orEmpty(),
            currentUpiId = driver?.upiId.orEmpty(),
            currentCustomAppName = customAppName,
            onDismiss = { showEditProfile = false },
            onSave = onSaveProfile,
            onSaveCustomAppName = onSaveCustomAppName
        )
    }

    if (showPinDialog) {
        ChangePinDialog(
            hasExistingPin = hasPin,
            onVerifyCurrent = onVerifyPin,
            onSaveNewPin = { newPin ->
                onSetPin(newPin)
                showPinDialog = false
            },
            onDisablePin = {
                onSetPin(null)
                showPinDialog = false
            },
            onDismiss = { showPinDialog = false }
        )
    }

    if (showPasswordDialog) {
        ChangePasswordDialog(
            onSubmit = onChangePassword,
            onDismiss = { showPasswordDialog = false }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Logout of AutoSaathi?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (syncStatus.pendingCount > 0) {
                        "You have ${syncStatus.pendingCount} unsynced change(s) on this phone. Your local data will stay safe on this device when you sign out."
                    } else {
                        "You will need your email and password to sign back in."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.red,
                        contentColor = Color.White
                    )
                ) {
                    Text("Logout")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ChangePinDialog(
    hasExistingPin: Boolean,
    onVerifyCurrent: (String) -> Boolean,
    onSaveNewPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalSchoolAutoColors.current
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (hasExistingPin) "Change 4-Digit PIN" else "Set 4-Digit PIN",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hasExistingPin) {
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { currentPin = it; error = null } },
                        label = { Text("Current PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { newPin = it; error = null } },
                    label = { Text("New 4-digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { confirmPin = it; error = null } },
                    label = { Text("Confirm New PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!error.isNullOrBlank()) {
                    Text(
                        text = error.orEmpty(),
                        color = c.red,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                if (hasExistingPin) {
                    TextButton(
                        onClick = {
                            if (currentPin.length != 4 || !onVerifyCurrent(currentPin)) {
                                error = "Enter your current PIN to disable PIN lock"
                            } else {
                                onDisablePin()
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = c.red)
                    ) {
                        Text("Disable PIN Lock")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        hasExistingPin && (currentPin.length != 4 || !onVerifyCurrent(currentPin)) ->
                            error = "Current PIN is incorrect"
                        newPin.length != 4 ->
                            error = "New PIN must be 4 digits"
                        newPin != confirmPin ->
                            error = "PINs do not match"
                        else -> onSaveNewPin(newPin)
                    }
                }
            ) {
                Text("Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ChangePasswordDialog(
    onSubmit: (String, (Boolean, String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalSchoolAutoColors.current
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Change Password", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter a new password (at least 6 characters) for your AutoSaathi account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; error = null },
                    label = { Text("New Password") },
                    singleLine = true,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle password"
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; error = null },
                    label = { Text("Confirm Password") },
                    singleLine = true,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!error.isNullOrBlank()) {
                    Text(
                        text = error.orEmpty(),
                        color = c.red,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    when {
                        newPassword.length < 6 -> error = "Password must be at least 6 characters"
                        newPassword != confirmPassword -> error = "Passwords do not match"
                        else -> {
                            busy = true
                            error = null
                            onSubmit(newPassword) { ok, msg ->
                                busy = false
                                if (ok) onDismiss() else error = msg
                            }
                        }
                    }
                }
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Update")
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun GroupedSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp)
        )
        AutoSaathiCard(cornerRadius = 12.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 70.dp, end = 16.dp),
        thickness = 0.8.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun GroupRowItem(
    title: String,
    icon: ImageVector,
    tint: Color,
    tintBg: Color,
    subtitle: String? = null,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tintBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (badgeCount > 0) {
                Surface(shape = RoundedCornerShape(999.dp), color = c.red) {
                    Text(
                        text = "$badgeCount",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TimerUnitChip(
    value: String,
    unit: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = tint,
                maxLines = 1
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = tint.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

