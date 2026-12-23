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
import androidx.compose.foundation.layout.padding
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
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    val reduced = LocalReducedMotion.current
    val interactionSource = androidx.compose.runtime.remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed && enabled && !loading && !reduced) 0.97f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
        ),
        label = "primaryBtnScale"
    )
    Button(
        onClick = onClick,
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
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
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
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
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
        shape = RoundedCornerShape(20.dp),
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
    val showBanner = eval.isReadOnly || eval.status == SubscriptionAccessStatus.GRACE || eval.expiresSoon
    if (!showBanner) return

    val (bg, fg, icon, text) = when (eval.status) {
        SubscriptionAccessStatus.BLOCKED -> Quad(c.redBg, c.red, Icons.Rounded.Lock, s.accountBlocked)
        SubscriptionAccessStatus.CLOCK_TAMPERED -> Quad(c.redBg, c.red, Icons.Rounded.WarningAmber, s.clockChangedBanner)
        SubscriptionAccessStatus.ONLINE_CHECK_REQUIRED -> Quad(c.amberBg, c.amber, Icons.Rounded.CloudOff, s.onlineCheckBanner)
        SubscriptionAccessStatus.EXPIRED_READ_ONLY -> Quad(c.redBg, c.red, Icons.Rounded.Lock, s.readOnlyBanner)
        SubscriptionAccessStatus.GRACE -> Quad(c.amberBg, c.amber, Icons.Rounded.WarningAmber, s.graceDaysLeftFmt.format(eval.daysRemaining))
        else -> Quad(c.amberBg, c.amber, Icons.Rounded.WarningAmber, s.planExpiresSoonFmt.format(eval.daysRemaining))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpenSubscription() },
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                modifier = Modifier.weight(1f)
            )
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

@Composable
fun DriverProfileEditDialog(
    currentName: String,
    currentPhone: String,
    currentVehicleNo: String,
    currentUpiId: String,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, vehicleNo: String, upiId: String) -> Unit
) {
    val s = LocalStrings.current
    var name by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(currentName) }
    var phone by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(currentPhone) }
    var vehicleNo by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(currentVehicleNo) }
    var upiId by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(currentUpiId) }
    var upiError by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = s.edit,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = {
                    val trimmedUpi = upiId.trim()
                    if (trimmedUpi.isNotBlank() && !MoneyAndDates.isValidUpiId(trimmedUpi)) {
                        upiError = true
                        return@TextButton
                    }
                    onSave(name.trim(), phone.trim(), vehicleNo.trim(), trimmedUpi)
                    onDismiss()
                }
            ) {
                Text(s.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text(s.cancel)
            }
        }
    )
}

