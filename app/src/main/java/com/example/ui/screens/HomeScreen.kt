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
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WorkspacePremium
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
import com.example.domain.IntentHelpers
import com.example.domain.InvoiceLedgerRow
import com.example.domain.MoneyAndDates
import com.example.domain.QrCardRenderer
import com.example.domain.SubscriptionEvaluation
import com.example.domain.SyncStatusState
import com.example.domain.TemplateFormatter
import com.example.domain.TemplateType
import com.example.domain.TripType
import com.example.ui.components.AnimatedAutoEmptyState
import com.example.ui.components.AnimatedMoneyText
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
import java.time.LocalTime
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
    activePlanName: String = ""
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val lang = LocalAppLanguage.current
    val reduced = LocalReducedMotion.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showProfileDialog by remember { mutableStateOf(false) }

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
    val currentPresentCount = currentTripRecs.count { it.status.equals(AttendanceStatus.PRESENT.code, true) }
    val nextStudent = remember(activeStudents, currentMarkedIds) {
        activeStudents.firstOrNull { it.id !in currentMarkedIds }
    }

    val primaryPhoneByStudent = remember(guardians) {
        guardians.groupBy { it.studentId }.mapValues { (_, list) ->
            (list.firstOrNull { it.isPrimary } ?: list.firstOrNull())?.phone.orEmpty()
        }
    }

    val monthIso = remember { MoneyAndDates.currentMonthIso() }
    val collectedPaise = remember(currentMonthLedger) { currentMonthLedger.sumOf { it.paidThisMonthPaise } }
    val pendingPaise = remember(currentMonthLedger) { currentMonthLedger.sumOf { it.totalDuePaise.coerceAtLeast(0L) } }
    val totalBilledPaise = remember(currentMonthLedger) {
        currentMonthLedger.sumOf { (it.netAmountPaise + it.carryForwardPaise).coerceAtLeast(0L) }
    }
    val monthExpensesPaise = remember(expenses, monthIso) {
        expenses.filter { it.date.startsWith(monthIso) }.sumOf { it.amountPaise }
    }
    val netProfitPaise = collectedPaise - monthExpensesPaise
    val overdueRows = remember(currentMonthLedger) {
        currentMonthLedger.filter { it.totalDuePaise > 0L }.sortedByDescending { it.totalDuePaise }.take(8)
    }

    val greeting = remember {
        val h = LocalTime.now().hour
        when {
            h < 12 -> "Good morning"
            h < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val todayDisplay = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, dd MMM", Locale.ENGLISH))
    }

    val cleanBrand = customAppName.trim()
    val hasCustomBrand = cleanBrand.isNotEmpty() && !cleanBrand.equals("AutoSaathi", ignoreCase = true)
    val headlineTitle = when {
        hasCustomBrand -> cleanBrand
        !driver?.name.isNullOrBlank() -> driver!!.name
        else -> "AutoSaathi"
    }

    val syncSpin = rememberInfiniteTransition(label = "homeSyncSpin")
    val syncRotation by syncSpin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "syncRot"
    )

    val tripProgressRaw = if (activeStudents.isEmpty()) 0f else (currentMarkedCount.toFloat() / activeStudents.size.toFloat()).coerceIn(0f, 1f)
    val tripProgress by animateFloatAsState(
        targetValue = tripProgressRaw,
        animationSpec = tween(if (reduced) 0 else 700, easing = FastOutSlowInEasing),
        label = "tripProgress"
    )

    val schoolMap = remember(schools) { schools.associateBy { it.id } }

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Fresh Minimal Header
            item {
                StaggeredReveal(index = 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .clickable { showProfileDialog = true }
                                .testTag("home_avatar_edit_button")
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_driver_avatar_1797938752188),
                                contentDescription = s.profileTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(c.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit profile",
                                    tint = c.onAccent,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "$greeting • $todayDisplay",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = "AutoSaathi",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (subscriptionEval.isTrial) c.amberBg else c.greenBg
                                ) {
                                    Text(
                                        text = when {
                                            subscriptionEval.isTrial -> "TRIAL"
                                            activePlanName.isNotBlank() -> activePlanName.trim().uppercase()
                                            else -> "ACTIVE"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.sp
                                        ),
                                        color = if (subscriptionEval.isTrial) c.amber else c.green,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = headlineTitle,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.3).sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val sub = buildList {
                                if (hasCustomBrand && !driver?.name.isNullOrBlank()) add(driver!!.name)
                                if (!driver?.vehicleNo.isNullOrBlank()) add(driver!!.vehicleNo)
                            }.joinToString(" • ")
                            if (sub.isNotBlank()) {
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }

                        // Compact Sync Status Button
                        val syncDotColor = when {
                            syncStatus.lastError != null -> c.red
                            syncStatus.isSyncing -> c.blue
                            !syncStatus.isOnline -> MaterialTheme.colorScheme.onSurfaceVariant
                            syncStatus.pendingCount > 0 -> c.amber
                            else -> c.green
                        }
                        Surface(
                            onClick = onOpenSyncSheet,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.size(48.dp).testTag("home_sync_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when {
                                        syncStatus.isSyncing -> Icons.Rounded.Sync
                                        !syncStatus.isOnline -> Icons.Rounded.CloudOff
                                        else -> Icons.Rounded.CloudDone
                                    },
                                    contentDescription = "Cloud sync",
                                    tint = syncDotColor,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .graphicsLayer {
                                            rotationZ = if (syncStatus.isSyncing && !reduced) syncRotation else 0f
                                        }
                                )
                            }
                        }

                        Surface(
                            onClick = onOpenRouteMap,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.size(48.dp).testTag("home_map_icon_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Map,
                                    contentDescription = "Live Route Map",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Renewal / Expiry Countdown Banner (or slim active trial pill)
            item {
                val showUrgentBanner = subscriptionEval.isReadOnly ||
                    subscriptionEval.status.name == "GRACE" ||
                    subscriptionEval.expiresSoon
                if (showUrgentBanner) {
                    SubscriptionReadOnlyBanner(
                        eval = subscriptionEval,
                        onOpenSubscription = onOpenSubscription
                    )
                } else if (subscriptionEval.isTrial) {
                    Surface(
                        onClick = onOpenSubscription,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Trial active • ${subscriptionEval.daysRemaining} day(s) remaining",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Plans",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 3. Modern Trip Command Dashboard Card
            if (activeStudents.isEmpty()) {
                item {
                    StaggeredReveal(index = 1) {
                        AnimatedAutoEmptyState(
                            title = "Ready for your first trip!",
                            subtitle = "Add your school auto students once and track daily trips, attendance & fees effortlessly.",
                            actionLabel = s.addStudent,
                            onAction = onAddStudent
                        )
                    }
                }
            } else {
                item {
                    StaggeredReveal(index = 1) {
                        val isMorning = currentTrip == TripType.MORNING
                        val tripTitle = if (isMorning) "Morning Pickup" else "Return Drop"
                        val allMarked = currentMarkedCount >= activeStudents.size

                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = Color(0xFF0F172A),
                            shadowElevation = 10.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier.background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF0F172A),
                                            Color(0xFF1E293B)
                                        )
                                    )
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    // Top Row: Progress Ring + Status
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(82.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                                drawArc(
                                                    color = Color.White.copy(alpha = 0.14f),
                                                    startAngle = -90f,
                                                    sweepAngle = 360f,
                                                    useCenter = false,
                                                    style = stroke
                                                )
                                                drawArc(
                                                    color = if (allMarked) Color(0xFF10B981) else c.accent,
                                                    startAngle = -90f,
                                                    sweepAngle = 360f * tripProgress,
                                                    useCenter = false,
                                                    style = stroke
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = "${(tripProgress * 100).toInt()}%",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "$currentMarkedCount/${activeStudents.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFCBD5E1)
                                                )
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isMorning) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                                                    contentDescription = null,
                                                    tint = c.accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = tripTitle.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 1.sp
                                                    ),
                                                    color = c.accent
                                                )
                                            }
                                            Text(
                                                text = if (allMarked) "All students marked!" else "${activeStudents.size - currentMarkedCount} student(s) left",
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                color = Color.White
                                            )
                                            Text(
                                                text = "$currentPresentCount present • ${if (otherTrip == TripType.MORNING) "Morning" else "Return"}: $otherMarkedCount/${activeStudents.size}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF94A3B8)
                                            )
                                        }
                                    }

                                    // Next Stop Spotlight
                                    if (nextStudent != null) {
                                        Surface(
                                            onClick = { onOpenStudentDetail(nextStudent.id) },
                                            shape = RoundedCornerShape(18.dp),
                                            color = Color.White.copy(alpha = 0.08f),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(c.accent.copy(alpha = 0.2f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "#${nextStudent.routeOrder}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = c.accent
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "NEXT: ${nextStudent.name}",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val stopText = nextStudent.pickupPoint.ifBlank {
                                                        schoolMap[nextStudent.schoolId]?.name ?: "Tap to view student"
                                                    }
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.LocationOn,
                                                            contentDescription = null,
                                                            tint = Color(0xFF94A3B8),
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Text(
                                                            text = stopText,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color(0xFFCBD5E1),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                val phone = primaryPhoneByStudent[nextStudent.id].orEmpty()
                                                if (phone.isNotBlank()) {
                                                    IconButton(
                                                        onClick = { IntentHelpers.openDialer(context, phone) },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.Call,
                                                            contentDescription = "Call parent",
                                                            tint = Color(0xFF34D399)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Dual Action Row: Primary Trip CTA + Other Trip Switch
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            onClick = { onOpenTrip(currentTrip) },
                                            shape = RoundedCornerShape(16.dp),
                                            color = c.accent,
                                            modifier = Modifier
                                                .weight(1.45f)
                                                .height(52.dp)
                                                .testTag("home_start_trip_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (allMarked) Icons.Rounded.CheckCircle else Icons.Rounded.DirectionsCar,
                                                    contentDescription = null,
                                                    tint = c.onAccent,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = when {
                                                        allMarked -> "Review Trip"
                                                        currentMarkedCount > 0 -> "Continue Trip"
                                                        else -> "Take Attendance"
                                                    },
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = c.onAccent,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Surface(
                                            onClick = { onOpenTrip(otherTrip) },
                                            shape = RoundedCornerShape(16.dp),
                                            color = Color.White.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(52.dp)
                                                .testTag("home_other_trip_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (otherTrip == TripType.MORNING) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = if (otherTrip == TripType.MORNING) "Morning" else "Return",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                    maxLines = 1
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

            // 4. 2x2 Monthly Finance Bento Grid
            item {
                StaggeredReveal(index = 2) {
                    val collectionPct = if (totalBilledPaise > 0L) {
                        ((collectedPaise * 100L) / totalBilledPaise).coerceIn(0L, 100L).toInt()
                    } else 0
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "This Month",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "$collectionPct% collected",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = c.green
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BentoKpiTile(
                                title = "Collected",
                                amountPaise = collectedPaise,
                                caption = "${currentMonthLedger.count { it.paidThisMonthPaise > 0 }} paid",
                                icon = Icons.Rounded.AccountBalanceWallet,
                                tint = c.green,
                                tintBg = c.greenBg,
                                onClick = onOpenFees,
                                modifier = Modifier.weight(1f)
                            )
                            BentoKpiTile(
                                title = "Pending",
                                amountPaise = pendingPaise,
                                caption = "${overdueRows.size} due",
                                icon = Icons.Rounded.Schedule,
                                tint = if (pendingPaise > 0L) c.amber else c.green,
                                tintBg = if (pendingPaise > 0L) c.amberBg else c.greenBg,
                                onClick = onOpenReminders,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BentoKpiTile(
                                title = "Expenses",
                                amountPaise = monthExpensesPaise,
                                caption = "${expenses.count { it.date.startsWith(monthIso) }} entries",
                                icon = Icons.Rounded.ReceiptLong,
                                tint = c.blue,
                                tintBg = c.blueBg,
                                onClick = onOpenExpenses,
                                modifier = Modifier.weight(1f)
                            )
                            BentoKpiTile(
                                title = "Net Profit",
                                amountPaise = netProfitPaise,
                                caption = "${activeStudents.size} active students",
                                icon = Icons.Rounded.TrendingUp,
                                tint = if (netProfitPaise >= 0L) c.green else c.red,
                                tintBg = if (netProfitPaise >= 0L) c.greenBg else c.redBg,
                                onClick = onOpenReports,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 5. Overdue Fees Horizontal Spotlight
            if (overdueRows.isNotEmpty()) {
                item {
                    StaggeredReveal(index = 3) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Pending Fees (${overdueRows.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenReminders() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "Remind all",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(overdueRows, key = { it.invoiceId }) { row ->
                                    Surface(
                                        onClick = onOpenFees,
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, c.cardBorder),
                                        modifier = Modifier.width(236.dp)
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
                                                Text(
                                                    text = row.studentName,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Surface(shape = RoundedCornerShape(999.dp), color = c.redBg) {
                                                    Text(
                                                        text = MoneyAndDates.formatPaise(row.totalDuePaise),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = c.red,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = row.primaryParentName.ifBlank { row.schoolName.ifBlank { "Parent" } },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                val phone = row.primaryWhatsapp.ifBlank { row.primaryParentPhone }
                                                IconButton(
                                                    onClick = { if (phone.isNotBlank()) IntentHelpers.openDialer(context, phone) },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(c.greenBg)
                                                ) {
                                                    Icon(Icons.Rounded.Call, contentDescription = "Call", tint = c.green, modifier = Modifier.size(19.dp))
                                                }
                                                IconButton(
                                                    onClick = {
                                                        val msg = TemplateFormatter.format(
                                                            TemplateFormatter.defaultTemplate(TemplateType.REMINDER, lang),
                                                            parent = row.primaryParentName.ifBlank { row.studentName },
                                                            student = row.studentName,
                                                            month = row.billingCycleLabel,
                                                            due = MoneyAndDates.formatPaise(row.totalDuePaise),
                                                            upi = driver?.upiId.orEmpty()
                                                        )
                                                        IntentHelpers.openWhatsAppDraft(context, phone, msg)
                                                    },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(c.blueBg)
                                                ) {
                                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = "Remind", tint = c.blue, modifier = Modifier.size(19.dp))
                                                }
                                                IconButton(
                                                    onClick = {
                                                        if (!allowQrShare) {
                                                            onOpenSubscription()
                                                            return@IconButton
                                                        }
                                                        val upi = driver?.upiId.orEmpty()
                                                        if (upi.isBlank()) {
                                                            showProfileDialog = true
                                                            return@IconButton
                                                        }
                                                        val accentInt = c.accent.toArgb()
                                                        val onAccentInt = c.onAccent.toArgb()
                                                        val msg = TemplateFormatter.format(
                                                            TemplateFormatter.defaultTemplate(TemplateType.REMINDER, lang),
                                                            parent = row.primaryParentName.ifBlank { row.studentName },
                                                            student = row.studentName,
                                                            month = row.billingCycleLabel,
                                                            due = MoneyAndDates.formatPaise(row.totalDuePaise),
                                                            upi = upi
                                                        )
                                                        scope.launch {
                                                            val file = withContext(Dispatchers.IO) {
                                                                QrCardRenderer.renderPaymentCardPng(
                                                                    context = context,
                                                                    driverName = driver?.name.orEmpty(),
                                                                    studentName = row.studentName,
                                                                    billingCycleLabel = row.billingCycleLabel,
                                                                    upiId = upi,
                                                                    amountPaise = row.totalDuePaise,
                                                                    accentColorInt = accentInt,
                                                                    onAccentColorInt = onAccentInt,
                                                                    customBrandName = customAppName
                                                                )
                                                            }
                                                            if (file != null) {
                                                                IntentHelpers.shareQrImageToWhatsApp(context, phone, msg, file)
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                                ) {
                                                    Icon(Icons.Rounded.QrCode2, contentDescription = "Share QR", tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(19.dp))
                                                }
                                                Surface(
                                                    onClick = onOpenFees,
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = c.accent,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Rounded.Payment, contentDescription = "Collect", tint = c.onAccent, modifier = Modifier.size(19.dp))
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

            // 6. Clean Quick Actions Grid
            item {
                StaggeredReveal(index = 4) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Quick Actions",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionTile(
                                label = "Add Student",
                                icon = Icons.Rounded.PersonAdd,
                                tint = MaterialTheme.colorScheme.primary,
                                bg = MaterialTheme.colorScheme.primaryContainer,
                                onClick = onAddStudent,
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                label = "Students",
                                icon = Icons.Rounded.Group,
                                tint = c.blue,
                                bg = c.blueBg,
                                onClick = onOpenStudents,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionTile(
                                label = "Expenses",
                                icon = Icons.Rounded.ReceiptLong,
                                tint = c.amber,
                                bg = c.amberBg,
                                onClick = onOpenExpenses,
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                label = "Reports",
                                icon = Icons.Rounded.Assessment,
                                tint = c.green,
                                bg = c.greenBg,
                                onClick = onOpenReports,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(10.dp)) }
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

@Composable
private fun BentoKpiTile(
    title: String,
    amountPaise: Long,
    caption: String,
    icon: ImageVector,
    tint: Color,
    tintBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = modifier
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tintBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
                }
            }
            AnimatedMoneyText(
                amountPaise = amountPaise,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = modifier.height(60.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
