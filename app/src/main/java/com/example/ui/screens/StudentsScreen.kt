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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import coil.compose.AsyncImage
import com.example.data.local.GuardianEntity
import com.example.data.local.PickupLocationOption
import com.example.data.local.SchoolEntity
import com.example.data.local.StopCoord
import com.example.data.local.StudentEntity
import com.example.domain.BillingCycleMode
import com.example.domain.IntentHelpers
import com.example.domain.MoneyAndDates
import com.example.domain.SubscriptionEvaluation
import com.example.ui.components.AnimatedAutoEmptyState
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.PastelKpiCard
import com.example.ui.components.StaggeredReveal
import com.example.ui.components.SubscriptionReadOnlyBanner
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings
import java.io.File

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

    val schoolMap = remember(schools) { schools.associateBy { it.id } }
    val guardianByStudent = remember(guardians) {
        guardians.groupBy { it.studentId }
            .mapValues { (_, list) -> list.firstOrNull { it.isPrimary } ?: list.firstOrNull() }
    }

    val totalStudents = students.size
    val activeCount = remember(students) { students.count { it.active } }
    val inactiveCount = totalStudents - activeCount
    val primaryClassCount = remember(students) {
        students.count { st ->
            val cls = st.studentClass.lowercase()
            cls.contains("nursery") || cls.contains("kg") ||
                (1..5).any { cls.contains(it.toString()) && !cls.contains("1$it") }
        }
    }

    val filtered = remember(students, query, showActiveOnly, schoolMap) {
        students.filter { st ->
            (if (showActiveOnly) st.active else !st.active) &&
                (query.isBlank() ||
                    st.name.contains(query, ignoreCase = true) ||
                    st.studentClass.contains(query, ignoreCase = true) ||
                    st.pickupPoint.contains(query, ignoreCase = true) ||
                    schoolMap[st.schoolId]?.name.orEmpty().contains(query, ignoreCase = true))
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
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Clean Editorial Top Bar (distinct from Home's curved brand hero)
            item {
                EditorialTopBar(
                    title = s.navStudents,
                    subtitle = "$activeCount active • $inactiveCount on hold",
                    countBadge = "$totalStudents",
                    trailing = {
                        Surface(
                            onClick = onOpenSchools,
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.School,
                                    contentDescription = s.schools,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = s.schools,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                )
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SubscriptionReadOnlyBanner(eval = subscriptionEval, onOpenSubscription = onOpenSubscription)

                    // 2. Search Bar + Green "+ Add Student" Pill Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = {
                                Text(
                                    text = "Search name, class, school...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedBorderColor = c.cardBorder
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (!subscriptionEval.isReadOnly) {
                            Surface(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(18.dp),
                                color = c.green,
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("add_student_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                                    Text(
                                        text = "Add",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // 3. 4-Column Soft Pastel KPI Row matching Students mockup
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PastelKpiCard(
                            value = totalStudents.toString(),
                            label = "Total",
                            icon = Icons.Rounded.Group,
                            tint = c.blue,
                            background = c.blueBg,
                            onClick = { showActiveOnly = true },
                            modifier = Modifier.weight(1f)
                        )
                        PastelKpiCard(
                            value = activeCount.toString(),
                            label = "Active",
                            icon = Icons.Rounded.CheckCircle,
                            tint = c.green,
                            background = c.greenBg,
                            onClick = { showActiveOnly = true },
                            modifier = Modifier.weight(1f)
                        )
                        PastelKpiCard(
                            value = inactiveCount.toString(),
                            label = "On Hold",
                            icon = Icons.Rounded.ErrorOutline,
                            tint = c.red,
                            background = c.redBg,
                            onClick = { showActiveOnly = false },
                            modifier = Modifier.weight(1f)
                        )
                        PastelKpiCard(
                            value = primaryClassCount.toString(),
                            label = "Class 1–5",
                            icon = Icons.Rounded.School,
                            tint = MaterialTheme.colorScheme.primary,
                            background = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (filtered.size > 1 && showActiveOnly && !subscriptionEval.isReadOnly && query.isBlank()) {
                        Text(
                            text = s.reorderHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        AnimatedAutoEmptyState(
                            title = if (showActiveOnly) s.noStudentsTitle else "No students on hold",
                            subtitle = if (showActiveOnly) s.noStudentsSubtitle else "All enrolled students are currently active.",
                            actionLabel = if (!subscriptionEval.isReadOnly && showActiveOnly) s.addStudent else null,
                            onAction = if (!subscriptionEval.isReadOnly && showActiveOnly) ({ showAddDialog = true }) else null
                        )
                    }
                }
            } else {
                itemsIndexed(filtered, key = { _, st -> st.id }) { idx, st ->
                    val g = guardianByStudent[st.id]
                    val schoolName = schoolMap[st.schoolId]?.name.orEmpty()
                    val isDragging = draggedId == st.id
                    val canDrag = showActiveOnly && !subscriptionEval.isReadOnly && query.isBlank() && filtered.size > 1
                    val hasPin = stopCoords.containsKey("student:${st.id}")
                    var menuOpen by remember(st.id) { mutableStateOf(false) }

                    StaggeredReveal(index = idx, baseDelayMs = 20) {
                        Surface(
                            onClick = { onOpenStudentDetail(st.id) },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            shadowElevation = if (c.isDark) 0.dp else 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .zIndex(if (isDragging) 1f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragging) dragDeltaY else 0f
                                    scaleX = if (isDragging) 1.02f else 1f
                                    scaleY = if (isDragging) 1.02f else 1f
                                }
                                .then(
                                    if (canDrag) {
                                        Modifier.pointerInput(st.id, filtered.size) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    draggedId = st.id
                                                    dragDeltaY = 0f
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                },
                                                onDragEnd = {
                                                    val moveSteps = (dragDeltaY / 145f).toInt()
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
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(11.dp)
                            ) {
                                // Rounded-square student photo/initial with active dot
                                Box(modifier = Modifier.size(56.dp)) {
                                    if (!st.photoPath.isNullOrBlank() && File(st.photoPath).exists()) {
                                        AsyncImage(
                                            model = File(st.photoPath),
                                            contentDescription = st.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(16.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = st.name.trim().take(1).uppercase(),
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .align(Alignment.BottomEnd)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .padding(2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                                .background(if (st.active) c.green else c.amber)
                                        )
                                    }
                                }

                                // Middle column: Name, Class pill, School, Route & Pickup
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = st.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (st.active) c.greenBg else c.amberBg
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (st.active) Icons.Rounded.CheckCircle else Icons.Rounded.PauseCircle,
                                                    contentDescription = null,
                                                    tint = if (st.active) c.green else c.amber,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = if (st.active) "Active" else "Hold",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = if (st.active) c.green else c.amber,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (st.studentClass.isNotBlank()) {
                                            Surface(shape = RoundedCornerShape(999.dp), color = c.blueBg) {
                                                Text(
                                                    text = st.studentClass,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = c.blue,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(Icons.Rounded.DirectionsCar, null, tint = c.blue, modifier = Modifier.size(12.dp))
                                            Text(
                                                text = "Stop #${st.routeOrder}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = c.blue,
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = MoneyAndDates.formatPaise(st.monthlyFeePaise),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = c.green,
                                            maxLines = 1
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (hasPin) Icons.Rounded.LocationOn else Icons.Rounded.School,
                                            contentDescription = null,
                                            tint = if (hasPin) c.green else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                schoolName.takeIf { it.isNotBlank() },
                                                st.pickupPoint.takeIf { it.isNotBlank() }
                                            ).joinToString(" • ").ifBlank { "Tap to view details" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Right circular action buttons (48dp touch targets)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onOpenStudentDetail(st.id) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Visibility,
                                            contentDescription = "View student",
                                            tint = c.blue,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Box {
                                        IconButton(
                                            onClick = { menuOpen = true },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MoreVert,
                                                contentDescription = "More actions",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = menuOpen,
                                            onDismissRequest = { menuOpen = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("View Profile") },
                                                leadingIcon = { Icon(Icons.Rounded.Visibility, null) },
                                                onClick = {
                                                    menuOpen = false
                                                    onOpenStudentDetail(st.id)
                                                }
                                            )
                                            if (g != null && g.phone.isNotBlank()) {
                                                DropdownMenuItem(
                                                    text = { Text(s.callParent) },
                                                    leadingIcon = { Icon(Icons.Rounded.Call, null, tint = c.green) },
                                                    onClick = {
                                                        menuOpen = false
                                                        IntentHelpers.openDialer(context, g.phone)
                                                    }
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

            // 5. Summary Footer Strip matching Students mockup
            item {
                Surface(
                    onClick = { showActiveOnly = !showActiveOnly },
                    shape = RoundedCornerShape(16.dp),
                    color = c.blueBg,
                    border = BorderStroke(1.dp, c.blue.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = c.blue, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Total $totalStudents students • $activeCount Active • $inactiveCount On Hold",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.blue,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = c.blue, modifier = Modifier.size(18.dp))
                    }
                }
            }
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
