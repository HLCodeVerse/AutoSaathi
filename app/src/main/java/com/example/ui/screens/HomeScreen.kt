package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.AnimatedAutoEmptyState
import com.example.ui.components.AnimatedMoneyText
import com.example.ui.components.CurvedHeroWaveHeader
import com.example.ui.components.DriverProfileEditDialog
import com.example.ui.components.LiveAnnouncementBanner
import com.example.ui.components.PastelKpiCard
import com.example.ui.components.QuickActionPastelTile
import com.example.ui.components.StaggeredReveal
import com.example.ui.components.SubscriptionReadOnlyBanner
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val lang = LocalAppLanguage.current
    val reduced = LocalReducedMotion.current

    var showProfileDialog by remember { mutableStateOf(false) }

    val activeStudents = remember(students) { students.filter { it.active }.sortedBy { it.routeOrder } }
    val schoolMap = remember(schools) { schools.associateBy { it.id } }
    val currentTrip = remember { MoneyAndDates.recommendedTripNow() }
    val otherTrip = if (currentTrip == TripType.MORNING) TripType.RETURN else TripType.MORNING

    val currentTripRecs = remember(todayAttendance, currentTrip) {
        todayAttendance.filter { it.trip.equals(currentTrip.code, ignoreCase = true) }
    }
    val currentMarkedIds = remember(currentTripRecs) { currentTripRecs.map { it.studentId }.toSet() }
    val currentMarkedCount = currentTripRecs.size.coerceAtMost(activeStudents.size)
    val presentTodayCount = currentTripRecs.count { it.status.equals(AttendanceStatus.PRESENT.code, true) }
    val absentTodayCount = currentTripRecs.count { it.status.equals(AttendanceStatus.ABSENT.code, true) }
    val nextStudent = remember(activeStudents, currentMarkedIds) {
        activeStudents.firstOrNull { it.id !in currentMarkedIds }
    }
    val nextSchool = remember(nextStudent, schoolMap, schools) {
        nextStudent?.schoolId?.let { schoolMap[it] } ?: schools.firstOrNull()
    }

    val collectedPaise = remember(currentMonthLedger) { currentMonthLedger.sumOf { it.paidThisMonthPaise } }
    val pendingPaise = remember(currentMonthLedger) { currentMonthLedger.sumOf { it.totalDuePaise.coerceAtLeast(0L) } }
    val totalBilledPaise = remember(currentMonthLedger) {
        currentMonthLedger.sumOf { (it.netAmountPaise + it.carryForwardPaise).coerceAtLeast(0L) }
    }
    val overdueCount = remember(currentMonthLedger) { currentMonthLedger.count { it.totalDuePaise > 0L } }
    val collectionPct = if (totalBilledPaise > 0L) {
        ((collectedPaise * 100L) / totalBilledPaise).coerceIn(0L, 100L).toInt()
    } else 0
    val barProgress by animateFloatAsState(
        targetValue = (collectionPct / 100f).coerceIn(0f, 1f),
        animationSpec = tween(if (reduced) 0 else 650, easing = FastOutSlowInEasing),
        label = "homeCollectionBar"
    )

    val cleanBrand = customAppName.trim()
    val brandLabel = cleanBrand.ifBlank { "AutoSaathi" }
    val driverDisplayName = driver?.name?.trim().orEmpty().ifBlank { "Auto Driver" }

    val syncSpin = rememberInfiniteTransition(label = "homeSyncSpin")
    val syncRotation by syncSpin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "syncRot"
    )

    val lastMarkedLabel = remember(currentTripRecs) {
        val ts = currentTripRecs.maxOfOrNull { it.markedAt }
        if (ts != null && ts > 0L) {
            Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH))
        } else {
            LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH))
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
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Curved Hero Wave Header + Overlapping Driver Profile Card
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CurvedHeroWaveHeader(
                        brandName = brandLabel,
                        tagline = "Safe Ride • Happy Kids",
                        extraBottomPadding = 44.dp,
                        badgeCount = overdueCount,
                        badgeIcon = Icons.Rounded.Notifications,
                        badgeContentDescription = "Pending fee reminders",
                        onBadgeClick = onOpenReminders,
                        trailingActions = {
                            Surface(
                                onClick = onOpenSyncSheet,
                                shape = RoundedCornerShape(999.dp),
                                color = c.heroContent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, c.heroContent.copy(alpha = 0.18f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_sync_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            syncStatus.isSyncing -> Icons.Rounded.Sync
                                            !syncStatus.isOnline -> Icons.Rounded.CloudOff
                                            else -> Icons.Rounded.CloudDone
                                        },
                                        contentDescription = "Cloud sync",
                                        tint = c.heroContent,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .graphicsLayer {
                                                rotationZ = if (syncStatus.isSyncing && !reduced) syncRotation else 0f
                                            }
                                    )
                                    Text(
                                        text = lang.code.uppercase(Locale.ENGLISH),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = c.heroContent
                                    )
                                }
                            }
                        }
                    )

                    // Overlapping Driver Profile Card matching reference mockup
                    Surface(
                        onClick = { showProfileDialog = true },
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, c.cardBorder),
                        shadowElevation = if (c.isDark) 0.dp else 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .offset(y = (-26).dp)
                            .testTag("home_avatar_edit_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(modifier = Modifier.size(60.dp)) {
                                Image(
                                    painter = painterResource(R.drawable.dvr),
                                    contentDescription = s.profileTitle,
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.TopCenter,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(c.accentSoft)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(if (subscriptionEval.isReadOnly) c.red else c.green)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = driverDisplayName,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Driver • $brandLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = c.blueBg
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DirectionsCar,
                                            contentDescription = null,
                                            tint = c.blue,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = driver?.vehicleNo?.trim().orEmpty().ifBlank { "Add vehicle no." },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = c.blue,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            val pillBg = when {
                                subscriptionEval.isReadOnly -> c.redBg
                                subscriptionEval.isTrial && hasPendingSubscriptionPayment -> c.amberBg
                                subscriptionEval.isTrial -> c.amberBg
                                else -> c.greenBg
                            }
                            val pillFg = when {
                                subscriptionEval.isReadOnly -> c.red
                                subscriptionEval.isTrial -> c.amber
                                else -> c.green
                            }
                            val pillLabel = when {
                                subscriptionEval.isReadOnly -> "Expired"
                                subscriptionEval.isTrial && hasPendingSubscriptionPayment -> "Pending"
                                subscriptionEval.isTrial -> "Trial"
                                activePlanName.isNotBlank() -> activePlanName.trim()
                                else -> "Active"
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = pillBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (subscriptionEval.isReadOnly) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = pillFg,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = pillLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = pillFg,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pull content comfortably beneath the overlapping profile card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .offset(y = (-22).dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Live DB-driven Announcement Banner (from Settings Studio)
                    if (announcementText.isNotBlank()) {
                        LiveAnnouncementBanner(text = announcementText)
                    }

                    // Urgent Renewal Banner (shown only when expired, grace, or expiring soon)
                    val showUrgentBanner = subscriptionEval.isReadOnly ||
                        subscriptionEval.status.name == "GRACE" ||
                        subscriptionEval.expiresSoon
                    if (showUrgentBanner) {
                        SubscriptionReadOnlyBanner(
                            eval = subscriptionEval,
                            onOpenSubscription = onOpenSubscription
                        )
                    }

                    // 2. 3-Column Soft Pastel KPI Row (Total Students | Present Today | Absent)
                    StaggeredReveal(index = 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PastelKpiCard(
                                value = activeStudents.size.toString(),
                                label = "Total Students",
                                icon = Icons.Rounded.Group,
                                tint = c.blue,
                                background = c.blueBg,
                                onClick = onOpenStudents,
                                modifier = Modifier.weight(1f)
                            )
                            PastelKpiCard(
                                value = presentTodayCount.toString(),
                                label = "Present Today",
                                icon = Icons.Rounded.CheckCircle,
                                tint = c.green,
                                background = c.greenBg,
                                onClick = { onOpenTrip(currentTrip) },
                                modifier = Modifier.weight(1f)
                            )
                            PastelKpiCard(
                                value = absentTodayCount.toString(),
                                label = "Absent",
                                icon = Icons.Rounded.ErrorOutline,
                                tint = c.red,
                                background = c.redBg,
                                onClick = { onOpenTrip(currentTrip) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 3. Next Trip Card (colored header bar + clean school/stop body)
                    if (activeStudents.isEmpty()) {
                        StaggeredReveal(index = 1) {
                            AnimatedAutoEmptyState(
                                title = "Ready for your first trip!",
                                subtitle = "Add your school auto students once and track daily trips, attendance & fees effortlessly.",
                                actionLabel = s.addStudent,
                                onAction = onAddStudent
                            )
                        }
                    } else {
                        StaggeredReveal(index = 1) {
                            val isMorning = currentTrip == TripType.MORNING
                            val allMarked = currentMarkedCount >= activeStudents.size
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, c.cardBorder),
                                shadowElevation = if (c.isDark) 0.dp else 4.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Colored Top Strip matching theme heroBanner
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(c.heroBanner)
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DirectionsCar,
                                                contentDescription = null,
                                                tint = c.heroContent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = if (isMorning) "Next Trip • Morning" else "Next Trip • Return",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = c.heroContent,
                                                maxLines = 1
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Schedule,
                                                contentDescription = null,
                                                tint = c.heroContent.copy(alpha = 0.9f),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "$currentMarkedCount/${activeStudents.size} done",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = c.heroContent
                                            )
                                        }
                                    }

                                    // School & Next Stop Body
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.img_walkthrough_route_1797938750582),
                                            contentDescription = "School route",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = if (allMarked) {
                                                    "All Students Marked"
                                                } else {
                                                    nextSchool?.name ?: nextStudent?.name ?: "School Route"
                                                },
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val subtitle = when {
                                                allMarked -> "${if (isMorning) "Morning" else "Return"} roll complete"
                                                !nextStudent?.pickupPoint.isNullOrBlank() -> nextStudent!!.pickupPoint
                                                !nextSchool?.address.isNullOrBlank() -> nextSchool!!.address
                                                else -> nextStudent?.name.orEmpty()
                                            }
                                            if (subtitle.isNotBlank()) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.LocationOn,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = subtitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = c.blueBg
                                                ) {
                                                    Text(
                                                        text = if (allMarked) "$presentTodayCount present" else "Stop #${nextStudent?.routeOrder ?: 1}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = c.blue,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        maxLines = 1
                                                    )
                                                }
                                                Surface(
                                                    onClick = { onOpenTrip(otherTrip) },
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    modifier = Modifier.testTag("home_other_trip_button")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (otherTrip == TripType.MORNING) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Text(
                                                            text = if (otherTrip == TripType.MORNING) "Morning" else "Return",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Surface(
                                            onClick = { onOpenTrip(currentTrip) },
                                            shape = RoundedCornerShape(999.dp),
                                            color = c.accent,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("home_start_trip_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = if (allMarked) "Review" else "View",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = c.onAccent,
                                                    maxLines = 1
                                                )
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                                    contentDescription = null,
                                                    tint = c.onAccent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Quick Actions — 3x2 Soft Pastel Grid matching reference mockup
                    StaggeredReveal(index = 2) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = c.amber,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Quick Actions",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenStudents() }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "See All",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                QuickActionPastelTile(
                                    label = "Attendance",
                                    icon = Icons.Rounded.CalendarMonth,
                                    tint = c.blue,
                                    background = c.blueBg,
                                    onClick = { onOpenTrip(currentTrip) },
                                    modifier = Modifier.weight(1f)
                                )
                                QuickActionPastelTile(
                                    label = "Manage Fees",
                                    icon = Icons.Rounded.ReceiptLong,
                                    tint = c.green,
                                    background = c.greenBg,
                                    onClick = onOpenFees,
                                    modifier = Modifier.weight(1f)
                                )
                                QuickActionPastelTile(
                                    label = "Expenses",
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    tint = c.amber,
                                    background = c.amberBg,
                                    onClick = onOpenExpenses,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                QuickActionPastelTile(
                                    label = "Route Map",
                                    icon = Icons.Rounded.Map,
                                    tint = c.red,
                                    background = c.redBg,
                                    onClick = onOpenRouteMap,
                                    modifier = Modifier.weight(1f)
                                )
                                QuickActionPastelTile(
                                    label = "Send Message",
                                    icon = Icons.Rounded.Message,
                                    tint = c.green,
                                    background = c.greenBg,
                                    onClick = onOpenReminders,
                                    modifier = Modifier.weight(1f)
                                )
                                QuickActionPastelTile(
                                    label = "View Reports",
                                    icon = Icons.Rounded.Assessment,
                                    tint = c.blue,
                                    background = c.blueBg,
                                    onClick = onOpenReports,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // 5. Compact Monthly Fee Summary Strip
                    Surface(
                        onClick = onOpenFees,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, c.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Collected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    AnimatedMoneyText(
                                        amountPaise = collectedPaise,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = c.green
                                    )
                                }
                                Surface(shape = RoundedCornerShape(999.dp), color = c.greenBg) {
                                    Text(
                                        text = "$collectionPct%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = c.green,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Pending ($overdueCount)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    AnimatedMoneyText(
                                        amountPaise = pendingPaise,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (pendingPaise > 0L) c.red else c.green
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(c.cardBorder.copy(alpha = 0.7f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(barProgress.coerceAtLeast(if (collectedPaise > 0L) 0.04f else 0f))
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(c.green)
                                )
                            }
                        }
                    }

                    // 6. Recent Activity Row matching mockup
                    StaggeredReveal(index = 3) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = "Recent Activity",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenTrip(currentTrip) }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "See All",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = { if (overdueCount > 0 && currentMarkedCount == 0) onOpenReminders() else onOpenTrip(currentTrip) },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, c.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(if (currentMarkedCount > 0) c.greenBg else c.blueBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (currentMarkedCount > 0) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = if (currentMarkedCount > 0) c.green else c.blue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (currentMarkedCount > 0) "Attendance Marked" else "Trip Ready",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (currentMarkedCount > 0) {
                                                "$presentTodayCount present • ${nextSchool?.name ?: brandLabel}"
                                            } else {
                                                "${activeStudents.size} students scheduled today"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = lastMarkedLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 7. Bottom Subscription Plan Banner matching mockup (uses current theme hero colors!)
                    StaggeredReveal(index = 4) {
                        val isExpired = subscriptionEval.isReadOnly
                        val planTitle = when {
                            isExpired -> "Plan Expired"
                            subscriptionEval.isTrial -> "Free Trial Active"
                            activePlanName.isNotBlank() -> "$activePlanName Active"
                            else -> "Active Membership"
                        }
                        val validText = when {
                            isExpired -> "Tap Manage Plan to unlock"
                            subscriptionEval.expiryEpochMs != null ->
                                "Valid till: ${MoneyAndDates.formatTimestamp(subscriptionEval.expiryEpochMs).substringBefore(',')}"
                            else -> "${subscriptionEval.daysRemaining} day(s) remaining"
                        }
                        Surface(
                            onClick = onOpenSubscription,
                            shape = RoundedCornerShape(20.dp),
                            color = if (isExpired) c.redBg else c.heroBanner,
                            border = BorderStroke(1.dp, if (isExpired) c.red.copy(alpha = 0.3f) else Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_manage_plan_banner")
                        ) {
                            val fg = if (isExpired) c.red else c.heroContent
                            val btnBg = when {
                                isExpired -> c.red
                                c.heroBanner == c.accent -> c.heroContent
                                else -> c.accent
                            }
                            val btnFg = when {
                                isExpired -> Color.White
                                c.heroBanner == c.accent -> c.heroBanner
                                else -> c.onAccent
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.img_pro_crown_1797938749535),
                                    contentDescription = planTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = planTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = validText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = fg.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = btnBg,
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = if (isExpired) "Renew" else "Manage",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = btnFg,
                                            maxLines = 1
                                        )
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = btnFg,
                                            modifier = Modifier.size(14.dp)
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

    if (showProfileDialog) {
        DriverProfileEditDialog(
            currentName = driver?.name.orEmpty(),
            currentPhone = driver?.phone.orEmpty(),
            currentVehicleNo = driver?.vehicleNo.orEmpty(),
            currentUpiId = driver?.upiId.orEmpty(),
            currentCustomAppName = customAppName,
            onDismiss = { showProfileDialog = false },
            onSave = onSaveProfile,
            onSaveCustomAppName = onSaveCustomAppName
        )
    }
}
