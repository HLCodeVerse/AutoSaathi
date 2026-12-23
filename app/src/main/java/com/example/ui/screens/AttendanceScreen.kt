package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import com.example.ui.components.AnimatedCountText
import com.example.ui.components.AutoSaathiCard
import com.example.ui.components.BigPrimaryButton
import com.example.ui.components.CheckmarkConfettiOverlay
import com.example.ui.components.SegmentedProgressBar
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
    val scope = rememberCoroutineScope()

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
    val allDone = totalCount > 0 && markedCount >= totalCount

    var prevMarkedCount by remember(selectedDate, selectedTrip) { mutableIntStateOf(markedCount) }
    var showTripCompleteConfetti by remember { mutableStateOf(false) }
    var showHolidayDialog by remember { mutableStateOf(false) }

    LaunchedEffect(markedCount, totalCount) {
        if (totalCount > 0 && markedCount >= totalCount && prevMarkedCount < totalCount) {
            showTripCompleteConfetti = true
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        prevMarkedCount = markedCount
    }

    fun markAndAdvance(index: Int, student: StudentEntity, status: AttendanceStatus) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onMark(student, status)
        // Auto-advance smoothly to the next unmarked student card
        val nextUnmarkedIdx = ((index + 1) until activeStudents.size).firstOrNull { idx ->
            statusByStudent[activeStudents[idx].id] == null
        }
        if (nextUnmarkedIdx != null) {
            scope.launch {
                // Header items before student list = 4 (readOnly + date + sticky + actions)
                listState.animateScrollToItem((nextUnmarkedIdx + 4).coerceAtLeast(0))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SubscriptionReadOnlyBanner(eval = subscriptionEval, onOpenSubscription = onOpenSubscription)
            }

            // Date Stepper + Trip Toggle
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AutoSaathiCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    val prev = runCatching { LocalDate.parse(selectedDate).minusDays(1).toString() }.getOrDefault(selectedDate)
                                    onSelectDate(prev)
                                },
                                modifier = Modifier.size(56.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = s.backStep)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectDate(MoneyAndDates.todayIso()) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = MoneyAndDates.formatDateLabel(selectedDate, lang),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            IconButton(
                                onClick = {
                                    val next = runCatching { LocalDate.parse(selectedDate).plusDays(1).toString() }.getOrDefault(selectedDate)
                                    onSelectDate(next)
                                },
                                modifier = Modifier.size(56.dp)
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = s.nextStep)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TripTogglePill(
                            label = s.morningTrip,
                            icon = Icons.Rounded.WbSunny,
                            selected = selectedTrip == TripType.MORNING,
                            onClick = { onSelectTrip(TripType.MORNING) },
                            modifier = Modifier.weight(1f)
                        )
                        TripTogglePill(
                            label = s.returnTrip,
                            icon = Icons.Rounded.WbTwilight,
                            selected = selectedTrip == TripType.RETURN,
                            onClick = { onSelectTrip(TripType.RETURN) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Sticky Progress Counter
            if (activeStudents.isNotEmpty()) {
                stickyHeader {
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        AutoSaathiCard(
                            containerColor = if (allDone) c.greenBg else MaterialTheme.colorScheme.surface,
                            cornerRadius = 20.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    AnimatedCountText(
                                        target = markedCount,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (allDone) c.green else MaterialTheme.colorScheme.onSurface,
                                        formatter = { "$it / $totalCount ${s.markedLabel}" }
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "${s.present} $presentCount",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = c.green
                                        )
                                        Text(
                                            text = "${s.absent} $absentCount",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = c.red
                                        )
                                    }
                                }
                                SegmentedProgressBar(
                                    segments = listOf(
                                        presentCount to c.green,
                                        absentCount to c.red,
                                        leaveCount to c.amber
                                    ),
                                    total = totalCount,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    height = 10.dp
                                )
                            }
                        }
                    }
                }
            }

            // All Present + Holiday row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BigPrimaryButton(
                            text = s.allPresent,
                            icon = Icons.Rounded.DoneAll,
                            enabled = !subscriptionEval.isReadOnly && activeStudents.isNotEmpty(),
                            containerColor = c.green,
                            contentColor = Color.White,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onMarkAllPresent()
                            },
                            modifier = Modifier
                                .weight(1.45f)
                                .testTag("all_present_button")
                        )
                        AutoSaathiCard(
                            onClick = { showHolidayDialog = true },
                            enabled = !subscriptionEval.isReadOnly,
                            cornerRadius = 16.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.EventBusy, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = s.markHoliday,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (activeStudents.isNotEmpty()) {
                        Text(
                            text = s.swipeHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }

            // Holiday Banner if marked
            if (todayHolidays.isNotEmpty()) {
                item {
                    todayHolidays.forEach { hol ->
                        AutoSaathiCard(containerColor = c.amberBg, cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.EventBusy, contentDescription = null, tint = c.amber)
                                    Column {
                                        Text(s.holidayBanner, style = MaterialTheme.typography.labelLarge, color = c.amber)
                                        Text(hol.reason, style = MaterialTheme.typography.bodySmall, color = c.amber)
                                    }
                                }
                                if (!subscriptionEval.isReadOnly) {
                                    TextButton(onClick = { onRemoveHoliday(hol) }) {
                                        Text(s.delete, color = c.red, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (activeStudents.isEmpty()) {
                item {
                    AnimatedAutoEmptyState(
                        title = s.noStudentsTitle,
                        subtitle = s.noStudentsSubtitle,
                        actionLabel = if (!subscriptionEval.isReadOnly) s.addStudent else null,
                        onAction = if (!subscriptionEval.isReadOnly) onAddStudent else null
                    )
                }
            } else {
                itemsIndexed(activeStudents, key = { _, st -> st.id }) { idx, student ->
                    val currentStatus = AttendanceStatus.fromCode(statusByStudent[student.id]?.status)
                    val parentPhone = primaryPhoneByStudent[student.id].orEmpty()
                    val schoolName = schoolMap[student.schoolId]?.name.orEmpty()

                    StaggeredReveal(index = idx, baseDelayMs = 28) {
                        SwipeableAttendanceCard(
                            student = student,
                            schoolName = schoolName,
                            parentPhone = parentPhone,
                            status = currentStatus,
                            enabled = !subscriptionEval.isReadOnly,
                            reduced = reduced,
                            onCallParent = { if (parentPhone.isNotBlank()) IntentHelpers.openDialer(context, parentPhone) },
                            onOpenDetail = { onOpenStudentDetail(student.id) },
                            onMark = { st -> markAndAdvance(idx, student, st) }
                        )
                    }
                }
            }
        }

        // Undo Snackbar pinned cleanly above the bottom bar
        AnimatedVisibility(
            visible = lastUndo != null && !subscriptionEval.isReadOnly,
            enter = slideInVertically { it } + fadeIn(tween(180)),
            exit = slideOutVertically { it } + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .widthIn(max = 600.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = lastUndo?.studentName.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onUndo, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.undo, color = c.accent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        CheckmarkConfettiOverlay(
            visible = showTripCompleteConfetti,
            label = s.tripCompleted,
            onFinished = { showTripCompleteConfetti = false }
        )
    }

    if (showHolidayDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showHolidayDialog = false },
            title = { Text(s.addHoliday) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(MoneyAndDates.formatDateLabel(selectedDate, lang), style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text(s.holidayBanner) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddHoliday(selectedDate, reason, null)
                    showHolidayDialog = false
                }) { Text(s.save, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showHolidayDialog = false }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun SwipeableAttendanceCard(
    student: StudentEntity,
    schoolName: String,
    parentPhone: String,
    status: AttendanceStatus?,
    enabled: Boolean,
    reduced: Boolean,
    onCallParent: () -> Unit,
    onOpenDetail: () -> Unit,
    onMark: (AttendanceStatus) -> Unit
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val scope = rememberCoroutineScope()
    val dragX = remember { Animatable(0f) }
    val threshold = 135f

    val cardBg by animateColorAsState(
        targetValue = when (status) {
            AttendanceStatus.PRESENT -> c.greenBg
            AttendanceStatus.ABSENT -> c.redBg
            AttendanceStatus.LEAVE -> c.amberBg
            null -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(if (reduced) 0 else 220),
        label = "attBg"
    )

    val swipeTint = when {
        dragX.value > 24f -> c.green.copy(alpha = (dragX.value / threshold).coerceIn(0f, 0.25f))
        dragX.value < -24f -> c.red.copy(alpha = (-dragX.value / threshold).coerceIn(0f, 0.25f))
        else -> Color.Transparent
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(swipeTint)
    ) {
        AutoSaathiCard(
            containerColor = cardBg,
            cornerRadius = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(dragX.value.roundToInt(), 0) }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val final = dragX.value
                            if (final >= threshold) {
                                onMark(AttendanceStatus.PRESENT)
                            } else if (final <= -threshold) {
                                onMark(AttendanceStatus.ABSENT)
                            }
                            scope.launch {
                                dragX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium))
                            }
                        },
                        onDragCancel = {
                            scope.launch { dragX.animateTo(0f, spring()) }
                        },
                        onHorizontalDrag = { _, delta ->
                            scope.launch {
                                val next = (dragX.value + delta).coerceIn(-210f, 210f)
                                dragX.snapTo(next)
                            }
                        }
                    )
                }
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: Avatar (photo or initial), name, class, pickup, call button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDetail() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!student.photoPath.isNullOrBlank() && File(student.photoPath).exists()) {
                        AsyncImage(
                            model = File(student.photoPath),
                            contentDescription = student.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = student.name.trim().take(1).uppercase(),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = student.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val classSchool = listOfNotNull(
                            student.studentClass.takeIf { it.isNotBlank() }?.let { "${s.classLabel} $it" },
                            schoolName.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        if (classSchool.isNotBlank()) {
                            Text(
                                text = classSchool,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (student.pickupPoint.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Place, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = student.pickupPoint,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (status != null) {
                        DrawnStatusMark(status = status, reduced = reduced)
                    }

                    if (parentPhone.isNotBlank()) {
                        Surface(
                            onClick = onCallParent,
                            shape = CircleShape,
                            color = c.greenBg,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = s.callParent,
                                    tint = c.green,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }

                // Two BIG buttons: Present (green) & Absent (red) — minimum 56dp height
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BigStatusButton(
                        label = s.present,
                        icon = Icons.Rounded.CheckCircle,
                        selected = status == AttendanceStatus.PRESENT,
                        activeColor = c.green,
                        enabled = enabled,
                        reduced = reduced,
                        onClick = { onMark(AttendanceStatus.PRESENT) },
                        modifier = Modifier.weight(1f)
                    )
                    BigStatusButton(
                        label = s.absent,
                        icon = Icons.Rounded.Cancel,
                        selected = status == AttendanceStatus.ABSENT,
                        activeColor = c.red,
                        enabled = enabled,
                        reduced = reduced,
                        onClick = { onMark(AttendanceStatus.ABSENT) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Secondary option: Leave
                Surface(
                    onClick = { onMark(AttendanceStatus.LEAVE) },
                    enabled = enabled,
                    shape = RoundedCornerShape(14.dp),
                    color = if (status == AttendanceStatus.LEAVE) c.amber else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (status == AttendanceStatus.LEAVE) Color.White else c.amber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = s.leave,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (status == AttendanceStatus.LEAVE) Color.White else c.amber
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawnStatusMark(status: AttendanceStatus, reduced: Boolean) {
    val c = LocalSchoolAutoColors.current
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = if (reduced) tween(0) else tween(320, easing = FastOutSlowInEasing),
        label = "statusMarkDraw"
    )
    val strokeColor = when (status) {
        AttendanceStatus.PRESENT -> c.green
        AttendanceStatus.ABSENT -> c.red
        AttendanceStatus.LEAVE -> c.amber
    }
    if (status == AttendanceStatus.LEAVE) {
        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = strokeColor, modifier = Modifier.size(26.dp))
        return
    }
    Canvas(modifier = Modifier.size(26.dp)) {
        val path = Path().apply {
            if (status == AttendanceStatus.PRESENT) {
                moveTo(size.width * 0.18f, size.height * 0.52f)
                lineTo(size.width * 0.42f, size.height * 0.76f)
                lineTo(size.width * 0.84f, size.height * 0.28f)
            } else {
                moveTo(size.width * 0.24f, size.height * 0.24f)
                lineTo(size.width * 0.76f, size.height * 0.76f)
                moveTo(size.width * 0.76f, size.height * 0.24f)
                lineTo(size.width * 0.24f, size.height * 0.76f)
            }
        }
        val out = Path()
        val pm = PathMeasure()
        pm.setPath(path, false)
        pm.getSegment(0f, pm.length * progress, out, true)
        drawPath(
            path = out,
            color = strokeColor,
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun BigStatusButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: Color,
    enabled: Boolean,
    reduced: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) activeColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        animationSpec = tween(if (reduced) 0 else 200),
        label = "bigStatusBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else activeColor,
        animationSpec = tween(if (reduced) 0 else 200),
        label = "bigStatusFg"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduced) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "bigStatusScale"
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        color = bg,
        modifier = modifier
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TripTogglePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val c = LocalSchoolAutoColors.current
    val bg by animateColorAsState(
        targetValue = if (selected) c.accent else MaterialTheme.colorScheme.surface,
        animationSpec = tween(if (reduced) 0 else 220),
        label = "tripPillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) c.onAccent else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(if (reduced) 0 else 220),
        label = "tripPillFg"
    )
    AutoSaathiCard(
        onClick = onClick,
        containerColor = bg,
        cornerRadius = 16.dp,
        modifier = modifier.height(56.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
