package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.AttendanceEntity
import com.example.data.local.FeeInvoiceEntity
import com.example.data.local.GuardianEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PickupLocationOption
import com.example.data.local.SchoolEntity
import com.example.domain.AttendanceStatus
import com.example.domain.BillingCycleMode
import com.example.domain.IntentHelpers
import com.example.domain.InvoiceEngine
import com.example.domain.MoneyAndDates
import com.example.domain.QrCardRenderer
import com.example.domain.SubscriptionEvaluation
import com.example.domain.TemplateFormatter
import com.example.domain.TemplateType
import com.example.domain.TripType
import com.example.ui.MainViewModel
import com.example.ui.components.AutoSaathiCard
import com.example.ui.components.BigPrimaryButton
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.YearMonth
import java.util.Locale

private enum class StudentProfileTab { FEES, ATTENDANCE, DETAILS }

@Composable
fun StudentDetailScreen(
    studentId: String,
    viewModel: MainViewModel,
    schools: List<SchoolEntity>,
    allPayments: List<PaymentEntity>,
    subscriptionEval: SubscriptionEvaluation,
    onBack: () -> Unit,
    onOpenFees: () -> Unit = {},
    allowQrShare: Boolean = true
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val prefsState by viewModel.prefs.collectAsStateWithLifecycle()
    val driver by viewModel.driver.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val student = students.firstOrNull { it.id == studentId } ?: return
    val guardians by viewModel.observeStudentGuardians(studentId).collectAsStateWithLifecycle(emptyList())
    val primaryGuardian = guardians.firstOrNull { it.isPrimary } ?: guardians.firstOrNull()
    val allAttendance by viewModel.observeAllStudentAttendance(studentId).collectAsStateWithLifecycle(emptyList())
    val invoices by viewModel.observeStudentInvoices(studentId).collectAsStateWithLifecycle(emptyList())

    val currentMonthIso = remember { MoneyAndDates.currentMonthIso() }
    val todayIso = remember { MoneyAndDates.todayIso() }
    var calendarMonthIso by remember { mutableStateOf(currentMonthIso) }

    var showEdit by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(StudentProfileTab.FEES) }

    val school = remember(schools, student.schoolId) { schools.firstOrNull { it.id == student.schoolId } }
    val studentCoord = prefsState.stopCoords["student:${student.id}"]
    val schoolCoord = student.schoolId?.let { prefsState.stopCoords["school:$it"] }
    val effectiveBillingMode = prefsState.effectiveBillingModeFor(student.id)

    // Compute comprehensive fee totals
    val invoiceIds = remember(invoices) { invoices.map { it.id }.toSet() }
    val studentPayments = remember(allPayments, invoiceIds) {
        allPayments.filter { it.invoiceId in invoiceIds }
            .sortedWith(compareByDescending<PaymentEntity> { it.paidOn }.thenByDescending { it.createdAt })
    }
    val paymentsByInvoice = remember(studentPayments) { studentPayments.groupBy { it.invoiceId } }
    val totalBilledPaise = remember(invoices) { invoices.sumOf { (it.amountPaise - it.discountPaise).coerceAtLeast(0L) } }
    val totalPaidLifetimePaise = remember(studentPayments) { studentPayments.sumOf { it.amountPaise } }
    val currentInvoice = remember(invoices, currentMonthIso) { invoices.firstOrNull { it.month == currentMonthIso } }
    val currentCycle = remember(currentMonthIso, student.joinDate, effectiveBillingMode, student.dueDay) {
        InvoiceEngine.computeBillingCycle(currentMonthIso, student.joinDate, effectiveBillingMode, student.dueDay)
    }
    val priorDuePaise = remember(invoices, studentPayments, currentMonthIso) {
        val priorInv = invoices.filter { it.month < currentMonthIso }
        val priorNet = priorInv.map { (it.amountPaise - it.discountPaise).coerceAtLeast(0L) }
        val priorInvIds = priorInv.map { it.id }.toSet()
        val priorPaid = studentPayments.filter { it.invoiceId in priorInvIds }.sumOf { it.amountPaise }
        InvoiceEngine.computeCarryForwardPaise(priorNet, priorPaid)
    }
    val currentMonthPaidPaise = remember(currentInvoice, paymentsByInvoice) {
        currentInvoice?.let { paymentsByInvoice[it.id].orEmpty().sumOf { p -> p.amountPaise } } ?: 0L
    }
    val currentMonthNetPaise = currentInvoice?.let { (it.amountPaise - it.discountPaise).coerceAtLeast(0L) } ?: 0L
    val totalPendingDuePaise = (totalBilledPaise - totalPaidLifetimePaise).coerceAtLeast(0L)

    // Attendance summary
    val presentCount = remember(allAttendance) { allAttendance.count { it.status == AttendanceStatus.PRESENT.code } }
    val absentCount = remember(allAttendance) { allAttendance.count { it.status == AttendanceStatus.ABSENT.code } }
    val leaveCount = remember(allAttendance) { allAttendance.count { it.status == AttendanceStatus.LEAVE.code } }
    val totalMarked = allAttendance.size
    val attendancePercent = if (totalMarked > 0) ((presentCount * 100f) / totalMarked).toInt() else 0

    val todayMorning = remember(allAttendance, todayIso) {
        allAttendance.firstOrNull { it.date == todayIso && it.trip.equals(TripType.MORNING.code, true) }
    }
    val todayReturn = remember(allAttendance, todayIso) {
        allAttendance.firstOrNull { it.date == todayIso && it.trip.equals(TripType.RETURN.code, true) }
    }
    val monthAttendance = remember(allAttendance, calendarMonthIso) {
        allAttendance.filter { it.date.startsWith(calendarMonthIso) }
    }
    val recentAttendance = remember(allAttendance) { allAttendance.take(10) }

    val sendReminderAction: (GuardianEntity) -> Unit = { g ->
        val phone = g.whatsappNumber.ifBlank { g.phone }
        val dueAmt = if (totalPendingDuePaise > 0L) totalPendingDuePaise else student.monthlyFeePaise
        val msg = TemplateFormatter.format(
            template = TemplateFormatter.defaultTemplate(TemplateType.REMINDER, lang),
            parent = g.name,
            student = student.name,
            month = currentCycle.label.ifBlank { MoneyAndDates.formatMonthLabel(currentMonthIso, lang) },
            due = MoneyAndDates.formatPaise(dueAmt),
            upi = driver?.upiId.orEmpty()
        )
        IntentHelpers.openWhatsAppDraft(context, phone, msg)
    }

    val sendQrAction: () -> Unit = {
        val target = primaryGuardian
        val phone = target?.whatsappNumber?.ifBlank { target.phone }.orEmpty()
        val dueAmt = if (totalPendingDuePaise > 0L) totalPendingDuePaise else student.monthlyFeePaise
        val cycleLabel = currentCycle.label.ifBlank { MoneyAndDates.formatMonthLabel(currentMonthIso, lang) }
        val msg = TemplateFormatter.format(
            template = TemplateFormatter.defaultTemplate(TemplateType.REMINDER, lang),
            parent = target?.name.orEmpty(),
            student = student.name,
            month = cycleLabel,
            due = MoneyAndDates.formatPaise(dueAmt),
            upi = driver?.upiId.orEmpty()
        )
        val accentInt = c.accent.toArgb()
        val onAccentInt = c.onAccent.toArgb()
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                QrCardRenderer.renderPaymentCardPng(
                    context = context,
                    driverName = driver?.name.orEmpty(),
                    studentName = student.name,
                    billingCycleLabel = cycleLabel,
                    upiId = driver?.upiId.orEmpty(),
                    amountPaise = dueAmt,
                    accentColorInt = accentInt,
                    onAccentColorInt = onAccentInt,
                    customBrandName = prefsState.customAppName
                )
            }
            if (file != null) {
                IntentHelpers.shareQrImageToWhatsApp(context, phone, msg, file)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        EditorialTopBar(
            title = student.name,
            subtitle = listOfNotNull(
                student.studentClass.takeIf { it.isNotBlank() },
                school?.name?.takeIf { it.isNotBlank() }
            ).joinToString(" • ").ifBlank { "Student profile & records" },
            onBack = onBack,
            trailing = {
                if (!subscriptionEval.isReadOnly) {
                    IconButton(
                        onClick = { showEdit = true },
                        modifier = Modifier.testTag("student_detail_edit")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = s.edit,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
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
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = if (!subscriptionEval.isReadOnly && totalPendingDuePaise > 0L) 96.dp else 36.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

            // 1. Hero Profile Card
            item {
                AutoSaathiCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(c.accentSoft)
                                    .padding(2.5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(c.accent)
                                        .padding(2.dp)
                                ) {
                                    if (!student.photoPath.isNullOrBlank() && File(student.photoPath).exists()) {
                                        AsyncImage(
                                            model = File(student.photoPath),
                                            contentDescription = student.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                                .background(c.obsidian),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = student.name.trim().take(1).uppercase().ifBlank { "S" },
                                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = student.name,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOfNotNull(
                                        student.studentClass.takeIf { it.isNotBlank() }?.let { "${s.classLabel} $it" },
                                        school?.name?.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ").ifBlank { "School not assigned" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MiniBadge(
                                        label = if (student.active) s.active else s.inactive,
                                        textColor = if (student.active) c.green else c.red,
                                        bgColor = if (student.active) c.greenBg else c.redBg
                                    )
                                    MiniBadge(
                                        label = "Stop #${student.routeOrder}",
                                        textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        bgColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                    if (studentCoord != null) {
                                        MiniBadge(
                                            label = "GPS Pinned",
                                            textColor = c.blue,
                                            bgColor = c.blueBg
                                        )
                                    }
                                }
                            }
                        }

                        // Quick contact & action strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DetailQuickButton(
                                label = "Call",
                                icon = Icons.Rounded.Call,
                                color = c.green,
                                bgColor = c.greenBg,
                                enabled = !primaryGuardian?.phone.isNullOrBlank(),
                                onClick = { primaryGuardian?.phone?.let { IntentHelpers.openDialer(context, it) } },
                                modifier = Modifier.weight(1f)
                            )
                            DetailQuickButton(
                                label = "WhatsApp",
                                icon = Icons.AutoMirrored.Rounded.Chat,
                                color = c.green,
                                bgColor = c.greenBg,
                                enabled = primaryGuardian != null && primaryGuardian.whatsappNumber.ifBlank { primaryGuardian.phone }.isNotBlank(),
                                onClick = { primaryGuardian?.let(sendReminderAction) },
                                modifier = Modifier.weight(1f)
                            )
                            DetailQuickButton(
                                label = "QR Pay",
                                icon = Icons.Rounded.QrCode2,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                bgColor = MaterialTheme.colorScheme.primaryContainer,
                                enabled = allowQrShare && !driver?.upiId.isNullOrBlank(),
                                onClick = sendQrAction,
                                modifier = Modifier.weight(1f)
                            )
                            DetailQuickButton(
                                label = "Navigate",
                                icon = Icons.Rounded.Navigation,
                                color = c.blue,
                                bgColor = c.blueBg,
                                enabled = studentCoord != null || schoolCoord != null,
                                onClick = {
                                    val coord = studentCoord ?: schoolCoord ?: return@DetailQuickButton
                                    val label = if (studentCoord != null) student.name else school?.name.orEmpty()
                                    IntentHelpers.openGoogleMapsNavigation(context, coord.lat, coord.lng, label)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Tab Switcher: Fees / Attendance / Details
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabs = listOf(
                        StudentProfileTab.FEES to "Fees",
                        StudentProfileTab.ATTENDANCE to "Attendance",
                        StudentProfileTab.DETAILS to "Details"
                    )
                    tabs.forEach { (tab, label) ->
                        val selected = activeTab == tab
                        Surface(
                            onClick = { activeTab = tab },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) c.accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (selected) c.accent else c.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("student_tab_${tab.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) c.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 2. Today's Quick Attendance Toggle (Attendance tab)
            if (activeTab == StudentProfileTab.ATTENDANCE && !subscriptionEval.isReadOnly && student.active) {
                item {
                    AutoSaathiCard(cornerRadius = 12.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Today's Attendance • $todayIso",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            QuickTripAttendanceRow(
                                label = s.morningTrip,
                                icon = Icons.Rounded.WbSunny,
                                currentStatus = todayMorning?.status,
                                onSelect = { st -> viewModel.markStudentAttendanceForTrip(student, todayIso, TripType.MORNING, st) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            QuickTripAttendanceRow(
                                label = s.returnTrip,
                                icon = Icons.Rounded.WbTwilight,
                                currentStatus = todayReturn?.status,
                                onSelect = { st -> viewModel.markStudentAttendanceForTrip(student, todayIso, TripType.RETURN, st) }
                            )
                        }
                    }
                }
            }

            // 3. Fee & Billing Overview (Fees tab)
            if (activeTab == StudentProfileTab.FEES) {
                item {
                    AutoSaathiCard(cornerRadius = 12.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Payments, contentDescription = null, tint = c.accent)
                                Text(
                                    text = "Fee & Billing Details",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            TextButton(onClick = onOpenFees) {
                                Text("Open Fees")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryStatTile(
                                label = "Pending Due",
                                value = MoneyAndDates.formatPaise(totalPendingDuePaise),
                                textColor = if (totalPendingDuePaise > 0L) c.red else c.green,
                                bgColor = if (totalPendingDuePaise > 0L) c.redBg else c.greenBg,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatTile(
                                label = "Monthly Fee",
                                value = MoneyAndDates.formatPaise(student.monthlyFeePaise),
                                textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                bgColor = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatTile(
                                label = "Total Paid",
                                value = MoneyAndDates.formatPaise(totalPaidLifetimePaise),
                                textColor = c.green,
                                bgColor = c.greenBg,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        DetailInfoRow("Billing Cycle", if (effectiveBillingMode == BillingCycleMode.REGISTRATION_DATE) "From Registration Date" else "Calendar Month (1st–End)")
                        DetailInfoRow("Current Cycle", currentCycle.label.ifBlank { MoneyAndDates.formatMonthLabel(currentMonthIso, lang) })
                        DetailInfoRow("Due Day", "Day ${currentCycle.dueDay} of cycle")
                        if (priorDuePaise > 0L) {
                            DetailInfoRow("Carry-Forward", MoneyAndDates.formatPaise(priorDuePaise), valueColor = c.red)
                        }
                        if (currentInvoice != null) {
                            DetailInfoRow(
                                "This Month Status",
                                "${MoneyAndDates.formatPaise(currentMonthPaidPaise)} / ${MoneyAndDates.formatPaise(currentMonthNetPaise)}"
                            )
                        }
                    }
                }
            }

            }

            // 4. Route, Home Location & School Info (Details tab)
            if (activeTab == StudentProfileTab.DETAILS) {
                item {
                    AutoSaathiCard(cornerRadius = 12.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Route, contentDescription = null, tint = c.blue)
                            Text(
                                text = "Route & Locations",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        DetailInfoRow("Pickup Point", student.pickupPoint.ifBlank { "Not set" })
                        DetailInfoRow("Drop Point", student.dropPoint.ifBlank { "Not set" })
                        DetailInfoRow("Route Sequence", "Stop #${student.routeOrder}")
                        DetailInfoRow(
                            "Home GPS",
                            studentCoord?.let {
                                String.format(Locale.US, "%.5f, %.5f", it.lat, it.lng)
                            } ?: "Not pinned"
                        )
                        if (studentCoord != null) {
                            OutlinedButton(
                                onClick = {
                                    IntentHelpers.openGoogleMapsNavigation(context, studentCoord.lat, studentCoord.lng, "${student.name} Home")
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = c.blue, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Navigate to Student Home")
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = school?.name ?: "No School Assigned",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        if (!school?.address.isNullOrBlank()) {
                            DetailInfoRow("School Address", school?.address.orEmpty())
                        }
                        if (schoolCoord != null) {
                            OutlinedButton(
                                onClick = {
                                    IntentHelpers.openGoogleMapsNavigation(context, schoolCoord.lat, schoolCoord.lng, school?.name.orEmpty())
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Navigate to School")
                            }
                        }
                    }
                }
            }

            // 5. Enrollment & Notes
            item {
                AutoSaathiCard(cornerRadius = 12.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Notes, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Enrollment & Notes",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        DetailInfoRow("Registration Date", student.joinDate.ifBlank { "Not set" })
                        if (!student.leaveDate.isNullOrBlank()) {
                            DetailInfoRow("Leave Date", student.leaveDate)
                        }
                        DetailInfoRow("Status", if (student.active) "Active on Route" else "Inactive / Archived")
                        DetailInfoRow("Class", student.studentClass.ifBlank { "Not specified" })
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = student.notes.ifBlank { "No notes added for this student." },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (student.notes.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // 6. All Guardians
            item {
                AutoSaathiCard(cornerRadius = 12.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = c.green)
                            Text(
                                text = "Parents / Guardians (${guardians.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        if (guardians.isEmpty()) {
                            Text(
                                text = "No guardian contact added yet. Tap Edit to add parent details.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            guardians.forEachIndexed { idx, g ->
                                if (idx > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                }
                                GuardianContactCard(
                                    guardian = g,
                                    onCall = { IntentHelpers.openDialer(context, g.phone) },
                                    onWhatsApp = { sendReminderAction(g) },
                                    onSms = {
                                        val msg = "Hello ${g.name}, update regarding ${student.name}."
                                        IntentHelpers.openSmsDraft(context, g.phone, msg)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            }

            // 7. Attendance Summary & Interactive Calendar (Attendance tab)
            if (activeTab == StudentProfileTab.ATTENDANCE) {
                item {
                    AutoSaathiCard(cornerRadius = 12.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = c.accent)
                            Text(
                                text = "Attendance Overview",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryStatTile("Present", "$presentCount", c.green, c.greenBg, Modifier.weight(1f))
                            SummaryStatTile("Absent", "$absentCount", c.red, c.redBg, Modifier.weight(1f))
                            SummaryStatTile("Leave", "$leaveCount", c.amber, c.amberBg, Modifier.weight(1f))
                            SummaryStatTile("Rate", "$attendancePercent%", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
                        }

                        LinearProgressIndicator(
                            progress = { if (totalMarked > 0) presentCount.toFloat() / totalMarked.toFloat() else 0f },
                            color = c.green,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )

                        // Interactive Month Picker
                        val ym = remember(calendarMonthIso) {
                            runCatching { YearMonth.parse(calendarMonthIso) }.getOrDefault(YearMonth.now())
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { calendarMonthIso = ym.minusMonths(1).toString() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                            }
                            Text(
                                text = MoneyAndDates.formatMonthLabel(calendarMonthIso, lang),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            IconButton(
                                onClick = { calendarMonthIso = ym.plusMonths(1).toString() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                            }
                        }

                        val statusByDay = monthAttendance.groupBy { it.date }
                            .mapValues { (_, list) ->
                                when {
                                    list.any { it.status == AttendanceStatus.PRESENT.code } -> AttendanceStatus.PRESENT
                                    list.any { it.status == AttendanceStatus.ABSENT.code } -> AttendanceStatus.ABSENT
                                    list.any { it.status == AttendanceStatus.LEAVE.code } -> AttendanceStatus.LEAVE
                                    else -> null
                                }
                            }
                        val days = (1..ym.lengthOfMonth()).toList()
                        days.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                week.forEach { d ->
                                    val iso = ym.atDay(d).toString()
                                    val st = statusByDay[iso]
                                    val bg = when (st) {
                                        AttendanceStatus.PRESENT -> c.greenBg
                                        AttendanceStatus.ABSENT -> c.redBg
                                        AttendanceStatus.LEAVE -> c.amberBg
                                        null -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                    val fg = when (st) {
                                        AttendanceStatus.PRESENT -> c.green
                                        AttendanceStatus.ABSENT -> c.red
                                        AttendanceStatus.LEAVE -> c.amber
                                        null -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$d",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = fg
                                        )
                                    }
                                }
                                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }

                        if (recentAttendance.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Text(
                                text = "Recent Trip Log",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            recentAttendance.forEach { rec: AttendanceEntity ->
                                val stColor = when (rec.status) {
                                    AttendanceStatus.PRESENT.code -> c.green
                                    AttendanceStatus.ABSENT.code -> c.red
                                    else -> c.amber
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${rec.date} • ${rec.trip.replaceFirstChar { it.uppercase() }}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = rec.status.replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = stColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            }

            // 8. Monthly Invoices (Fees tab)
            if (activeTab == StudentProfileTab.FEES) {
                item {
                    Text(
                    text = "Invoices (${invoices.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            if (invoices.isEmpty()) {
                item {
                    AutoSaathiCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = s.noInvoicesTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(invoices, key = { it.id }) { inv: FeeInvoiceEntity ->
                    val paid = paymentsByInvoice[inv.id].orEmpty().sumOf { it.amountPaise }
                    val net = (inv.amountPaise - inv.discountPaise).coerceAtLeast(0L)
                    val remaining = (net - paid).coerceAtLeast(0L)
                    AutoSaathiCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = MoneyAndDates.formatMonthLabel(inv.month, lang),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "${s.paid}: ${MoneyAndDates.formatPaise(paid)} / ${MoneyAndDates.formatPaise(net)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    label = if (remaining == 0L) s.paid else "Due ${MoneyAndDates.formatPaise(remaining)}",
                                    icon = if (remaining == 0L) Icons.Rounded.CheckCircle else Icons.Rounded.Payments,
                                    color = if (remaining == 0L) c.green else c.red,
                                    bgColor = if (remaining == 0L) c.greenBg else c.redBg
                                )
                            }
                            if (inv.discountPaise > 0L || inv.note.isNotBlank()) {
                                Text(
                                    text = listOfNotNull(
                                        inv.discountPaise.takeIf { it > 0L }?.let { "Discount: ${MoneyAndDates.formatPaise(it)}" },
                                        inv.note.takeIf { it.isNotBlank() }
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 9. Payment History
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                ) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = c.green, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Payment History (${studentPayments.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
            if (studentPayments.isEmpty()) {
                item {
                    AutoSaathiCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No payments recorded for this student yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(studentPayments, key = { it.id }) { pay ->
                    AutoSaathiCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Receipt #${pay.receiptNo}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${pay.paidOn} • ${pay.mode.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (pay.note.isNotBlank()) {
                                    Text(
                                        text = pay.note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = MoneyAndDates.formatPaise(pay.amountPaise),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = c.green
                            )
                        }
                    }
                }
            }

            }

            // 10. Deactivate / Delete (Details tab)
            if (activeTab == StudentProfileTab.DETAILS && !subscriptionEval.isReadOnly) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.setStudentActive(student, !student.active) },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                if (student.active) Icons.Rounded.Edit else Icons.Rounded.Restore,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (student.active) s.deactivate else s.restore)
                        }
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = c.red)
                            Spacer(Modifier.width(6.dp))
                            Text(s.delete, color = c.red)
                        }
                    }
                }
            }
        }
            // Single pinned Auto Yellow Primary Action when dues exist
            if (!subscriptionEval.isReadOnly && totalPendingDuePaise > 0L) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BigPrimaryButton(
                            text = "Collect fee • ${MoneyAndDates.formatPaise(totalPendingDuePaise)}",
                            icon = Icons.Rounded.Payments,
                            onClick = onOpenFees,
                            modifier = Modifier
                                .widthIn(max = 640.dp)
                                .testTag("student_detail_collect_fee_btn")
                        )
                    }
                }
            }
        }
    }

    if (showEdit) {
        val detailClasses = remember(prefsState.adminClasses, prefsState.driverCustomClasses) {
            (prefsState.adminClasses + prefsState.driverCustomClasses).distinctBy { it.lowercase() }
        }
        val detailLocations = remember(prefsState.adminLocations, prefsState.driverCustomLocations, students) {
            buildList {
                addAll(prefsState.adminLocations)
                prefsState.driverCustomLocations.forEach { add(PickupLocationOption(it)) }
                students.mapNotNull { it.pickupPoint.trim().takeIf(String::isNotEmpty) }.forEach { add(PickupLocationOption(it)) }
            }.distinctBy { it.name.lowercase() }
        }
        StudentFormDialog(
            existing = student,
            existingGuardian = primaryGuardian,
            schools = schools,
            defaultRouteOrder = student.routeOrder,
            onCreateSchool = { n, a, onCreated -> viewModel.saveSchoolAndReturn(n, a, onCreated) },
            onDismiss = { showEdit = false },
            onSave = { name, cls, scId, photo, pickup, drop, order, fee, dueDay, join, leave, notes, gName, gRel, gPhone, gWa, lat, lng, billingMode ->
                viewModel.saveStudent(student, name, cls, scId, photo, pickup, drop, order, fee, dueDay, join, leave, notes, gName, gRel, gPhone, gWa, lat, lng, billingMode) {
                    showEdit = false
                }
            },
            availableClasses = detailClasses,
            availableLocations = detailLocations,
            existingCoord = studentCoord,
            defaultBillingMode = prefsState.billingCycleMode,
            existingBillingMode = effectiveBillingMode,
            onAddCustomClass = viewModel::addDriverCustomClass,
            onAddCustomLocation = viewModel::addDriverCustomLocation
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(s.delete) },
            text = { Text("${s.confirmDelete} (${student.name})") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteStudent(student)
                    showDeleteConfirm = false
                    onBack()
                }) { Text(s.delete, color = c.red, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun QuickTripAttendanceRow(
    label: String,
    icon: ImageVector,
    currentStatus: String?,
    onSelect: (AttendanceStatus) -> Unit
) {
    val c = LocalSchoolAutoColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TripStatusButton(
                label = "Present",
                icon = Icons.Rounded.CheckCircle,
                selected = currentStatus == AttendanceStatus.PRESENT.code,
                activeColor = c.green,
                activeBg = c.greenBg,
                onClick = { onSelect(AttendanceStatus.PRESENT) },
                modifier = Modifier.weight(1f)
            )
            TripStatusButton(
                label = "Absent",
                icon = Icons.Rounded.Cancel,
                selected = currentStatus == AttendanceStatus.ABSENT.code,
                activeColor = c.red,
                activeBg = c.redBg,
                onClick = { onSelect(AttendanceStatus.ABSENT) },
                modifier = Modifier.weight(1f)
            )
            TripStatusButton(
                label = "Leave",
                icon = Icons.Rounded.EventBusy,
                selected = currentStatus == AttendanceStatus.LEAVE.code,
                activeColor = c.amber,
                activeBg = c.amberBg,
                onClick = { onSelect(AttendanceStatus.LEAVE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TripStatusButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: Color,
    activeBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) activeBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) activeColor else Color.Transparent),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GuardianContactCard(
    guardian: GuardianEntity,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onSms: () -> Unit
) {
    val c = LocalSchoolAutoColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = guardian.name.ifBlank { "Guardian" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (guardian.isPrimary) {
                        MiniBadge("Primary", c.green, c.greenBg)
                    }
                }
                Text(
                    text = listOfNotNull(
                        guardian.relation.takeIf { it.isNotBlank() },
                        guardian.phone.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (guardian.whatsappNumber.isNotBlank() && guardian.whatsappNumber != guardian.phone) {
                    Text(
                        text = "WhatsApp: ${guardian.whatsappNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.green
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onCall,
                enabled = guardian.phone.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.Call, contentDescription = "Call", modifier = Modifier.size(16.dp), tint = c.green)
                Spacer(Modifier.width(4.dp))
                Text("Call", maxLines = 1)
            }
            OutlinedButton(
                onClick = onWhatsApp,
                enabled = guardian.whatsappNumber.ifBlank { guardian.phone }.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "WhatsApp", modifier = Modifier.size(16.dp), tint = c.green)
                Spacer(Modifier.width(4.dp))
                Text("WA", maxLines = 1)
            }
            OutlinedButton(
                onClick = onSms,
                enabled = guardian.phone.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.Sms, contentDescription = "SMS", modifier = Modifier.size(16.dp), tint = c.blue)
                Spacer(Modifier.width(4.dp))
                Text("SMS", maxLines = 1)
            }
        }
    }
}

@Composable
private fun DetailQuickButton(
    label: String,
    icon: ImageVector,
    color: Color,
    bgColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) bgColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier.height(60.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    textColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
private fun MiniBadge(
    label: String,
    textColor: Color,
    bgColor: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}
