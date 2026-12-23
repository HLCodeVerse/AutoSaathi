package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AttendanceEntity
import com.example.data.local.DriverEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.GuardianEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.StopCoord
import com.example.data.local.StudentEntity
import com.example.domain.IntentHelpers
import com.example.domain.InvoiceLedgerRow
import com.example.domain.MoneyAndDates
import com.example.domain.QrCardRenderer
import com.example.domain.SubscriptionAccessStatus
import com.example.domain.SubscriptionEvaluation
import com.example.domain.SyncStatusState
import com.example.domain.TemplateFormatter
import com.example.domain.TemplateType
import com.example.domain.TripType
import com.example.ui.components.AnimatedAutoEmptyState
import com.example.ui.components.AnimatedMoneyText
import com.example.ui.components.AutoSaathiCard
import com.example.ui.components.BigPrimaryButton
import com.example.ui.components.DriverProfileEditDialog
import com.example.ui.components.StaggeredReveal
import com.example.ui.components.SubscriptionReadOnlyBanner
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun HomeScreen(
    driver: DriverEntity?,
    schools: List<SchoolEntity>,
    students: List<StudentEntity>,
    guardians: List<GuardianEntity> = emptyList(),
    expenses: List<ExpenseEntity> = emptyList(),
    todayAttendance: List<AttendanceEntity>,
    currentMonthLedger: List<InvoiceLedgerRow>,
    stopCoords: Map<String, StopCoord> = emptyMap(),
    syncStatus: SyncStatusState,
    subscriptionEval: SubscriptionEvaluation,
    onSyncNow: () -> Unit,
    onSaveProfile: (name: String, phone: String, vehicleNo: String, upiId: String) -> Unit,
    onOpenTrip: (TripType) -> Unit,
    onOpenFees: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenRouteMap: () -> Unit = {},
    onAddStudent: () -> Unit,
    onOpenStudents: () -> Unit,
    onOpenSubscription: () -> Unit,
    allowQrShare: Boolean = true,
    onOpenStudentDetail: (String) -> Unit = {},
    onOpenSyncSheet: () -> Unit = onSyncNow
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val lang = LocalAppLanguage.current
    val reduced = LocalReducedMotion.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val activeStudents = remember(students) { students.filter { it.active }.sortedBy { it.routeOrder } }
    val currentTrip = remember { MoneyAndDates.recommendedTripNow() }
    val otherTrip = if (currentTrip == TripType.MORNING) TripType.RETURN else TripType.MORNING

    val currentTripRecs = remember(todayAttendance, currentTrip) {
        todayAttendance.filter { it.trip.equals(currentTrip.code, ignoreCase = true) }
    }
    val otherTripRecs = remember(todayAttendance, otherTrip) {
        todayAttendance.filter { it.trip.equals(otherTrip.code, ignoreCase = true) }
    }
    val currentMarkedIds = remember(currentTripRecs) { currentTripRecs.map { it.studentId }.toSet() }
    val currentMarkedCount = currentTripRecs.size.coerceAtMost(activeStudents.size)
    val otherMarkedCount = otherTripRecs.size.coerceAtMost(activeStudents.size)
    val nextStudent = remember(activeStudents, currentMarkedIds) {
        activeStudents.firstOrNull { it.id !in currentMarkedIds }
    }
    val nextStudentPhone = remember(nextStudent, guardians) {
        nextStudent?.let { st ->
            guardians.filter { it.studentId == st.id }
                .firstOrNull { it.isPrimary }?.phone
                ?.ifBlank { guardians.firstOrNull { it.studentId == st.id }?.phone.orEmpty() }
        }.orEmpty()
    }

    val currentMonth = remember { MoneyAndDates.currentMonthIso() }
    val monthCollected = remember(currentMonthLedger) { currentMonthLedger.sumOf { it.paidThisMonthPaise } }
    val monthPending = remember(currentMonthLedger) { currentMonthLedger.sumOf { it.totalDuePaise.coerceAtLeast(0L) } }
    val monthExpenses = remember(expenses, currentMonth) {
        expenses.filter { it.date.startsWith(currentMonth) }.sumOf { it.amountPaise }
    }
    val monthProfit = monthCollected - monthExpenses

    val todayDay = remember { LocalDate.now().dayOfMonth }
    val dueDateRows = remember(currentMonthLedger, todayDay) {
        currentMonthLedger
            .filter { it.totalDuePaise > 0L && todayDay >= it.dueDay }
            .sortedByDescending { todayDay - it.dueDay }
    }
    val dueTotalPaise = remember(dueDateRows) { dueDateRows.sumOf { it.totalDuePaise } }
    val unpaidParentsCount = remember(currentMonthLedger) { currentMonthLedger.count { it.totalDuePaise > 0L } }
    val totalStopsCount = activeStudents.size + schools.size
    val pinnedStopsCount = remember(activeStudents, schools, stopCoords) {
        activeStudents.count { stopCoords.containsKey("student:${it.id}") } +
            schools.count { stopCoords.containsKey("school:${it.id}") }
    }

    val greeting = when (MoneyAndDates.greetingBucketNow()) {
        0 -> s.goodMorning
        1 -> s.goodAfternoon
        else -> s.goodEvening
    }
    val dateLabel = remember(lang) {
        MoneyAndDates.formatCompactHeaderDate(MoneyAndDates.todayIso(), lang)
    }
    var showEditProfile by remember { mutableStateOf(false) }

    val showTrialPromo = subscriptionEval.status == SubscriptionAccessStatus.TRIAL ||
        subscriptionEval.status == SubscriptionAccessStatus.GRACE ||
        subscriptionEval.expiresSoon

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Clean Driver Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        onClick = { showEditProfile = true },
                        shape = CircleShape,
                        border = BorderStroke(2.dp, c.accent),
                        color = c.accent,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("home_profile_avatar")
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_driver_avatar_1797938752188),
                            contentDescription = s.profileTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = buildString {
                                append(greeting)
                                val nm = driver?.name?.trim()
                                if (!nm.isNullOrEmpty()) {
                                    append(", ")
                                    append(nm.substringBefore(" "))
                                }
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (activeStudents.isNotEmpty()) {
                                Text(
                                    text = "• ${activeStudents.size} students",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Calm Cloud Sync Icon (opens Sync Details sheet instead of showing intrusive error banners)
                    Box(contentAlignment = Alignment.Center) {
                        IconButton(
                            onClick = onOpenSyncSheet,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_sync_icon_button")
                        ) {
                            val syncIcon = when {
                                syncStatus.isSyncing -> Icons.Rounded.Sync
                                !syncStatus.isOnline -> Icons.Rounded.CloudOff
                                syncStatus.pendingCount > 0 || syncStatus.lastError != null -> Icons.Rounded.CloudUpload
                                else -> Icons.Rounded.CloudDone
                            }
                            val syncTint = when {
                                syncStatus.isSyncing -> c.blue
                                syncStatus.pendingCount > 0 || syncStatus.lastError != null -> c.amber
                                syncStatus.isOnline -> c.green
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Icon(
                                imageVector = syncIcon,
                                contentDescription = s.syncNow,
                                tint = syncTint,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        if (syncStatus.pendingCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = c.amber,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                            ) {
                                Text(
                                    text = syncStatus.pendingCount.coerceAtMost(99).toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Trial / Grace Upgrade Banner
            if (showTrialPromo) {
                item {
                    StaggeredReveal(index = 0) {
                        SlimTrialBanner(
                            eval = subscriptionEval,
                            reduced = reduced,
                            onBuyClick = onOpenSubscription,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            } else if (subscriptionEval.isReadOnly) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SubscriptionReadOnlyBanner(eval = subscriptionEval, onOpenSubscription = onOpenSubscription)
                    }
                }
            }

            // 2. Main Focus: Today's Current Trip Card (Unmistakable & Instant to Read)
            if (activeStudents.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        AnimatedAutoEmptyState(
                            title = s.noStudentsTitle,
                            subtitle = s.noStudentsSubtitle,
                            actionLabel = if (!subscriptionEval.isReadOnly) s.addStudent else null,
                            onAction = if (!subscriptionEval.isReadOnly) onAddStudent else null
                        )
                    }
                }
            } else {
                item {
                    StaggeredReveal(index = 0) {
                        ClearTripHeroCard(
                            tripType = currentTrip,
                            markedCount = currentMarkedCount,
                            totalCount = activeStudents.size,
                            nextStudent = nextStudent,
                            nextStudentPhone = nextStudentPhone,
                            reduced = reduced,
                            onCallNext = {
                                if (nextStudentPhone.isNotBlank()) {
                                    IntentHelpers.openDialer(context, nextStudentPhone)
                                }
                            },
                            onStartClick = { onOpenTrip(currentTrip) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                // 3. Compact Row: Other Trip + Live Route Map
                item {
                    StaggeredReveal(index = 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Other Trip Card
                            AutoSaathiCard(
                                onClick = { onOpenTrip(otherTrip) },
                                cornerRadius = 18.dp,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .testTag("home_other_trip_row")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (otherTrip == TripType.MORNING) Icons.Rounded.WbSunny else Icons.Rounded.WbTwilight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (otherTrip == TripType.MORNING) s.morningTrip else s.returnTrip,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$otherMarkedCount / ${activeStudents.size} done",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (otherMarkedCount >= activeStudents.size) c.green else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // Route Map Quick Pill
                            AutoSaathiCard(
                                onClick = onOpenRouteMap,
                                cornerRadius = 18.dp,
                                modifier = Modifier
                                    .weight(0.95f)
                                    .testTag("home_top_map_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(c.blueBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Map,
                                            contentDescription = s.routeMapTitle,
                                            tint = c.blue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Route Map",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$pinnedStopsCount/$totalStopsCount pins",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Clear Monthly Money Summary Card
            item {
                StaggeredReveal(index = 1) {
                    ClearMoneySummaryCard(
                        monthLabel = MoneyAndDates.formatMonthLabel(currentMonth, lang),
                        collectedPaise = monthCollected,
                        pendingPaise = monthPending,
                        expensesPaise = monthExpenses,
                        profitPaise = monthProfit,
                        reduced = reduced,
                        onClick = onOpenFees,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // 5. Overdue / Due Fees Alert Slider (only when action needed)
            if (dueDateRows.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(c.redBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = c.red,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = s.dueDateTitle,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Surface(shape = CircleShape, color = c.red) {
                                            Text(
                                                text = "${dueDateRows.size}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Total due: ${MoneyAndDates.formatPaise(dueTotalPaise)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = c.red
                                    )
                                }
                            }
                            Surface(
                                onClick = onOpenReminders,
                                shape = RoundedCornerShape(999.dp),
                                color = c.greenBg
                            ) {
                                Text(
                                    text = s.remindAll,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.green,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.testTag("home_due_students_slider")
                        ) {
                            items(dueDateRows, key = { it.invoiceId }) { row ->
                                val daysLate = (todayDay - row.dueDay).coerceAtLeast(0)
                                DueStudentCard(
                                    row = row,
                                    daysLate = daysLate,
                                    showQr = !driver?.upiId.isNullOrBlank(),
                                    onCall = {
                                        if (row.primaryParentPhone.isNotBlank()) {
                                            IntentHelpers.openDialer(context, row.primaryParentPhone)
                                        }
                                    },
                                    onWhatsApp = {
                                        val cycleLabel = row.billingCycleLabel.ifBlank { MoneyAndDates.formatMonthLabel(row.month, lang) }
                                        val msg = TemplateFormatter.format(
                                            template = TemplateFormatter.defaultTemplate(TemplateType.REMINDER, lang),
                                            parent = row.primaryParentName,
                                            student = row.studentName,
                                            month = cycleLabel,
                                            due = MoneyAndDates.formatPaise(row.totalDuePaise),
                                            upi = driver?.upiId.orEmpty()
                                        )
                                        IntentHelpers.openWhatsAppDraft(context, row.primaryWhatsapp, msg)
                                    },
                                    onSendQr = {
                                        if (!allowQrShare) {
                                            onOpenSubscription()
                                        } else {
                                            val accentInt = c.accent.toArgb()
                                            val onAccentInt = c.onAccent.toArgb()
                                            val cycleLabel = row.billingCycleLabel.ifBlank { MoneyAndDates.formatMonthLabel(row.month, lang) }
                                            val msg = TemplateFormatter.format(
                                                template = TemplateFormatter.defaultTemplate(TemplateType.REMINDER, lang),
                                                parent = row.primaryParentName,
                                                student = row.studentName,
                                                month = cycleLabel,
                                                due = MoneyAndDates.formatPaise(row.totalDuePaise),
                                                upi = driver?.upiId.orEmpty()
                                            )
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
                                                        onAccentColorInt = onAccentInt
                                                    )
                                                }
                                                if (file != null) {
                                                    IntentHelpers.shareQrImageToWhatsApp(
                                                        context,
                                                        row.primaryWhatsapp.ifBlank { row.primaryParentPhone },
                                                        msg,
                                                        file
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    onCollect = onOpenFees,
                                    onOpenDetail = { onOpenStudentDetail(row.studentId) }
                                )
                            }
                        }
                    }
                }
            } else if (unpaidParentsCount > 0) {
                item {
                    AutoSaathiCard(
                        onClick = onOpenReminders,
                        containerColor = c.amberBg,
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("home_needs_action_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = c.amber)
                            Text(
                                text = s.unpaidParentsFmt.format(unpaidParentsCount),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = onOpenReminders,
                                shape = RoundedCornerShape(10.dp),
                                color = c.accent
                            ) {
                                Text(
                                    text = s.sendReminders,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.onAccent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 6. Clean 3-Tile Quick Actions (Easy to Tap, Zero Clutter)
            item {
                StaggeredReveal(index = 2) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = s.quickActions,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HomeActionTile(
                                label = s.addStudent,
                                icon = Icons.Rounded.PersonAdd,
                                iconBg = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                enabled = !subscriptionEval.isReadOnly,
                                onClick = onAddStudent,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_tile_add_student")
                            )
                            HomeActionTile(
                                label = s.expensesShort,
                                icon = Icons.Rounded.LocalGasStation,
                                iconBg = c.amberBg,
                                iconTint = c.amber,
                                onClick = onOpenExpenses,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_tile_expenses")
                            )
                            HomeActionTile(
                                label = s.reportsShort,
                                icon = Icons.Rounded.Assessment,
                                iconBg = c.greenBg,
                                iconTint = c.green,
                                onClick = onOpenReports,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_tile_reports")
                            )
                        }
                    }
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
            onDismiss = { showEditProfile = false },
            onSave = onSaveProfile
        )
    }
}

@Composable
private fun SlimTrialBanner(
    eval: SubscriptionEvaluation,
    reduced: Boolean,
    onBuyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val daysLeft = eval.daysRemaining.coerceAtLeast(0)
    val isGrace = eval.status == SubscriptionAccessStatus.GRACE
    val subtitleText = if (isGrace) s.promoGraceSubFmt.format(daysLeft) else s.promoSubFmt.format(daysLeft)

    val pulse = rememberInfiniteTransition(label = "trialGlow")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "trialGlowAlpha"
    )
    val borderAlpha = if (reduced) 0.75f else glowAlpha

    Surface(
        onClick = onBuyClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (c.isDark) 0.35f else 0.75f),
        border = BorderStroke(1.5.dp, c.accent.copy(alpha = borderAlpha)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_trial_promo_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_pro_crown_1797938749535),
                    contentDescription = s.promoTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = if (c.isDark) c.accent else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = s.promoTrialBadge,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                onClick = onBuyClick,
                shape = RoundedCornerShape(12.dp),
                color = c.accent,
                modifier = Modifier.height(48.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = s.buyMembership,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.onAccent,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ClearTripHeroCard(
    tripType: TripType,
    markedCount: Int,
    totalCount: Int,
    nextStudent: StudentEntity?,
    nextStudentPhone: String,
    reduced: Boolean,
    onCallNext: () -> Unit,
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val isComplete = totalCount > 0 && markedCount >= totalCount
    val targetFraction = if (totalCount > 0) (markedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
    val animFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (reduced) tween(0) else tween(650, easing = FastOutSlowInEasing),
        label = "tripProgress"
    )

    val tripLabel = if (tripType == TripType.MORNING) s.morningTrip else s.returnTrip
    val ctaLabel = when {
        isComplete -> s.viewTrip
        markedCount > 0 -> s.continueAttendance
        else -> s.startAttendance
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_current_trip_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(R.drawable.img_auto_hero_1797938750239),
                contentDescription = tripLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xE010141E),
                                Color(0xD810141E),
                                Color(0xF210141E)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = s.currentTrip.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = c.accent
                        )
                        Text(
                            text = tripLabel,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isComplete) c.green else Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "$markedCount / $totalCount",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Moving Auto Progress Bar
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val iconSize = 26.dp
                    val iconOffset = ((maxWidth - iconSize) * animFraction).coerceAtLeast(0.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animFraction)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isComplete) c.green else c.accent)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .offset(x = iconOffset)
                            .size(iconSize)
                            .clip(CircleShape)
                            .background(if (isComplete) c.green else c.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isComplete) Icons.Rounded.CheckCircle else Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            tint = if (isComplete) Color.White else c.onAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Next Stop Info Strip + Quick Call
                if (isComplete) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF86EFAC), modifier = Modifier.size(18.dp))
                        Text(
                            text = s.tripCompleted,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF86EFAC)
                        )
                    }
                } else if (nextStudent != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Place,
                            contentDescription = null,
                            tint = c.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${s.nextStop}: ${nextStudent.name}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (nextStudent.pickupPoint.isNotBlank()) {
                                Text(
                                    text = nextStudent.pickupPoint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (nextStudentPhone.isNotBlank()) {
                            IconButton(
                                onClick = onCallNext,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(c.green.copy(alpha = 0.24f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = s.callParent,
                                    tint = Color(0xFF86EFAC),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                BigPrimaryButton(
                    text = ctaLabel,
                    icon = if (isComplete) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                    containerColor = if (isComplete) c.green else c.accent,
                    contentColor = if (isComplete) Color.White else c.onAccent,
                    onClick = onStartClick,
                    modifier = Modifier.testTag("home_start_attendance_cta")
                )
            }
        }
    }
}

@Composable
private fun ClearMoneySummaryCard(
    monthLabel: String,
    collectedPaise: Long,
    pendingPaise: Long,
    expensesPaise: Long,
    profitPaise: Long,
    reduced: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val total = (collectedPaise + pendingPaise).coerceAtLeast(0L)
    val targetFrac = if (total > 0L) (collectedPaise.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    val animFrac by animateFloatAsState(
        targetValue = targetFrac,
        animationSpec = if (reduced) tween(0) else tween(750, easing = FastOutSlowInEasing),
        label = "homeMoneyDonut"
    )
    val pct = (targetFrac * 100f).toInt()
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    AutoSaathiCard(
        onClick = onClick,
        cornerRadius = 22.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_money_card")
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
                Text(
                    text = "${s.moneySummary} • $monthLabel",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(modifier = Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(76.dp)) {
                        val strokeW = 10.dp.toPx()
                        val inset = strokeW / 2f
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                        val topLeft = Offset(inset, inset)
                        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round)

                        drawArc(
                            color = if (total > 0L) c.red.copy(alpha = 0.22f) else trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = stroke
                        )
                        if (animFrac > 0.01f) {
                            drawArc(
                                color = c.green,
                                startAngle = -90f,
                                sweepAngle = 360f * animFrac,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = stroke
                            )
                        }
                    }
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (total > 0L && pct >= 80) c.green else MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.collected,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AnimatedMoneyText(
                            amountPaise = collectedPaise,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = c.green
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.pending,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = MoneyAndDates.formatPaise(pendingPaise),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (pendingPaise > 0L) c.red else c.green,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Expenses: ${MoneyAndDates.formatPaise(expensesPaise)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Profit: ${MoneyAndDates.formatPaise(profitPaise)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (profitPaise >= 0L) c.green else c.red
                )
            }
        }
    }
}

@Composable
private fun DueStudentCard(
    row: InvoiceLedgerRow,
    daysLate: Int,
    showQr: Boolean,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onSendQr: () -> Unit,
    onCollect: () -> Unit,
    onOpenDetail: () -> Unit = onCollect
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    AutoSaathiCard(
        onClick = onOpenDetail,
        cornerRadius = 20.dp,
        modifier = Modifier.width(268.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.studentName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = row.billingCycleLabel.ifBlank { row.schoolName.ifBlank { row.studentClass } },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (daysLate == 0) c.amberBg else c.redBg
                ) {
                    Text(
                        text = if (daysLate == 0) s.dueTodayBadge else s.overdueDaysFmt.format(daysLate),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (daysLate == 0) c.amber else c.red,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = MoneyAndDates.formatPaise(row.totalDuePaise),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = c.red
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onCollect,
                    shape = RoundedCornerShape(12.dp),
                    color = c.accent,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = s.collect, tint = c.onAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = s.collect,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.onAccent,
                            maxLines = 1
                        )
                    }
                }
                if (showQr) {
                    IconButton(
                        onClick = onSendQr,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = "Send Payment QR", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                    }
                }
                IconButton(
                    onClick = onWhatsApp,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.greenBg)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = s.whatsapp, tint = c.green, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = onCall,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.blueBg)
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = s.callParent, tint = c.blue, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun HomeActionTile(
    label: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    AutoSaathiCard(
        onClick = onClick,
        enabled = enabled,
        cornerRadius = 18.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
