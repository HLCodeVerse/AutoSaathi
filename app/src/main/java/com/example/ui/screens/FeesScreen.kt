package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DriverEntity
import com.example.data.local.PaymentEntity
import com.example.domain.BillingCycleMode
import com.example.domain.IntentHelpers
import com.example.domain.InvoiceLedgerRow
import com.example.domain.InvoiceStatus
import com.example.domain.MoneyAndDates
import com.example.domain.PaymentMode
import com.example.domain.QrCardRenderer
import com.example.domain.ReceiptRenderer
import com.example.domain.SubscriptionEvaluation
import com.example.domain.TemplateFormatter
import com.example.domain.TemplateType
import com.example.domain.UpiQrGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.components.AnimatedAutoEmptyState
import com.example.ui.components.AnimatedLinearProgressBar
import com.example.ui.components.AnimatedMoneyText
import com.example.ui.components.AutoSaathiCard
import com.example.ui.components.BigPrimaryButton
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.GentlePullToRefreshBox
import com.example.ui.components.PercentPill
import com.example.ui.components.ReceiptTickMark
import com.example.ui.components.StatusPill
import com.example.ui.components.SubscriptionReadOnlyBanner
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings

private enum class FeesTab { OVERDUE, DUE, PAID }

private data class ReceiptConfirmation(
    val invoiceId: String,
    val studentName: String,
    val schoolName: String,
    val periodLabel: String,
    val amountPaise: Long,
    val mode: PaymentMode,
    val paidOn: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeesScreen(
    driver: DriverEntity?,
    selectedMonth: String,
    ledger: List<InvoiceLedgerRow>,
    allPayments: List<PaymentEntity>,
    subscriptionEval: SubscriptionEvaluation,
    onSelectMonth: (String) -> Unit,
    onGenerateInvoices: () -> Unit,
    onRecordPayment: (invoiceId: String, month: String, amountPaise: Long, mode: PaymentMode, paidOn: String, note: String) -> Unit,
    onDeletePayment: (PaymentEntity) -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSubscription: () -> Unit,
    allowQrShare: Boolean = true,
    customAppName: String = "",
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var payTarget by remember { mutableStateOf<InvoiceLedgerRow?>(null) }
    var qrTarget by remember { mutableStateOf<InvoiceLedgerRow?>(null) }
    var deleteTarget by remember { mutableStateOf<PaymentEntity?>(null) }
    var activeTab by remember { mutableStateOf(FeesTab.OVERDUE) }
    var receiptTarget by remember { mutableStateOf<ReceiptConfirmation?>(null) }

    val totalCollected = ledger.sumOf { it.paidThisMonthPaise }
    val totalDue = ledger.sumOf { it.totalDuePaise.coerceAtLeast(0L) }
    val totalBilled = (totalCollected + totalDue).coerceAtLeast(0L)
    val collectionFraction = if (totalBilled > 0L) (totalCollected.toFloat() / totalBilled.toFloat()).coerceIn(0f, 1f) else 0f
    val collectionPercent = (collectionFraction * 100f).toInt()
    val monthLabel = remember(selectedMonth, lang) { MoneyAndDates.formatMonthLabel(selectedMonth, lang) }

    val overdueRows = remember(ledger) { ledger.filter { it.totalDuePaise > 0L && it.isOverdue } }
    val dueRows = remember(ledger) { ledger.filter { it.totalDuePaise > 0L && !it.isOverdue } }
    val paidRows = remember(ledger) { ledger.filter { it.totalDuePaise <= 0L } }

    // Smart initial tab selection if overdue is empty
    val effectiveTab = remember(activeTab, overdueRows.size, dueRows.size, paidRows.size) {
        if (activeTab == FeesTab.OVERDUE && overdueRows.isEmpty() && dueRows.isNotEmpty()) FeesTab.DUE
        else activeTab
    }
    val filteredLedger = remember(effectiveTab, overdueRows, dueRows, paidRows) {
        when (effectiveTab) {
            FeesTab.OVERDUE -> overdueRows
            FeesTab.DUE -> dueRows
            FeesTab.PAID -> paidRows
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
                title = s.navFees,
                subtitle = "$monthLabel • ${ledger.size} accounts",
                countBadge = "$collectionPercent%",
                trailing = {
                    Surface(
                        onClick = onOpenReminders,
                        shape = RoundedCornerShape(999.dp),
                        color = c.accentSoft,
                        border = BorderStroke(1.dp, c.accentBorder),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Rounded.NotificationsActive,
                                contentDescription = s.reminders,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Remind",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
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
                        .widthIn(max = 680.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                item {
                    SubscriptionReadOnlyBanner(eval = subscriptionEval, onOpenSubscription = onOpenSubscription)
                }

            // Vibrant Ember Orange Summary Card (Month Stepper + Collected/Pending Split + Progress)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(c.emberBright, c.accent, c.emberDeep)
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                            // Inline Month Switcher
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(onClick = { onSelectMonth(MoneyAndDates.previousMonthIso(selectedMonth)) }) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.10f),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.ChevronLeft, contentDescription = s.backStep, tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "MONTHLY LEDGER",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White.copy(alpha = 0.55f)
                                    )
                                    Text(
                                        text = monthLabel,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White
                                    )
                                }
                                IconButton(onClick = { onSelectMonth(MoneyAndDates.nextMonthIso(selectedMonth)) }) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.10f),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.ChevronRight, contentDescription = s.nextStep, tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }

                            // Two-column Collected vs Pending Split
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = s.collected.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    AnimatedMoneyText(
                                        amountPaise = totalCollected,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = Color.White
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = s.pending.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                    AnimatedMoneyText(
                                        amountPaise = totalDue,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = Color.White
                                    )
                                }
                            }

                            if (totalBilled > 0L) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AnimatedLinearProgressBar(
                                        fraction = collectionFraction,
                                        fillColor = Color.White,
                                        trackColor = Color.White.copy(alpha = 0.28f),
                                        height = 8.dp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.White.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "$collectionPercent%",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                }
                            }
                        }
                    }
                }
            }

            // Generate Invoices + Reminders Actions
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    BigPrimaryButton(
                        text = s.generateInvoices,
                        icon = Icons.Rounded.ReceiptLong,
                        enabled = !subscriptionEval.isReadOnly,
                        onClick = onGenerateInvoices,
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("generate_invoices_button")
                    )
                    AutoSaathiCard(
                        onClick = onOpenReminders,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(20.dp), tint = c.green)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = s.reminders,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Segmented Tabs: Overdue / Due / Paid
            if (ledger.isNotEmpty()) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val tabs = listOf(
                            Triple(FeesTab.OVERDUE, "Overdue (${overdueRows.size})", c.red),
                            Triple(FeesTab.DUE, "Due (${dueRows.size})", c.amber),
                            Triple(FeesTab.PAID, "Paid (${paidRows.size})", c.green)
                        )
                        tabs.forEach { (tab, label, tint) ->
                            val selected = effectiveTab == tab
                            Surface(
                                onClick = { activeTab = tab },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) tint.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (selected) tint else c.cardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("fees_tab_${tab.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) tint else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filteredLedger.isEmpty()) {
                item {
                    AnimatedAutoEmptyState(
                        title = s.noInvoicesTitle,
                        subtitle = s.noInvoicesSubtitle,
                        actionLabel = if (!subscriptionEval.isReadOnly && ledger.isEmpty()) s.generateInvoices else null,
                        onAction = if (!subscriptionEval.isReadOnly && ledger.isEmpty()) onGenerateInvoices else null
                    )
                }
            } else {
                itemsIndexed(filteredLedger, key = { _, r -> r.invoiceId }) { idx, row ->
                    val invoicePayments = allPayments.filter { it.invoiceId == row.invoiceId }
                    val (pillLabel, pillIcon, pillColor, pillBg) = when {
                        row.totalDuePaise > 0L && row.isOverdue -> FeePillMeta("Overdue", Icons.Rounded.ErrorOutline, c.red, c.redBg)
                        row.status == InvoiceStatus.PAID -> FeePillMeta(s.paid, Icons.Rounded.CheckCircle, c.green, c.greenBg)
                        row.status == InvoiceStatus.ADVANCE -> FeePillMeta(s.advance, Icons.Rounded.Stars, c.blue, c.blueBg)
                        row.status == InvoiceStatus.PARTIAL -> FeePillMeta(s.partial, Icons.Rounded.Schedule, c.amber, c.amberBg)
                        else -> FeePillMeta("Due", Icons.Rounded.Schedule, c.amber, c.amberBg)
                    }

                    AutoSaathiCard(cornerRadius = 12.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Top row: Name + Period | Right-aligned amount + Status pill
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = row.studentName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val periodLine = buildString {
                                        val modeTag = if (row.billingMode == BillingCycleMode.REGISTRATION_DATE) "Join Date" else "Monthly"
                                        append(modeTag)
                                        if (row.billingCycleLabel.isNotBlank()) append(" • ").append(row.billingCycleLabel)
                                    }
                                    Text(
                                        text = periodLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!row.dueDate.isNullOrBlank() && row.totalDuePaise > 0L) {
                                        Text(
                                            text = "Due ${MoneyAndDates.formatDateLabel(row.dueDate, lang)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (row.isOverdue) c.red else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = MoneyAndDates.formatPaise(if (row.totalDuePaise > 0L) row.totalDuePaise else row.paidThisMonthPaise),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (row.isOverdue && row.totalDuePaise > 0L) c.red else if (row.totalDuePaise > 0L) MaterialTheme.colorScheme.onSurface else c.green,
                                        textAlign = TextAlign.End
                                    )
                                    StatusPill(
                                        label = pillLabel,
                                        icon = pillIcon,
                                        color = pillColor,
                                        bgColor = pillBg
                                    )
                                }
                            }

                                // Collect + WhatsApp + QR buttons
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (!subscriptionEval.isReadOnly) {
                                        BigPrimaryButton(
                                            text = s.collect,
                                            icon = Icons.Rounded.Payments,
                                            containerColor = c.accent,
                                            contentColor = c.onAccent,
                                            onClick = { payTarget = row },
                                            modifier = Modifier.weight(1.25f)
                                        )
                                    }
                                    if (row.totalDuePaise > 0L) {
                                        val waPhone = row.primaryWhatsapp.ifBlank { row.primaryParentPhone }
                                        Surface(
                                            onClick = {
                                                val msg = TemplateFormatter.format(
                                                    TemplateFormatter.defaultTemplate(TemplateType.REMINDER, lang),
                                                    parent = row.primaryParentName.ifBlank { row.studentName },
                                                    student = row.studentName,
                                                    month = monthLabel,
                                                    due = MoneyAndDates.formatPaise(row.totalDuePaise),
                                                    upi = driver?.upiId.orEmpty()
                                                )
                                                if (waPhone.isNotBlank()) {
                                                    IntentHelpers.openWhatsAppDraft(context, waPhone, msg)
                                                } else {
                                                    onOpenReminders()
                                                }
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            color = c.greenBg,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(56.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(horizontal = 8.dp)
                                            ) {
                                                Icon(Icons.Rounded.NotificationsActive, null, tint = c.green, modifier = Modifier.size(20.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = s.whatsapp,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = c.green,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (!driver?.upiId.isNullOrBlank() && row.totalDuePaise > 0L) {
                                        Surface(
                                            onClick = { qrTarget = row },
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.size(56.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Rounded.QrCode2, contentDescription = s.showQr, tint = MaterialTheme.colorScheme.onSurface)
                                            }
                                        }
                                    }
                                }

                                // Receipts list (preserves share & delete)
                                if (invoicePayments.isNotEmpty()) {
                                    invoicePayments.forEach { pay ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${MoneyAndDates.formatPaise(pay.amountPaise)} • ${if (pay.mode.equals("UPI", true)) s.upi else s.cash}",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                                Text(
                                                    text = MoneyAndDates.formatDateLabel(pay.paidOn, lang),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    val uri = ReceiptRenderer.renderReceiptPngUri(
                                                        context = context,
                                                        receiptNo = pay.receiptNo,
                                                        driverName = driver?.name.orEmpty(),
                                                        vehicleNo = driver?.vehicleNo.orEmpty(),
                                                        studentName = row.studentName,
                                                        schoolName = row.schoolName,
                                                        monthLabel = monthLabel,
                                                        amountPaise = pay.amountPaise,
                                                        mode = pay.mode,
                                                        paidOn = pay.paidOn,
                                                        upiId = driver?.upiId.orEmpty(),
                                                        note = pay.note,
                                                        customBrandName = customAppName
                                                    )
                                                    if (uri != null) {
                                                        IntentHelpers.shareFile(context, uri, "image/png", s.shareReceipt)
                                                    }
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Share, contentDescription = s.shareReceipt, tint = c.green)
                                            }
                                            if (!subscriptionEval.isReadOnly) {
                                                IconButton(
                                                    onClick = { deleteTarget = pay },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = s.delete, tint = c.red)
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
            }
        }

        // Receipt confirmation opens as a sleek modal sheet after recording payment
    }

    // Payment Bottom Sheet with preset amounts, large numeric keypad, Cash / UPI
    payTarget?.let { target ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val defaultRupees = MoneyAndDates.paiseToPlainRupees(target.totalDuePaise.coerceAtLeast(target.netAmountPaise))
        var amtText by remember(target) { mutableStateOf(defaultRupees) }
        var mode by remember { mutableStateOf(PaymentMode.CASH) }

        ModalBottomSheet(
            onDismissRequest = { payTarget = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = target.studentName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${s.totalDue}: ${MoneyAndDates.formatPaise(target.totalDuePaise.coerceAtLeast(0L))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "₹${amtText.ifBlank { "0" }}",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Preset Amount Chips
                val duePaise = target.totalDuePaise.coerceAtLeast(target.netAmountPaise)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        PresetAmountChip(label = s.fullDue) {
                            amtText = MoneyAndDates.paiseToPlainRupees(duePaise)
                        }
                    }
                    if (duePaise >= 200L) {
                        item {
                            PresetAmountChip(label = s.halfDue) {
                                amtText = MoneyAndDates.paiseToPlainRupees(duePaise / 2)
                            }
                        }
                    }
                    item { PresetAmountChip(label = "₹500") { amtText = "500" } }
                    item { PresetAmountChip(label = "₹1,000") { amtText = "1000" } }
                }

                // Cash / UPI Selector
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    PaymentModePill(
                        label = s.cash,
                        icon = Icons.Rounded.Payments,
                        selected = mode == PaymentMode.CASH,
                        onClick = { mode = PaymentMode.CASH },
                        modifier = Modifier.weight(1f)
                    )
                    PaymentModePill(
                        label = s.upi,
                        icon = Icons.Rounded.AccountBalanceWallet,
                        selected = mode == PaymentMode.UPI,
                        onClick = { mode = PaymentMode.UPI },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Large Numeric Keypad (56dp+ keys)
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "⌫")
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { r ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            r.forEach { key ->
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        when (key) {
                                            "C" -> amtText = ""
                                            "⌫" -> amtText = amtText.dropLast(1)
                                            else -> {
                                                if (amtText.length < 7) {
                                                    amtText = if (amtText == "0") key else amtText + key
                                                }
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (key == "⌫") {
                                            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = s.delete)
                                        } else {
                                            Text(
                                                text = if (key == "C") s.clearKey else key,
                                                style = if (key == "C") {
                                                    MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                                } else {
                                                    MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                                },
                                                color = if (key == "C") c.red else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Confirm Payment Button
                val parsedPaise = MoneyAndDates.rupeesInputToPaise(amtText) ?: 0L
                BigPrimaryButton(
                    text = s.recordPayment,
                    icon = Icons.Rounded.CheckCircle,
                    enabled = parsedPaise > 0L,
                    containerColor = c.green,
                    contentColor = Color.White,
                    onClick = {
                        val today = MoneyAndDates.todayIso()
                        onRecordPayment(target.invoiceId, target.month, parsedPaise, mode, today, "")
                        payTarget = null
                        receiptTarget = ReceiptConfirmation(
                            invoiceId = target.invoiceId,
                            studentName = target.studentName,
                            schoolName = target.schoolName,
                            periodLabel = target.billingCycleLabel.ifBlank { monthLabel },
                            amountPaise = parsedPaise,
                            mode = mode,
                            paidOn = today
                        )
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                )
            }
        }
    }

    // Receipt Confirmation Bottom Sheet with 500ms animated tick & Share on WhatsApp CTA
    receiptTarget?.let { receipt ->
        val matchedPayment = remember(allPayments, receipt) {
            allPayments.firstOrNull {
                it.invoiceId == receipt.invoiceId &&
                    it.amountPaise == receipt.amountPaise &&
                    it.paidOn == receipt.paidOn
            }
        }
        val receiptSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { receiptTarget = null },
            sheetState = receiptSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ReceiptTickMark(
                    tint = c.green,
                    bgColor = c.greenBg,
                    size = 76.dp
                )
                Text(
                    text = s.paymentSuccess,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = MoneyAndDates.formatPaise(receipt.amountPaise),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = c.green
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReceiptSummaryRow(label = "Student", value = receipt.studentName)
                        HorizontalDivider(color = c.cardBorder)
                        ReceiptSummaryRow(label = "Period", value = receipt.periodLabel)
                        HorizontalDivider(color = c.cardBorder)
                        ReceiptSummaryRow(label = "Mode", value = receipt.mode.code)
                        if (matchedPayment != null) {
                            HorizontalDivider(color = c.cardBorder)
                            ReceiptSummaryRow(label = "Receipt No.", value = matchedPayment.receiptNo)
                        }
                        HorizontalDivider(color = c.cardBorder)
                        ReceiptSummaryRow(label = "Date", value = receipt.paidOn)
                    }
                }

                BigPrimaryButton(
                    text = "Share on WhatsApp",
                    icon = Icons.Rounded.Share,
                    containerColor = c.accent,
                    contentColor = c.onAccent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("receipt_share_whatsapp_button"),
                    onClick = {
                        val rNo = matchedPayment?.receiptNo ?: "RC-${receipt.paidOn.replace("-", "")}"
                        val uri = ReceiptRenderer.renderReceiptPngUri(
                            context = context,
                            receiptNo = rNo,
                            driverName = driver?.name.orEmpty(),
                            vehicleNo = driver?.vehicleNo.orEmpty(),
                            studentName = receipt.studentName,
                            schoolName = receipt.schoolName,
                            monthLabel = receipt.periodLabel,
                            amountPaise = receipt.amountPaise,
                            mode = receipt.mode.code,
                            paidOn = receipt.paidOn,
                            upiId = driver?.upiId.orEmpty(),
                            customBrandName = customAppName
                        )
                        if (uri != null) {
                            IntentHelpers.shareFile(context, uri, "image/png", s.shareReceipt)
                        }
                    }
                )
                TextButton(
                    onClick = { receiptTarget = null },
                    modifier = Modifier.testTag("receipt_done_button")
                ) {
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // UPI QR Dialog (Offline ZXing generation)
    qrTarget?.let { target ->
        val upiId = driver?.upiId.orEmpty()
        val upiUri = remember(upiId, target) {
            UpiQrGenerator.buildUpiUri(upiId, driver?.name.orEmpty(), target.totalDuePaise, "AutoSaathi ${target.studentName}")
        }
        val qrBitmap = remember(upiUri) { UpiQrGenerator.generateQrBitmap(upiUri, 560) }
        AlertDialog(
            onDismissRequest = { qrTarget = null },
            title = { Text("${s.showQr} • ${target.studentName}") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (qrBitmap != null) {
                        Image(bitmap = qrBitmap.asImageBitmap(), contentDescription = s.showQr, modifier = Modifier.size(220.dp))
                    }
                    Text(MoneyAndDates.formatPaise(target.totalDuePaise), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                    if (target.billingCycleLabel.isNotBlank()) {
                        Text(
                            text = "Cycle: ${target.billingCycleLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(upiId, style = MaterialTheme.typography.labelLarge)
                    BigPrimaryButton(
                        text = if (allowQrShare) "Send QR on WhatsApp" else "Upgrade to Send QR",
                        icon = Icons.Rounded.Share,
                        containerColor = if (allowQrShare) c.green else c.accent,
                        contentColor = if (allowQrShare) Color.White else c.onAccent,
                        onClick = {
                            if (!allowQrShare) {
                                qrTarget = null
                                onOpenSubscription()
                                return@BigPrimaryButton
                            }
                            val accentInt = c.accent.toArgb()
                            val onAccentInt = c.onAccent.toArgb()
                            val waPhone = target.primaryWhatsapp.ifBlank { target.primaryParentPhone }
                            val msg = TemplateFormatter.format(
                                TemplateFormatter.defaultTemplate(TemplateType.REMINDER, lang),
                                parent = target.primaryParentName.ifBlank { target.studentName },
                                student = target.studentName,
                                month = target.billingCycleLabel.ifBlank { monthLabel },
                                due = MoneyAndDates.formatPaise(target.totalDuePaise),
                                upi = upiId
                            )
                            scope.launch {
                                val file = withContext(Dispatchers.IO) {
                                    QrCardRenderer.renderPaymentCardPng(
                                        context = context,
                                        driverName = driver?.name.orEmpty(),
                                        studentName = target.studentName,
                                        billingCycleLabel = target.billingCycleLabel.ifBlank { monthLabel },
                                        upiId = upiId,
                                        amountPaise = target.totalDuePaise,
                                        accentColorInt = accentInt,
                                        onAccentColorInt = onAccentInt,
                                        customBrandName = customAppName
                                    )
                                }
                                if (file != null) {
                                    IntentHelpers.shareQrImageToWhatsApp(context, waPhone, msg, file)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("send_qr_whatsapp_button")
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    qrTarget = null
                    payTarget = target
                }) { Text(s.collect, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { qrTarget = null }) { Text(s.cancel) } }
        )
    }

    // Delete Payment Confirmation
    deleteTarget?.let { p ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(s.delete) },
            text = { Text("${s.confirmDelete} (${p.receiptNo} • ${MoneyAndDates.formatPaise(p.amountPaise)})") },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePayment(p)
                    deleteTarget = null
                }) { Text(s.delete, color = c.red, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text(s.cancel) } }
        )
    }
}

private data class FeePillMeta(val label: String, val icon: ImageVector, val fg: Color, val bg: Color)

@Composable
private fun ReceiptSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

@Composable
private fun FeeFilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val reduced = LocalReducedMotion.current
    val c = LocalSchoolAutoColors.current
    val bg by animateColorAsState(
        targetValue = if (selected) c.accent else MaterialTheme.colorScheme.surface,
        animationSpec = tween(if (reduced) 0 else 180),
        label = "feeFilterBg"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = Modifier.height(48.dp)
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (selected) c.onAccent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PresetAmountChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.height(48.dp)
    ) {
        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PaymentModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) c.accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = modifier.height(52.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.clickable { onClick() }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) c.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) c.onAccent else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
