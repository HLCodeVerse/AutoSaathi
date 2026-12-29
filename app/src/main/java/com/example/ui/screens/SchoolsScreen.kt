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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SchoolEntity
import com.example.data.local.StopCoord
import com.example.data.local.StudentEntity
import com.example.domain.SoundEffectsManager
import com.example.domain.SubscriptionEvaluation
import com.example.ui.components.AnimatedCountText
import com.example.ui.components.BigPrimaryButton
import com.example.ui.components.BouncyCard
import com.example.ui.components.EditorialTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MapLocationPickerDialog
import com.example.ui.components.StaggeredReveal
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalSoundEnabled
import com.example.ui.theme.LocalStrings
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.OutlinedButton
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchoolsScreen(
    schools: List<SchoolEntity>,
    students: List<StudentEntity>,
    subscriptionEval: SubscriptionEvaluation,
    stopCoords: Map<String, StopCoord> = emptyMap(),
    onSaveSchool: (name: String, address: String, existing: SchoolEntity?, lat: Double?, lng: Double?) -> Unit,
    onDeleteSchool: (SchoolEntity) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val soundOn = LocalSoundEnabled.current
    var query by remember { mutableStateOf("") }
    var editingSchool by remember { mutableStateOf<SchoolEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deletingSchool by remember { mutableStateOf<SchoolEntity?>(null) }

    val studentCounts = remember(students) {
        students.filter { it.active && it.schoolId != null }.groupingBy { it.schoolId!! }.eachCount()
    }
    val filtered = remember(schools, query) {
        schools.filter {
            query.isBlank() ||
                it.name.contains(query, ignoreCase = true) ||
                it.address.contains(query, ignoreCase = true)
        }.sortedBy { it.name.lowercase() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        EditorialTopBar(
            title = s.schools,
            subtitle = "${studentCounts.values.sum()} assigned students",
            countBadge = "${schools.size}",
            onBack = onBack
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(c.emberBright, c.accent, c.emberDeep)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total Schools",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.86f)
                            )
                            AnimatedCountText(
                                target = schools.size,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = androidx.compose.ui.graphics.Color.White
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Assigned Students",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.86f)
                            )
                            AnimatedCountText(
                                target = studentCounts.values.sum(),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = androidx.compose.ui.graphics.Color.White
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search school name or address") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!subscriptionEval.isReadOnly) {
                item {
                    BigPrimaryButton(
                        text = s.addSchool,
                        icon = Icons.Rounded.Add,
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("schools_add_button")
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.School,
                        title = if (query.isBlank()) "No schools yet" else "No matching schools",
                        subtitle = "Add schools so you can quickly pick them for each student."
                    )
                }
            } else {
                itemsIndexed(filtered, key = { _, sc -> sc.id }) { idx, sc ->
                    val count = studentCounts[sc.id] ?: 0
                    StaggeredReveal(index = idx, baseDelayMs = 28) {
                        BouncyCard(
                            onClick = { if (!subscriptionEval.isReadOnly) editingSchool = sc },
                            shape = RoundedCornerShape(20.dp),
                            containerColor = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.School,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = sc.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (sc.address.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.LocationOn,
                                                contentDescription = null,
                                                modifier = Modifier.size(13.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = sc.address,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    val schoolCoord = stopCoords["school:${sc.id}"]
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "$count student(s)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (count > 0) c.green else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (schoolCoord != null) c.greenBg else c.amberBg
                                        ) {
                                            Text(
                                                text = if (schoolCoord != null) "GPS Pinned" else "Pin Location",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (schoolCoord != null) c.green else c.amber,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                if (!subscriptionEval.isReadOnly) {
                                    IconButton(onClick = { editingSchool = sc }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.Edit, contentDescription = s.edit)
                                    }
                                    IconButton(onClick = { deletingSchool = sc }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.Delete, contentDescription = s.delete, tint = c.red)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
        }
    }

    if (showAddDialog || editingSchool != null) {
        val target = editingSchool
        val existingPin = target?.let { stopCoords["school:${it.id}"] }
        var name by remember(target) { mutableStateOf(target?.name.orEmpty()) }
        var address by remember(target) { mutableStateOf(target?.address.orEmpty()) }
        var pinLat by remember(target, existingPin) { mutableStateOf(existingPin?.lat) }
        var pinLng by remember(target, existingPin) { mutableStateOf(existingPin?.lng) }
        var showMapPicker by remember { mutableStateOf(false) }
        var locationError by remember { mutableStateOf(false) }

        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showAddDialog = false
                editingSchool = null
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (target == null) s.addSchool else "Edit School",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    IconButton(
                        onClick = {
                            showAddDialog = false
                            editingSchool = null
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = s.cancel)
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("School Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Area / Address (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { showMapPicker = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = when {
                            pinLat != null -> c.green
                            locationError -> c.red
                            else -> MaterialTheme.colorScheme.primary
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("school_pick_map_button")
                ) {
                    Icon(
                        imageVector = if (pinLat != null) Icons.Rounded.CheckCircle else Icons.Rounded.Map,
                        contentDescription = null,
                        tint = when {
                            pinLat != null -> c.green
                            locationError -> c.red
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = if (pinLat != null && pinLng != null) {
                            String.format(Locale.US, "Location Set (%.4f, %.4f)", pinLat, pinLng)
                        } else {
                            "Set School Location on Map *"
                        },
                        color = when {
                            pinLat != null -> c.green
                            locationError -> c.red
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (locationError && pinLat == null) {
                    Text(
                        text = "Please pin the school location on the map before saving.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.red
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            showAddDialog = false
                            editingSchool = null
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(0.4f).height(52.dp)
                    ) {
                        Text(s.cancel, fontWeight = FontWeight.Bold)
                    }
                    BigPrimaryButton(
                        text = s.save,
                        icon = Icons.Rounded.CheckCircle,
                        enabled = name.isNotBlank(),
                        onClick = {
                            if (name.isBlank()) return@BigPrimaryButton
                            if (pinLat == null || pinLng == null) {
                                locationError = true
                                showMapPicker = true
                                return@BigPrimaryButton
                            }
                            SoundEffectsManager.playSave(soundOn)
                            onSaveSchool(name, address, target, pinLat, pinLng)
                            showAddDialog = false
                            editingSchool = null
                        },
                        modifier = Modifier.weight(0.6f)
                    )
                }
            }
        }

        if (showMapPicker) {
            MapLocationPickerDialog(
                title = name.ifBlank { "School Location" },
                subtitle = "Required: tap the map or search to set the exact school gate",
                initialLat = pinLat,
                initialLng = pinLng,
                required = true,
                onDismiss = { showMapPicker = false },
                onConfirm = { lat, lng ->
                    pinLat = lat
                    pinLng = lng
                    locationError = false
                    showMapPicker = false
                }
            )
        }
    }

    deletingSchool?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingSchool = null },
            title = { Text(s.delete) },
            text = { Text("Delete \"${target.name}\"? Students assigned to this school will remain safe.") },
            confirmButton = {
                TextButton(onClick = {
                    SoundEffectsManager.playTap(soundOn)
                    onDeleteSchool(target)
                    deletingSchool = null
                }) { Text(s.delete, color = c.red, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deletingSchool = null }) { Text(s.cancel) }
            }
        )
    }
}
