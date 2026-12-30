package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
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
import com.example.data.local.PaymentEntity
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
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GentlePullToRefreshBox
import com.example.ui.components.HeaderSeason
import com.example.ui.components.LiveAnnouncementBanner
import com.example.ui.components.LiveReferralBannerCard
import com.example.ui.components.PulsingStatusDot
import com.example.ui.components.QuickActionSquircleTile
import com.example.ui.components.SeasonalFestivalHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.SubscriptionReadOnlyBanner
import com.example.ui.components.TimelineRouteConnector
import com.example.ui.components.currentHeaderSeason
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings
import com.example.ui.theme.OverrideSystemBarIcons
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun HomeScreen(
    driver: DriverEntity?,
    schools: List<SchoolEntity>,
    students: List<StudentEntity>,
    guardians: List<GuardianEntity> = emptyList(),
    expenses: List<ExpenseEntity> = emptyList(),
    allPayments: List<PaymentEntity> = emptyList(),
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
    onOpenSearch: () -> Unit = {},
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
    hasPendingSubscriptionPayment: Boolean = false,
    referralCode: String = "",
    walletBalancePaise: Long = 0L,
    directReferrals: Int = 0,
    onOpenReferAndEarn: () -> Unit = {},
    onMarkAttendance: (student: StudentEntity, trip: TripType, status: AttendanceStatus) -> Unit = { _, _, _ -> },
    onMarkAllPresent: (trip: TripType) -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    OverrideSystemBarIcons(darkStatusIcons = false, darkNavIcons = !LocalSchoolAutoColors.current.isDark)

    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val lang = LocalAppLanguage.current
    val reduced = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()

    var showProfileDialog by remember { mutableStateOf(false) }
    var hideAmounts by rememberSaveable { mutableStateOf(false) }
    val defaultTrip = remember { MoneyAndDates.recommendedTripNow() }
    var selectedTrip by rememberSaveable { mutableStateOf(defaultTrip) }
    val season = remember { currentHeaderSeason() }

    val activeStudents = remember(students) { students.filter { it.active }.sortedBy { it.routeOrder } }
    val studentById = remember(students) { students.associateBy { it.id } }
    val monthIso = remember { MoneyAndDates.currentMonthIso() }
    val todayIso = remember { MoneyAndDates.todayIso() }
    val monthLabel = remember(monthIso, lang) { MoneyAndDates.formatMonthLabel(monthIso, lang) }
    val todayLabel = remember(todayIso, lang) { MoneyAndDates.formatCompactHeaderDate(todayIso, lang) }

    val tripRecords by remember(todayAttendance, selectedTrip) {
        derivedStateOf {
            todayAttendance.filter { it.trip.equals(selectedTrip.code, ignoreCase = true) }
        }
    }
    val statusByStudentId by remember(tripRecords) {
        derivedStateOf {
            tripRecords.associate { it.studentId to it.status.uppercase() }
        }
    }
    val presentCount = tripRecords.count { it.status.equals(AttendanceStatus.PRESENT.code, true) }
    val absentCount = tripRecords.count { it.status.equals(AttendanceStatus.ABSENT.code, true) }
    val leaveCount = tripRecords.count { it.status.equals(AttendanceStatus.LEAVE.code, true) }
    val markedCount = presentCount + absentCount + leaveCount
    val unmarkedCount = (activeStudents.size - markedCount).coerceAtLeast(0)
    val tripProgressTarget = if (activeStudents.isNotEmpty()) {
        (markedCount.toFloat() / activeStudents.size.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val tripProgress by animateFloatAsState(
        targetValue = tripProgressTarget,
        animationSpec = tween(if (reduced) 0 else 420),
        label = "tripProgressFill"
    )

    // Prioritise unmarked students first so driver can tap quickly with minimal scrolling
    val quickRoster by remember(activeStudents, statusByStudentId) {
        derivedStateOf {
            val unmarked = activeStudents.filter { it.id !in statusByStudentId }
            val ordered = if (unmarked.isNotEmpty()) {
                unmarked + activeStudents.filter { it.id in statusByStudentId }
            } else {
                activeStudents
            }
            ordered.take(4)
        }
    }

    val collectedPaise by remember(currentMonthLedger) {
        derivedStateOf { currentMonthLedger.sumOf { it.paidThisMonthPaise } }
    }
    val pendingPaise by remember(currentMonthLedger) {
        derivedStateOf { currentMonthLedger.sumOf { it.totalDuePaise.coerceAtLeast(0L) } }
    }
    val billedPaise = (collectedPaise + pendingPaise).coerceAtLeast(0L)
    val collectionPercent = if (billedPaise > 0L) {
        ((collectedPaise.toFloat() / billedPaise.toFloat()) * 100f).toInt().coerceIn(0, 100)
    } else 0

    val validPayments by remember(allPayments) {
        derivedStateOf { allPayments.filter { it.deletedAt == null } }
    }
    val lifetimeRevenuePaise by remember(validPayments) {
        derivedStateOf { validPayments.sumOf { it.amountPaise } }
    }
    val lifetimePaymentsCount = validPayments.size
    val collectedTodayPaise by remember(validPayments, todayIso) {
        derivedStateOf { validPayments.filter { it.paidOn == todayIso }.sumOf { it.amountPaise } }
    }
    val monthExpensesPaise by remember(expenses, monthIso) {
        derivedStateOf {
            expenses.filter { it.deletedAt == null && it.date.startsWith(monthIso) }.sumOf { it.amountPaise }
        }
    }
    val netMonthPaise = collectedPaise - monthExpensesPaise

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
    val seasonIcon = when (season) {
        HeaderSeason.WINTER -> Icons.Rounded.AcUnit
        HeaderSeason.NEW_YEAR -> Icons.Rounded.AutoAwesome
        HeaderSeason.SUMMER -> Icons.Rounded.WbSunny
        HeaderSeason.MONSOON -> Icons.Rounded.WaterDrop
        HeaderSeason.SPRING_HOLI, HeaderSeason.FESTIVE_DIWALI -> Icons.Rounded.AutoAwesome
    }

    val bounceTransition = rememberInfiniteTransition(label = "scrollCue")
    val cueOffsetY by bounceTransition.animateFloat(
        initialValue = 0f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cueArrowBounce"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        if (!c.isDark) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFDCEBF8).copy(alpha = 0.55f), Color.Transparent)
                        )
                    )
            )
        }

        GentlePullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                contentPadding = PaddingValues(bottom = 36.dp)
            ) {
            // ================================================================
            // ABOVE THE FOLD — CLEAN, CALM & EASY FOR AN AUTO DRIVER
            // ================================================================
            item(key = "seasonal_header") {
                SeasonalFestivalHeader(cornerRadius = 26.dp, season = season) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showProfileDialog = true
                                    }
                                    .padding(end = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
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
                                        text = "$todayLabel • ${if (selectedTrip == TripType.MORNING) "Morning" else "Return"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "Hi, $driverFirstName",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.2).sp
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.2f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = seasonIcon,
                                            contentDescription = null,
                                            tint = Color(0xFFD7ECFF),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = season.badgeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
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
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("home_sync_chip")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsNone,
                                            contentDescription = "Sync status",
                                            tint = Color.White,
                                            modifier = Modifier.size(21.dp)
                                        )
                                        if (hasAlertDot) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(top = 12.dp, end = 12.dp)
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(c.accent)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Compact Search & Route Map bar
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenSearch()
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("home_search_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 15.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = c.obsidian.copy(alpha = 0.72f),
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "Search student or phone…",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                                    color = Color(0xFF6B6B68),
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
                                    color = Color(0xFFF1F1ED),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Map,
                                            contentDescription = "Route Map",
                                            tint = c.obsidian,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (announcementText.isNotBlank()) {
                item(key = "announcement") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        LiveAnnouncementBanner(text = announcementText)
                    }
                }
            }
            if (subscriptionEval.isReadOnly) {
                item(key = "readonly_banner") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        SubscriptionReadOnlyBanner(
                            eval = subscriptionEval,
                            onOpenSubscription = onOpenSubscription
                        )
                    }
                }
            }

            if (activeStudents.isEmpty()) {
                item(key = "empty_state") {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Rounded.DirectionsBus,
                            title = "No students yet",
                            subtitle = "Add your first student to start quick one-tap attendance and fee tracking.",
                            actionLabel = "Add student",
                            onAction = onAddStudent
                        )
                    }
                }
                item(key = "home_referral_empty") {
                    CurvedScrollReveal(listState = listState, itemKey = "home_referral_empty", curveDirection = 1f) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            LiveReferralBannerCard(
                                referralCode = referralCode,
                                walletBalancePaise = walletBalancePaise,
                                directReferrals = directReferrals,
                                hideAmounts = hideAmounts,
                                onOpenRefer = onOpenReferAndEarn
                            )
                        }
                    }
                }
            } else {
                // 1. PRIMARY DRIVER CARD — EASY ONE-TAP ATTENDANCE RIGHT ON HOME
                item(key = "quick_attendance_card") {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, c.cardBorder),
                        shadowElevation = if (c.isDark) 0.dp else 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("home_quick_attendance_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Top row: Trip selector pills (big & easy to tap)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PulsingStatusDot(
                                        color = if (selectedTrip == TripType.MORNING) c.green else c.amber,
                                        size = 9.dp
                                    )
                                    Text(
                                        text = "Today Attendance",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "$markedCount/${activeStudents.size}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (unmarkedCount == 0) c.green else c.accent
                                )
                            }

                            // Big Morning / Return toggle pills
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (c.isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF3F3EF))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                TripSegmentButton(
                                    label = "Morning",
                                    selected = selectedTrip == TripType.MORNING,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedTrip = TripType.MORNING
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_trip_morning")
                                )
                                TripSegmentButton(
                                    label = "Return",
                                    selected = selectedTrip == TripType.RETURN,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedTrip = TripType.RETURN
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_trip_return")
                                )
                            }

                            // Progress bar + live micro counts
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (c.isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFECECE7))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(tripProgress.coerceAtLeast(0.03f))
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (unmarkedCount == 0) c.green else c.accent)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Present $presentCount  •  Absent $absentCount",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (unmarkedCount == 0) "All done ✓" else "$unmarkedCount left",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (unmarkedCount == 0) c.green else c.blue
                                    )
                                }
                            }

                            // Compact Quick-Mark student rows (48dp big P / A buttons!)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                quickRoster.forEach { stu ->
                                    val status = statusByStudentId[stu.id]
                                    QuickAttendanceRow(
                                        student = stu,
                                        status = status,
                                        enabled = !subscriptionEval.isReadOnly,
                                        onMarkPresent = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onMarkAttendance(stu, selectedTrip, AttendanceStatus.PRESENT)
                                        },
                                        onMarkAbsent = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onMarkAttendance(stu, selectedTrip, AttendanceStatus.ABSENT)
                                        },
                                        onOpenStudent = { onOpenStudentDetail(stu.id) }
                                    )
                                }
                            }

                            // Primary driver action row: All Present + Full List
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onMarkAllPresent(selectedTrip)
                                    },
                                    enabled = !subscriptionEval.isReadOnly && unmarkedCount > 0,
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (!subscriptionEval.isReadOnly && unmarkedCount > 0) c.green else c.greenBg,
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(48.dp)
                                        .testTag("home_mark_all_present_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DoneAll,
                                            contentDescription = null,
                                            tint = if (!subscriptionEval.isReadOnly && unmarkedCount > 0) Color.White else c.green,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.size(6.dp))
                                        Text(
                                            text = if (unmarkedCount == 0) "All Marked" else "All Present",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (!subscriptionEval.isReadOnly && unmarkedCount > 0) Color.White else c.green,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenTrip(selectedTrip)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, c.cardBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("home_start_attendance_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "Full List",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. ONLY 2 BIG, ESSENTIAL THUMB ACTIONS ABOVE THE FOLD
                item(key = "essential_actions_row") {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BigDriverActionButton(
                            label = "Collect Fee",
                            caption = if (hideAmounts) "Tap to view" else "${displayDueRows.size} due",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            containerColor = c.accent,
                            contentColor = Color.White,
                            onClick = onOpenFees,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_collect_fee_btn")
                        )
                        BigDriverActionButton(
                            label = "Route Map",
                            caption = "${activeStudents.size} stops",
                            icon = Icons.Rounded.Map,
                            containerColor = if (c.isDark) MaterialTheme.colorScheme.surfaceVariant else c.obsidian,
                            contentColor = Color.White,
                            onClick = onOpenRouteMap,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_route_map_btn")
                        )
                    }
                }

                // 3. Subtle scroll indicator hinting earnings, wallet & dues below
                item(key = "scroll_more_cue") {
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            border = BorderStroke(0.8.dp, c.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Scroll for earnings, wallet & dues",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = c.accent,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .graphicsLayer {
                                            translationY = if (reduced) 0f else cueOffsetY * density
                                        }
                                )
                            }
                        }
                    }
                }

                // ================================================================
                // BELOW THE FOLD — SLIDE-UP & CURVED MOTION ON SCROLL
                // ================================================================

                // 4. Ember Gradient Fees Hero Card
                item(key = "ember_hero_card") {
                    Spacer(Modifier.height(18.dp))
                    CurvedScrollReveal(listState = listState, itemKey = "ember_hero_card", curveDirection = 1f) {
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
                }

                // 5. Lifetime Revenue & Monthly Net Profit Strip
                item(key = "lifetime_revenue_strip") {
                    Spacer(Modifier.height(12.dp))
                    CurvedScrollReveal(listState = listState, itemKey = "lifetime_revenue_strip", curveDirection = -1f) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CompactStatCard(
                                label = "Lifetime Revenue",
                                value = if (hideAmounts) "₹ ••••" else MoneyAndDates.formatPaise(lifetimeRevenuePaise),
                                caption = if (collectedTodayPaise > 0L && !hideAmounts) {
                                    "Today +${MoneyAndDates.formatPaise(collectedTodayPaise)}"
                                } else {
                                    "$lifetimePaymentsCount payment(s)"
                                },
                                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                                tint = c.green,
                                tintBg = c.greenBg,
                                onClick = onOpenReports,
                                modifier = Modifier.weight(1f)
                            )
                            CompactStatCard(
                                label = "Month Net Profit",
                                value = if (hideAmounts) "₹ ••••" else MoneyAndDates.formatPaise(netMonthPaise),
                                caption = if (hideAmounts) "Expenses hidden" else "Spent ${MoneyAndDates.formatPaise(monthExpensesPaise)}",
                                icon = Icons.Rounded.LocalGasStation,
                                tint = if (netMonthPaise >= 0L) c.blue else c.red,
                                tintBg = if (netMonthPaise >= 0L) c.blueBg else c.redBg,
                                onClick = onOpenExpenses,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 6. Live Animated Refer & Earn + Wallet Card
                item(key = "live_referral_banner") {
                    Spacer(Modifier.height(12.dp))
                    CurvedScrollReveal(listState = listState, itemKey = "live_referral_banner", curveDirection = 1f) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            LiveReferralBannerCard(
                                referralCode = referralCode,
                                walletBalancePaise = walletBalancePaise,
                                directReferrals = directReferrals,
                                hideAmounts = hideAmounts,
                                onOpenRefer = onOpenReferAndEarn
                            )
                        }
                    }
                }

                // 7. More Tools Grid (tucked safely below fold)
                item(key = "more_tools_row") {
                    Spacer(Modifier.height(16.dp))
                    CurvedScrollReveal(listState = listState, itemKey = "more_tools_row", curveDirection = -1f) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "More Tools",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuickActionSquircleTile(
                                    label = "Students",
                                    icon = Icons.Rounded.Groups,
                                    iconTint = c.accent,
                                    iconBg = c.accentSoft,
                                    onClick = onOpenStudents,
                                    modifier = Modifier.weight(1f)
                                )
                                QuickActionSquircleTile(
                                    label = "Expenses",
                                    icon = Icons.Rounded.LocalGasStation,
                                    iconTint = c.red,
                                    iconBg = c.redBg,
                                    onClick = onOpenExpenses,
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
                    }
                }

                // 8. Overdue / Upcoming Dues (curvy slide-up cards)
                if (displayDueRows.isNotEmpty()) {
                    item(key = "active_dues_header") {
                        Spacer(Modifier.height(18.dp))
                        CurvedScrollReveal(listState = listState, itemKey = "active_dues_header", curveDirection = 1f) {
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
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "View All ›",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onOpenFees() }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }

                    displayDueRows.take(5).forEachIndexed { idx, row ->
                        val itemKey = "due_card_${row.studentId}_${row.month}"
                        item(key = itemKey) {
                            val stu = studentById[row.studentId]
                            CurvedScrollReveal(
                                listState = listState,
                                itemKey = itemKey,
                                curveDirection = if (idx % 2 == 0) 1f else -1f
                            ) {
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenStudentDetail(row.studentId)
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, c.cardBorder),
                                    shadowElevation = if (c.isDark) 0.dp else 1.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(if (row.isOverdue) c.redBg else c.accentSoft),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = row.studentName.trim().take(2).uppercase(),
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = if (row.isOverdue) c.red else c.accent
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                                Text(
                                                    text = row.studentName,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = row.billingCycleLabel.ifBlank { row.month },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = if (hideAmounts) "₹ •••" else MoneyAndDates.formatPaise(row.totalDuePaise),
                                                    style = MaterialTheme.typography.titleSmall.copy(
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
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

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

/**
 * GPU-accelerated scroll-linked reveal with slide-up, gentle curved horizontal arc,
 * subtle micro-tilt, and scale settle. Zero recomposition jank during scroll.
 */
@Composable
private fun CurvedScrollReveal(
    listState: LazyListState,
    itemKey: Any,
    curveDirection: Float = 1f,
    content: @Composable () -> Unit
) {
    val reduced = LocalReducedMotion.current
    val density = LocalDensity.current

    val rawProgress by remember(listState, itemKey) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val viewportHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).coerceAtLeast(1)
            val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemKey }
            if (itemInfo == null) {
                0f
            } else {
                val itemTop = (itemInfo.offset - layoutInfo.viewportStartOffset).toFloat()
                // Reveal smoothly as the card enters the lower 28%..92% of the screen
                val startOffset = viewportHeight * 1.02f
                val endOffset = viewportHeight * 0.62f
                ((startOffset - itemTop) / (startOffset - endOffset)).coerceIn(0f, 1f)
            }
        }
    }

    val easedProgress by animateFloatAsState(
        targetValue = if (reduced) 1f else rawProgress,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
        label = "curvedReveal_$itemKey"
    )

    Box(
        modifier = Modifier.graphicsLayer {
            val t = if (reduced) 1f else easedProgress.coerceIn(0f, 1f)
            val inv = 1f - t
            val eased = 1f - inv * inv * inv
            val arc = sin(t * PI).toFloat()
            transformOrigin = TransformOrigin(0.5f, 1f)
            alpha = 0.15f + 0.85f * eased
            translationY = (1f - eased) * with(density) { 54.dp.toPx() }
            translationX = arc * curveDirection * with(density) { 14.dp.toPx() }
            rotationZ = (1f - eased) * curveDirection * 1.6f
            val sc = 0.93f + 0.07f * eased
            scaleX = sc
            scaleY = sc
        }
    ) {
        content()
    }
}

@Composable
private fun TripSegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    val bg by animateColorAsState(
        targetValue = if (selected) c.accent else Color.Transparent,
        animationSpec = tween(220),
        label = "tripSegBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "tripSegFg"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickAttendanceRow(
    student: StudentEntity,
    status: String?,
    enabled: Boolean,
    onMarkPresent: () -> Unit,
    onMarkAbsent: () -> Unit,
    onOpenStudent: () -> Unit
) {
    val c = LocalSchoolAutoColors.current
    val isPresent = status == AttendanceStatus.PRESENT.code.uppercase()
    val isAbsent = status == AttendanceStatus.ABSENT.code.uppercase()
    val isLeave = status == AttendanceStatus.LEAVE.code.uppercase()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (c.isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else Color(0xFFF8F8F5),
        border = BorderStroke(
            1.dp,
            when {
                isPresent -> c.green.copy(alpha = 0.35f)
                isAbsent -> c.red.copy(alpha = 0.35f)
                else -> c.cardBorder
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenStudent)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isPresent -> c.greenBg
                                isAbsent -> c.redBg
                                isLeave -> c.amberBg
                                else -> c.accentSoft
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = student.name.trim().take(2).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = when {
                            isPresent -> c.green
                            isAbsent -> c.red
                            isLeave -> c.amber
                            else -> c.accent
                        }
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isPresent -> "Present"
                            isAbsent -> "Absent"
                            isLeave -> "On Leave"
                            student.pickupPoint.isNotBlank() -> student.pickupPoint
                            else -> "Stop #${student.routeOrder}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isPresent -> c.green
                            isAbsent -> c.red
                            isLeave -> c.amber
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Big 48dp one-tap Present button
            Surface(
                onClick = onMarkPresent,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                color = if (isPresent) c.green else c.greenBg,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("home_quick_present_${student.id}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = isPresent,
                        transitionSpec = {
                            (fadeIn(tween(140)) + slideInVertically { it / 2 }) togetherWith
                                (fadeOut(tween(100)) + slideOutVertically { -it / 2 })
                        },
                        label = "quickPresentAnim"
                    ) { checked ->
                        if (checked) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Marked present",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        } else {
                            Text(
                                text = "P",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = c.green
                            )
                        }
                    }
                }
            }

            // Big 48dp one-tap Absent button
            Surface(
                onClick = onMarkAbsent,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                color = if (isAbsent) c.red else c.redBg,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("home_quick_absent_${student.id}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = isAbsent,
                        transitionSpec = {
                            (fadeIn(tween(140)) + slideInVertically { it / 2 }) togetherWith
                                (fadeOut(tween(100)) + slideOutVertically { -it / 2 })
                        },
                        label = "quickAbsentAnim"
                    ) { checked ->
                        if (checked) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Marked absent",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        } else {
                            Text(
                                text = "A",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = c.red
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BigDriverActionButton(
    label: String,
    caption: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        shadowElevation = 2.dp,
        modifier = modifier.height(60.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CompactStatCard(
    label: String,
    value: String,
    caption: String,
    icon: ImageVector,
    tint: Color,
    tintBg: Color,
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
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.cardBorder),
        shadowElevation = if (c.isDark) 0.dp else 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(tintBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
