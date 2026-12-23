package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.R
import com.example.data.local.AttendanceEntity
import com.example.data.local.DriverEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.StopCoord
import com.example.data.local.StudentEntity
import com.example.domain.IntentHelpers
import com.example.domain.InvoiceLedgerRow
import com.example.domain.MoneyAndDates
import com.example.domain.SubscriptionAccessStatus
import com.example.domain.SubscriptionEvaluation
import com.example.domain.SyncStatusState
import com.example.domain.TemplateFormatter
import com.example.domain.TemplateType
import com.example.domain.TripType
import com.example.ui.components.AiInsightCard
import com.example.ui.components.AnimatedAutoEmptyState
import com.example.ui.components.AnimatedMoneyText
import com.example.ui.components.AutoSaathiCard
import com.example.ui.components.BigPrimaryButton
import com.example.ui.components.DriverProfileEditDialog
import com.example.ui.components.StaggeredReveal
import com.example.ui.components.SubscriptionReadOnlyBanner
import com.example.ui.components.SyncStatusBanner
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings
import androidx.compose.ui.graphics.toArgb
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.runtime.rememberCoroutineScope
import com.example.domain.QrCardRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.absoluteValue

private enum class HomeHeroSlide {
    TRIP,
    MONEY,
    DUE_ALERT,
    ROUTE
}

@Composable
fun HomeScreen(
    driver: DriverEntity?,
    schools: List<SchoolEntity>,
    students: List<StudentEntity>,
    todayAttendance: List<AttendanceEntity>,
    recentAttendance: List<AttendanceEntity> = emptyList(),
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
    hasGeminiKey: Boolean = false,
    aiQuickInsight: String? = null,
    aiInsightBusy: Boolean = false,
    onRefreshAiInsight: () -> Unit = {},
    onOpenAiSheet: () -> Unit = {},
    allowQrShare: Boolean = true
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
        todayAttendance.filter { it.trip == currentTrip.code }
    }
    val otherTripRecs = remember(todayAttendance, otherTrip) {
        todayAttendance.filter { it.trip == otherTrip.code }
    }
    val currentMarkedIds = remember(currentTripRecs) { currentTripRecs.map { it.studentId }.toSet() }
    val currentMarkedCount = currentTripRecs.size.coerceAtMost(activeStudents.size)
    val otherMarkedCount = otherTripRecs.size.coerceAtMost(activeStudents.size)
    val nextStudent = remember(activeStudents, currentMarkedIds) {
        activeStudents.firstOrNull { it.id !in currentMarkedIds }
    }

    val monthCollected = currentMonthLedger.sumOf { it.paidThisMonthPaise }
    val monthPending = currentMonthLedger.sumOf { it.totalDuePaise.coerceAtLeast(0L) }
    val todayDay = remember { LocalDate.now().dayOfMonth }
    val dueDateRows = remember(currentMonthLedger, todayDay) {
        currentMonthLedger
            .filter { it.totalDuePaise > 0L && todayDay >= it.dueDay }
            .sortedByDescending { todayDay - it.dueDay }
    }
    val dueTotalPaise = dueDateRows.sumOf { it.totalDuePaise }
    val unpaidParentsCount = currentMonthLedger.count { it.totalDuePaise > 0L }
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

    val heroSlides = remember(activeStudents.isNotEmpty(), dueDateRows.isNotEmpty()) {
        buildList {
            if (activeStudents.isNotEmpty()) add(HomeHeroSlide.TRIP)
            if (dueDateRows.isNotEmpty()) add(HomeHeroSlide.DUE_ALERT)
            add(HomeHeroSlide.MONEY)
            add(HomeHeroSlide.ROUTE)
        }
    }
    val pagerState = rememberPagerState(pageCount = { heroSlides.size })

    // Gentle auto-advance on hero slider unless reduced motion or dragging
    LaunchedEffect(heroSlides.size, reduced, pagerState.isScrollInProgress) {
        if (!reduced && heroSlides.size > 1 && !pagerState.isScrollInProgress) {
            delay(5500L)
            val next = (pagerState.currentPage + 1) % heroSlides.size
            pagerState.animateScrollToPage(next)
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Compact Header with Driver Portrait Avatar, Greeting, Date, Route Map & Cloud Sync
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { showEditProfile = true },
                        shape = CircleShape,
                        border = BorderStroke(2.5.dp, c.accent),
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
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Quick Live Map Button
                    Surface(
                        onClick = onOpenRouteMap,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_top_map_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Map,
                                contentDescription = s.routeMapTitle,
                                tint = c.blue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Cloud Sync Icon w/ pending badge
                    Box(contentAlignment = Alignment.Center) {
                        IconButton(
                            onClick = onSyncNow,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_sync_icon_button")
                        ) {
                            val syncIcon = when {
                                syncStatus.isSyncing -> Icons.Rounded.Sync
                                !syncStatus.isOnline -> Icons.Rounded.CloudOff
                                syncStatus.pendingCount > 0 -> Icons.Rounded.CloudUpload
                                else -> Icons.Rounded.CloudDone
                            }
                            val syncTint = when {
                                syncStatus.lastError != null -> c.red
                                syncStatus.pendingCount > 0 -> c.amber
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
                                color = if (syncStatus.lastError != null) c.red else c.amber,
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

            // Sync Failure Banner ONLY
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SyncStatusBanner(syncState = syncStatus, onSyncNow = onSyncNow, showOnlyOnFailure = true)
                }
            }

            // Animated Trial / Membership Purchase Promo Banner (always visible during trial/grace!)
            if (showTrialPromo) {
                item {
                    StaggeredReveal(index = 0) {
                        AnimatedTrialPromoCard(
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

            // 2. Hero Swipeable Slider (Current Trip, Due Alert, Money Donut, Route Map)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        pageSpacing = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_hero_pager")
                    ) { page ->
                        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                        val cardScale = if (reduced) 1f else lerp(1f, 0.94f, pageOffset.coerceIn(0f, 1f))
                        val cardAlpha = if (reduced) 1f else lerp(1f, 0.78f, pageOffset.coerceIn(0f, 1f))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = cardScale
                                    scaleY = cardScale
                                    alpha = cardAlpha
                                }
                        ) {
                            when (heroSlides[page]) {
                                HomeHeroSlide.TRIP -> IllustratedTripHeroCard(
                                    tripType = currentTrip,
                                    markedCount = currentMarkedCount,
                                    totalCount = activeStudents.size,
                                    nextStudent = nextStudent,
                                    reduced = reduced,
                                    onStartClick = { onOpenTrip(currentTrip) }
                                )
                                HomeHeroSlide.DUE_ALERT -> DueDateHeroSlideCard(
                                    dueCount = dueDateRows.size,
                                    dueTotalPaise = dueTotalPaise,
                                    onRemindAll = onOpenReminders,
                                    onOpenFees = onOpenFees
                                )
                                HomeHeroSlide.MONEY -> HomeMoneyDonutCard(
                                    monthLabel = MoneyAndDates.formatMonthLabel(MoneyAndDates.currentMonthIso(), lang),
                                    collectedPaise = monthCollected,
                                    pendingPaise = monthPending,
                                    reduced = reduced,
                                    onClick = onOpenFees
                                )
                                HomeHeroSlide.ROUTE -> RoutePreviewSlideCard(
                                    pinnedCount = pinnedStopsCount,
                                    totalCount = totalStopsCount,
                                    onOpenMap = onOpenRouteMap
                                )
                            }
                        }
                    }

                    // Animated Sliding Indicator Pills
                    if (heroSlides.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(heroSlides.size) { idx ->
                                val selected = idx == pagerState.currentPage
                                val pillW by animateDpAsState(
                                    targetValue = if (selected) 24.dp else 8.dp,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    label = "homeDotW"
                                )
                                val pillColor by animateColorAsState(
                                    targetValue = if (selected) c.accent else MaterialTheme.colorScheme.outlineVariant,
                                    animationSpec = tween(220),
                                    label = "homeDotColor"
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(8.dp)
                                        .width(pillW)
                                        .clip(CircleShape)
                                        .background(pillColor)
                                )
                            }
                        }
                    }
                }
            }

            // Live Gemini AI Insight Banner (taps to open AI chat or key setup)
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    AiInsightCard(
                        hasApiKey = hasGeminiKey,
                        insightText = aiQuickInsight,
                        busy = aiInsightBusy,
                        onRefresh = onRefreshAiInsight,
                        onOpenChat = onOpenAiSheet
                    )
                }
            }

            // Empty state prompt when no students added yet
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
                // 3. Slim Other Trip Quick Switch Row
                item {
                    StaggeredReveal(index = 1) {
                        AutoSaathiCard(
                            onClick = { onOpenTrip(otherTrip) },
                            cornerRadius = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("home_other_trip_row")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(62.dp)
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (otherTrip == TripType.MORNING) Icons.Rounded.WbSunny else Icons.Rounded.WbTwilight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Text(
                                    text = if (otherTrip == TripType.MORNING) s.morningTrip else s.returnTrip,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$otherMarkedCount/${activeStudents.size}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (otherMarkedCount >= activeStudents.size && activeStudents.isNotEmpty()) c.green else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 4. Horizontal Slider of Students Who Reached Their Fee Due Date!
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = c.red,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = s.dueDateTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = c.red
                                ) {
                                    Text(
                                        text = "${dueDateRows.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
                                DueStudentSliderCard(
                                    row = row,
                                    daysLate = daysLate,
                                    showQr = !driver?.upiId.isNullOrBlank(),
                                    onCall = {
                                        if (row.primaryParentPhone.isNotBlank()) {
                                            IntentHelpers.openDialer(context, row.primaryParentPhone)
                                        }
                                    },
                                    onWhatsApp = {
                                        val msg = TemplateFormatter.format(
                                            template = TemplateFormatter.defaultTemplate(TemplateType.REMINDER, lang),
                                            parent = row.primaryParentName,
                                            student = row.studentName,
                                            month = row.billingCycleLabel.ifBlank { MoneyAndDates.formatMonthLabel(row.month, lang) },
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
                                    onCollect = onOpenFees
                                )
                            }
                        }
                    }
                }
            } else if (unpaidParentsCount > 0) {
                // Compact Needs Action pill card when unpaid students exist (not yet overdue)
                item {
                    AutoSaathiCard(
                        onClick = onOpenReminders,
                        containerColor = c.amberBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("home_needs_action_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = c.amber)
                            Text(
                                text = s.unpaidParentsFmt.format(unpaidParentsCount),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = onOpenReminders,
                                shape = RoundedCornerShape(12.dp),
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

            // 5. Easy-Access Quick Tiles (Add Student, Live Map, Expenses, Reports)
            item {
                StaggeredReveal(index = 2) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = s.quickActions,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HomeUtilityTile(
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
                            HomeUtilityTile(
                                label = s.routeMapTitle,
                                icon = Icons.Rounded.Map,
                                iconBg = c.blueBg,
                                iconTint = c.blue,
                                onClick = onOpenRouteMap,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_tile_route_map")
                            )
                            HomeUtilityTile(
                                label = s.expensesShort,
                                icon = Icons.Rounded.LocalGasStation,
                                iconBg = c.amberBg,
                                iconTint = c.amber,
                                onClick = onOpenExpenses,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_tile_expenses")
                            )
                            HomeUtilityTile(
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
private fun AnimatedTrialPromoCard(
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

    val pulseTransition = rememberInfiniteTransition(label = "promoPulse")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )
    val crownScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crownScale"
    )

    val borderAlpha = if (reduced) 0.9f else glowAlpha

    Surface(
        onClick = onBuyClick,
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 2.dp,
                color = c.accent.copy(alpha = borderAlpha),
                shape = RoundedCornerShape(24.dp)
            )
            .testTag("home_trial_promo_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF1F222A), Color(0xFF2E2610))
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .graphicsLayer {
                            if (!reduced) {
                                scaleX = crownScale
                                scaleY = crownScale
                            }
                        }
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_pro_crown_1797938749535),
                        contentDescription = s.promoTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = c.accent
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = c.onAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = s.promoTrialBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = c.onAccent
                            )
                        }
                    }
                    Text(
                        text = s.promoTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    onClick = onBuyClick,
                    shape = RoundedCornerShape(14.dp),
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
}

@Composable
private fun IllustratedTripHeroCard(
    tripType: TripType,
    markedCount: Int,
    totalCount: Int,
    nextStudent: StudentEntity?,
    reduced: Boolean,
    onStartClick: () -> Unit
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val isComplete = totalCount > 0 && markedCount >= totalCount
    val targetFraction = if (totalCount > 0) (markedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
    val animFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (reduced) tween(0) else tween(700, easing = FastOutSlowInEasing),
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
        color = Color(0xFF1A1D24),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .testTag("home_current_trip_card")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Generated auto illustration backdrop
            Image(
                painter = painterResource(R.drawable.img_auto_hero_1797938750239),
                contentDescription = tripLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // High-contrast warm dark scrim so text stays crystal clear outdoors
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xE817191F),
                                Color(0xCC17191F),
                                Color(0xF017191F)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = s.currentTrip,
                            style = MaterialTheme.typography.labelMedium,
                            color = c.accent
                        )
                        Text(
                            text = tripLabel,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isComplete) c.green else Color.White.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "$markedCount/$totalCount",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Moving auto icon progress bar
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp),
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

                // Next stop hint
                if (isComplete) {
                    Text(
                        text = s.tripCompleted,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF86EFAC)
                    )
                } else if (nextStudent != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Place, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = buildString {
                                append(s.nextStop)
                                append(": ")
                                append(nextStudent.name)
                                if (nextStudent.pickupPoint.isNotBlank()) {
                                    append(" • ")
                                    append(nextStudent.pickupPoint)
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
private fun DueDateHeroSlideCard(
    dueCount: Int,
    dueTotalPaise: Long,
    onRemindAll: () -> Unit,
    onOpenFees: () -> Unit
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    Surface(
        onClick = onOpenFees,
        shape = RoundedCornerShape(26.dp),
        color = c.redBg,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(c.red.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = c.red)
                }
                Column {
                    Text(
                        text = s.dueDateTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.red
                    )
                    Text(
                        text = s.dueStudentsCountFmt.format(dueCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            AnimatedMoneyText(
                amountPaise = dueTotalPaise,
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                color = c.red
            )
            BigPrimaryButton(
                text = s.remindAll,
                icon = Icons.Rounded.NotificationsActive,
                containerColor = c.red,
                contentColor = Color.White,
                onClick = onRemindAll
            )
        }
    }
}

@Composable
private fun RoutePreviewSlideCard(
    pinnedCount: Int,
    totalCount: Int,
    onOpenMap: () -> Unit
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    Surface(
        onClick = onOpenMap,
        shape = RoundedCornerShape(26.dp),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .testTag("home_route_slide_card")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(R.drawable.img_walkthrough_route_1797938750582),
                contentDescription = s.routePreviewTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0x5517191F), Color(0xCC17191F))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = c.accent
                ) {
                    Text(
                        text = s.routePreviewSubFmt.format(pinnedCount, totalCount),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.onAccent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = s.routePreviewTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    BigPrimaryButton(
                        text = s.openLiveMap,
                        icon = Icons.Rounded.Map,
                        containerColor = c.accent,
                        contentColor = c.onAccent,
                        onClick = onOpenMap
                    )
                }
            }
        }
    }
}

@Composable
private fun DueStudentSliderCard(
    row: InvoiceLedgerRow,
    daysLate: Int,
    showQr: Boolean,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onSendQr: () -> Unit,
    onCollect: () -> Unit
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    AutoSaathiCard(
        onClick = onCollect,
        cornerRadius = 22.dp,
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
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
private fun HomeMoneyDonutCard(
    monthLabel: String,
    collectedPaise: Long,
    pendingPaise: Long,
    reduced: Boolean,
    onClick: () -> Unit
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val total = (collectedPaise + pendingPaise).coerceAtLeast(0L)
    val targetFrac = if (total > 0L) (collectedPaise.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    val animFrac by animateFloatAsState(
        targetValue = targetFrac,
        animationSpec = if (reduced) tween(0) else tween(800, easing = FastOutSlowInEasing),
        label = "moneyDonut"
    )
    val pct = (targetFrac * 100f).toInt()
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    AutoSaathiCard(
        onClick = onClick,
        cornerRadius = 26.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .testTag("home_money_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(104.dp)) {
                    val strokeW = 14.dp.toPx()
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
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (total > 0L && pct >= 80) c.green else MaterialTheme.colorScheme.onSurface
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${s.moneySummary} • $monthLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Column {
                    Text(
                        text = s.collected,
                        style = MaterialTheme.typography.labelSmall,
                        color = c.green
                    )
                    AnimatedMoneyText(
                        amountPaise = collectedPaise,
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = c.green
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${s.pending}:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = MoneyAndDates.formatPaise(pendingPaise),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (pendingPaise > 0L) c.red else c.green,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeUtilityTile(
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
        cornerRadius = 20.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 14.dp),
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
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
