package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.GuardianEntity
import com.example.data.local.SchoolEntity
import com.example.data.local.StopCoord
import com.example.data.local.StudentEntity
import com.example.domain.IntentHelpers
import com.example.ui.components.AutoSaathiCard
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private data class RouteStopItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val phone: String,
    val isSchool: Boolean,
    val orderNumber: Int,
    val coord: StopCoord?
)

@Serializable
private data class NominatimResult(
    val lat: String = "",
    val lon: String = "",
    val display_name: String = ""
)

private val nominatimJson = Json { ignoreUnknownKeys = true }

@SuppressLint("MissingPermission")
@Composable
fun RouteMapScreen(
    students: List<StudentEntity>,
    schools: List<SchoolEntity>,
    guardians: List<GuardianEntity>,
    stopCoords: Map<String, StopCoord>,
    onSaveStopCoord: (key: String, lat: Double, lng: Double) -> Unit,
    onRemoveStopCoord: (key: String) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    // Configure osmdroid cache safely before creating MapView
    remember(context) {
        Configuration.getInstance().apply {
            userAgentValue = context.packageName
            osmdroidBasePath = File(context.cacheDir, "osmdroid").apply { mkdirs() }
            osmdroidTileCache = File(osmdroidBasePath, "tiles").apply { mkdirs() }
        }
        true
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasLocationPermission = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    var driverLocation by remember { mutableStateOf<Location?>(null) }
    var centeredOnce by remember { mutableStateOf(false) }

    // Real GPS / Network location updates while screen is visible
    DisposableEffect(hasLocationPermission, context) {
        if (!hasLocationPermission) return@DisposableEffect onDispose {}
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@DisposableEffect onDispose {}

        val lastBest = listOfNotNull(
            runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull(),
            runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
        ).maxByOrNull { it.time }
        if (lastBest != null) {
            driverLocation = lastBest
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                driverLocation = location
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        runCatching {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 4_000L, 10f, listener)
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 5_000L, 15f, listener)
            }
        }

        onDispose {
            runCatching { lm.removeUpdates(listener) }
        }
    }

    val primaryGuardianByStudent = remember(guardians) {
        guardians.groupBy { it.studentId }
            .mapValues { (_, list) -> list.firstOrNull { it.isPrimary } ?: list.firstOrNull() }
    }
    val schoolById = remember(schools) { schools.associateBy { it.id } }

    val studentStops = remember(students, stopCoords, primaryGuardianByStudent, schoolById) {
        students.filter { it.active }.sortedBy { it.routeOrder }.mapIndexed { idx, st ->
            val key = "student:${st.id}"
            val g = primaryGuardianByStudent[st.id]
            val sub = listOfNotNull(
                st.pickupPoint.takeIf { it.isNotBlank() },
                schoolById[st.schoolId]?.name?.takeIf { it.isNotBlank() }
            ).joinToString(" • ").ifBlank { st.studentClass }
            RouteStopItem(
                key = key,
                title = st.name,
                subtitle = sub,
                phone = g?.phone.orEmpty(),
                isSchool = false,
                orderNumber = idx + 1,
                coord = stopCoords[key]
            )
        }
    }

    val schoolStops = remember(schools, stopCoords) {
        schools.mapIndexed { idx, sc ->
            val key = "school:${sc.id}"
            RouteStopItem(
                key = key,
                title = sc.name,
                subtitle = sc.address.ifBlank { s.schools },
                phone = "",
                isSchool = true,
                orderNumber = idx + 1,
                coord = stopCoords[key]
            )
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = students, 1 = schools
    val visibleStops = if (selectedTab == 0) studentStops else schoolStops
    val totalPinnedCount = (studentStops + schoolStops).count { it.coord != null }

    var pendingPinStop by remember { mutableStateOf<RouteStopItem?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchMarkerPoint by remember { mutableStateOf<Pair<GeoPoint, String>?>(null) }

    val mapViewRef = remember { mutableStateOf<MapView?>(null) }

    // Manage osmdroid lifecycle cleanly
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewRef.value?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapViewRef.value?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapViewRef.value?.onDetach()
            mapViewRef.value = null
        }
    }

    // Center camera once when we get a GPS fix or pinned stops
    LaunchedEffect(driverLocation, totalPinnedCount) {
        val map = mapViewRef.value ?: return@LaunchedEffect
        if (centeredOnce) return@LaunchedEffect
        val pinnedPoints = (studentStops + schoolStops).mapNotNull { it.coord?.let { c -> GeoPoint(c.lat, c.lng) } }
        when {
            pinnedPoints.size >= 2 -> {
                val box = BoundingBox.fromGeoPoints(pinnedPoints)
                map.post {
                    runCatching { map.zoomToBoundingBox(box.increaseByScale(1.35f), true, 80) }
                }
                centeredOnce = true
            }
            pinnedPoints.size == 1 -> {
                map.controller.animateTo(pinnedPoints.first(), 15.0, 450L)
                centeredOnce = true
            }
            driverLocation != null -> {
                val loc = driverLocation!!
                map.controller.animateTo(GeoPoint(loc.latitude, loc.longitude), 15.0, 450L)
                centeredOnce = true
            }
        }
    }

    // Redraw markers and polyline whenever data changes
    LaunchedEffect(studentStops, schoolStops, driverLocation, pendingPinStop, searchMarkerPoint) {
        val map = mapViewRef.value ?: return@LaunchedEffect
        map.overlays.clear()

        // Tap-to-pin event receiver
        val tapOverlay = MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                val target = pendingPinStop
                if (target != null && p != null) {
                    onSaveStopCoord(target.key, p.latitude, p.longitude)
                    onToast(s.pinSaved)
                    pendingPinStop = null
                    return true
                }
                return false
            }

            override fun longPressHelper(p: GeoPoint?): Boolean = false
        })
        map.overlays.add(tapOverlay)

        // Route polyline connecting pinned student stops + first pinned school
        val routePoints = mutableListOf<GeoPoint>()
        studentStops.forEach { stop -> stop.coord?.let { routePoints.add(GeoPoint(it.lat, it.lng)) } }
        schoolStops.firstOrNull { it.coord != null }?.coord?.let { routePoints.add(GeoPoint(it.lat, it.lng)) }
        if (routePoints.size >= 2) {
            val lineOutline = Polyline(map).apply {
                setPoints(routePoints)
                outlinePaint.color = AndroidColor.parseColor("#17191F")
                outlinePaint.strokeWidth = 14f
            }
            val lineFill = Polyline(map).apply {
                setPoints(routePoints)
                outlinePaint.color = AndroidColor.parseColor("#FFB800")
                outlinePaint.strokeWidth = 9f
            }
            map.overlays.add(lineOutline)
            map.overlays.add(lineFill)
        }

        // Student pickup markers
        studentStops.forEach { stop ->
            stop.coord?.let { coord ->
                val marker = Marker(map).apply {
                    position = GeoPoint(coord.lat, coord.lng)
                    title = "${stop.orderNumber}. ${stop.title}"
                    snippet = stop.subtitle
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                }
                map.overlays.add(marker)
            }
        }

        // School markers
        schoolStops.forEach { stop ->
            stop.coord?.let { coord ->
                val marker = Marker(map).apply {
                    position = GeoPoint(coord.lat, coord.lng)
                    title = "🏫 ${stop.title}"
                    snippet = stop.subtitle
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                }
                map.overlays.add(marker)
            }
        }

        // Temporary search result marker
        searchMarkerPoint?.let { (point, label) ->
            val marker = Marker(map).apply {
                position = point
                title = label
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                showInfoWindow()
            }
            map.overlays.add(marker)
        }

        // Driver live GPS marker
        driverLocation?.let { loc ->
            val me = Marker(map).apply {
                position = GeoPoint(loc.latitude, loc.longitude)
                title = s.myLocation
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            }
            map.overlays.add(me)
        }

        map.invalidate()
    }

    fun performPlaceSearch() {
        val q = searchQuery.trim()
        if (q.isEmpty() || isSearching) return
        focusManager.clearFocus()
        scope.launch {
            isSearching = true
            val found = geocodeQuery(context, q)
            isSearching = false
            if (found != null) {
                val gp = GeoPoint(found.first, found.second)
                searchMarkerPoint = gp to found.third
                mapViewRef.value?.controller?.animateTo(gp, 15.5, 500L)
            } else {
                onToast(s.placeNotFound)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen free OpenStreetMap
        AndroidView(
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    controller.setZoom(12.5)
                    // Default neutral viewport (Odisha region) until GPS/pin centers it
                    controller.setCenter(GeoPoint(20.2961, 85.8245))
                    mapViewRef.value = this
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("route_osm_map")
        )

        // Top Floating Header: Back + Search Bar + Pin Count
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = c.obsidian,
                        modifier = Modifier
                            .padding(start = 2.dp)
                            .size(48.dp)
                            .testTag("route_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = s.backStep,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = s.searchPlaceHint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { performPlaceSearch() }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("route_search_input")
                    )
                    if (isSearching) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = c.accent
                        )
                    } else if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { performPlaceSearch() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = s.searchPlaceHint, tint = MaterialTheme.colorScheme.onSurface)
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = c.accent,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text(
                                text = s.pinnedCountFmt.format(totalPinnedCount),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = c.onAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Location permission banner if not granted
            AnimatedVisibility(visible = !hasLocationPermission) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = c.blue)
                        Text(
                            text = s.locationPermissionNeeded,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = c.accent,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s.grantLocation,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.onAccent
                                )
                            }
                        }
                    }
                }
            }

            // Active Tap-to-Pin mode banner
            AnimatedVisibility(
                visible = pendingPinStop != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 }
            ) {
                pendingPinStop?.let { target ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = c.accent,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.PushPin, contentDescription = null, tint = c.onAccent)
                            Text(
                                text = s.tapMapToPinFmt.format(target.title),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = c.onAccent,
                                modifier = Modifier.weight(1f),
                                maxLines = 2
                            )
                            IconButton(
                                onClick = { pendingPinStop = null },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = s.cancel, tint = c.onAccent)
                            }
                        }
                    }
                }
            }
        }

        // Right-side Map Controls (Zoom +, Zoom -, Center on Me)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 4.dp
            ) {
                IconButton(
                    onClick = { mapViewRef.value?.controller?.zoomIn() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Zoom in")
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 4.dp
            ) {
                IconButton(
                    onClick = { mapViewRef.value?.controller?.zoomOut() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Zoom out")
                }
            }
            Surface(
                shape = CircleShape,
                color = c.accent,
                shadowElevation = 6.dp
            ) {
                IconButton(
                    onClick = {
                        val loc = driverLocation
                        if (!hasLocationPermission) {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        } else if (loc != null) {
                            mapViewRef.value?.controller?.animateTo(GeoPoint(loc.latitude, loc.longitude), 16.0, 450L)
                        } else {
                            onToast(s.locationPermissionNeeded)
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("route_center_me_button")
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = s.myLocation, tint = c.onAccent)
                }
            }
        }

        // Bottom Stops Slider Sheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Students / Schools filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("${s.routeStudentsTab} (${studentStops.size})", fontWeight = FontWeight.Bold) }
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("${s.routeSchoolsTab} (${schoolStops.size})", fontWeight = FontWeight.Bold) }
                )
            }

            if (visibleStops.isEmpty()) {
                AutoSaathiCard(
                    cornerRadius = 22.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = s.noPinnedStopsYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(visibleStops, key = { _, item -> item.key }) { _, stop ->
                        val distanceKm = remember(driverLocation, stop.coord) {
                            val loc = driverLocation
                            val pt = stop.coord
                            if (loc != null && pt != null) {
                                haversineKm(loc.latitude, loc.longitude, pt.lat, pt.lng)
                            } else null
                        }
                        AutoSaathiCard(
                            onClick = {
                                val pt = stop.coord
                                if (pt != null) {
                                    mapViewRef.value?.controller?.animateTo(GeoPoint(pt.lat, pt.lng), 16.0, 420L)
                                } else {
                                    pendingPinStop = stop
                                }
                            },
                            cornerRadius = 22.dp,
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                            modifier = Modifier.width(292.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(if (stop.isSchool) c.blueBg else c.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (stop.isSchool) {
                                            Icon(Icons.Rounded.School, contentDescription = null, tint = c.blue, modifier = Modifier.size(20.dp))
                                        } else {
                                            Text(
                                                text = stop.orderNumber.toString(),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = c.onAccent
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stop.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stop.subtitle.ifBlank { s.stopNotPinned },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (distanceKm != null) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = c.greenBg
                                        ) {
                                            Text(
                                                text = s.kmFmt.format(distanceKm),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = c.green,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val pt = stop.coord
                                    if (pt != null) {
                                        Surface(
                                            onClick = {
                                                IntentHelpers.openGoogleMapsNavigation(context, pt.lat, pt.lng, stop.title)
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = c.accent,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(Icons.Rounded.Navigation, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = s.navigate,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = c.onAccent,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onRemoveStopCoord(stop.key) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(c.redBg)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = s.removePin, tint = c.red)
                                        }
                                    } else {
                                        Surface(
                                            onClick = { pendingPinStop = stop },
                                            shape = RoundedCornerShape(14.dp),
                                            color = c.accent,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = s.pinOnMap,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = c.onAccent,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Surface(
                                            onClick = {
                                                val loc = driverLocation
                                                if (loc != null) {
                                                    onSaveStopCoord(stop.key, loc.latitude, loc.longitude)
                                                    onToast(s.pinSaved)
                                                } else if (!hasLocationPermission) {
                                                    permissionLauncher.launch(
                                                        arrayOf(
                                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                                        )
                                                    )
                                                } else {
                                                    onToast(s.locationPermissionNeeded)
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = c.blueBg,
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.GpsFixed, contentDescription = s.useMyGps, tint = c.blue)
                                            }
                                        }
                                    }

                                    if (stop.phone.isNotBlank()) {
                                        IconButton(
                                            onClick = { IntentHelpers.openDialer(context, stop.phone) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(c.greenBg)
                                        ) {
                                            Icon(Icons.Rounded.Call, contentDescription = s.callParent, tint = c.green)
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

private suspend fun geocodeQuery(context: Context, query: String): Triple<Double, Double, String>? =
    withContext(Dispatchers.IO) {
        // 1. Try Android platform Geocoder first
        runCatching {
            if (Geocoder.isPresent()) {
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val matches = geocoder.getFromLocationName(query, 1)
                val first = matches?.firstOrNull()
                if (first != null) {
                    val label = first.featureName ?: first.locality ?: query
                    return@withContext Triple(first.latitude, first.longitude, label)
                }
            }
        }
        // 2. Fallback to free OpenStreetMap Nominatim search
        runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = URL("https://nominatim.openstreetmap.org/search?format=json&limit=1&q=$encoded")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("User-Agent", "AutoSaathi/1.0")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val results = nominatimJson.decodeFromString<List<NominatimResult>>(body)
            val first = results.firstOrNull() ?: return@withContext null
            val lat = first.lat.toDoubleOrNull() ?: return@withContext null
            val lon = first.lon.toDoubleOrNull() ?: return@withContext null
            Triple(lat, lon, first.display_name.substringBefore(",").ifBlank { query })
        }.getOrNull()
    }

private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
    return r * c
}
