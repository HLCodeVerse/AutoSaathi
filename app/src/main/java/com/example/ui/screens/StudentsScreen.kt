package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.FeeInvoiceEntity
import com.example.data.local.GuardianEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PickupLocationOption
import com.example.data.local.SchoolEntity
import com.example.data.local.StopCoord
import com.example.data.local.StudentEntity
import androidx.compose.material.icons.rounded.LocationOn
import com.example.domain.AttendanceStatus
import com.example.domain.IntentHelpers
import com.example.domain.MoneyAndDates
import com.example.domain.SubscriptionEvaluation
import com.example.ui.MainViewModel
import com.example.ui.components.AnimatedAutoEmptyState
import com.example.ui.components.AutoSaathiCard
import com.example.ui.components.BigPrimaryButton
import com.example.ui.components.StaggeredReveal
import com.example.ui.components.StatusPill
import com.example.ui.components.SubscriptionReadOnlyBanner
import com.example.domain.BillingCycleMode
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings
import java.io.File
import java.time.YearMonth

@Composable
fun StudentsScreen(
    students: List<StudentEntity>,
    schools: List<SchoolEntity>,
    guardians: List<GuardianEntity>,
    subscriptionEval: SubscriptionEvaluation,
    openAddSignal: Boolean,
    onAddSignalConsumed: () -> Unit,
    onSaveSchool: (name: String, address: String, onCreated: (SchoolEntity) -> Unit) -> Unit,
    onOpenSchools: () -> Unit,
    onSaveStudent: (
        existing: StudentEntity?, name: String, studentClass: String, schoolId: String?,
        photoPath: String?, pickup: String, drop: String, routeOrder: Int, feePaise: Long,
        dueDay: Int, joinDate: String, leaveDate: String?, notes: String,
        gName: String, gRel: String, gPhone: String, gWa: String,
        pickupLat: Double?, pickupLng: Double?,
        billingMode: BillingCycleMode?, onDone: () -> Unit
    ) -> Unit,
    onOpenStudentDetail: (String) -> Unit,
    onOpenSubscription: () -> Unit,
    availableClasses: List<String> = emptyList(),
    availableLocations: List<PickupLocationOption> = emptyList(),
    stopCoords: Map<String, StopCoord> = emptyMap(),
    defaultBillingMode: BillingCycleMode = BillingCycleMode.CALENDAR_MONTH,
    onAddCustomClass: (String) -> Unit = {},
    onAddCustomLocation: (String) -> Unit = {}
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var query by remember { mutableStateOf("") }
    var showActiveOnly by remember { mutableStateOf(true) }
    var showAddDialog by remember(openAddSignal) { mutableStateOf(openAddSignal) }
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragDeltaY by remember { mutableFloatStateOf(0f) }

    if (openAddSignal) {
        onAddSignalConsumed()
    }

    val schoolMap = schools.associateBy { it.id }
    val guardianByStudent = guardians.groupBy { it.studentId }
        .mapValues { (_, list) -> list.firstOrNull { it.isPrimary } ?: list.firstOrNull() }

    val filtered = remember(students, query, showActiveOnly) {
        students.filter { st ->
            (if (showActiveOnly) st.active else !st.active) &&
                (query.isBlank() ||
                    st.name.contains(query, ignoreCase = true) ||
                    st.studentClass.contains(query, ignoreCase = true) ||
                    st.pickupPoint.contains(query, ignoreCase = true))
        }.sortedBy { it.routeOrder }
    }

    fun swapOrder(a: StudentEntity, b: StudentEntity) {
        val gA = guardianByStudent[a.id]
        val gB = guardianByStudent[b.id]
        onSaveStudent(
            a, a.name, a.studentClass, a.schoolId, a.photoPath, a.pickupPoint, a.dropPoint,
            b.routeOrder, a.monthlyFeePaise, a.dueDay, a.joinDate, a.leaveDate, a.notes,
            gA?.name.orEmpty(), gA?.relation ?: "Parent", gA?.phone.orEmpty(), gA?.whatsappNumber.orEmpty(),
            null, null, null
        ) {}
        onSaveStudent(
            b, b.name, b.studentClass, b.schoolId, b.photoPath, b.pickupPoint, b.dropPoint,
            a.routeOrder, b.monthlyFeePaise, b.dueDay, b.joinDate, b.leaveDate, b.notes,
            gB?.name.orEmpty(), gB?.relation ?: "Parent", gB?.phone.orEmpty(), gB?.whatsappNumber.orEmpty(),
            null, null, null
        ) {}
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SubscriptionReadOnlyBanner(eval = subscriptionEval, onOpenSubscription = onOpenSubscription)
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(s.searchHint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Active/Inactive + Schools browser button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = showActiveOnly,
                        onClick = { showActiveOnly = true },
                        label = { Text("${s.active} (${students.count { it.active }})") }
                    )
                    FilterChip(
                        selected = !showActiveOnly,
                        onClick = { showActiveOnly = false },
                        label = { Text("${s.inactive} (${students.count { !it.active }})") }
                    )
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = onOpenSchools,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("students_browse_schools_button")
                    ) {
                        Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.schools)
                    }
                }
            }

            if (filtered.size > 1 && showActiveOnly && !subscriptionEval.isReadOnly && query.isBlank()) {
                item {
                    Text(
                        text = s.reorderHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    AnimatedAutoEmptyState(
                        title = s.noStudentsTitle,
                        subtitle = s.noStudentsSubtitle,
                        actionLabel = if (!subscriptionEval.isReadOnly) s.addStudent else null,
                        onAction = if (!subscriptionEval.isReadOnly) ({ showAddDialog = true }) else null
                    )
                }
            } else {
                itemsIndexed(filtered, key = { _, st -> st.id }) { idx, st ->
                    val g = guardianByStudent[st.id]
                    val isDragging = draggedId == st.id
                    val canDrag = showActiveOnly && !subscriptionEval.isReadOnly && query.isBlank() && filtered.size > 1

                    StaggeredReveal(index = idx, baseDelayMs = 25) {
                        AutoSaathiCard(
                            onClick = { onOpenStudentDetail(st.id) },
                            cornerRadius = 22.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragging) 1f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragging) dragDeltaY else 0f
                                    scaleX = if (isDragging) 1.02f else 1f
                                    scaleY = if (isDragging) 1.02f else 1f
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Route order drag handle
                                if (canDrag) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .pointerInput(st.id, filtered.size) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        draggedId = st.id
                                                        dragDeltaY = 0f
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    },
                                                    onDragEnd = {
                                                        val moveSteps = (dragDeltaY / 130f).toInt()
                                                        if (moveSteps != 0) {
                                                            val targetIdx = (idx + moveSteps).coerceIn(0, filtered.lastIndex)
                                                            if (targetIdx != idx) {
                                                                swapOrder(st, filtered[targetIdx])
                                                            }
                                                        }
                                                        draggedId = null
                                                        dragDeltaY = 0f
                                                    },
                                                    onDragCancel = {
                                                        draggedId = null
                                                        dragDeltaY = 0f
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragDeltaY += dragAmount.y
                                                    }
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DragHandle,
                                            contentDescription = s.reorderHint,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                // Avatar (photo or initial)
                                if (!st.photoPath.isNullOrBlank() && File(st.photoPath).exists()) {
                                    AsyncImage(
                                        model = File(st.photoPath),
                                        contentDescription = st.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = st.name.trim().take(1).uppercase(),
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = st.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val meta = listOfNotNull(
                                        st.studentClass.takeIf { it.isNotBlank() }?.let { "${s.classLabel} $it" },
                                        schoolMap[st.schoolId]?.name,
                                        MoneyAndDates.formatPaise(st.monthlyFeePaise)
                                    ).joinToString(" • ")
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val hasPin = stopCoords.containsKey("student:${st.id}")
                                    if (st.pickupPoint.isNotBlank() || hasPin) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            if (hasPin) {
                                                Icon(
                                                    Icons.Rounded.LocationOn,
                                                    contentDescription = "GPS Pinned",
                                                    tint = c.green,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            Text(
                                                text = st.pickupPoint.ifBlank { "GPS location pinned" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (hasPin) c.green else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                if (g != null && g.phone.isNotBlank()) {
                                    Surface(
                                        onClick = { IntentHelpers.openDialer(context, g.phone) },
                                        shape = CircleShape,
                                        color = c.greenBg,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Call, contentDescription = s.callParent, tint = c.green, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Extended FAB "Add student" (#FFB800 yellow + #17191F ink)
        if (!subscriptionEval.isReadOnly) {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                text = { Text(s.addStudent, fontWeight = FontWeight.Bold) },
                containerColor = c.accent,
                contentColor = c.onAccent,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
                    .height(56.dp)
                    .testTag("add_student_button")
            )
        }
    }

    if (showAddDialog) {
        StudentFormDialog(
            existing = null,
            existingGuardian = null,
            schools = schools,
            defaultRouteOrder = (students.maxOfOrNull { it.routeOrder } ?: 0) + 1,
            onCreateSchool = onSaveSchool,
            onDismiss = { showAddDialog = false },
            onSave = { name, cls, scId, photo, pickup, drop, order, fee, dueDay, join, leave, notes, gName, gRel, gPhone, gWa, lat, lng, billingMode ->
                onSaveStudent(null, name, cls, scId, photo, pickup, drop, order, fee, dueDay, join, leave, notes, gName, gRel, gPhone, gWa, lat, lng, billingMode) {
                    showAddDialog = false
                }
            },
            availableClasses = availableClasses,
            availableLocations = availableLocations,
            defaultBillingMode = defaultBillingMode,
            onAddCustomClass = onAddCustomClass,
            onAddCustomLocation = onAddCustomLocation
        )
    }
}

@Composable
fun StudentDetailScreen(
    studentId: String,
    viewModel: MainViewModel,
    schools: List<SchoolEntity>,
    allPayments: List<PaymentEntity>,
    subscriptionEval: SubscriptionEvaluation,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val students by viewModel.students.collectAsStateWithLifecycle()
    val student = students.firstOrNull { it.id == studentId } ?: return
    val guardians by viewModel.observeStudentGuardians(studentId).collectAsStateWithLifecycle(emptyList())
    val primaryGuardian = guardians.firstOrNull { it.isPrimary } ?: guardians.firstOrNull()
    val monthIso = MoneyAndDates.currentMonthIso()
    val monthAttendance by viewModel.observeStudentAttendance(studentId, monthIso).collectAsStateWithLifecycle(emptyList())
    val invoices by viewModel.observeStudentInvoices(studentId).collectAsStateWithLifecycle(emptyList())

    var showEdit by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val schoolName = schools.firstOrNull { it.id == student.schoolId }?.name.orEmpty()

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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.backStep)
                    }
                    Text(student.name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    if (!subscriptionEval.isReadOnly) {
                        IconButton(onClick = { showEdit = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Edit, contentDescription = s.edit)
                        }
                    }
                }
            }

            item {
                AutoSaathiCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            listOfNotNull(
                                student.studentClass.takeIf { it.isNotBlank() }?.let { "${s.classLabel} $it" },
                                schoolName.takeIf { it.isNotBlank() }
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${s.navFees}: ${MoneyAndDates.formatPaise(student.monthlyFeePaise)}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        if (student.pickupPoint.isNotBlank() || student.dropPoint.isNotBlank()) {
                            Text("${student.pickupPoint} → ${student.dropPoint}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (primaryGuardian != null) {
                            Spacer(Modifier.height(4.dp))
                            BigPrimaryButton(
                                text = "${s.callParent}: ${primaryGuardian.name}",
                                icon = Icons.Rounded.Call,
                                containerColor = c.green,
                                contentColor = Color.White,
                                onClick = { IntentHelpers.openDialer(context, primaryGuardian.phone) }
                            )
                        }
                    }
                }
            }

            item {
                AutoSaathiCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${s.navAttendance} • ${MoneyAndDates.formatMonthLabel(monthIso, lang)}", style = MaterialTheme.typography.titleMedium)
                        val ym = runCatching { YearMonth.parse(monthIso) }.getOrDefault(YearMonth.now())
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
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                        Text("$d", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = fg)
                                    }
                                }
                                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }

            item { Text(s.navFees, style = MaterialTheme.typography.titleMedium) }
            if (invoices.isEmpty()) {
                item { Text(s.noInvoicesTitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(invoices, key = { it.id }) { inv: FeeInvoiceEntity ->
                    val paid = allPayments.filter { it.invoiceId == inv.id }.sumOf { it.amountPaise }
                    val net = (inv.amountPaise - inv.discountPaise).coerceAtLeast(0L)
                    AutoSaathiCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(MoneyAndDates.formatMonthLabel(inv.month, lang), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${s.paid}: ${MoneyAndDates.formatPaise(paid)} / ${MoneyAndDates.formatPaise(net)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                label = if (paid >= net) s.paid else MoneyAndDates.formatPaise(net - paid),
                                icon = if (paid >= net) Icons.Rounded.Restore else Icons.Rounded.Edit,
                                color = if (paid >= net) c.green else c.red,
                                bgColor = if (paid >= net) c.greenBg else c.redBg
                            )
                        }
                    }
                }
            }

            if (!subscriptionEval.isReadOnly) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.setStudentActive(student, !student.active) },
                            modifier = Modifier.weight(1f).height(56.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(if (student.active) Icons.Rounded.Edit else Icons.Rounded.Restore, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (student.active) s.deactivate else s.restore)
                        }
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.weight(1f).height(56.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = c.red)
                            Spacer(Modifier.width(6.dp))
                            Text(s.delete, color = c.red)
                        }
                    }
                }
            }
        }
    }

    if (showEdit) {
        val prefsState by viewModel.prefs.collectAsStateWithLifecycle()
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
            existingCoord = prefsState.stopCoords["student:${student.id}"],
            defaultBillingMode = prefsState.billingCycleMode,
            existingBillingMode = prefsState.effectiveBillingModeFor(student.id),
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
