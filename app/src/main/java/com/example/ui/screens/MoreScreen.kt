package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SyncProblem
import androidx.compose.material.icons.rounded.SystemUpdate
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
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.local.DriverEntity
import com.example.data.remote.AppUpdateInfo
import com.example.data.remote.UpdateUiState
import com.example.domain.IntentHelpers
import com.example.domain.PlanEntitlements
import com.example.domain.SubscriptionEvaluation
import com.example.domain.SyncStatusState
import com.example.ui.components.DriverProfileEditDialog
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.GentlePullToRefreshBox
import com.example.ui.components.ObsidianPillButton
import com.example.ui.components.PlanDetailsHighlightCard
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings
import java.io.File

/**
 * Clean, minimal More / Profile screen aligned with Reference Image 1:
 *  - Calm profile header with Ember Orange ringed avatar & circular edit button
 *  - Compact 2-pill Plan + Sync status row (replaces noisy ticking countdown box)
 *  - Two concise grouped lists (Daily Tools & Account) with restrained monochrome icons
 *  - Support, Legal, Tour & Intro replay neatly tucked inside a single Help & About dialog
 *  - Bold Obsidian Sign Out pill button
 */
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
    onOpenAttendance: () -> Unit = {},
    walletBalancePaise: Long = 0L,
    onOpenReferAndEarn: () -> Unit = {},
    entitlements: PlanEntitlements? = null,
    onDownloadUpdate: (AppUpdateInfo) -> Unit = {},
    onInstallUpdate: (File) -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    val copyToClipboard: (String) -> Unit = { text ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("AutoSaathi", text))
    }

    var showEditProfile by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val isExpired = subscriptionEval.isReadOnly
    val isPendingApproval = !isExpired && subscriptionEval.isTrial && hasPendingSubscriptionPayment
    val isWarning = !isExpired && (subscriptionEval.expiresSoon || subscriptionEval.daysRemaining <= 7L)

    val planDotColor = when {
        isExpired -> c.red
        isPendingApproval || isWarning -> c.amber
        else -> c.green
    }
    val planShortText = when {
        isExpired -> "Expired"
        isPendingApproval -> "Pending"
        subscriptionEval.isTrial -> "Trial • ${subscriptionEval.daysRemaining.coerceAtLeast(0)}d"
        activePlanName.isNotBlank() -> "${activePlanName.trim()} • ${subscriptionEval.daysRemaining.coerceAtLeast(0)}d"
        activePlanCode.isNotBlank() -> "${activePlanCode.replace('_', ' ').replaceFirstChar { it.uppercase() }} • ${subscriptionEval.daysRemaining.coerceAtLeast(0)}d"
        else -> "${subscriptionEval.daysRemaining.coerceAtLeast(0)}d left"
    }
    val planBadgeText = when {
        isExpired -> "Renew"
        isPendingApproval -> "Pending"
        else -> "${subscriptionEval.daysRemaining.coerceAtLeast(0)}d left"
    }

    val syncDotColor = when {
        !syncStatus.isOnline -> MaterialTheme.colorScheme.onSurfaceVariant
        syncStatus.pendingCount > 0 || syncStatus.lastError != null -> c.amber
        else -> c.green
    }
    val syncPillText = when {
        syncStatus.isSyncing -> "Syncing…"
        !syncStatus.isOnline -> "Offline"
        syncStatus.pendingCount > 0 -> "${syncStatus.pendingCount} pending"
        syncStatus.lastError != null -> "Check sync"
        else -> "Synced"
    }

    val cleanCustom = customAppName.trim()
    val hasCustom = cleanCustom.isNotEmpty() && !cleanCustom.equals(s.appName, ignoreCase = true)
    val displayName = if (hasCustom) cleanCustom else (driver?.name?.ifBlank { s.appName } ?: s.appName)
    val metaLine = listOfNotNull(
        driver?.phone?.takeIf { it.isNotBlank() },
        driver?.vehicleNo?.takeIf { it.isNotBlank() }
    ).joinToString(" • ").ifBlank { driverEmail.orEmpty() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EditorialTopBar(
                title = s.navMore,
                showBrandDot = true
            )

            GentlePullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                // Minimal Profile Header + 2-Pill Status Row
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showEditProfile = true
                            },
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = if (c.isDark) 0.dp else 1.5.dp,
                            border = if (c.isDark) BorderStroke(1.dp, c.cardBorder) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Signature Ember Orange ringed avatar (Ref Image 1)
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, c.accent, CircleShape)
                                        .padding(4.dp)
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

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (metaLine.isNotBlank()) {
                                        Text(
                                            text = metaLine,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (c.isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF3F3EF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = s.edit,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Sync status pill
                        CompactStatusPill(
                            label = syncPillText,
                            dotColor = syncDotColor,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenSyncSheet()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("more_sync_status_row")
                        )

                        // Full Plan Details spotlight card (moved from Settings)
                        PlanDetailsHighlightCard(
                            eval = subscriptionEval,
                            activePlanCode = activePlanCode,
                            activePlanName = activePlanName,
                            entitlements = entitlements,
                            onOpenSubscription = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenSubscription()
                            }
                        )
                    }
                }

                // Update Banner (only shown when an update is available)
                if (updateState is UpdateUiState.Available || updateState is UpdateUiState.ReadyToInstall) {
                    item {
                        val label = when (updateState) {
                            is UpdateUiState.Available -> "Update v${updateState.info.versionName} ready"
                            is UpdateUiState.ReadyToInstall -> "Install v${updateState.info.versionName}"
                            else -> ""
                        }
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                when (updateState) {
                                    is UpdateUiState.Available -> onDownloadUpdate(updateState.info)
                                    is UpdateUiState.ReadyToInstall -> onInstallUpdate(updateState.apkFile)
                                    else -> onCheckUpdates()
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = c.accentSoft,
                            border = BorderStroke(1.dp, c.accent.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MinimalRowItem(
                                title = label,
                                icon = Icons.Rounded.SystemUpdate,
                                accentTint = c.accent,
                                showBadge = true,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    when (updateState) {
                                        is UpdateUiState.Available -> onDownloadUpdate(updateState.info)
                                        is UpdateUiState.ReadyToInstall -> onInstallUpdate(updateState.apkFile)
                                        else -> onCheckUpdates()
                                    }
                                }
                            )
                        }
                    }
                }

                // Group 1: Daily Work (clean single-line rows, restrained icons)
                item {
                    MinimalSection(title = "Daily work") {
                        MinimalRowItem(
                            title = "Attendance",
                            icon = Icons.Rounded.FactCheck,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenAttendance()
                            },
                            modifier = Modifier.testTag("more_attendance_row")
                        )
                        MinimalDivider()
                        MinimalRowItem(
                            title = s.routeMapTitle,
                            icon = Icons.Rounded.Map,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenRouteMap()
                            }
                        )
                        MinimalDivider()
                        MinimalRowItem(
                            title = s.schools,
                            icon = Icons.Rounded.School,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenSchools()
                            }
                        )
                        MinimalDivider()
                        MinimalRowItem(
                            title = s.expensesAndProfit,
                            icon = Icons.Rounded.LocalGasStation,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenExpenses()
                            }
                        )
                        MinimalDivider()
                        MinimalRowItem(
                            title = s.reports,
                            icon = Icons.Rounded.Assessment,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenReports()
                            }
                        )
                        MinimalDivider()
                        MinimalRowItem(
                            title = s.reminders,
                            icon = Icons.Rounded.NotificationsActive,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenReminders()
                            }
                        )
                        MinimalDivider()
                        MinimalRowItem(
                            title = s.templates,
                            icon = Icons.Rounded.EditNote,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenTemplates()
                            }
                        )
                        if (syncStatus.conflictCount > 0) {
                            MinimalDivider()
                            MinimalRowItem(
                                title = s.conflicts,
                                icon = Icons.Rounded.SyncProblem,
                                accentTint = c.red,
                                badgeCount = syncStatus.conflictCount,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenConflicts()
                                }
                            )
                        }
                    }
                }

                // Group 2: App & Account
                item {
                    MinimalSection(title = "App & account") {
                        // AI Assistant toggle row
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                                    .height(58.dp)
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (aiMenuEnabled) c.accentSoft else neutralIconBg(c.isDark)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "AI Assistant",
                                        tint = if (aiMenuEnabled) c.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Text(
                                    text = "AutoSaathi AI",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = aiMenuEnabled,
                                    onCheckedChange = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleAiMenu(it)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = c.accent
                                    ),
                                    modifier = Modifier.testTag("more_ai_activate_switch")
                                )
                            }
                        }
                        MinimalDivider()
                        MinimalRowItem(
                            title = s.subscription,
                            trailingValue = planBadgeText,
                            trailingColor = planDotColor,
                            icon = Icons.Rounded.WorkspacePremium,
                            badgeCount = if (subscriptionEval.expiresSoon) 1 else 0,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenSubscription()
                            }
                        )
                        MinimalDivider()
                        MinimalRowItem(
                            title = "Refer & Earn",
                            trailingValue = if (walletBalancePaise > 0L) com.example.domain.MoneyAndDates.formatPaise(walletBalancePaise) else "Invite",
                            trailingColor = if (walletBalancePaise > 0L) c.green else c.accent,
                            icon = Icons.Rounded.CardGiftcard,
                            accentTint = c.accent,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenReferAndEarn()
                            },
                            modifier = Modifier.testTag("more_refer_row")
                        )
                        MinimalDivider()
                        MinimalRowItem(
                            title = "PIN Lock",
                            trailingValue = if (hasPin) "On" else "Off",
                            trailingColor = if (hasPin) c.green else MaterialTheme.colorScheme.onSurfaceVariant,
                            icon = Icons.Rounded.Pin,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showPinDialog = true
                            },
                            modifier = Modifier.testTag("more_change_pin_row")
                        )
                        MinimalDivider()
                        MinimalRowItem(
                            title = "Change Password",
                            icon = Icons.Rounded.LockReset,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showPasswordDialog = true
                            },
                            modifier = Modifier.testTag("more_change_password_row")
                        )
                        MinimalDivider()
                        MinimalRowItem(
                            title = "Settings",
                            trailingValue = when {
                                isExpired -> "Expired"
                                subscriptionEval.isTrial -> "Trial • Upgrade"
                                else -> null
                            },
                            trailingColor = if (isExpired) c.red else c.amber,
                            accentTint = if (isExpired) c.red else if (subscriptionEval.isTrial) c.accent else null,
                            icon = Icons.Rounded.Settings,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenSettings()
                            },
                            modifier = Modifier.testTag("more_settings_row")
                        )
                        MinimalDivider()
                        val updateTrailing = when (updateState) {
                            UpdateUiState.Checking -> "Checking…"
                            is UpdateUiState.UpToDate -> "Up to date"
                            is UpdateUiState.Available -> "v${updateState.info.versionName} ready"
                            is UpdateUiState.Downloading -> "${updateState.progressPercent}%"
                            is UpdateUiState.ReadyToInstall -> "Install"
                            is UpdateUiState.Error -> "Retry"
                            UpdateUiState.Idle -> "v${BuildConfig.VERSION_NAME}"
                        }
                        val updateTrailingColor = when (updateState) {
                            is UpdateUiState.UpToDate, is UpdateUiState.ReadyToInstall -> c.green
                            is UpdateUiState.Available -> c.amber
                            is UpdateUiState.Downloading -> c.accent
                            is UpdateUiState.Error -> c.red
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        MinimalRowItem(
                            title = "App Updates",
                            trailingValue = updateTrailing,
                            trailingColor = updateTrailingColor,
                            accentTint = if (updateState is UpdateUiState.Available || updateState is UpdateUiState.ReadyToInstall) c.accent else null,
                            showBadge = updateState is UpdateUiState.Available || updateState is UpdateUiState.ReadyToInstall,
                            icon = Icons.Rounded.SystemUpdate,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                when (updateState) {
                                    is UpdateUiState.Available -> onDownloadUpdate(updateState.info)
                                    is UpdateUiState.ReadyToInstall -> onInstallUpdate(updateState.apkFile)
                                    else -> onCheckUpdates()
                                }
                            },
                            modifier = Modifier.testTag("more_app_updates_row")
                        )
                        MinimalDivider()
                        MinimalRowItem(
                            title = "Help & About",
                            icon = Icons.Rounded.HelpOutline,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showHelpDialog = true
                            }
                        )
                    }
                }

                // Bold Obsidian Sign Out Pill Button (Reference Image 1)
                item {
                    ObsidianPillButton(
                        text = "Sign Out",
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showLogoutDialog = true
                        },
                        modifier = Modifier.testTag("more_logout_button")
                    )
                }

                item { Spacer(Modifier.height(6.dp)) }
                }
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

    if (showHelpDialog) {
        HelpAndAboutDialog(
            ownerName = ownerName,
            ownerEmail = ownerEmail,
            ownerPhone = ownerPhone,
            supportWhatsapp = supportWhatsapp,
            supportHours = supportHours,
            privacyPolicyUrl = privacyPolicyUrl,
            termsUrl = termsUrl,
            referralBonusDays = referralBonusDays,
            aiChatsCount = aiChatsCount,
            onOpenSubscription = {
                showHelpDialog = false
                onOpenSubscription()
            },
            onCopyEmail = { email ->
                copyToClipboard(email)
                Toast.makeText(context, "Email copied", Toast.LENGTH_SHORT).show()
            },
            onReplayWalkthrough = {
                showHelpDialog = false
                onReplayWalkthrough()
            },
            onReplaySplash = {
                showHelpDialog = false
                onReplaySplash()
            },
            onDismiss = { showHelpDialog = false }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Sign out of AutoSaathi?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (syncStatus.pendingCount > 0) {
                        "${syncStatus.pendingCount} unsynced change(s) will stay safe on this phone."
                    } else {
                        "You'll need your mobile number or email to sign back in."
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
                    Text("Sign Out")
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
private fun neutralIconBg(isDark: Boolean): Color {
    return if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF3F3EF)
}

@Composable
private fun CompactStatusPill(
    label: String,
    dotColor: Color,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        shadowElevation = if (c.isDark) 0.dp else 1.dp,
        border = if (c.isDark) BorderStroke(1.dp, c.cardBorder) else null,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MinimalSection(
    title: String,
    content: @Composable () -> Unit
) {
    val c = LocalSchoolAutoColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp)
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = if (c.isDark) 0.dp else 1.2.dp,
            border = if (c.isDark) BorderStroke(1.dp, c.cardBorder) else null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun MinimalDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 66.dp, end = 16.dp),
        thickness = 0.7.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )
}

@Composable
private fun MinimalRowItem(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingValue: String? = null,
    trailingColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    accentTint: Color? = null,
    badgeCount: Int = 0,
    showBadge: Boolean = false
) {
    val c = LocalSchoolAutoColors.current
    val iconColor = accentTint ?: MaterialTheme.colorScheme.onSurface
    val iconBg = when {
        accentTint != null -> accentTint.copy(alpha = 0.14f)
        else -> neutralIconBg(c.isDark)
    }

    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (badgeCount > 0) {
                Surface(shape = RoundedCornerShape(999.dp), color = c.red) {
                    Text(
                        text = "$badgeCount",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            } else if (showBadge) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(c.accent)
                )
            } else if (!trailingValue.isNullOrBlank()) {
                Text(
                    text = trailingValue,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = trailingColor,
                    maxLines = 1
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun HelpAndAboutDialog(
    ownerName: String,
    ownerEmail: String,
    ownerPhone: String,
    supportWhatsapp: String,
    supportHours: String,
    privacyPolicyUrl: String,
    termsUrl: String,
    referralBonusDays: Int,
    aiChatsCount: Int,
    onOpenSubscription: () -> Unit,
    onCopyEmail: (String) -> Unit,
    onReplayWalkthrough: () -> Unit,
    onReplaySplash: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalSchoolAutoColors.current
    val s = LocalStrings.current
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Help & About", fontWeight = FontWeight.Bold)
                if (supportHours.isNotBlank()) {
                    Text(
                        text = "Support hours: $supportHours",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (referralBonusDays > 0) {
                    DialogActionRow(Icons.Rounded.CardGiftcard, "Referral Bonus (+${referralBonusDays}d)", c.green) {
                        onOpenSubscription()
                    }
                }
                if (ownerPhone.isNotBlank()) {
                    DialogActionRow(Icons.Rounded.Phone, "Call Support", MaterialTheme.colorScheme.onSurface) {
                        IntentHelpers.openDialer(context, ownerPhone)
                    }
                }
                if (supportWhatsapp.isNotBlank()) {
                    DialogActionRow(Icons.AutoMirrored.Rounded.Chat, "WhatsApp Support", c.green) {
                        IntentHelpers.openWhatsAppDraft(
                            context,
                            supportWhatsapp,
                            "Hello ${ownerName.ifBlank { "AutoSaathi" }}, I need support with AutoSaathi."
                        )
                    }
                }
                if (ownerEmail.isNotBlank()) {
                    DialogActionRow(Icons.Rounded.Email, "Email Support", MaterialTheme.colorScheme.onSurface) {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$ownerEmail")).apply {
                                    putExtra(Intent.EXTRA_SUBJECT, "AutoSaathi Support")
                                }
                            )
                        }.onFailure {
                            onCopyEmail(ownerEmail)
                        }
                    }
                }
                if (privacyPolicyUrl.isNotBlank()) {
                    DialogActionRow(Icons.Rounded.Policy, "Privacy Policy", MaterialTheme.colorScheme.onSurface) {
                        IntentHelpers.openExternalUrl(context, privacyPolicyUrl)
                    }
                }
                if (termsUrl.isNotBlank()) {
                    DialogActionRow(Icons.Rounded.Description, "Terms of Service", MaterialTheme.colorScheme.onSurface) {
                        IntentHelpers.openExternalUrl(context, termsUrl)
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    thickness = 0.7.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                DialogActionRow(Icons.Rounded.Explore, s.replayWalkthrough, MaterialTheme.colorScheme.onSurfaceVariant) {
                    onReplayWalkthrough()
                }
                DialogActionRow(Icons.Rounded.PlayCircle, "Replay Splash Intro", MaterialTheme.colorScheme.onSurfaceVariant) {
                    onReplaySplash()
                }
                if (aiChatsCount > 0) {
                    Text(
                        text = "$aiChatsCount saved AI conversation(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, top = 6.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun DialogActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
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
                    text = "Enter a new password (at least 6 characters).",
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
