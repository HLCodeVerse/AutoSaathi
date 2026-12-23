package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.AttendanceEntity
import com.example.data.local.GuardianEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.StudentEntity
import com.example.domain.AttendanceStatus
import com.example.domain.IntentHelpers
import com.example.domain.MoneyAndDates
import com.example.domain.SubscriptionEvaluation
import com.example.domain.TripType
import com.example.ui.UndoAttendanceAction
import com.example.ui.components.AnimatedAutoEmptyState
import com.example.ui.components.CheckmarkConfettiOverlay
import com.example.ui.components.CurvedHeroWaveHeader
import com.example.ui.components.HeroPillButton
import com.example.ui.components.PastelKpiCard
import com.example.ui.components.StaggeredReveal
import com.example.ui.components.SubscriptionReadOnlyBanner
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import kotlin.math.roundToInt

private enum class AttendanceFilter(val label: String) {
    ALL("All"),
    UNMARKED("Pending"),
    PRESENT("Present"),
    ABSENT("Absent"),
    LEAVE("Leave")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AttendanceScreen(
    students: List<StudentEntity>,
    schools: List<SchoolEntity>,
    attendance: List<AttendanceEntity>,
    holidays: List<HolidayEntity>,
    selectedDate: String,
    selectedTrip: TripType,
    lastUndo: UndoAttendanceAction?,
    subscriptionEval: SubscriptionEvaluation,
    onSelectDate: (String) -> Unit,
    onSelectTrip: (TripType) -> Unit,
    onMark: (StudentEntity, AttendanceStatus) -> Unit,
    onMarkAllPresent: () -> Unit,
    onUndo: () -> Unit,
    onAddHoliday: (String, String, String?) -> Unit,
    onRemoveHoliday: (HolidayEntity) -> Unit,
    onOpenStudentDetail: (String) -> Unit,
    onAddStudent: () -> Unit,
    onOpenSubscription: () -> Unit,
    guardians: List<GuardianEntity> = emptyList()
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reduced = LocalReducedMotion.current
    val listState = rememberLazyListState()

    val activeStudents = remember(students) { students.filter { it.active }.sortedBy { it.routeOrder } }
    val statusByStudent = remember(attendance) { attendance.associateBy { it.studentId } }
    val schoolMap = remember(schools) { schools.associateBy { it.id } }
    val primaryPhoneByStudent = remember(guardians) {
        guardians.groupBy { it.studentId }.mapValues { (_, list) ->
            (list.firstOrNull { it.isPrimary } ?: list.firstOrNull())?.phone.orEmpty()
        }
    }
    val todayHolidays = remember(holidays, selectedDate) { holidays.filter { it.date == selectedDate } }

    val presentCount = statusByStudent.values.count { it.status == AttendanceStatus.PRESENT.code }
    val absentCount = statusByStudent.values.count { it.status == AttendanceStatus.ABSENT.code }
    val leaveCount = statusByStudent.values.count { it.status == AttendanceStatus.LEAVE.code }
    val markedCount = presentCount + absentCount + leaveCount
    val totalCount = activeStudents.size
    val isToday = selectedDate == MoneyAndDates.todayIso()

    var activeFilter by remember { mutableStateOf(AttendanceFilter.ALL) }
    var prevMarkedCount by remember(selectedDate, selectedTrip) { mutableIntStateOf(markedCount) }
    var showTripCompleteConfetti by remember { mutableStateOf(false) }
    var showHolidayDialog by remember { mutableStateOf(false) }

    val filteredStudents = remember(activeStudents, statusByStudent, activeFilter) {
        when (activeFilter) {
            AttendanceFilter.ALL -> activeStudents
            AttendanceFilter.UNMARKED -> activeStudents.filter { it.id !in statusByStudent }
            AttendanceFilter.PRESENT -> activeStudents.filter { statusByStudent[it.id]?.status == AttendanceStatus.PRESENT.code }
            AttendanceFilter.ABSENT -> activeStudents.filter { statusByStudent[it.id]?.status == AttendanceStatus.ABSENT.code }
            AttendanceFilter.LEAVE -> activeStudents.filter { statusByStudent[it.id]?.status == AttendanceStatus.LEAVE.code }
        }
    }

    LaunchedEffect(markedCount, totalCount) {
        if (totalCount > 0 && markedCount >= totalCount && prevMarkedCount < totalCount) {
            showTripCompleteConfetti = true
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        prevMarkedCount = markedCount
    }

    val progressRaw = if (totalCount == 0) 0f else (markedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    val progressAnim by animateFloatAsState(
        targetValue = progressRaw,
        animationSpec = tween(if (reduced) 0 else 500, easing = FastOutSlowInEasing),
        label = "attRing"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CurvedHeroWaveHeader(
                tagline = "Daily Roll & Trip Tracking",
                screenTitle = "Attendance",
                screenSubtitle = if (selectedTrip == TripType.MORNING) "Morning Pickup Roll" else "Return Drop Roll",
                screenIcon = Icons.Rounded.Schedule,
                extraBottomPadding = 28.dp,
                trailingActions = {
                    if (!isToday) {
                        HeroPillButton(
                            text = "Today",
                            onClick = { onSelectDate(MoneyAndDates.todayIso()) }
                        )
                    }
                    Surface(
                        onClick = { showHolidayDialog = true },
                        enabled = !subscriptionEval.isReadOnly,
                        shape = CircleShape,
                        color = c.heroContent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, c.heroContent.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("attendance_holiday_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.BeachAccess,
                                contentDescription = "Mark holiday",
                                tint = c.heroContent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            )
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Soft pastel 3-column KPI row (Present / Absent / Leave)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PastelKpiCard(
                            value = presentCount.toString(),
                            label = "Present",
                            icon = Icons.Rounded.CheckCircle,
                            tint = c.green,
                            background = c.greenBg,
                            onClick = { activeFilter = AttendanceFilter.PRESENT },
                            modifier = Modifier.weight(1f)
                        )
                        PastelKpiCard(
                            value = absentCount.toString(),
                            label = "Absent",
                            icon = Icons.Rounded.Close,
                            tint = c.red,
                            background = c.redBg,
                            onClick = { activeFilter = AttendanceFilter.ABSENT },
                            modifier = Modifier.weight(1f)
                        )
                        PastelKpiCard(
                            value = (totalCount - markedCount).coerceAtLeast(0).toString(),
                            label = "Pending",
                            icon = Icons.Rounded.Schedule,
                            tint = c.amber,
                            background = c.amberBg,
                            onClick = { activeFilter = AttendanceFilter.UNMARKED },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

            // 2. Date Selector Pill
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                val prev = LocalDate.parse(selectedDate).minusDays(1).toString()
                                onSelectDate(prev)
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = MoneyAndDates.formatDateLabel(selectedDate, lang),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            if (isToday) {
                                Text(
                                    text = "Today",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val next = LocalDate.parse(selectedDate).plusDays(1).toString()
                                onSelectDate(next)
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
                        }
                    }
                }
            }

            // 3. Animated Sliding Morning / Return Switcher
            item {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                        .padding(4.dp)
                ) {
                    val half = maxWidth / 2
                    val slideOffset by animateDpAsState(
                        targetValue = if (selectedTrip == TripType.RETURN) half else 0.dp,
                        animationSpec = if (reduced) tween(0) else spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "tripSlide"
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = c.accent,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .offset(x = slideOffset)
                            .width(half)
                            .fillMaxHeight()
                    ) {}
                    Row(modifier = Modifier.fillMaxSize()) {
                        TripSegmentTab(
                            label = "Morning",
                            icon = Icons.Rounded.WbSunny,
                            selected = selectedTrip == TripType.MORNING,
                            onClick = { onSelectTrip(TripType.MORNING) },
                            modifier = Modifier.weight(1f).testTag("trip_tab_morning")
                        )
                        TripSegmentTab(
                            label = "Return",
                            icon = Icons.Rounded.NightsStay,
                            selected = selectedTrip == TripType.RETURN,
                            onClick = { onSelectTrip(TripType.RETURN) },
                            modifier = Modifier.weight(1f).testTag("trip_tab_return")
                        )
                    }
                }
            }

            // Read-only / expiry warning
            item {
                SubscriptionReadOnlyBanner(
                    eval = subscriptionEval,
                    onOpenSubscription = onOpenSubscription
                )
            }

            // Holiday Banner
            if (todayHolidays.isNotEmpty()) {
                item {
                    todayHolidays.forEach { hol ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = c.amberBg,
                            border = BorderStroke(1.dp, c.amber.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.BeachAccess, contentDescription = null, tint = c.amber)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Holiday Marked",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = c.amber
                                    )
                                    Text(
                                        text = hol.reason.ifBlank { "No trip scheduled" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.amber.copy(alpha = 0.9f)
                                    )
                                }
                                if (!subscriptionEval.isReadOnly) {
                                    IconButton(
                                        onClick = { onRemoveHoliday(hol) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove holiday", tint = c.amber)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Compact KPI Progress Dashboard + Mark All Present Button
            if (activeStudents.isNotEmpty()) {
                item {
                    StaggeredReveal(index = 0) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    // Ring
                                    Box(
                                        modifier = Modifier.size(64.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val ringColor = if (markedCount >= totalCount) c.green else MaterialTheme.colorScheme.primary
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val st = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                            drawArc(
                                                color = c.cardBorder,
                                                startAngle = -90f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                style = st
                                            )
                                            drawArc(
                                                color = ringColor,
                                                startAngle = -90f,
                                                sweepAngle = 360f * progressAnim,
                                                useCenter = false,
                                                style = st
                                            )
                                        }
                                        Text(
                                            text = "$markedCount/$totalCount",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                                        )
                                    }

                                    // 3 Compact Counter Chips
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CountBadgeTile(
                                            label = "Present",
                                            count = presentCount,
                                            fg = c.green,
                                            bg = c.greenBg,
                                            modifier = Modifier.weight(1f)
                                        )
                                        CountBadgeTile(
                                            label = "Absent",
                                            count = absentCount,
                                            fg = c.red,
                                            bg = c.redBg,
                                            modifier = Modifier.weight(1f)
                                        )
                                        CountBadgeTile(
                                            label = "Leave",
                                            count = leaveCount,
                                            fg = c.amber,
                                            bg = c.amberBg,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                // Bold 1-Tap Mark All Present Button
                                if (!subscriptionEval.isReadOnly) {
                                    val allPresent = markedCount >= totalCount && presentCount == totalCount
                                    Surface(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onMarkAllPresent()
                                        },
                                        enabled = !allPresent,
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (allPresent) c.greenBg else c.green,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("attendance_mark_all_present_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = if (allPresent) Icons.Rounded.CheckCircle else Icons.Rounded.DoneAll,
                                                contentDescription = null,
                                                tint = if (allPresent) c.green else Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (allPresent) "Everyone Marked Present" else "Mark All Present",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (allPresent) c.green else Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Filter Chips Row
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AttendanceFilter.entries) { filter ->
                            val count = when (filter) {
                                AttendanceFilter.ALL -> activeStudents.size
                                AttendanceFilter.UNMARKED -> (activeStudents.size - markedCount).coerceAtLeast(0)
                                AttendanceFilter.PRESENT -> presentCount
                                AttendanceFilter.ABSENT -> absentCount
                                AttendanceFilter.LEAVE -> leaveCount
                            }
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = { Text("${filter.label} ($count)", fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
            }

            // 6. Student Attendance Cards
            if (activeStudents.isEmpty()) {
                item {
                    AnimatedAutoEmptyState(
                        title = "No students yet",
                        subtitle = "Add your students first to start taking morning and return attendance.",
                        actionLabel = s.addStudent,
                        onAction = onAddStudent
                    )
                }
            } else if (filteredStudents.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, c.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.EventBusy, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
                            Text(
                                text = "No students in \"${activeFilter.label}\"",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            TextButton(onClick = { activeFilter = AttendanceFilter.ALL }) {
                                Text("Show all students")
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(filteredStudents, key = { _, st -> st.id }) { _, student ->
                    val currentStatus = AttendanceStatus.fromCode(statusByStudent[student.id]?.status)
                    val schoolName = schoolMap[student.schoolId]?.name.orEmpty()
                    val phone = primaryPhoneByStudent[student.id].orEmpty()

                    ModernAttendanceStudentCard(
                        student = student,
                        schoolName = schoolName,
                        parentPhone = phone,
                        currentStatus = currentStatus,
                        readOnly = subscriptionEval.isReadOnly,
                        onMark = { status ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMark(student, status)
                        },
                        onCall = { if (phone.isNotBlank()) IntentHelpers.openDialer(context, phone) },
                        onOpenDetail = { onOpenStudentDetail(student.id) }
                    )
                }
            }
            }
        }

        // Floating Undo Snackbar Pill
        AnimatedVisibility(
            visible = lastUndo != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            lastUndo?.let { action ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF111827),
                    shadowElevation = 10.dp
                ) {
                    Row(
                        modifier = Modifier.padding(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Updated ${action.studentName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            onClick = onUndo,
                            shape = RoundedCornerShape(999.dp),
                            color = c.accent,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = c.onAccent, modifier = Modifier.size(16.dp))
                                Text("Undo", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = c.onAccent)
                            }
                        }
                    }
                }
            }
        }

        // Celebration overlay when 100% marked
        CheckmarkConfettiOverlay(
            visible = showTripCompleteConfetti,
            label = "All students marked!",
            onFinished = { showTripCompleteConfetti = false }
        )
    }

    if (showHolidayDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showHolidayDialog = false },
            title = { Text("Mark Holiday", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Mark ${MoneyAndDates.formatDateLabel(selectedDate, lang)} as a holiday for all students.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason (e.g. Festival, Rain)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddHoliday(selectedDate, reason.trim(), null)
                        showHolidayDialog = false
                    }
                ) {
                    Text("Save Holiday", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHolidayDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TripSegmentTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    val fg by animateColorAsState(
        targetValue = if (selected) c.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "tripTabFg"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                ),
                color = fg
            )
        }
    }
}

@Composable
private fun CountBadgeTile(
    label: String,
    count: Int,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = fg
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ModernAttendanceStudentCard(
    student: StudentEntity,
    schoolName: String,
    parentPhone: String,
    currentStatus: AttendanceStatus?,
    readOnly: Boolean,
    onMark: (AttendanceStatus) -> Unit,
    onCall: () -> Unit,
    onOpenDetail: () -> Unit
) {
    val c = LocalSchoolAutoColors.current
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }

    val statusColor by animateColorAsState(
        targetValue = when (currentStatus) {
            AttendanceStatus.PRESENT -> c.green
            AttendanceStatus.ABSENT -> c.red
            AttendanceStatus.LEAVE -> c.amber
            null -> c.cardBorder
        },
        animationSpec = tween(220),
        label = "stripeColor"
    )
    val cardBorderColor by animateColorAsState(
        targetValue = when (currentStatus) {
            AttendanceStatus.PRESENT -> c.green.copy(alpha = 0.35f)
            AttendanceStatus.ABSENT -> c.red.copy(alpha = 0.35f)
            AttendanceStatus.LEAVE -> c.amber.copy(alpha = 0.38f)
            null -> c.cardBorder
        },
        animationSpec = tween(220),
        label = "cardBorder"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
    ) {
        // Swipe Reveal Background
        val swipeBg = when {
            offsetX.value > 20f -> c.greenBg
            offsetX.value < -20f -> c.redBg
            else -> Color.Transparent
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(swipeBg)
                .padding(horizontal = 24.dp)
        ) {
            if (offsetX.value > 20f) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = c.green,
                    modifier = Modifier.align(Alignment.CenterStart).size(26.dp)
                )
            } else if (offsetX.value < -20f) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = null,
                    tint = c.red,
                    modifier = Modifier.align(Alignment.CenterEnd).size(26.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, cardBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .pointerInput(readOnly, student.id) {
                    if (readOnly) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                when {
                                    offsetX.value > 150f -> onMark(AttendanceStatus.PRESENT)
                                    offsetX.value < -150f -> onMark(AttendanceStatus.ABSENT)
                                }
                                offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                            }
                        },
                        onDragCancel = {
                            scope.launch { offsetX.animateTo(0f) }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                val target = (offsetX.value + dragAmount).coerceIn(-210f, 210f)
                                offsetX.snapTo(target)
                            }
                        }
                    )
                }
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                // Crisp vertical status accent stripe
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(126.dp)
                        .background(statusColor)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Student header row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDetail() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.size(46.dp)) {
                            val photo = student.photoPath?.let { File(it) }?.takeIf { it.exists() }
                            if (photo != null) {
                                AsyncImage(
                                    model = photo,
                                    contentDescription = student.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = student.name.trim().take(1).uppercase().ifBlank { "?" },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF0F172A),
                                modifier = Modifier
                                    .size(20.dp)
                                    .align(Alignment.BottomEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${student.routeOrder}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = c.accent
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = student.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = listOfNotNull(
                                student.pickupPoint.takeIf { it.isNotBlank() },
                                schoolName.takeIf { it.isNotBlank() },
                                student.studentClass.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (parentPhone.isNotBlank()) {
                            IconButton(
                                onClick = onCall,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(c.greenBg.copy(alpha = 0.7f))
                            ) {
                                Icon(
                                    Icons.Rounded.Call,
                                    contentDescription = "Call parent",
                                    tint = c.green,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    // 3-Way Tactile Attendance Action Buttons (all 48.dp height!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusActionPill(
                            label = "Present",
                            icon = Icons.Rounded.Check,
                            selected = currentStatus == AttendanceStatus.PRESENT,
                            selectedBg = c.green,
                            selectedFg = Color.White,
                            unselectedBg = c.greenBg.copy(alpha = 0.45f),
                            unselectedFg = c.green,
                            enabled = !readOnly,
                            onClick = { onMark(AttendanceStatus.PRESENT) },
                            modifier = Modifier.weight(1f).testTag("mark_present_${student.id}")
                        )
                        StatusActionPill(
                            label = "Absent",
                            icon = Icons.Rounded.Close,
                            selected = currentStatus == AttendanceStatus.ABSENT,
                            selectedBg = c.red,
                            selectedFg = Color.White,
                            unselectedBg = c.redBg.copy(alpha = 0.45f),
                            unselectedFg = c.red,
                            enabled = !readOnly,
                            onClick = { onMark(AttendanceStatus.ABSENT) },
                            modifier = Modifier.weight(1f).testTag("mark_absent_${student.id}")
                        )
                        StatusActionPill(
                            label = "Leave",
                            icon = Icons.Rounded.Schedule,
                            selected = currentStatus == AttendanceStatus.LEAVE,
                            selectedBg = c.amber,
                            selectedFg = Color(0xFF111827),
                            unselectedBg = c.amberBg.copy(alpha = 0.5f),
                            unselectedFg = c.amber,
                            enabled = !readOnly,
                            onClick = { onMark(AttendanceStatus.LEAVE) },
                            modifier = Modifier.weight(1f).testTag("mark_leave_${student.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusActionPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    selectedBg: Color,
    selectedFg: Color,
    unselectedBg: Color,
    unselectedFg: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val bg by animateColorAsState(
        targetValue = if (selected) selectedBg else unselectedBg,
        animationSpec = tween(if (reduced) 0 else 180),
        label = "pillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) selectedFg else unselectedFg,
        animationSpec = tween(if (reduced) 0 else 180),
        label = "pillFg"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected && !reduced) 1.03f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pillScale"
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, unselectedFg.copy(alpha = 0.25f)),
        shadowElevation = if (selected) 3.dp else 0.dp,
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
