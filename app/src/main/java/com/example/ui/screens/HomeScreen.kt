package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AttendanceEntity
import com.example.data.local.DriverEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.GuardianEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.StopCoord
import com.example.data.local.StudentEntity
import com.example.domain.AttendanceStatus
import com.example.domain.InvoiceLedgerRow
import com.example.domain.MoneyAndDates
import com.example.domain.SubscriptionEvaluation
import com.example.domain.SyncStatusState
import com.example.domain.TripType
import com.example.ui.components.DriverProfileEditDialog
import com.example.ui.components.EmberGradientHeroCard
import com.example.ui.components.EmberStatusToggle
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LiveAnnouncementBanner
import com.example.ui.components.ObsidianPatternHeader
import com.example.ui.components.PulsingStatusDot
import com.example.ui.components.QuickActionSquircleTile
import com.example.ui.components.StatusPill
import com.example.ui.components.SubscriptionReadOnlyBanner
import com.example.ui.components.TimelineRouteConnector
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.OverrideSystemBarIcons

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
    onOpenSyncSheet: () -> Unit = onSyncNow,
    customAppName: String = "",
    onSaveCustomAppName: (String) -> Unit = {},
    activePlanName: String = "",
    announcementText: String = "",
    hasPendingSubscriptionPayment: Boolean = false
) {
    // Crisp white status icons against dark obsidian header
    OverrideSystemBarIcons(darkStatusIcons = false, darkNavIcons = !LocalSchoolAutoColors.current.isDark)

    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current

    var showProfileDialog by remember { mutableStateOf(false) }
    var hideAmounts by rememberSaveable { mutableStateOf(false) }
    val defaultTrip = remember { MoneyAndDates.recommendedTripNow() }
    var selectedTrip by rememberSaveable { mutableStateOf(defaultTrip) }

    val activeStudents = remember(students) { students.filter { it.active }.sortedBy { it.routeOrder } }
    val studentById = remember(students) { students.associateBy { it.id } }
    val monthIso = remember { MoneyAndDates.currentMonthIso() }
    val monthLabel = remember(monthIso, lang) { MoneyAndDates.formatMonthLabel(monthIso, lang) }
    val todayLabel = remember(lang) { MoneyAndDates.formatCompactHeaderDate(MoneyAndDates.todayIso(), lang) }

    val tripRecords by remember(todayAttendance, selectedTrip) {
        derivedStateOf {
            todayAttendance.filter { it.trip.equals(selectedTrip.code, ignoreCase = true) }
        }
    }
    val presentCount = tripRecords.count { it.status.equals(AttendanceStatus.PRESENT.code, true) }
    val absentCount = tripRecords.count { it.status.equals(AttendanceStatus.ABSENT.code, true) }
    val leaveCount = tripRecords.count { it.status.equals(AttendanceStatus.LEAVE.code, true) }
    val unmarkedCount = (activeStudents.size - tripRecords.size).coerceAtLeast(0)

    val collectedPaise by remember(currentMonthLedger) {
        derivedStateOf { currentMonthLedger.sumOf { it.paidThisMonthPaise } }
    }
    val pendingPaise by remember(currentMonthLedger) {
        derivedStateOf { currentMonthLedger.sumOf { it.totalDuePaise.coerceAtLeast(0L) } }
    }
    val billedPaise = (collectedPaise + pendingPaise).coerceAtLeast(0L)
    val collectionPercent = if (billedPaise > 0L) ((collectedPaise.toFloat() / billedPaise.toFloat()) * 100f).toInt().coerceIn(0, 100) else 0

    // Sparkline points built from real ledger paid progression
    val sparklinePoints = remember(currentMonthLedger) {
        val sortedPaid = currentMonthLedger
            .sortedBy { it.studentName }
            .map { it.paidThisMonthPaise.toFloat() }
        if (sortedPaid.size >= 3) {
            var running = 0f
            sortedPaid.take(10).map { v ->
                running += v
                running
            }
        } else {
            listOf(10f, 22f, 18f, 34f, 29f, 44f, 52f)
        }
    }

    val overdueRows by remember(currentMonthLedger) {
        derivedStateOf {
            currentMonthLedger
                .filter { it.totalDuePaise > 0L && it.isOverdue }
                .sortedByDescending { it.totalDuePaise }
        }
    }
    val displayDueRows by remember(overdueRows, currentMonthLedger) {
        derivedStateOf {
            if (overdueRows.isNotEmpty()) overdueRows
            else currentMonthLedger.filter { it.totalDuePaise > 0L }.sortedByDescending { it.totalDuePaise }
        }
    }

    val driverFirstName = remember(driver?.name, customAppName) {
        val raw = driver?.name?.trim().orEmpty()
        when {
            raw.isNotBlank() -> raw.substringBefore(" ")
            customAppName.isNotBlank() -> customAppName.trim()
            else -> "Driver"
        }
    }
    val hasAlertDot = !syncStatus.isOnline || syncStatus.pendingCount > 0 || overdueRows.isNotEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        // Soft warm ambient glow fading gently below dark header on light theme
        if (!c.isDark) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(c.warmGlow, Color.Transparent)
                        )
                    )
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            // 1. Signature Curved Obsidian Header (Reference Image 1)
            item(key = "obsidian_header") {
                ObsidianPatternHeader(cornerRadius = 28.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Avatar + Notification/Sync Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showProfileDialog = true
                                    }
                                    .padding(end = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.dvr),
                                        contentDescription = "Driver avatar",
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.TopCenter,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Column {
                                    Text(
                                        text = "$monthLabel • $todayLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.65f),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = customAppName.ifBlank { s.appName },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenSyncSheet()
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("home_sync_chip")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsNone,
                                        contentDescription = "Sync status",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    if (hasAlertDot) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 11.dp, end = 11.dp)
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(c.accent)
                                        )
                                    }
                                }
                            }
                        }

                        // Warm Greeting
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Hello,",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Normal,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            )
                            Text(
                                text = "$driverFirstName!",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = 30.sp,
                                    lineHeight = 34.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Crisp White Pill Search Bar with Route Map Chip (Reference Image 1)
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenStudents()
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("home_search_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 18.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = c.obsidian.copy(alpha = 0.75f),
                                    modifier = Modifier.size(21.dp)
                                )
                                Text(
                                    text = "Search student or parent…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF70706C),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenRouteMap()
                                    },
                                    shape = CircleShape,
                                    color = Color(0xFFF3F2EE),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Map,
                                            contentDescription = "Route Map",
                                            tint = c.obsidian,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Dual Crisp White Quick Action Pills (Reference Image 1)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HeaderActionPill(
                                label = "Start trip",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = { onOpenTrip(selectedTrip) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_start_attendance_btn")
                            )
                            HeaderActionPill(
                                label = "Collect fee",
                                icon = Icons.Rounded.AccountBalanceWallet,
                                onClick = onOpenFees,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_collect_fee_btn")
                            )
                        }
                    }
                }
            }

            // Optional Live Announcement / Read-only Banners
            if (announcementText.isNotBlank()) {
                item(key = "announcement") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        LiveAnnouncementBanner(text = announcementText)
                    }
                }
            }
            if (subscriptionEval.isReadOnly) {
                item(key = "readonly_banner") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        SubscriptionReadOnlyBanner(
                            eval = subscriptionEval,
                            onOpenSubscription = onOpenSubscription
                        )
                    }
                }
            }

            // Empty State if no students added yet
            if (activeStudents.isEmpty()) {
                item(key = "empty_state") {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Rounded.DirectionsBus,
                            title = "No students yet",
                            subtitle = "Add your first student to unlock live trips, attendance, and automatic fee tracking.",
                            actionLabel = "Add student",
                            onAction = onAddStudent
                        )
                    }
                }
            } else {
                // 2. Live Trip Toggle Bar (Reference Image 2's glowing green "Open" switch)
                item(key = "trip_toggle_bar") {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, c.cardBorder),
                        shadowElevation = if (c.isDark) 0.dp else 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PulsingStatusDot(
                                color = if (selectedTrip == TripType.MORNING) c.green else c.amber,
                                size = 10.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (selectedTrip == TripType.MORNING) "Morning Trip" else "Return Trip",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${presentCount + absentCount + leaveCount}/${activeStudents.size} marked today • tap switch",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            EmberStatusToggle(
                                checked = selectedTrip == TripType.RETURN,
                                onCheckedChange = { isReturn ->
                                    selectedTrip = if (isReturn) TripType.RETURN else TripType.MORNING
                                }
                            )
                        }
                    }
                }

                // 3. Signature Ember Orange Gradient Hero Card with Bezier Sparkline (Reference Image 2)
                item(key = "ember_hero_card") {
                    Spacer(Modifier.height(14.dp))
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        EmberGradientHeroCard(
                            label = "$monthLabel Fees",
                            amountText = MoneyAndDates.formatPaise(collectedPaise),
                            trendPillText = if (billedPaise > 0L) "↑ $collectionPercent% collected" else "Ready to collect",
                            sparklinePoints = sparklinePoints,
                            metrics = listOf(
                                Triple(MoneyAndDates.formatPaise(pendingPaise), "Pending", null),
                                Triple(activeStudents.size.toString(), "Students", null),
                                Triple(overdueRows.size.toString(), "Overdue", null)
                            ),
                            amountHidden = hideAmounts,
                            onToggleHideAmount = { hideAmounts = !hideAmounts },
                            onCardClick = onOpenFees,
                            modifier = Modifier.testTag("home_hero_fees_card")
                        )
                    }
                }

                // 4. Today's Status Strip — 4 Pastel Squircle Tiles (Reference Image 2)
                item(key = "today_status_strip") {
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Today's Attendance",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Open ›",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = c.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenTrip(selectedTrip) }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniStatusSquircle(
                            count = presentCount,
                            label = "Present",
                            icon = Icons.Rounded.CheckCircle,
                            tint = c.green,
                            bg = c.greenBg,
                            onClick = { onOpenTrip(selectedTrip) },
                            modifier = Modifier.weight(1f)
                        )
                        MiniStatusSquircle(
                            count = absentCount,
                            label = "Absent",
                            icon = Icons.Rounded.ErrorOutline,
                            tint = c.red,
                            bg = c.redBg,
                            onClick = { onOpenTrip(selectedTrip) },
                            modifier = Modifier.weight(1f)
                        )
                        MiniStatusSquircle(
                            count = leaveCount,
                            label = "Leave",
                            icon = Icons.Rounded.PauseCircleOutline,
                            tint = c.amber,
                            bg = c.amberBg,
                            onClick = { onOpenTrip(selectedTrip) },
                            modifier = Modifier.weight(1f)
                        )
                        MiniStatusSquircle(
                            count = unmarkedCount,
                            label = "Left",
                            icon = Icons.Rounded.Schedule,
                            tint = c.blue,
                            bg = c.blueBg,
                            onClick = { onOpenTrip(selectedTrip) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 5. Quick Actions Row — 4 Crisp Pastel Tiles (Reference Image 2)
                item(key = "quick_actions_row") {
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "Quick Actions",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionSquircleTile(
                            label = "Roll Call",
                            icon = Icons.Rounded.FactCheck,
                            iconTint = c.accent,
                            iconBg = c.accentSoft,
                            onClick = { onOpenTrip(selectedTrip) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionSquircleTile(
                            label = "Students",
                            icon = Icons.Rounded.Groups,
                            iconTint = c.violet,
                            iconBg = c.violetBg,
                            onClick = onOpenStudents,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionSquircleTile(
                            label = "Remind",
                            icon = Icons.Rounded.NotificationsActive,
                            iconTint = c.green,
                            iconBg = c.greenBg,
                            onClick = onOpenReminders,
                            badgeCount = overdueRows.size,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionSquircleTile(
                            label = "Reports",
                            icon = Icons.Rounded.Assessment,
                            iconTint = c.blue,
                            iconBg = c.blueBg,
                            onClick = onOpenReports,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 6. Active Dues / Route Cards with Dashed Timeline (Reference Image 1)
                if (displayDueRows.isNotEmpty()) {
                    item(key = "active_dues_header") {
                        Spacer(Modifier.height(20.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (overdueRows.isNotEmpty()) "Overdue Fees" else "Upcoming Dues",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = if (overdueRows.isNotEmpty()) c.red else c.accent
                                ) {
                                    Text(
                                        text = "${displayDueRows.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "View All ›",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = c.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenFees() }
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    displayDueRows.take(5).forEach { row ->
                        item(key = "due_card_${row.studentId}_${row.month}") {
                            val stu = studentById[row.studentId]
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenStudentDetail(row.studentId)
                                },
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, c.cardBorder),
                                shadowElevation = if (c.isDark) 0.dp else 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 5.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        // Circular initials badge
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(if (row.isOverdue) c.redBg else c.accentSoft),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = row.studentName.trim().take(2).uppercase(),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (row.isOverdue) c.red else c.accent
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = row.studentName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = row.billingCycleLabel.ifBlank { row.month },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                text = if (hideAmounts) "₹ •••" else MoneyAndDates.formatPaise(row.totalDuePaise),
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = if (row.isOverdue) c.red else MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.End
                                            )
                                            StatusPill(
                                                label = if (row.isOverdue) "Overdue" else "Due",
                                                icon = if (row.isOverdue) Icons.Rounded.ErrorOutline else Icons.Rounded.Schedule,
                                                color = if (row.isOverdue) c.red else c.amber,
                                                bgColor = if (row.isOverdue) c.redBg else c.amberBg
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    // Dashed orange route timeline connector matching Reference Image 1
                                    TimelineRouteConnector(
                                        fromLabel = stu?.pickupPoint?.ifBlank { "Pickup Stop" } ?: "Pickup Stop",
                                        toLabel = row.schoolName.ifBlank { stu?.dropPoint?.ifBlank { "School" } ?: "School" },
                                        badgeLabel = if (row.isOverdue) "Overdue" else "Pending"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        DriverProfileEditDialog(
            currentName = driver?.name.orEmpty(),
            currentPhone = driver?.phone.orEmpty(),
            currentVehicleNo = driver?.vehicleNo.orEmpty(),
            currentUpiId = driver?.upiId.orEmpty(),
            currentCustomAppName = customAppName,
            onDismiss = { showProfileDialog = false },
            onSave = { n, p, v, u ->
                onSaveProfile(n, p, v, u)
                showProfileDialog = false
            },
            onSaveCustomAppName = onSaveCustomAppName
        )
    }
}

@Composable
private fun HeaderActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    val haptics = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(999.dp),
        color = Color.White,
        modifier = modifier.height(50.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(c.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = c.obsidian,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniStatusSquircle(
    count: Int,
    label: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    val haptics = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.cardBorder),
        shadowElevation = if (c.isDark) 0.dp else 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface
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
