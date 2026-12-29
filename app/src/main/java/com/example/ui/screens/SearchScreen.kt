package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GuardianEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.StudentEntity
import com.example.domain.IntentHelpers
import com.example.domain.InvoiceLedgerRow
import com.example.domain.MoneyAndDates
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.OverrideSystemBarIcons
import kotlinx.coroutines.delay

private enum class GlobalSearchFilter(val label: String) {
    ALL("All"),
    DUE("Due Fees"),
    STUDENTS("Students"),
    SCHOOLS("Schools")
}

/**
 * Fast, real-time global search screen across students, parents/phones, pickup stops, and schools.
 * Auto-focuses input immediately on open with 1-tap Call, WhatsApp, and Profile jump.
 */
@Composable
fun SearchScreen(
    students: List<StudentEntity>,
    schools: List<SchoolEntity>,
    guardians: List<GuardianEntity>,
    currentMonthLedger: List<InvoiceLedgerRow>,
    onOpenStudentDetail: (String) -> Unit,
    onOpenAttendance: () -> Unit,
    onOpenFees: () -> Unit,
    onOpenRouteMap: () -> Unit,
    onBack: () -> Unit
) {
    val c = LocalSchoolAutoColors.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    OverrideSystemBarIcons(darkStatusIcons = !c.isDark, darkNavIcons = !c.isDark)

    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(GlobalSearchFilter.ALL) }

    LaunchedEffect(Unit) {
        delay(120L)
        runCatching { focusRequester.requestFocus() }
    }

    val schoolMap = remember(schools) { schools.associateBy { it.id } }
    val ledgerByStudent = remember(currentMonthLedger) { currentMonthLedger.associateBy { it.studentId } }
    val guardiansByStudent = remember(guardians) { guardians.groupBy { it.studentId } }

    val matchingSchools by remember(schools, query, filter) {
        derivedStateOf {
            if (filter == GlobalSearchFilter.STUDENTS || filter == GlobalSearchFilter.DUE) {
                emptyList()
            } else {
                val q = query.trim()
                if (q.isEmpty()) {
                    if (filter == GlobalSearchFilter.SCHOOLS) schools.sortedBy { it.name } else emptyList()
                } else {
                    schools.filter {
                        it.name.contains(q, ignoreCase = true) ||
                            it.address.contains(q, ignoreCase = true)
                    }.sortedBy { it.name }
                }
            }
        }
    }

    val matchingStudents by remember(students, query, filter, schoolMap, guardiansByStudent, ledgerByStudent) {
        derivedStateOf {
            if (filter == GlobalSearchFilter.SCHOOLS) {
                emptyList()
            } else {
                val q = query.trim()
                val base = students.filter { st ->
                    val ledger = ledgerByStudent[st.id]
                    val matchesTab = when (filter) {
                        GlobalSearchFilter.DUE -> (ledger?.totalDuePaise ?: 0L) > 0L
                        else -> true
                    }
                    if (!matchesTab) return@filter false
                    if (q.isEmpty()) {
                        st.active
                    } else {
                        val stuGuardians = guardiansByStudent[st.id].orEmpty()
                        val schoolName = schoolMap[st.schoolId]?.name.orEmpty()
                        st.name.contains(q, ignoreCase = true) ||
                            st.studentClass.contains(q, ignoreCase = true) ||
                            st.pickupPoint.contains(q, ignoreCase = true) ||
                            st.dropPoint.contains(q, ignoreCase = true) ||
                            st.notes.contains(q, ignoreCase = true) ||
                            schoolName.contains(q, ignoreCase = true) ||
                            stuGuardians.any { g ->
                                g.name.contains(q, ignoreCase = true) ||
                                    g.phone.contains(q, ignoreCase = true) ||
                                    g.whatsappNumber.contains(q, ignoreCase = true)
                            }
                    }
                }
                if (filter == GlobalSearchFilter.DUE) {
                    base.sortedByDescending { ledgerByStudent[it.id]?.totalDuePaise ?: 0L }
                } else {
                    base.sortedWith(compareByDescending<StudentEntity> { it.active }.thenBy { it.name })
                }
            }
        }
    }

    val countBySchool = remember(students) {
        students.filter { it.active }.groupingBy { it.schoolId }.eachCount()
    }

    val headerBg = if (c.isDark) {
        Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background))
    } else {
        Brush.verticalGradient(listOf(c.warmGlow.copy(alpha = 0.7f), MaterialTheme.colorScheme.background))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
        ) {
            // Top search bar header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            keyboard?.hide()
                            onBack()
                        },
                        shape = CircleShape,
                        color = c.obsidian,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("search_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Clean Pill Search Input
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.2.dp, if (query.isNotEmpty()) c.accent else c.cardBorder),
                        shadowElevation = if (c.isDark) 0.dp else 1.5.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 14.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = if (query.isNotEmpty()) c.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Name, phone, school, stop…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    cursorBrush = SolidColor(c.accent),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                        .testTag("global_search_input")
                                )
                            }
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        query = ""
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("global_search_clear")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Filter Pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(GlobalSearchFilter.entries) { f ->
                    val selected = filter == f
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            filter = f
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) c.obsidian else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) c.obsidian else c.cardBorder
                        ),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = f.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Quick shortcuts when search query is empty
                if (query.isBlank() && filter == GlobalSearchFilter.ALL) {
                    item(key = "quick_jumps") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickJumpChip(
                                label = "Due Fees",
                                icon = Icons.Rounded.ErrorOutline,
                                tint = c.red,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    filter = GlobalSearchFilter.DUE
                                },
                                modifier = Modifier.weight(1f)
                            )
                            QuickJumpChip(
                                label = "Attendance",
                                icon = Icons.Rounded.FactCheck,
                                tint = c.green,
                                onClick = {
                                    keyboard?.hide()
                                    onOpenAttendance()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            QuickJumpChip(
                                label = "Route Map",
                                icon = Icons.Rounded.Map,
                                tint = c.accent,
                                onClick = {
                                    keyboard?.hide()
                                    onOpenRouteMap()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Matching Schools
                if (matchingSchools.isNotEmpty()) {
                    item(key = "schools_hdr") {
                        Text(
                            text = "Schools (${matchingSchools.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                        )
                    }
                    items(matchingSchools, key = { "school_${it.id}" }) { school ->
                        val count = countBySchool[school.id] ?: 0
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                query = school.name
                                filter = GlobalSearchFilter.STUDENTS
                            },
                            shape = RoundedCornerShape(16.dp),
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
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(c.blueBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.School, contentDescription = null, tint = c.blue, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = school.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (school.address.isNotBlank()) "${school.address} • $count students" else "$count active students",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Matching Students
                if (matchingStudents.isNotEmpty()) {
                    item(key = "students_hdr") {
                        Text(
                            text = when {
                                query.isBlank() && filter == GlobalSearchFilter.DUE -> "Due Fees (${matchingStudents.size})"
                                query.isBlank() -> "Students (${matchingStudents.size})"
                                else -> "Matches (${matchingStudents.size})"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                        )
                    }
                    items(matchingStudents, key = { "stu_${it.id}" }) { stu ->
                        val guardian = guardiansByStudent[stu.id]?.firstOrNull { it.isPrimary }
                            ?: guardiansByStudent[stu.id]?.firstOrNull()
                        val schoolName = schoolMap[stu.schoolId]?.name.orEmpty()
                        val ledger = ledgerByStudent[stu.id]
                        val duePaise = ledger?.totalDuePaise ?: 0L
                        val isOverdue = ledger?.isOverdue == true && duePaise > 0L

                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                keyboard?.hide()
                                onOpenStudentDetail(stu.id)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(if (isOverdue) c.redBg else c.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stu.name.trim().take(2).uppercase(),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (isOverdue) c.red else c.accent
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = stu.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (duePaise > 0L) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (isOverdue) c.redBg else c.amberBg
                                            ) {
                                                Text(
                                                    text = MoneyAndDates.formatPaise(duePaise),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = if (isOverdue) c.red else c.amber,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    val sub = listOfNotNull(
                                        stu.pickupPoint.takeIf { it.isNotBlank() },
                                        schoolName.takeIf { it.isNotBlank() },
                                        guardian?.phone?.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ").ifBlank { stu.studentClass.ifBlank { "Student" } }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                val phone = guardian?.phone.orEmpty()
                                val wa = guardian?.whatsappNumber?.ifBlank { phone }.orEmpty()
                                if (phone.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            IntentHelpers.openDialer(context, phone)
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Call,
                                            contentDescription = "Call parent",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                if (wa.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            IntentHelpers.openWhatsAppDraft(context, wa, "Hello, regarding ${stu.name}'s school auto.")
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Chat,
                                            contentDescription = "WhatsApp parent",
                                            tint = c.green,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Empty State
                if (matchingSchools.isEmpty() && matchingStudents.isEmpty()) {
                    item(key = "empty_search") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 56.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(c.accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = c.accent, modifier = Modifier.size(26.dp))
                            }
                            Text(
                                text = if (query.isBlank()) "Nothing to show here yet" else "No results for \"$query\"",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (query.isBlank()) "Try searching by student name, parent phone, stop, or school." else "Check the spelling or clear filters.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (query.isNotBlank() || filter != GlobalSearchFilter.ALL) {
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    onClick = {
                                        query = ""
                                        filter = GlobalSearchFilter.ALL
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = c.obsidian,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
                                        Text("Reset search", color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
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

@Composable
private fun QuickJumpChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
