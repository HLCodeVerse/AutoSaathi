package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.ui.theme.LocalSchoolAutoColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

@SuppressLint("MissingPermission")
private fun readBestLastLocation(context: Context): Location? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
    return providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
        .maxByOrNull { it.time }
}

private suspend fun searchOsmPlace(query: String): GeoPoint? = withContext(Dispatchers.IO) {
    runCatching {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val url = URL("https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=1")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", "AutoSaathiAndroid/1.0")
        }
        val code = conn.responseCode
        if (code !in 200..299) {
            conn.disconnect()
            return@runCatching null
        }
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        val arr = JSONArray(text)
        if (arr.length() == 0) return@runCatching null
        val obj = arr.getJSONObject(0)
        GeoPoint(obj.getDouble("lat"), obj.getDouble("lon"))
    }.getOrNull()
}

/**
 * Full-screen interactive OpenStreetMap location picker dialog used for:
 * - Required school location pins in SchoolsScreen
 * - Optional student house location pins in StudentFormWizard
 */
@Composable
fun MapLocationPickerDialog(
    title: String,
    subtitle: String = "Tap on the map or search an address to pin the exact spot",
    initialLat: Double? = null,
    initialLng: Double? = null,
    required: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (lat: Double, lng: Double) -> Unit,
    onClear: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val c = LocalSchoolAutoColors.current
    val scope = rememberCoroutineScope()

    remember {
        Configuration.getInstance().userAgentValue = context.packageName
        true
    }

    val defaultCenter = remember(initialLat, initialLng) {
        if (initialLat != null && initialLng != null) {
            GeoPoint(initialLat, initialLng)
        } else {
            val loc = if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            ) readBestLastLocation(context) else null
            if (loc != null) GeoPoint(loc.latitude, loc.longitude) else GeoPoint(20.2961, 85.8245) // Bhubaneswar default
        }
    }

    var selectedPoint by remember(initialLat, initialLng) {
        mutableStateOf(
            if (initialLat != null && initialLng != null) GeoPoint(initialLat, initialLng) else null
        )
    }
    var searchText by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val mapRef = remember { mutableStateOf<MapView?>(null) }
    val pinMarkerRef = remember { mutableStateOf<Marker?>(null) }

    fun updatePinOnMap(pt: GeoPoint, animate: Boolean = false) {
        selectedPoint = pt
        val mv = mapRef.value ?: return
        val existing = pinMarkerRef.value ?: Marker(mv).also {
            it.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            mv.overlays.add(it)
            pinMarkerRef.value = it
        }
        existing.position = pt
        existing.title = title
        if (animate) {
            mv.controller.animateTo(pt, 16.5, 400L)
        }
        mv.invalidate()
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            val loc = readBestLastLocation(context)
            if (loc != null) {
                updatePinOnMap(GeoPoint(loc.latitude, loc.longitude), animate = true)
                statusMessage = "GPS location pinned"
            } else {
                statusMessage = "GPS signal unavailable — tap the map directly"
            }
        } else {
            statusMessage = "Location permission denied — tap the map directly"
        }
    }

    val runSearch = {
        val q = searchText.trim()
        if (q.isNotEmpty()) {
            searching = true
            statusMessage = null
            scope.launch {
                val found = searchOsmPlace(q)
                searching = false
                if (found != null) {
                    updatePinOnMap(found, animate = true)
                    statusMessage = "Pinned search result — drag or tap to fine-tune"
                } else {
                    statusMessage = "Place not found. Try a nearby landmark or tap map."
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mapRef.value?.onPause()
            mapRef.value?.onDetach()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(c.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Place, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                // Search bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        placeholder = { Text("Search school, street or area") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searching) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = c.accent)
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("map_picker_search")
                    )
                    Surface(
                        onClick = runSearch,
                        shape = RoundedCornerShape(14.dp),
                        color = c.accent,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search", tint = c.onAccent)
                        }
                    }
                }

                // Interactive OSM MapView
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    AndroidView(
                        factory = { ctx ->
                            MapView(ctx).apply {
                                setTileSource(TileSourceFactory.MAPNIK)
                                setMultiTouchControls(true)
                                controller.setZoom(if (initialLat != null) 16.5 else 13.5)
                                controller.setCenter(defaultCenter)
                                val tapReceiver = object : MapEventsReceiver {
                                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                        if (p != null) {
                                            updatePinOnMap(p, animate = false)
                                            statusMessage = null
                                        }
                                        return true
                                    }

                                    override fun longPressHelper(p: GeoPoint?): Boolean {
                                        if (p != null) updatePinOnMap(p, animate = true)
                                        return true
                                    }
                                }
                                overlays.add(MapEventsOverlay(tapReceiver))
                                mapRef.value = this
                                onResume()
                                if (selectedPoint != null) {
                                    post { updatePinOnMap(selectedPoint!!, animate = false) }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Right-side controls
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                            shadowElevation = 4.dp
                        ) {
                            IconButton(
                                onClick = { mapRef.value?.controller?.zoomIn() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Zoom in")
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                            shadowElevation = 4.dp
                        ) {
                            IconButton(
                                onClick = { mapRef.value?.controller?.zoomOut() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Zoom out")
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = c.accent,
                            shadowElevation = 5.dp
                        ) {
                            IconButton(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        val loc = readBestLastLocation(context)
                                        if (loc != null) {
                                            updatePinOnMap(GeoPoint(loc.latitude, loc.longitude), animate = true)
                                            statusMessage = "GPS location pinned"
                                        } else {
                                            statusMessage = "GPS unavailable — tap directly on map"
                                        }
                                    } else {
                                        permLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("map_picker_gps_button")
                            ) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = "My GPS", tint = c.onAccent)
                            }
                        }
                    }

                    // Bottom-left coordinate pill
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, c.cardBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        val pt = selectedPoint
                        Text(
                            text = if (pt != null) {
                                String.format(Locale.US, "📍 %.5f, %.5f", pt.latitude, pt.longitude)
                            } else {
                                "Tap map to place pin"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (pt != null) c.green else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                if (!statusMessage.isNullOrBlank()) {
                    Text(
                        text = statusMessage.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                    )
                }

                // Bottom action row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onClear != null && selectedPoint != null && !required) {
                        OutlinedButton(
                            onClick = {
                                onClear()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear pin", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                    BigPrimaryButton(
                        text = if (selectedPoint != null) "Save Location" else "Tap Map First",
                        icon = Icons.Rounded.CheckCircle,
                        enabled = selectedPoint != null,
                        containerColor = c.accent,
                        contentColor = c.onAccent,
                        onClick = {
                            selectedPoint?.let { pt ->
                                onConfirm(pt.latitude, pt.longitude)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("map_picker_confirm_button")
                    )
                }
            }
        }
    }
}
