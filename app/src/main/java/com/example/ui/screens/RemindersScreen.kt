package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.config.SupabaseConfig
import com.example.data.local.DriverEntity
import com.example.domain.AppLanguage
import com.example.domain.IntentHelpers
import com.example.domain.InvoiceLedgerRow
import com.example.domain.MessageChannel
import com.example.domain.MoneyAndDates
import com.example.domain.QrCardRenderer
import com.example.domain.SubscriptionEvaluation
import com.example.domain.TemplateFormatter
import com.example.domain.TemplateType
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.SubscriptionReadOnlyBanner
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun RemindersScreen(
    driver: DriverEntity?,
    language: AppLanguage,
    ledger: List<InvoiceLedgerRow>,
    subscriptionEval: SubscriptionEvaluation,
    loadTemplate: suspend (TemplateType, AppLanguage) -> String,
    onLogOpened: (studentId: String, type: TemplateType, channel: MessageChannel, text: String) -> Unit,
    onOpenSubscription: () -> Unit,
    onBack: () -> Unit,
    allowQrShare: Boolean = true,
    customAppName: String = ""
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasUpi = !driver?.upiId.isNullOrBlank()
    val shareQr: (InvoiceLedgerRow, String) -> Unit = { row, msg ->
        if (!allowQrShare) {
            onOpenSubscription()
        } else {
            val accentInt = c.accent.toArgb()
            val onAccentInt = c.onAccent.toArgb()
            val cycleLabel = row.billingCycleLabel.ifBlank { MoneyAndDates.formatMonthLabel(row.month, language) }
            scope.launch {
                val file = withContext(Dispatchers.IO) {
                    QrCardRenderer.renderPaymentCardPng(
                        context = context,
                        driverName = driver?.name.orEmpty(),
                        studentName = row.studentName,
                        billingCycleLabel = cycleLabel,
                        upiId = driver?.upiId.orEmpty(),
                        amountPaise = row.totalDuePaise,
                        accentColorInt = accentInt,
                        onAccentColorInt = onAccentInt,
                        customBrandName = customAppName
                    )
                }
                if (file != null && IntentHelpers.shareQrImageToWhatsApp(context, row.primaryWhatsapp.ifBlank { row.primaryParentPhone }, msg, file)) {
                    onLogOpened(row.studentId, TemplateType.REMINDER, MessageChannel.WHATSAPP, msg)
                }
            }
        }
    }

    val defaulters = remember(ledger) { ledger.filter { it.totalDuePaise > 0L } }
    var queueIndex by remember(defaulters.size) { mutableIntStateOf(0) }
    var templateBody by remember { mutableStateOf(TemplateFormatter.defaultTemplate(TemplateType.REMINDER, language)) }

    LaunchedEffect(language) {
        templateBody = loadTemplate(TemplateType.REMINDER, language)
    }

    val cooldownMs = SupabaseConfig.REMINDER_COOLDOWN_DAYS * 86_400_000L
    val nowMs = MoneyAndDates.nowMs()

    val totalDuePaise = remember(defaulters) { defaulters.sumOf { it.totalDuePaise.coerceAtLeast(0L) } }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        EditorialTopBar(
            title = s.reminders,
            subtitle = if (defaulters.isEmpty()) "All fees cleared" else "${MoneyAndDates.formatPaise(totalDuePaise)} pending across queue",
            countBadge = "${defaulters.size}",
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

            item {
                SubscriptionReadOnlyBanner(eval = subscriptionEval, onOpenSubscription = onOpenSubscription)
            }

            if (defaulters.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CheckCircle,
                        title = s.noDefaulters,
                        subtitle = "All parents have cleared dues for this month."
                    )
                }
            } else {
                // Bulk Queue Card ("Next Parent")
                val current = defaulters.getOrNull(queueIndex % defaulters.size)
                if (current != null && !subscriptionEval.isReadOnly) {
                    val remindedRecently = current.lastRemindedAtMs != null && (nowMs - current.lastRemindedAtMs) < cooldownMs
                    val draftedMsg = TemplateFormatter.format(
                        template = templateBody,
                        parent = current.primaryParentName,
                        student = current.studentName,
                        month = MoneyAndDates.formatMonthLabel(current.month),
                        due = MoneyAndDates.formatPaise(current.totalDuePaise),
                        upi = driver?.upiId.orEmpty()
                    )
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.accentBorder),
                            shadowElevation = if (c.isDark) 0.dp else 3.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(999.dp), color = c.accentSoft) {
                                        Text(
                                            text = "Queue ${queueIndex % defaulters.size + 1} / ${defaulters.size}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = c.accent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    TextButton(onClick = { queueIndex = (queueIndex + 1) % defaulters.size }) {
                                        Text(s.nextParent, fontWeight = FontWeight.Bold, color = c.accent)
                                        Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = c.accent)
                                    }
                                }
                                Text(
                                    text = "${current.studentName} • ${MoneyAndDates.formatPaise(current.totalDuePaise)}",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                                if (current.billingCycleLabel.isNotBlank()) {
                                    Text(
                                        text = "Cycle: ${current.billingCycleLabel}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(draftedMsg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                if (remindedRecently) {
                                    StatusPill(s.remindedRecentlyWarning, Icons.Rounded.WarningAmber, c.amber, c.amberBg)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            if (IntentHelpers.openWhatsAppDraft(context, current.primaryWhatsapp, draftedMsg)) {
                                                onLogOpened(current.studentId, TemplateType.REMINDER, MessageChannel.WHATSAPP, draftedMsg)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = c.green, contentColor = Color.White),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f).height(52.dp)
                                    ) {
                                        Icon(Icons.Rounded.Chat, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(s.whatsapp)
                                    }
                                    if (hasUpi) {
                                        OutlinedButton(
                                            onClick = { shareQr(current, draftedMsg) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).height(52.dp)
                                        ) {
                                            Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Send QR")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (IntentHelpers.openSmsDraft(context, current.primaryParentPhone, draftedMsg)) {
                                                onLogOpened(current.studentId, TemplateType.REMINDER, MessageChannel.SMS, draftedMsg)
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.height(52.dp)
                                    ) {
                                        Icon(Icons.Rounded.Sms, contentDescription = s.sms, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                item { Text(s.defaulters, style = MaterialTheme.typography.titleMedium) }

                itemsIndexed(defaulters, key = { _, row -> row.invoiceId }) { idx, row ->
                    val remindedRecently = row.lastRemindedAtMs != null && (nowMs - row.lastRemindedAtMs) < cooldownMs
                    val msg = TemplateFormatter.format(
                        template = templateBody,
                        parent = row.primaryParentName,
                        student = row.studentName,
                        month = MoneyAndDates.formatMonthLabel(row.month),
                        due = MoneyAndDates.formatPaise(row.totalDuePaise),
                        upi = driver?.upiId.orEmpty()
                    )
                    Surface(
                        onClick = { queueIndex = idx },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, c.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(row.studentName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = buildString {
                                            append("${row.primaryParentName} • ${row.primaryParentPhone}")
                                            if (row.billingCycleLabel.isNotBlank()) append(" • ${row.billingCycleLabel}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(MoneyAndDates.formatPaise(row.totalDuePaise), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = c.red)
                            }
                            if (remindedRecently) {
                                StatusPill(s.remindedRecentlyWarning, Icons.Rounded.WarningAmber, c.amber, c.amberBg)
                            }
                            if (!subscriptionEval.isReadOnly) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            if (IntentHelpers.openWhatsAppDraft(context, row.primaryWhatsapp, msg)) {
                                                onLogOpened(row.studentId, TemplateType.REMINDER, MessageChannel.WHATSAPP, msg)
                                            }
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text(s.whatsapp) }
                                    if (hasUpi) {
                                        OutlinedButton(
                                            onClick = { shareQr(row, msg) },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("QR")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (IntentHelpers.openSmsDraft(context, row.primaryParentPhone, msg)) {
                                                onLogOpened(row.studentId, TemplateType.REMINDER, MessageChannel.SMS, msg)
                                            }
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) { Text(s.sms) }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
