package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.location.LocationHelper
import com.example.data.local.FarmerPlotEntity
import com.example.ui.KrushidhanViewModel
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.LeafGreen
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarningAmber
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

private val GUJARAT_COMMON_CROPS = listOf(
    "Cotton (કપાસ)",
    "Groundnut (મગફળી)",
    "Wheat (ઘઉં)",
    "Cumin (જીરું)",
    "Castor (એરંડા)",
    "Paddy (ડાંગર)",
    "Sugarcane (શેરડી)",
    "Bajra (બાજરી)",
    "Sesame (તલ)",
    "Mango (કેરી)",
    "Onion (ડુંગળી)",
    "Vegetables (શાકભાજી)"
)

private val CROP_SEASONS = listOf("Kharif", "Rabi", "Summer", "Perennial")
private val AREA_UNITS = listOf("Vigha", "Acre", "Hectare", "Guntha")
private val IRRIGATION_TYPES = listOf("Borewell", "Drip", "Canal", "Sprinkler", "Rainfed")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FarmerPlotMapScreen(
    viewModel: KrushidhanViewModel,
    farmerId: String,
    plotId: String? = null,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings by viewModel.uiStrings.collectAsStateWithLifecycle()
    val farmer by remember(farmerId) { viewModel.observeFarmer(farmerId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val existingPlots by remember(farmerId) { viewModel.observeFarmerPlots(farmerId) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val isEdit = !plotId.isNullOrBlank()
    val hasMapsKey = remember { LocationHelper.isMapsApiKeyConfigured() }

    var existingPlotLoaded by remember { mutableStateOf<FarmerPlotEntity?>(null) }
    var initializedCenter by remember { mutableStateOf(false) }

    var plotName by remember { mutableStateOf("") }
    var surveyNumber by remember { mutableStateOf("") }
    var cropName by remember { mutableStateOf("") }
    var season by remember { mutableStateOf("Kharif") }
    var areaText by remember { mutableStateOf("") }
    var areaUnit by remember { mutableStateOf("Vigha") }
    var irrigationType by remember { mutableStateOf("Borewell") }
    var sowingDate by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val defaultCenter = remember {
        LatLng(LocationHelper.GUJARAT_DEFAULT_CENTER.latitude, LocationHelper.GUJARAT_DEFAULT_CENTER.longitude)
    }
    var selectedLatLng by remember { mutableStateOf(defaultCenter) }
    var latText by remember { mutableStateOf(String.format(Locale.US, "%.6f", defaultCenter.latitude)) }
    var lngText by remember { mutableStateOf(String.format(Locale.US, "%.6f", defaultCenter.longitude)) }
    var accuracyLabel by remember { mutableStateOf<String?>(null) }
    var selectedMapType by remember { mutableStateOf(MapType.HYBRID) }
    var isFetchingGps by remember { mutableStateOf(false) }
    var gpsStatusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultCenter, 7.5f)
    }

    fun applyCoordinate(lat: Double, lng: Double, zoom: Float = 17.5f) {
        val target = LatLng(lat, lng)
        selectedLatLng = target
        latText = String.format(Locale.US, "%.6f", lat)
        lngText = String.format(Locale.US, "%.6f", lng)
        if (hasMapsKey) {
            scope.launch {
                cameraPositionState.animate(
                    update = CameraUpdateFactory.newLatLngZoom(target, zoom),
                    durationMs = 600
                )
            }
        }
    }

    fun runGpsCapture() {
        isFetchingGps = true
        gpsStatusMessage = "Acquiring high-accuracy GPS fix..."
        scope.launch {
            val result = LocationHelper.fetchCurrentGps(context)
            isFetchingGps = false
            result.onSuccess { coord ->
                accuracyLabel = coord.accuracyMeters?.let { "±${it.toInt()} m accuracy" }
                gpsStatusMessage = "GPS locked at ${LocationHelper.formatCoordinates(coord.latitude, coord.longitude)}"
                applyCoordinate(coord.latitude, coord.longitude, zoom = 17.8f)
            }.onFailure { err ->
                gpsStatusMessage = err.localizedMessage ?: "Unable to capture GPS location."
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            runGpsCapture()
        } else {
            gpsStatusMessage = "Location permission denied. You can still tap on the satellite map to drop a pin."
        }
    }

    // Load existing plot when editing
    LaunchedEffect(plotId) {
        if (!plotId.isNullOrBlank()) {
            val loaded = viewModel.getPlotById(plotId)
            if (loaded != null) {
                existingPlotLoaded = loaded
                plotName = loaded.plotName
                surveyNumber = loaded.surveyNumber
                cropName = loaded.cropName
                season = loaded.season
                areaText = if (loaded.areaValue > 0.0) loaded.areaValue.toString() else ""
                areaUnit = loaded.areaUnit
                irrigationType = loaded.irrigationType
                sowingDate = loaded.sowingDate
                notes = loaded.notes
                applyCoordinate(loaded.latitude, loaded.longitude, zoom = 17.5f)
                initializedCenter = true
            }
        }
    }

    // Center new plot map on farmer's Gujarat village/taluka/district if available
    LaunchedEffect(farmer, plotId, initializedCenter) {
        val f = farmer
        if (!initializedCenter && plotId.isNullOrBlank() && f != null) {
            initializedCenter = true
            if (plotName.isBlank()) {
                val nextIndex = existingPlots.size + 1
                plotName = "${f.village.ifBlank { "Main" }} Khet #$nextIndex"
            }
            val resolved = LocationHelper.resolvePlaceCenter(context, f.village, f.taluka, f.district)
            if (resolved != null) {
                applyCoordinate(resolved.latitude, resolved.longitude, zoom = 14.2f)
                gpsStatusMessage = "Centered near ${f.village}, ${f.district}. Tap the field on satellite view or capture GPS."
            }
        }
    }

    val markerState = rememberUpdatedMarkerState(position = selectedLatLng)
    LaunchedEffect(markerState.position) {
        if (markerState.position != selectedLatLng) {
            selectedLatLng = markerState.position
            latText = String.format(Locale.US, "%.6f", markerState.position.latitude)
            lngText = String.format(Locale.US, "%.6f", markerState.position.longitude)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isEdit) "Edit Land Plot & Crop" else strings.addLandPlot,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        if (farmer != null) {
                            Text(
                                text = "${farmer!!.fullName} • ${farmer!!.village}",
                                style = MaterialTheme.typography.labelSmall,
                                color = HarvestGold,
                                maxLines = 1
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("plot_map_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ForestGreenDark,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Satellite Map Pin Picker
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.SatelliteAlt, contentDescription = null, tint = ForestGreenDark)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = strings.pickOnSatelliteMap,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Tap on the exact farm field (khet) or drag the red pin",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (hasMapsKey) {
                            // Map Type switcher chips
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val types = listOf(
                                    MapType.HYBRID to "Satellite + Labels",
                                    MapType.SATELLITE to "Pure Satellite",
                                    MapType.TERRAIN to "Terrain",
                                    MapType.NORMAL to "Road Map"
                                )
                                items(types) { (type, label) ->
                                    FilterChip(
                                        selected = selectedMapType == type,
                                        onClick = { selectedMapType = type },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Layers,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ForestGreenDark,
                                            selectedLabelColor = Color.White,
                                            selectedLeadingIconColor = HarvestGold
                                        )
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(320.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            ) {
                                GoogleMap(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("satellite_google_map"),
                                    cameraPositionState = cameraPositionState,
                                    properties = MapProperties(
                                        mapType = selectedMapType,
                                        isMyLocationEnabled = hasLocationPermission
                                    ),
                                    uiSettings = MapUiSettings(
                                        zoomControlsEnabled = true,
                                        compassEnabled = true,
                                        myLocationButtonEnabled = hasLocationPermission,
                                        mapToolbarEnabled = true
                                    ),
                                    onMapClick = { tapped ->
                                        accuracyLabel = "Pin placed manually on satellite map"
                                        gpsStatusMessage = "Pin moved to ${LocationHelper.formatCoordinates(tapped.latitude, tapped.longitude)}"
                                        selectedLatLng = tapped
                                        latText = String.format(Locale.US, "%.6f", tapped.latitude)
                                        lngText = String.format(Locale.US, "%.6f", tapped.longitude)
                                    }
                                ) {
                                    // Selected field marker + plot highlight radius
                                    Marker(
                                        state = markerState,
                                        title = plotName.ifBlank { "Selected Farmer Plot" },
                                        snippet = cropName.ifBlank { "Tap Save below after choosing crop" },
                                        draggable = true
                                    )
                                    Circle(
                                        center = selectedLatLng,
                                        radius = 35.0,
                                        fillColor = LeafGreen.copy(alpha = 0.25f),
                                        strokeColor = HarvestGold,
                                        strokeWidth = 3f
                                    )

                                    // Show farmer's other registered plots in azure so multiple plots don't collide
                                    existingPlots
                                        .filter { it.id != plotId }
                                        .forEach { other ->
                                            val otherState = rememberUpdatedMarkerState(
                                                position = LatLng(other.latitude, other.longitude)
                                            )
                                            Marker(
                                                state = otherState,
                                                title = "${other.plotName} (${other.cropName})",
                                                snippet = "${other.areaValue} ${other.areaUnit} • ${other.season}",
                                                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                                            )
                                        }
                                }
                            }
                        } else {
                            Surface(
                                color = WarningAmber.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Map, contentDescription = null, tint = WarningAmber)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "Google Maps API Key Required for Satellite Tiles",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        "Add MAPS_API_KEY in AI Studio Secrets panel to load live Google Satellite imagery here. You can still capture exact GPS coordinates below or preview in the Google Maps app.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // GPS Capture + External Maps buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (hasLocationPermission) {
                                        runGpsCapture()
                                    } else {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                },
                                enabled = !isFetchingGps,
                                modifier = Modifier
                                    .weight(1.25f)
                                    .testTag("capture_gps_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreenDark)
                            ) {
                                if (isFetchingGps) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(strings.captureCurrentGps, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = {
                                    LocationHelper.openInGoogleMaps(
                                        context,
                                        selectedLatLng.latitude,
                                        selectedLatLng.longitude,
                                        "${farmer?.fullName ?: "Farmer"} - ${plotName.ifBlank { "Land Plot" }}"
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_external_maps_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Maps App", maxLines = 1)
                            }
                        }

                        // Coordinate status & manual Lat/Lng adjustment
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.GpsFixed, contentDescription = null, tint = ForestGreenDark, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Selected GPS: ${LocationHelper.formatCoordinates(selectedLatLng.latitude, selectedLatLng.longitude)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (!accuracyLabel.isNullOrBlank()) {
                                    Text(accuracyLabel!!, style = MaterialTheme.typography.labelSmall, color = LeafGreen)
                                }
                                if (!gpsStatusMessage.isNullOrBlank()) {
                                    Text(gpsStatusMessage!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = latText,
                                onValueChange = { raw ->
                                    latText = raw
                                    val lat = raw.toDoubleOrNull()
                                    val lng = lngText.toDoubleOrNull()
                                    if (lat != null && lng != null && lat in -90.0..90.0 && lng in -180.0..180.0) {
                                        selectedLatLng = LatLng(lat, lng)
                                    }
                                },
                                label = { Text("Latitude") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f).testTag("plot_lat_input")
                            )
                            OutlinedTextField(
                                value = lngText,
                                onValueChange = { raw ->
                                    lngText = raw
                                    val lat = latText.toDoubleOrNull()
                                    val lng = raw.toDoubleOrNull()
                                    if (lat != null && lng != null && lat in -90.0..90.0 && lng in -180.0..180.0) {
                                        selectedLatLng = LatLng(lat, lng)
                                    }
                                },
                                label = { Text("Longitude") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f).testTag("plot_lng_input")
                            )
                        }
                    }
                }
            }

            // 2. Crop (Fasal) & Plot Registration Details
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Agriculture, contentDescription = null, tint = ForestGreenDark)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Crop (Fasal) & Farm Plot Details",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedTextField(
                            value = plotName,
                            onValueChange = { plotName = it },
                            label = { Text("${strings.plotNameLabel}*") },
                            placeholder = { Text("e.g., North Borewell Khet") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth().testTag("plot_name_input")
                        )

                        OutlinedTextField(
                            value = surveyNumber,
                            onValueChange = { surveyNumber = it },
                            label = { Text("Survey No. / Khata No.") },
                            placeholder = { Text("e.g., Survey 142/2") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("plot_survey_input")
                        )

                        OutlinedTextField(
                            value = cropName,
                            onValueChange = { cropName = it },
                            label = { Text("${strings.cropPlanted}*") },
                            placeholder = { Text("Select below or type crop name") },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Default.Agriculture, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth().testTag("plot_crop_input")
                        )

                        Text("Quick Select Crop (Fasal)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GUJARAT_COMMON_CROPS.forEach { preset ->
                                FilterChip(
                                    selected = cropName.equals(preset, ignoreCase = true),
                                    onClick = { cropName = preset },
                                    label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                                    leadingIcon = if (cropName.equals(preset, ignoreCase = true)) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    } else null
                                )
                            }
                        }

                        Text("Season", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CROP_SEASONS.forEach { s ->
                                FilterChip(
                                    selected = season == s,
                                    onClick = { season = s },
                                    label = { Text(s) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = areaText,
                                onValueChange = { areaText = it },
                                label = { Text("Land Area") },
                                placeholder = { Text("e.g., 4.5") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f).testTag("plot_area_input")
                            )
                            OutlinedTextField(
                                value = sowingDate,
                                onValueChange = { sowingDate = it },
                                label = { Text("Sowing Date") },
                                placeholder = { Text("dd-MM-yyyy") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("plot_sowing_date_input")
                            )
                        }

                        Text("Area Unit", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AREA_UNITS.forEach { u ->
                                FilterChip(
                                    selected = areaUnit == u,
                                    onClick = { areaUnit = u },
                                    label = { Text(u) }
                                )
                            }
                        }

                        Text("Irrigation Source", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IRRIGATION_TYPES.forEach { irr ->
                                FilterChip(
                                    selected = irrigationType == irr,
                                    onClick = { irrigationType = irr },
                                    label = { Text(irr) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Field / Soil / Fertilizer Notes") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("plot_notes_input")
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val parsedLat = latText.trim().toDoubleOrNull() ?: selectedLatLng.latitude
                                val parsedLng = lngText.trim().toDoubleOrNull() ?: selectedLatLng.longitude
                                val parsedArea = areaText.trim().toDoubleOrNull() ?: 0.0
                                when {
                                    plotName.isBlank() -> errorMessage = "Please enter Plot / Field Name."
                                    cropName.isBlank() -> errorMessage = "Please select or enter the planted Crop (Fasal)."
                                    parsedLat !in -90.0..90.0 || parsedLng !in -180.0..180.0 ->
                                        errorMessage = "Latitude must be -90..90 and Longitude -180..180."
                                    parsedArea < 0.0 -> errorMessage = "Land area cannot be negative."
                                    else -> {
                                        errorMessage = null
                                        isSaving = true
                                        val now = System.currentTimeMillis()
                                        val entity = FarmerPlotEntity(
                                            id = existingPlotLoaded?.id ?: "plot_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                                            farmerId = farmerId,
                                            plotName = plotName.trim(),
                                            surveyNumber = surveyNumber.trim(),
                                            cropName = cropName.trim(),
                                            season = season,
                                            areaValue = parsedArea,
                                            areaUnit = areaUnit,
                                            latitude = parsedLat,
                                            longitude = parsedLng,
                                            irrigationType = irrigationType,
                                            sowingDate = sowingDate.trim(),
                                            notes = notes.trim(),
                                            createdAtMillis = existingPlotLoaded?.createdAtMillis ?: now,
                                            updatedAtMillis = now
                                        )
                                        viewModel.saveFarmerPlot(entity, isEdit = isEdit) { res ->
                                            isSaving = false
                                            if (res.isSuccess) {
                                                onBack()
                                            } else {
                                                errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Failed to save plot location."
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = !isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("save_plot_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreenDark)
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Check, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.savePlotLocation, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
