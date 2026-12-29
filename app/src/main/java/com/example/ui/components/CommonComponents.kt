package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.MoneyAndDates
import com.example.domain.SubscriptionAccessStatus
import com.example.domain.SubscriptionEvaluation
import com.example.domain.SyncStatusState
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings

@Composable
fun BigPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    containerColor: Color = LocalSchoolAutoColors.current.action,
    contentColor: Color = LocalSchoolAutoColors.current.onAction
) {
    val reduced = LocalReducedMotion.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val interactionSource = androidx.compose.runtime.remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed && enabled && !loading && !reduced) 0.965f else 1f,
        animationSpec = tween(durationMillis = if (reduced) 0 else 95),
        label = "primaryBtnScale"
    )
    Button(
        onClick = {
            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled && !loading,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.5.dp,
                color = contentColor
            )
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BigOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    OutlinedButton(
        onClick = {
            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    icon: ImageVector,
    color: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val animBg by animateColorAsState(bgColor, tween(if (reduced) 0 else 180), label = "pillBg")
    val animFg by animateColorAsState(color, tween(if (reduced) 0 else 180), label = "pillFg")
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = animBg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = animFg, modifier = Modifier.size(15.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = animFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalSchoolAutoColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(20.dp))
                BigPrimaryButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

@Composable
fun SyncStatusBanner(
    syncState: SyncStatusState,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier,
    showOnlyOnFailure: Boolean = true
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current

    // Design system rule: show sync banner ONLY on sync failure (top bar cloud icon shows pending badge).
    val shouldShow = if (showOnlyOnFailure) {
        syncState.lastError != null
    } else {
        syncState.isSyncing ||
            syncState.lastError != null ||
            syncState.pendingCount > 0 ||
            (syncState.isOnline && syncState.lastSyncedAtMs != null)
    }

    androidx.compose.animation.AnimatedVisibility(
        visible = shouldShow,
        enter = androidx.compose.animation.fadeIn(tween(if (reduced) 0 else 250)) +
            androidx.compose.animation.expandVertically(tween(if (reduced) 0 else 250)),
        exit = androidx.compose.animation.fadeOut(tween(if (reduced) 0 else 200)) +
            androidx.compose.animation.shrinkVertically(tween(if (reduced) 0 else 200))
    ) {
        val isQuietSynced = syncState.isOnline &&
            !syncState.isSyncing &&
            syncState.lastError == null &&
            syncState.pendingCount == 0

        val (bg, fg, icon, label) = when {
            syncState.lastError != null -> Quad(c.redBg, c.red, Icons.Rounded.ErrorOutline, s.syncFailed)
            syncState.isSyncing -> Quad(c.blueBg, c.blue, Icons.Rounded.Sync, s.syncing)
            !syncState.isOnline && syncState.pendingCount > 0 -> Quad(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                MaterialTheme.colorScheme.onSurfaceVariant,
                Icons.Rounded.CloudOff,
                "${s.offlineSaved} • ${syncState.pendingCount}"
            )
            syncState.pendingCount > 0 -> Quad(c.amberBg, c.amber, Icons.Rounded.Sync, "${s.pendingSync}: ${syncState.pendingCount}")
            else -> {
                val ts = syncState.lastSyncedAtMs?.let { " • ${MoneyAndDates.formatTimestamp(it)}" } ?: ""
                Quad(c.greenBg.copy(alpha = 0.78f), c.green, Icons.Rounded.CloudDone, "${s.allSynced}$ts")
            }
        }

        val actionText = when {
            syncState.isSyncing -> null
            !syncState.isOnline -> null
            syncState.lastError != null -> s.retry
            isQuietSynced -> null
            else -> s.syncNow
        }

        val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "syncSpin")
        val spinAngle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = androidx.compose.animation.core.LinearEasing)
            ),
            label = "spinAngle"
        )

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clickable(enabled = !syncState.isSyncing && syncState.isOnline) { onSyncNow() },
            shape = RoundedCornerShape(16.dp),
            color = bg,
            border = BorderStroke(1.dp, fg.copy(alpha = if (isQuietSynced) 0.14f else 0.22f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = if (isQuietSynced) 9.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    syncState.isSyncing -> {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { rotationZ = if (reduced) 0f else spinAngle }
                        )
                    }
                    isQuietSynced -> {
                        PulsingLiveDot(color = fg, size = 8.dp)
                    }
                    else -> {
                        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = fg,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (actionText != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = fg.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = actionText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = fg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SubscriptionReadOnlyBanner(
    eval: SubscriptionEvaluation,
    onOpenSubscription: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    val showBanner = eval.isReadOnly || eval.status == SubscriptionAccessStatus.GRACE || eval.expiresSoon
    if (!showBanner) return

    val isUrgent = eval.isReadOnly || eval.status == SubscriptionAccessStatus.GRACE || eval.daysRemaining <= 2L
    val (bg, fg, icon, titleText, subtitleText) = when (eval.status) {
        SubscriptionAccessStatus.BLOCKED -> Quint(
            c.redBg, c.red, Icons.Rounded.Lock,
            s.accountBlocked, "Contact support or renew to restore access"
        )
        SubscriptionAccessStatus.CLOCK_TAMPERED -> Quint(
            c.redBg, c.red, Icons.Rounded.WarningAmber,
            s.clockChangedBanner, "Restore automatic date & time, then sync"
        )
        SubscriptionAccessStatus.ONLINE_CHECK_REQUIRED -> Quint(
            c.amberBg, c.amber, Icons.Rounded.CloudOff,
            s.onlineCheckBanner, "Connect to internet once to verify your plan"
        )
        SubscriptionAccessStatus.EXPIRED_READ_ONLY -> Quint(
            c.redBg, c.red, Icons.Rounded.Lock,
            s.readOnlyBanner, "Renew now & upload receipt to unlock instantly after verification"
        )
        SubscriptionAccessStatus.GRACE -> Quint(
            c.redBg, c.red, Icons.Rounded.WarningAmber,
            s.graceDaysLeftFmt.format(eval.daysRemaining), "Renew now to avoid read-only lock"
        )
        else -> {
            val dayText = if (eval.daysRemaining <= 1L) "Expires tomorrow!" else "Plan ends in ${eval.daysRemaining} days"
            val sub = if (eval.isTrial) "Free trial ending soon • Pick a plan to continue" else "Renew early so your app never locks"
            Quint(
                if (isUrgent) c.redBg else c.amberBg,
                if (isUrgent) c.red else c.amber,
                Icons.Rounded.WarningAmber,
                dayText,
                sub
            )
        }
    }

    val ctaLabel = when (eval.status) {
        SubscriptionAccessStatus.ONLINE_CHECK_REQUIRED, SubscriptionAccessStatus.CLOCK_TAMPERED -> "Fix"
        else -> "Renew"
    }

    androidx.compose.animation.AnimatedVisibility(
        visible = true,
        enter = androidx.compose.animation.fadeIn(tween(if (reduced) 0 else 250)) +
            androidx.compose.animation.expandVertically(tween(if (reduced) 0 else 250))
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clickable { onOpenSubscription() },
            shape = RoundedCornerShape(18.dp),
            color = bg,
            border = BorderStroke(1.2.dp, fg.copy(alpha = 0.28f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(fg.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = fg.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = fg
                ) {
                    Text(
                        text = ctaLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LanguageSelectorChips(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppLanguage.entries.forEach { lang ->
            val isSelected = lang == selected
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clickable { onSelect(lang) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isSelected) 0.dp else 1.dp,
                    color = MaterialTheme.colorScheme.outline
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = lang.nativeName,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
private data class Quint<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DriverProfileEditDialog(
    currentName: String,
    currentPhone: String,
    currentVehicleNo: String,
    currentUpiId: String,
    currentCustomAppName: String = "",
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, vehicleNo: String, upiId: String) -> Unit,
    onSaveCustomAppName: (String) -> Unit = {}
) {
    val s = LocalStrings.current
    var name by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(currentName) }
    var customAppName by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(currentCustomAppName) }
    var phone by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(currentPhone) }
    var vehicleNo by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(currentVehicleNo) }
    var upiId by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(currentUpiId) }
    var upiError by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    val previewBrand = customAppName.trim().ifBlank { "AutoSaathi" }
    val previewDriver = name.trim().ifBlank { "Driver Name" }
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)

    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Edit Profile & Branding",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
            androidx.compose.material3.OutlinedTextField(
                value = customAppName,
                onValueChange = { customAppName = it.take(32) },
                label = { Text("Business / App Display Name") },
                placeholder = { Text("e.g. Maa Tarini Auto Service") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Receipt / PDF / QR Preview",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "$previewBrand • $previewDriver • AutoSaathi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            androidx.compose.material3.OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Driver Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            androidx.compose.material3.OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(13) },
                label = { Text("Phone Number") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            androidx.compose.material3.OutlinedTextField(
                value = vehicleNo,
                onValueChange = { vehicleNo = it.uppercase() },
                label = { Text("Auto / Vehicle No. (e.g. OD02AB1234)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            androidx.compose.material3.OutlinedTextField(
                value = upiId,
                onValueChange = {
                    upiId = it.trim()
                    upiError = false
                },
                label = { Text("UPI ID (for fee QR, e.g. name@ybl)") },
                isError = upiError,
                supportingText = if (upiError) {
                    { Text("Enter a valid UPI ID like name@bank") }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                androidx.compose.material3.OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(0.4f).height(52.dp)
                ) {
                    Text(s.cancel, fontWeight = FontWeight.Bold)
                }
                BigPrimaryButton(
                    text = s.save,
                    onClick = {
                        val trimmedUpi = upiId.trim()
                        if (trimmedUpi.isNotBlank() && !MoneyAndDates.isValidUpiId(trimmedUpi)) {
                            upiError = true
                            return@BigPrimaryButton
                        }
                        onSaveCustomAppName(customAppName.trim())
                        onSave(name.trim(), phone.trim(), vehicleNo.trim(), trimmedUpi)
                        onDismiss()
                    },
                    modifier = Modifier.weight(0.6f)
                )
            }
        }
    }
}


