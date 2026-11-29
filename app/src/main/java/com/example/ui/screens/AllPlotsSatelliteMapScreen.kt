package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.location.LocationHelper
import com.example.data.local.FarmerEntity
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AllPlotsSatelliteMapScreen(
    viewModel: KrushidhanViewModel,
    onBack: () -> Unit,
    onOpenFarmer: (String) -> Unit,
    onEditPlot: (String, String) -> Unit,
    onAskAiForPlot: (FarmerEntity, FarmerPlotEntity) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allPlots by viewModel.allPlots.collectAsStateWithLifecycle()
    val activeFarmers by viewModel.activeFarmers.collectAsStateWithLifecycle()

    val farmersById = remember(activeFarmers) {
        activeFarmers.associateBy { it.id }
    }
    val distinctCrops = remember(allPlots) {
        allPlots.map { it.cropName.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
    }

    var selectedCrop by remember { mutableStateOf("All") }
    var selectedMapType by remember { mutableStateOf(MapType.HYBRID) }
    var focusedPlotId by remember { mutableStateOf<String?>(null) }

    val filteredPlots = remember(allPlots, selectedCrop) {
        if (selectedCrop == "All") allPlots
        else allPlots.filter { it.cropName.equals(selectedCrop, ignoreCase = true) }
    }

    val hasMapsKey = remember { LocationHelper.isMapsApiKeyConfigured() }
    val hasLocationPermission = remember {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    val initialTarget = remember(filteredPlots) {
        filteredPlots.firstOrNull()?.let { LatLng(it.latitude, it.longitude) }
            ?: LatLng(LocationHelper.GUJARAT_DEFAULT_CENTER.latitude, LocationHelper.GUJARAT_DEFAULT_CENTER.longitude)
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            initialTarget,
            if (filteredPlots.isNotEmpty()) 10.5f else 7.2f
        )
    }

    LaunchedEffect(filteredPlots.size, selectedCrop) {
        if (hasMapsKey && filteredPlots.isNotEmpty()) {
            val first = filteredPlots.first()
            cameraPositionState.animate(
                update = CameraUpdateFactory.newLatLngZoom(
                    LatLng(first.latitude, first.longitude),
                    if (filteredPlots.size == 1) 16.5f else 10.5f
                ),
                durationMs = 500
            )
        }
    }

    fun focusOnPlot(plot: FarmerPlotEntity) {
        focusedPlotId = plot.id
        if (hasMapsKey) {
            scope.launch {
                cameraPositionState.animate(
                    update = CameraUpdateFactory.newLatLngZoom(LatLng(plot.latitude, plot.longitude), 17.2f),
                    durationMs = 550
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "All Farm Plots & Crops",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${filteredPlots.size} Plots • ${distinctCrops.size} Crops",
                            style = MaterialTheme.typography.labelSmall,
                            color = HarvestGold,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("all_plots_back_button")) {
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // KPI Summary Strip
            item {
                val mappedFarmersCount = filteredPlots.map { it.farmerId }.distinct().size
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStatPill(
                        label = "Mapped Plots",
                        value = filteredPlots.size.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatPill(
                        label = "Crops (Fasal)",
                        value = distinctCrops.size.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatPill(
                        label = "Farmers",
                        value = mappedFarmersCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Crop Filter Row
            if (distinctCrops.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCrop == "All",
                                onClick = { selectedCrop = "All" },
                                label = { Text("All Crops (${allPlots.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ForestGreenDark,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        items(distinctCrops) { crop ->
                            val count = allPlots.count { it.cropName.equals(crop, ignoreCase = true) }
                            FilterChip(
                                selected = selectedCrop.equals(crop, ignoreCase = true),
                                onClick = { selectedCrop = crop },
                                label = { Text("$crop ($count)") },
                                leadingIcon = {
                                    Icon(Icons.Default.Agriculture, contentDescription = null, modifier = Modifier.size(15.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ForestGreenDark,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = HarvestGold
                                )
                            )
                        }
                    }
                }
            }

            // Satellite Map Explorer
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.SatelliteAlt, contentDescription = null, tint = ForestGreenDark)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Gujarat Field Satellite View",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tap any pin on the map or tap a plot card below to inspect",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (hasMapsKey) {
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
                                            Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(14.dp))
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
                                    .height(300.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            ) {
                                GoogleMap(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("all_plots_google_map"),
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
                                    )
                                ) {
                                    filteredPlots.forEach { plot ->
                                        val farmer = farmersById[plot.farmerId]
                                        val isFocused = focusedPlotId == plot.id
                                        val pos = LatLng(plot.latitude, plot.longitude)
                                        val markerState = rememberUpdatedMarkerState(position = pos)
                                        Marker(
                                            state = markerState,
                                            title = "${farmer?.fullName ?: "Farmer"} • ${plot.plotName}",
                                            snippet = "${plot.cropName} (${plot.season}) • ${plot.areaValue} ${plot.areaUnit}",
                                            icon = BitmapDescriptorFactory.defaultMarker(
                                                if (isFocused) BitmapDescriptorFactory.HUE_ORANGE
                                                else BitmapDescriptorFactory.HUE_GREEN
                                            ),
                                            onClick = {
                                                focusedPlotId = plot.id
                                                false
                                            }
                                        )
                                        if (isFocused) {
                                            Circle(
                                                center = pos,
                                                radius = 45.0,
                                                fillColor = LeafGreen.copy(alpha = 0.25f),
                                                strokeColor = HarvestGold,
                                                strokeWidth = 3f
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                color = WarningAmber.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Maps API Key Optional Fallback Mode",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = WarningAmber
                                    )
                                    Text(
                                        text = "Add MAPS_API_KEY in AI Studio Secrets for embedded Google Satellite tiles. All saved GPS coordinates & Google Maps directions below work immediately.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Empty State or Plot Cards
            if (filteredPlots.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Agriculture,
                                contentDescription = null,
                                tint = LeafGreen,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "No Land Plots Registered Yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Open any Farmer Profile -> Land Plot -> Capture GPS or Pick on Satellite Map to record farm plots and crops across Gujarat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredPlots, key = { it.id }) { plot ->
                    val farmer = farmersById[plot.farmerId]
                    val isFocused = focusedPlotId == plot.id
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = if (isFocused) BorderStroke(2.dp, ForestGreenDark) else null,
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isFocused) 4.dp else 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = plot.plotName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (farmer != null) {
                                            "${farmer.fullName} (${farmer.farmerCode}) • ${farmer.village}, ${farmer.district}"
                                        } else {
                                            "Farmer ID: ${plot.farmerId}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = ForestGreenDark,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Agriculture,
                                            contentDescription = null,
                                            tint = HarvestGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = plot.cropName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            val areaSummary = if (plot.areaValue > 0.0) "${plot.areaValue} ${plot.areaUnit}" else "Area N/A"
                            Text(
                                text = "${plot.season} • $areaSummary • Irrigation: ${plot.irrigationType}" +
                                    if (plot.surveyNumber.isNotBlank()) " • Survey: ${plot.surveyNumber}" else "",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "GPS: ${LocationHelper.formatCoordinates(plot.latitude, plot.longitude)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = ForestGreenDark
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (hasMapsKey) {
                                    AssistChip(
                                        onClick = { focusOnPlot(plot) },
                                        label = { Text("Pin") },
                                        leadingIcon = {
                                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp))
                                        }
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onOpenFarmer(plot.farmerId) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Farmer", style = MaterialTheme.typography.labelSmall)
                                }
                                FilledTonalButton(
                                    onClick = { onEditPlot(plot.farmerId, plot.id) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit Plot", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        LocationHelper.openInGoogleMaps(
                                            context,
                                            plot.latitude,
                                            plot.longitude,
                                            "${farmer?.fullName ?: "Farmer"} - ${plot.plotName} (${plot.cropName})"
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Directions", style = MaterialTheme.typography.labelSmall)
                                }
                                if (farmer != null) {
                                    AssistChip(
                                        onClick = { onAskAiForPlot(farmer, plot) },
                                        label = { Text("Ask AI (ગુજરાતી)") },
                                        leadingIcon = {
                                            Icon(Icons.Default.SmartToy, contentDescription = null, modifier = Modifier.size(15.dp), tint = ForestGreenDark)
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

@Composable
private fun SummaryStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = ForestGreenDark
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
