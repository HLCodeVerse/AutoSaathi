package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.GuardianEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.StudentEntity
import com.example.domain.IntentHelpers
import com.example.domain.MoneyAndDates
import com.example.ui.components.AnimatedLinearProgressBar
import com.example.ui.components.BigPrimaryButton
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings
import android.content.Context
import android.location.LocationManager
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.rounded.Map
import com.example.data.local.PickupLocationOption
import com.example.data.local.StopCoord
import com.example.domain.BillingCycleMode
import com.example.ui.components.MapLocationPickerDialog
import java.io.File
import java.time.LocalDate
import java.util.Locale

private val DEFAULT_CLASSES = listOf(
    "Nursery", "LKG", "UKG",
    "Class 1", "Class 2", "Class 3", "Class 4", "Class 5",
    "Class 6", "Class 7", "Class 8", "Class 9", "Class 10",
    "Class 11", "Class 12"
)

/**
 * 3-step student add/edit wizard with animated progress bar,
 * photo picker, searchable school picker + inline school creation, house map picker,
 * billing cycle selector, and contact import.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StudentFormDialog(
    existing: StudentEntity?,
    existingGuardian: GuardianEntity?,
    schools: List<SchoolEntity>,
    defaultRouteOrder: Int,
    onCreateSchool: (name: String, address: String, onCreated: (SchoolEntity) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        name: String, studentClass: String, schoolId: String?, photoPath: String?,
        pickup: String, drop: String, routeOrder: Int, feePaise: Long, dueDay: Int,
        joinDate: String, leaveDate: String?, notes: String,
        gName: String, gRel: String, gPhone: String, gWa: String,
        pickupLat: Double?, pickupLng: Double?,
        billingMode: BillingCycleMode?
    ) -> Unit,
    availableClasses: List<String> = emptyList(),
    availableLocations: List<PickupLocationOption> = emptyList(),
    existingCoord: StopCoord? = null,
    defaultBillingMode: BillingCycleMode = BillingCycleMode.CALENDAR_MONTH,
    existingBillingMode: BillingCycleMode? = null,
    onAddCustomClass: (String) -> Unit = {},
    onAddCustomLocation: (String) -> Unit = {}
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val reduced = LocalReducedMotion.current
    val context = LocalContext.current
    val tempId = remember { existing?.id ?: MoneyAndDates.newId() }

    val mergedClasses = remember(availableClasses) {
        (availableClasses + DEFAULT_CLASSES)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
    }

    var step by rememberSaveable(tempId) { mutableIntStateOf(0) } // 0 = basic, 1 = school/route, 2 = parent/fee
    var name by rememberSaveable(tempId) { mutableStateOf(existing?.name.orEmpty()) }
    var studentClass by rememberSaveable(tempId) { mutableStateOf(existing?.studentClass.orEmpty()) }
    var selectedSchoolId by rememberSaveable(tempId) { mutableStateOf(existing?.schoolId ?: schools.firstOrNull()?.id) }
    var showSchoolPicker by remember { mutableStateOf(false) }
    var showInlineAddSchool by remember { mutableStateOf(false) }
    var photoPath by rememberSaveable(tempId) { mutableStateOf(existing?.photoPath) }
    var pickup by rememberSaveable(tempId) { mutableStateOf(existing?.pickupPoint.orEmpty()) }
    var drop by rememberSaveable(tempId) { mutableStateOf(existing?.dropPoint.orEmpty()) }
    var pinnedLat by rememberSaveable(tempId, existingCoord) { mutableStateOf(existingCoord?.lat) }
    var pinnedLng by rememberSaveable(tempId, existingCoord) { mutableStateOf(existingCoord?.lng) }
    var showHouseMapPicker by remember { mutableStateOf(false) }
    var routeOrderText by rememberSaveable(tempId) { mutableStateOf(defaultRouteOrder.toString()) }
    var feeText by rememberSaveable(tempId) { mutableStateOf(existing?.let { MoneyAndDates.paiseToPlainRupees(it.monthlyFeePaise) } ?: "") }
    var dueDayText by rememberSaveable(tempId) { mutableStateOf((existing?.dueDay ?: 5).toString()) }
    var joinDate by rememberSaveable(tempId) { mutableStateOf(existing?.joinDate ?: MoneyAndDates.todayIso()) }
    var selectedBillingMode by remember(existingBillingMode, defaultBillingMode) {
        mutableStateOf(existingBillingMode ?: defaultBillingMode)
    }
    var gName by rememberSaveable(tempId) { mutableStateOf(existingGuardian?.name.orEmpty()) }
    var gPhone by rememberSaveable(tempId) { mutableStateOf(existingGuardian?.phone.orEmpty()) }
    var gWa by rememberSaveable(tempId) { mutableStateOf(existingGuardian?.whatsappNumber.orEmpty()) }
    var notes by rememberSaveable(tempId) { mutableStateOf(existing?.notes.orEmpty()) }

    val captureCurrentGps: () -> Unit = {
        runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (lm != null && (hasFine || hasCoarse)) {
                val loc = (if (hasFine) lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) else null)
                    ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                if (loc != null) {
                    pinnedLat = loc.latitude
                    pinnedLng = loc.longitude
                    Toast.makeText(context, "GPS location pinned!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Turn on GPS and try again", Toast.LENGTH_SHORT).show()
                }
            }
        }.onFailure {
            Toast.makeText(context, "Could not read GPS location", Toast.LENGTH_SHORT).show()
        }
    }
    val locPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            captureCurrentGps()
        } else {
            Toast.makeText(context, "Allow location permission to pin nearby stop", Toast.LENGTH_SHORT).show()
        }
    }

    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val uri = res.data?.data ?: return@rememberLauncherForActivityResult
        IntentHelpers.readPickedContact(context, uri)?.let { (cName, cPhone) ->
            gName = cName
            gPhone = cPhone
            if (gWa.isBlank()) gWa = cPhone
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            IntentHelpers.copyPhotoToInternalStorage(context, uri, tempId)?.let { photoPath = it }
        }
    }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingCameraUri
        if (saved && uri != null) {
            IntentHelpers.copyPhotoToInternalStorage(context, uri, tempId)?.let { photoPath = it }
        }
    }
    val launchCameraCapture: () -> Unit = {
        runCatching {
            val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
            val file = File(dir, "$tempId.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }.onFailure {
            Toast.makeText(context, "Camera not available", Toast.LENGTH_SHORT).show()
        }
    }
    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCameraCapture()
        else Toast.makeText(context, "Camera permission denied", Toast.LENGTH_SHORT).show()
    }

    val stepTitle = when (step) {
        0 -> s.stepBasicInfo
        1 -> s.stepRouteSchool
        else -> s.stepParentFee
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Spacious Header + Progress Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (existing == null) s.addStudent else "Edit Student",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "$stepTitle • ${s.stepLabelFmt.format(step + 1, 3)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = s.cancel)
                    }
                }
                AnimatedLinearProgressBar(
                    fraction = (step + 1) / 3f,
                    fillColor = c.accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    height = 7.dp
                )
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = c.cardBorder)

            // Full-width Scrollable Form Body
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (reduced) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        val dir = if (targetState >= initialState) 1 else -1
                        (fadeIn(tween(200)) + slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 6 * dir }) togetherWith
                            (fadeOut(tween(150)) + slideOutHorizontally(tween(160)) { -it / 6 * dir })
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                label = "studentStep"
            ) { current ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (current) {
                        0 -> {
                            // Step 1: Photo + Name + Class
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (!photoPath.isNullOrBlank() && File(photoPath!!).exists()) {
                                    AsyncImage(
                                        model = File(photoPath!!),
                                        contentDescription = name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.PhotoCamera,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                            if (granted) launchCameraCapture() else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.PhotoCamera, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Camera", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.pickPhoto, maxLines = 1)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("${s.navStudents} *") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = s.classLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(mergedClasses) { cls ->
                                    FilterChip(
                                        selected = studentClass.equals(cls, ignoreCase = true),
                                        onClick = { studentClass = cls },
                                        label = { Text(cls, maxLines = 1) }
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = studentClass,
                                    onValueChange = { studentClass = it },
                                    label = { Text("${s.classLabel} (select or type)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                val isNewClass = studentClass.trim().isNotEmpty() &&
                                    mergedClasses.none { it.equals(studentClass.trim(), ignoreCase = true) }
                                if (isNewClass) {
                                    OutlinedButton(
                                        onClick = { onAddCustomClass(studentClass.trim()) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(52.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                        Text("Save")
                                    }
                                }
                            }
                        }

                        1 -> {
                            // Step 2: School picker + Pickup + Drop + Stop #
                            val selectedSchool = schools.firstOrNull { it.id == selectedSchoolId }
                            Surface(
                                onClick = { showSchoolPicker = true },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, c.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_school_picker_field")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.schools, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = selectedSchool?.name ?: s.addSchool,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(Icons.Rounded.Search, contentDescription = s.schools, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (availableLocations.isNotEmpty()) {
                                Text(
                                    text = "Nearby Pickup Locations",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(availableLocations) { loc ->
                                        FilterChip(
                                            selected = pickup.equals(loc.name, ignoreCase = true),
                                            onClick = {
                                                pickup = loc.name
                                                if (loc.lat != null && loc.lng != null) {
                                                    pinnedLat = loc.lat
                                                    pinnedLng = loc.lng
                                                }
                                            },
                                            leadingIcon = if (loc.lat != null && loc.lng != null) {
                                                { Icon(Icons.Rounded.LocationOn, null, modifier = Modifier.size(15.dp)) }
                                            } else null,
                                            label = { Text(loc.name, maxLines = 1) }
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = pickup,
                                    onValueChange = { pickup = it },
                                    label = { Text("Pickup / Nearby Location") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                val isNewLoc = pickup.trim().isNotEmpty() &&
                                    availableLocations.none { it.name.equals(pickup.trim(), ignoreCase = true) }
                                if (isNewLoc) {
                                    OutlinedButton(
                                        onClick = { onAddCustomLocation(pickup.trim()) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(52.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                        Text("Save")
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { showHouseMapPicker = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("student_pick_house_map_button")
                                ) {
                                    Icon(Icons.Rounded.Map, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(if (pinnedLat != null) "Edit Map Pin" else "Pick House", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                        if (hasFine || hasCoarse) {
                                            captureCurrentGps()
                                        } else {
                                            locPermLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.GpsFixed, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Use GPS", maxLines = 1)
                                }
                            }
                            if (pinnedLat != null && pinnedLng != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(shape = RoundedCornerShape(999.dp), color = c.greenBg) {
                                        Text(
                                            text = String.format(Locale.US, "House Pinned • %.4f, %.4f", pinnedLat, pinnedLng),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = c.green,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    TextButton(onClick = { pinnedLat = null; pinnedLng = null }) {
                                        Text("Clear", color = c.red)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = drop,
                                onValueChange = { drop = it },
                                label = { Text("Drop Point") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = routeOrderText,
                                onValueChange = { routeOrderText = it.filter(Char::isDigit) },
                                label = { Text("Stop #") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        else -> {
                            // Step 3: Contact import + Parent + Fee + Due Day
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                                    contactPicker.launch(intent)
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Icon(Icons.Rounded.Contacts, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(s.importContact, maxLines = 1)
                            }
                            OutlinedTextField(
                                value = gName,
                                onValueChange = { gName = it },
                                label = { Text("Parent Name") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = gPhone,
                                onValueChange = { gPhone = it },
                                label = { Text("Phone (10 digits)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = gWa,
                                onValueChange = { gWa = it },
                                label = { Text(s.whatsapp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Fee Cycle Calculation",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                FilterChip(
                                    selected = selectedBillingMode == BillingCycleMode.CALENDAR_MONTH,
                                    onClick = { selectedBillingMode = BillingCycleMode.CALENDAR_MONTH },
                                    label = { Text("1st–End Month", maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = selectedBillingMode == BillingCycleMode.REGISTRATION_DATE,
                                    onClick = {
                                        selectedBillingMode = BillingCycleMode.REGISTRATION_DATE
                                        runCatching { LocalDate.parse(joinDate) }.getOrNull()?.let { d ->
                                            dueDayText = d.dayOfMonth.coerceIn(1, 31).toString()
                                        }
                                    },
                                    label = { Text("From Join Date", maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = feeText,
                                    onValueChange = { feeText = it },
                                    label = { Text("${s.navFees} (₹)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = dueDayText,
                                    onValueChange = { dueDayText = it.filter(Char::isDigit) },
                                    label = { Text("Due Day") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text("Notes") },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Sticky Full-Width Bottom Action Bar
            HorizontalDivider(color = c.cardBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { if (step > 0) step -= 1 else onDismiss() },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(0.42f)
                        .height(52.dp)
                ) {
                    Text(
                        if (step > 0) s.backStep else s.cancel,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (step < 2) {
                    BigPrimaryButton(
                        text = s.nextStep,
                        enabled = if (step == 0) name.isNotBlank() else true,
                        containerColor = c.accent,
                        contentColor = c.onAccent,
                        onClick = { step += 1 },
                        modifier = Modifier.weight(0.58f)
                    )
                } else {
                    BigPrimaryButton(
                        text = s.save,
                        icon = Icons.Rounded.CheckCircle,
                        enabled = name.isNotBlank(),
                        containerColor = c.green,
                        contentColor = androidx.compose.ui.graphics.Color.White,
                        onClick = {
                            val feePaise = MoneyAndDates.rupeesInputToPaise(feeText) ?: 0L
                            val order = routeOrderText.toIntOrNull() ?: defaultRouteOrder
                            val due = dueDayText.toIntOrNull()?.coerceIn(1, 31) ?: 5
                            onSave(
                                name, studentClass, selectedSchoolId, photoPath, pickup, drop, order,
                                feePaise, due, joinDate, existing?.leaveDate, notes,
                                gName, "Parent", gPhone, gWa, pinnedLat, pinnedLng, selectedBillingMode
                            )
                        },
                        modifier = Modifier.weight(0.58f)
                    )
                }
            }
        }
    }

    if (showHouseMapPicker) {
        MapLocationPickerDialog(
            title = name.ifBlank { "Student House Location" },
            subtitle = "Optional: pin student's home/pickup spot on the map",
            initialLat = pinnedLat,
            initialLng = pinnedLng,
            required = false,
            onDismiss = { showHouseMapPicker = false },
            onConfirm = { lat, lng ->
                pinnedLat = lat
                pinnedLng = lng
                showHouseMapPicker = false
            },
            onClear = {
                pinnedLat = null
                pinnedLng = null
            }
        )
    }

    if (showSchoolPicker) {
        var search by remember { mutableStateOf("") }
        val matches = remember(schools, search) {
            schools.filter {
                search.isBlank() ||
                    it.name.contains(search, ignoreCase = true) ||
                    it.address.contains(search, ignoreCase = true)
            }.sortedBy { it.name.lowercase() }
        }
        AlertDialog(
            onDismissRequest = { showSchoolPicker = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(s.schools) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text(s.searchHint) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            showSchoolPicker = false
                            showInlineAddSchool = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("inline_add_school_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.addSchool)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        matches.forEach { sc ->
                            val isSel = sc.id == selectedSchoolId
                            Surface(
                                onClick = {
                                    selectedSchoolId = sc.id
                                    showSchoolPicker = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSel) c.accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.School,
                                        contentDescription = null,
                                        tint = if (isSel) c.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sc.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isSel) c.onAccent else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (sc.address.isNotBlank()) {
                                            Text(
                                                text = sc.address,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSel) c.onAccent.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSchoolPicker = false }) { Text(s.cancel) }
            }
        )
    }

    if (showInlineAddSchool) {
        var newScName by remember { mutableStateOf("") }
        var newScAddr by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showInlineAddSchool = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(s.addSchool) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newScName,
                        onValueChange = { newScName = it },
                        label = { Text("${s.schools} *") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newScAddr,
                        onValueChange = { newScAddr = it },
                        label = { Text("Area / Address") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newScName.isNotBlank()) {
                        onCreateSchool(newScName, newScAddr) { created ->
                            selectedSchoolId = created.id
                        }
                        showInlineAddSchool = false
                    }
                }) { Text(s.save, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showInlineAddSchool = false }) { Text(s.cancel) } }
        )
    }
}
