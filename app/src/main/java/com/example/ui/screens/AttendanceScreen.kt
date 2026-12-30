package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.GentlePullToRefreshBox
import com.example.ui.components.SubscriptionReadOnlyBanner
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import kotlin.math.roundToInt

private enum class AttendanceFilter { ALL, UNMARKED, PRESENT, ABSENT, LEAVE }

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
    onAddHoliday: (date: String, reason: String, schoolId: String?) -> Unit,
    onRemoveHoliday: (HolidayEntity) -> Unit,
    onOpenStudentDetail: (String) -> Unit = {},
    onAddStudent: () -> Unit = {},
    onOpenSubscription: () -> Unit = {},
    guardians: List<GuardianEntity> = emptyList(),
    onDismissUndo: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val lang = LocalAppLanguage.current
    val reduced = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current

    val activeStudents = remember(students) { students.filter { it.active }.sortedBy { it.routeOrder } }
    val schoolMap = remember(schools) { schools.associateBy { it.id } }
    val phoneByStudent = remember(guardians) {
        guardians.groupBy { it.studentId }
            .mapValues { (_, list) -> (list.firstOrNull { it.isPrimary } ?: list.firstOrNull())?.phone.orEmpty() }
    }
    val statusByStudent = remember(attendance) {
        attendance.associate { it.studentId to AttendanceStatus.fromCode(it.status) }
    }
    val todayHolidays = remember(holidays, selectedDate) {
        holidays.filter { it.date == selectedDate }
    }

    val totalCount = activeStudents.size
    val presentCount = activeStudents.count { statusByStudent[it.id] == AttendanceStatus.PRESENT }
    val absentCount = activeStudents.count { statusByStudent[it.id] == AttendanceStatus.ABSENT }
    val leaveCount = activeStudents.count { statusByStudent[it.id] == AttendanceStatus.LEAVE }
    val markedCount = presentCount + absentCount + leaveCount
    val leftCount = (totalCount - markedCount).coerceAtLeast(0)
    val progressTarget = if (totalCount > 0) markedCount.toFloat() / totalCount.toFloat() else 0f
    val progressAnim by animateFloatAsState(
        targetValue = progressTarget.coerceIn(0f, 1f),
        animationSpec = tween(if (reduced) 0 else 450, easing = FastOutSlowInEasing),
        label = "attProgress"
    )

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(AttendanceFilter.ALL) }
    var showTripCompleteConfetti by remember { mutableStateOf(false) }
    var showHolidayDialog by remember { mutableStateOf(false) }
    var prevMarkedCount by remember { mutableIntStateOf(markedCount) }
    val listState = rememberLazyListState()

    val isToday = remember(selectedDate) { selectedDate == MoneyAndDates.todayIso() }

    LaunchedEffect(markedCount, totalCount) {
        if (totalCount > 0 && markedCount == totalCount && prevMarkedCount < totalCount) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            showTripCompleteConfetti = true
        }
        prevMarkedCount = markedCount
    }

    val filteredStudents by remember(activeStudents, statusByStudent, activeFilter, searchQuery, schoolMap) {
        derivedStateOf {
            activeStudents.filter { st ->
                val stStatus = statusByStudent[st.id]
                val matchesFilter = when (activeFilter) {
                    AttendanceFilter.ALL -> true
                    AttendanceFilter.UNMARKED -> stStatus == null
                    AttendanceFilter.PRESENT -> stStatus == AttendanceStatus.PRESENT
                    AttendanceFilter.ABSENT -> stStatus == AttendanceStatus.ABSENT
                    AttendanceFilter.LEAVE -> stStatus == AttendanceStatus.LEAVE
                }
                val q = searchQuery.trim()
                val matchesQuery = q.isEmpty() ||
                    st.name.contains(q, ignoreCase = true) ||
                    st.pickupPoint.contains(q, ignoreCase = true) ||
                    st.studentClass.contains(q, ignoreCase = true) ||
                    schoolMap[st.schoolId]?.name.orEmpty().contains(q, ignoreCase = true)
                matchesFilter && matchesQuery
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Editorial Top Bar
            EditorialTopBar(
                title = "Attendance",
                subtitle = "${if (selectedTrip == TripType.MORNING) "Morning" else "Return"} roll call",
                countBadge = "$markedCount/$totalCount",
                onBack = onBack,
                trailing = {
                    if (!isToday) {
                        Surface(
                            onClick = { onSelectDate(MoneyAndDates.todayIso()) },
                            shape = RoundedCornerShape(999.dp),
                            color = c.accentSoft,
                            border = BorderStroke(1.dp, c.accentBorder),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Today",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { showHolidayDialog = true },
                        enabled = !subscriptionEval.isReadOnly,
                        modifier = Modifier.testTag("attendance_holiday_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.BeachAccess,
                                    contentDescription = "Mark holiday",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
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
                    state = listState,
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                // Read-only / expiry warning
                if (subscriptionEval.isReadOnly || subscriptionEval.expiresSoon) {
                    item {
                        SubscriptionReadOnlyBanner(
                            eval = subscriptionEval,
                            onOpenSubscription = onOpenSubscription
                        )
                    }
                }

                // Unified Modern Control Card (Date + Trip Toggle + Progress Bar + Mark All)
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, c.cardBorder),
                        shadowElevation = if (c.isDark) 0.dp else 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Row 1: Compact Date Stepper
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = { onSelectDate(LocalDate.parse(selectedDate).minusDays(1).toString()) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day", modifier = Modifier.size(22.dp))
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = MoneyAndDates.formatDateLabel(selectedDate, lang),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                    if (isToday) {
                                        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                            Text(
                                                text = "TODAY",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { onSelectDate(LocalDate.parse(selectedDate).plusDays(1).toString()) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day", modifier = Modifier.size(22.dp))
                                }
                            }

                            // Row 2: Pill Morning / Return Sliding Toggle
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                                    .padding(3.dp)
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
                                Box(
                                    modifier = Modifier
                                        .offset(x = slideOffset)
                                        .width(half)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(c.accent)
                                )
                                Row(modifier = Modifier.fillMaxSize()) {
                                    CompactTripTab(
                                        label = "Morning",
                                        icon = Icons.Rounded.WbSunny,
                                        selected = selectedTrip == TripType.MORNING,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectTrip(TripType.MORNING)
                                        },
                                        modifier = Modifier.weight(1f).testTag("trip_tab_morning")
                                    )
                                    CompactTripTab(
                                        label = "Return",
                                        icon = Icons.Rounded.NightsStay,
                                        selected = selectedTrip == TripType.RETURN,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectTrip(TripType.RETURN)
                                        },
                                        modifier = Modifier.weight(1f).testTag("trip_tab_return")
                                    )
                                }
                            }

                            // Row 3: Slim Progress Bar + Mark All Present Button
                            if (activeStudents.isNotEmpty()) {
                                val allPresent = markedCount >= totalCount && presentCount == totalCount
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "$markedCount/$totalCount marked",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${(progressTarget * 100).roundToInt()}%",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (markedCount == totalCount) c.green else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(progressAnim)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(if (markedCount >= totalCount) c.green else MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                    }

                                    if (!subscriptionEval.isReadOnly) {
                                        Surface(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onMarkAllPresent()
                                            },
                                            enabled = !allPresent,
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (allPresent) c.greenBg else c.action,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("attendance_mark_all_present")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (allPresent) Icons.Rounded.CheckCircle else Icons.Rounded.DoneAll,
                                                    contentDescription = null,
                                                    tint = if (allPresent) c.green else c.onAction,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = if (allPresent) "Done" else "Mark all present",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (allPresent) c.green else c.onAction,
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

                // Holiday Banner (compact)
                if (todayHolidays.isNotEmpty()) {
                    item {
                        todayHolidays.forEach { hol ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = c.amberBg,
                                border = BorderStroke(1.dp, c.amber.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.BeachAccess, null, tint = c.amber, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Holiday: ${hol.reason.ifBlank { "No trip" }}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = c.amber,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!subscriptionEval.isReadOnly) {
                                        IconButton(onClick = { onRemoveHoliday(hol) }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Rounded.Close, "Remove holiday", tint = c.amber, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact Scrollable Filter Chips Row (All / Left / Present / Absent / Leave)
                if (activeStudents.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterCountChip(
                                label = "All",
                                count = totalCount,
                                selected = activeFilter == AttendanceFilter.ALL,
                                accent = MaterialTheme.colorScheme.primary,
                                bg = MaterialTheme.colorScheme.primaryContainer,
                                onClick = { activeFilter = AttendanceFilter.ALL }
                            )
                            FilterCountChip(
                                label = "Left",
                                count = leftCount,
                                selected = activeFilter == AttendanceFilter.UNMARKED,
                                accent = c.blue,
                                bg = c.blueBg,
                                onClick = { activeFilter = AttendanceFilter.UNMARKED }
                            )
                            FilterCountChip(
                                label = "Present",
                                count = presentCount,
                                selected = activeFilter == AttendanceFilter.PRESENT,
                                accent = c.green,
                                bg = c.greenBg,
                                onClick = { activeFilter = AttendanceFilter.PRESENT }
                            )
                            FilterCountChip(
                                label = "Absent",
                                count = absentCount,
                                selected = activeFilter == AttendanceFilter.ABSENT,
                                accent = c.red,
                                bg = c.redBg,
                                onClick = { activeFilter = AttendanceFilter.ABSENT }
                            )
                            FilterCountChip(
                                label = "Leave",
                                count = leaveCount,
                                selected = activeFilter == AttendanceFilter.LEAVE,
                                accent = c.amber,
                                bg = c.amberBg,
                                onClick = { activeFilter = AttendanceFilter.LEAVE }
                            )
                        }
                    }
                }

                // Compact Search Bar (only shown when > 4 students for cleanliness)
                if (activeStudents.size > 4) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    "Find student or stop…",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.Close, "Clear search", modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedBorderColor = c.cardBorder
                            ),
                            textStyle = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("attendance_search_input")
                        )
                    }
                }

                // Empty State
                if (activeStudents.isEmpty()) {
                    item {
                        AnimatedAutoEmptyState(
                            title = "No students yet",
                            subtitle = "Add students first to start daily attendance.",
                            actionLabel = if (!subscriptionEval.isReadOnly) s.addStudent else null,
                            onAction = if (!subscriptionEval.isReadOnly) onAddStudent else null
                        )
                    }
                } else if (filteredStudents.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("No matching students", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                TextButton(onClick = { activeFilter = AttendanceFilter.ALL; searchQuery = "" }) {
                                    Text("Show all students")
                                }
                            }
                        }
                    }
                } else {
                    // Compact Single-Row Student Attendance Cards (~68-74dp each -> 6-7 fit on screen!)
                    items(filteredStudents, key = { it.id }) { student ->
                        val phone = phoneByStudent[student.id].orEmpty()
                        CompactAttendanceRow(
                            student = student,
                            schoolName = schoolMap[student.schoolId]?.name.orEmpty(),
                            parentPhone = phone,
                            currentStatus = statusByStudent[student.id],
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
        }

        // Auto-Dismissing Floating Undo Pill with animated 3.5s shrinking bar + Dismiss button
        AnimatedVisibility(
            visible = lastUndo != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            lastUndo?.let { action ->
                val timerFraction = remember(action.studentId, action.trip, action.date, action.snapshot?.markedAt) {
                    Animatable(1f)
                }
                LaunchedEffect(timerFraction) {
                    timerFraction.snapTo(1f)
                    timerFraction.animateTo(0f, tween(durationMillis = 3500, easing = LinearEasing))
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF141821),
                    shadowElevation = 8.dp,
                    modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Marked ${action.studentName}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = onUndo,
                                shape = RoundedCornerShape(10.dp),
                                color = c.accent,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Undo, "Undo", tint = c.onAccent, modifier = Modifier.size(16.dp))
                                    Text("Undo", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = c.onAccent)
                                }
                            }
                            IconButton(
                                onClick = onDismissUndo,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, "Dismiss", tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(18.dp))
                            }
                        }
                        // Slim shrinking countdown bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(timerFraction.value)
                                    .fillMaxHeight()
                                    .background(c.accent)
                            )
                        }
                    }
                }
            }
        }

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
                        label = { Text("Reason (optional)") },
                        placeholder = { Text("e.g. Festival / Rain holiday") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddHoliday(selectedDate, reason.ifBlank { "Holiday" }, null)
                        showHolidayDialog = false
                    }
                ) { Text("Save Holiday", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showHolidayDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CompactTripTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    val fg by animateColorAsState(
        targetValue = if (selected) c.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(160),
        label = "tripTabFg"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(11.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                ),
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FilterCountChip(
    label: String,
    count: Int,
    selected: Boolean,
    accent: Color,
    bg: Color,
    onClick: () -> Unit
) {
    val c = LocalSchoolAutoColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) bg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else c.cardBorder),
        modifier = Modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                ),
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Surface(
                shape = CircleShape,
                color = if (selected) accent else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp
                    ),
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactAttendanceRow(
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
        animationSpec = tween(180),
        label = "rowStripe"
    )
    val cardBorderColor by animateColorAsState(
        targetValue = when (currentStatus) {
            AttendanceStatus.PRESENT -> c.green.copy(alpha = 0.35f)
            AttendanceStatus.ABSENT -> c.red.copy(alpha = 0.35f)
            AttendanceStatus.LEAVE -> c.amber.copy(alpha = 0.38f)
            null -> c.cardBorder
        },
        animationSpec = tween(180),
        label = "rowBorder"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
    ) {
        val swipeBg = when {
            offsetX.value > 20f -> c.greenBg
            offsetX.value < -20f -> c.redBg
            else -> Color.Transparent
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(swipeBg)
                .padding(horizontal = 18.dp)
        ) {
            if (offsetX.value > 20f) {
                Icon(Icons.Rounded.CheckCircle, null, tint = c.green, modifier = Modifier.align(Alignment.CenterStart).size(22.dp))
            } else if (offsetX.value < -20f) {
                Icon(Icons.Rounded.Close, null, tint = c.red, modifier = Modifier.align(Alignment.CenterEnd).size(22.dp))
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, cardBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .pointerInput(readOnly, student.id) {
                    if (readOnly) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                when {
                                    offsetX.value > 130f -> onMark(AttendanceStatus.PRESENT)
                                    offsetX.value < -130f -> onMark(AttendanceStatus.ABSENT)
                                }
                                offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                            }
                        },
                        onDragCancel = { scope.launch { offsetX.animateTo(0f) } },
                        onHorizontalDrag = { _, dragAmount ->
                            scope.launch {
                                offsetX.snapTo((offsetX.value + dragAmount).coerceIn(-180f, 180f))
                            }
                        }
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Crisp vertical status stripe
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(66.dp)
                        .background(statusColor)
                )

                // Student Info (clickable for profile)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenDetail() }
                        .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(modifier = Modifier.size(40.dp)) {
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
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF0F172A),
                            modifier = Modifier.size(17.dp).align(Alignment.BottomEnd)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${student.routeOrder}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.sp
                                    ),
                                    color = c.accent
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = student.name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = listOfNotNull(
                            student.pickupPoint.takeIf { it.isNotBlank() },
                            student.studentClass.takeIf { it.isNotBlank() },
                            schoolName.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = meta.ifBlank { "Stop #${student.routeOrder}" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (parentPhone.isNotBlank()) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = "Call parent",
                                    tint = c.green,
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clickable { onCall() }
                                )
                            }
                        }
                    }
                }

                // 3 Compact Tactile P / A / L Buttons (48x48dp touch targets!)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactMarkButton(
                        letter = "P",
                        selected = currentStatus == AttendanceStatus.PRESENT,
                        selectedBg = c.green,
                        selectedFg = Color.White,
                        unselectedBg = c.greenBg.copy(alpha = 0.55f),
                        unselectedFg = c.green,
                        enabled = !readOnly,
                        onClick = { onMark(AttendanceStatus.PRESENT) },
                        modifier = Modifier.testTag("mark_present_${student.id}")
                    )
                    CompactMarkButton(
                        letter = "A",
                        selected = currentStatus == AttendanceStatus.ABSENT,
                        selectedBg = c.red,
                        selectedFg = Color.White,
                        unselectedBg = c.redBg.copy(alpha = 0.55f),
                        unselectedFg = c.red,
                        enabled = !readOnly,
                        onClick = { onMark(AttendanceStatus.ABSENT) },
                        modifier = Modifier.testTag("mark_absent_${student.id}")
                    )
                    CompactMarkButton(
                        letter = "L",
                        selected = currentStatus == AttendanceStatus.LEAVE,
                        selectedBg = c.amber,
                        selectedFg = Color(0xFF111827),
                        unselectedBg = c.amberBg.copy(alpha = 0.6f),
                        unselectedFg = c.amber,
                        enabled = !readOnly,
                        onClick = { onMark(AttendanceStatus.LEAVE) },
                        modifier = Modifier.testTag("mark_leave_${student.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactMarkButton(
    letter: String,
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
        animationSpec = tween(if (reduced) 0 else 150),
        label = "markBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) selectedFg else unselectedFg,
        animationSpec = tween(if (reduced) 0 else 150),
        label = "markFg"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected && !reduced) 1.05f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "markScale"
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = if (selected) null else BorderStroke(1.dp, unselectedFg.copy(alpha = 0.25f)),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (selected && letter == "P") {
                Icon(Icons.Rounded.Check, contentDescription = "Present", tint = fg, modifier = Modifier.size(20.dp))
            } else if (selected && letter == "A") {
                Icon(Icons.Rounded.Close, contentDescription = "Absent", tint = fg, modifier = Modifier.size(20.dp))
            } else {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = fg
                )
            }
        }
    }
}
