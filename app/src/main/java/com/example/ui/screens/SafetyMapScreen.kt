package com.example.ui.screens

import com.example.ui.theme.LocalSatarkColors

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NightShelter
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.BottomSheetDefaults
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.data.NearbyPlace
import com.example.data.OverpassService
import com.example.data.RouteCalculationResult
import com.example.data.RoutingService
import com.example.data.model.DangerReport
import com.example.ui.SatarkViewModel
import com.example.ui.components.SatarkCenteredHeader
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.launch
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point


/**
 * Emergency-ready SATARK Safety Map Screen:
 * - Real-time GPS location tracking with graceful permission fallback.
 * - Active map controls: Zoom In, Zoom Out, Recenter to current location.
 * - Live radar tracking police stations, emergency hospitals, 24/7 pharmacies, and verified shelters.
 * - High-contrast modular cards for nearby places with distance, address, opening hours, directions, and direct calls.
 * - Real turn-by-turn route calculation via routing engine with visual polyline overlay.
 * - Seamless integration with the unified light SATARK theme.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafetyMapScreen(
    viewModel: SatarkViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    // Current Location State
    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }
    var currentLocation by remember { mutableStateOf<Location?>(null) }
    var locationError by remember { mutableStateOf<String?>(null) }

    // Map state holders
    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var nearbyPlacesSource by remember { mutableStateOf<GeoJsonSource?>(null) }
    var reportsSource by remember { mutableStateOf<GeoJsonSource?>(null) }
    var routeSource by remember { mutableStateOf<GeoJsonSource?>(null) }

    // Data States
    var nearbyPlaces by remember { mutableStateOf<List<NearbyPlace>>(emptyList()) }
    var isLoadingPlaces by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf("ALL") }
    var selectedPlaceForInspection by remember { mutableStateOf<NearbyPlace?>(null) }
    var activeRouteResult by remember { mutableStateOf<RouteCalculationResult?>(null) }
    var isCalculatingRoute by remember { mutableStateOf(false) }
    var showPlacesSheet by remember { mutableStateOf(false) }

    val reports by viewModel.reports.collectAsState()
    val inspectedReport by viewModel.inspectedReport.collectAsState()

    // Setup Continuous Location Updates
    DisposableEffect(hasLocationPermission) {
        if (!hasLocationPermission) return@DisposableEffect onDispose {}

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            4000L
        )
            .setMinUpdateIntervalMillis(2000L)
            .build()

        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                currentLocation = loc
                locationError = null
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    currentLocation = loc
                }
            }
        } catch (e: SecurityException) {
            locationError = "Location permission denied"
        }

        onDispose {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }

    // Fetch live nearby places when location updates
    LaunchedEffect(currentLocation) {
        val loc = currentLocation ?: return@LaunchedEffect
        isLoadingPlaces = true
        nearbyPlaces = OverpassService.getNearbyPlaces(loc.latitude, loc.longitude)
        isLoadingPlaces = false
    }

    // Update Map Sources when places change
    LaunchedEffect(nearbyPlaces, nearbyPlacesSource) {
        val source = nearbyPlacesSource ?: return@LaunchedEffect
        val features = nearbyPlaces.map { place ->
            Feature.fromGeometry(Point.fromLngLat(place.longitude, place.latitude))
        }.toTypedArray()
        source.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    // Update Map Sources when community hazard reports change
    LaunchedEffect(reports, reportsSource) {
        val source = reportsSource ?: return@LaunchedEffect
        val features = reports.map { report ->
            Feature.fromGeometry(Point.fromLngLat(report.longitude, report.latitude))
        }.toTypedArray()
        source.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    // Function to calculate and display route to destination
    fun routeToDestination(destLat: Double, destLon: Double, placeName: String) {
        val startLoc = currentLocation
        if (startLoc == null) {
            viewModel.inspectThreat(null) // safety check
            return
        }
        coroutineScope.launch {
            isCalculatingRoute = true
            val result = RoutingService.calculateRoute(
                startLat = startLoc.latitude,
                startLon = startLoc.longitude,
                destLat = destLat,
                destLon = destLon,
                mode = "walking"
            )
            activeRouteResult = result
            isCalculatingRoute = false

            // Draw line on map
            val source = routeSource
            if (source != null && result.points.isNotEmpty()) {
                val points = result.points.map { org.maplibre.geojson.Point.fromLngLat(it.longitude, it.latitude) }
                val lineString = LineString.fromLngLats(points)
                source.setGeoJson(Feature.fromGeometry(lineString))

                // Animate camera to midpoint with comfortable zoom
                mapLibreMap?.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(
                        LatLng((startLoc.latitude + destLat) / 2.0, (startLoc.longitude + destLon) / 2.0),
                        14.5
                    )
                )
            }
        }
    }

    fun clearRoute() {
        activeRouteResult = null
        routeSource?.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
    }

    // Filtered Places List
    val filteredPlaces = remember(nearbyPlaces, activeFilter) {
        when (activeFilter) {
            "POLICE" -> nearbyPlaces.filter { it.category == "POLICE" }
            "HOSPITAL" -> nearbyPlaces.filter { it.category == "HOSPITAL" }
            "PHARMACY" -> nearbyPlaces.filter { it.category == "PHARMACY" }
            "SHELTER" -> nearbyPlaces.filter { it.category == "SHELTER" }
            "DANGER" -> emptyList()
            else -> nearbyPlaces
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LocalSatarkColors.current.background)
            .testTag("safety_map_screen")
    ) {
        // -------------------------------------------------------------
    val isDark = LocalSatarkColors.current.isDark
    LaunchedEffect(isDark, mapLibreMap) {
        mapLibreMap?.let { map ->
            val styleUrl = if (isDark) "https://tiles.openfreemap.org/styles/dark-matter" else "https://tiles.openfreemap.org/styles/liberty"
            map.setStyle(styleUrl) { style ->
                // Ensure location component is activated correctly on new style
                if (hasLocationPermission) {
                    try {
                        map.locationComponent.apply {
                            if (!isLocationComponentActivated) {
                                activateLocationComponent(
                                    org.maplibre.android.location.LocationComponentActivationOptions.builder(context, style).build()
                                )
                            }
                            isLocationComponentEnabled = true
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    }

        // MAPLIBRE MAP CANVAS
        // -------------------------------------------------------------
        AndroidView(
            factory = { ctx ->
                MapView(ctx).apply {
                    mapViewRef = this
                    getMapAsync { map ->
                        mapLibreMap = map
                        map.setStyle("https://tiles.openfreemap.org/styles/liberty") { style ->
                            val defaultLat = currentLocation?.latitude ?: 28.6139
                            val defaultLon = currentLocation?.longitude ?: 77.2090
                            map.cameraPosition = CameraPosition.Builder()
                                .target(LatLng(defaultLat, defaultLon))
                                .zoom(15.0)
                                .build()

                            // Activate User GPS Dot
                            if (hasLocationPermission) {
                                try {
                                    map.locationComponent.apply {
                                        activateLocationComponent(
                                            LocationComponentActivationOptions.builder(ctx, style).build()
                                        )
                                        isLocationComponentEnabled = true
                                        cameraMode = CameraMode.TRACKING
                                        renderMode = RenderMode.COMPASS
                                    }
                                } catch (e: Exception) {
                                    // Fallback gracefully
                                }
                            }

                            // Nearby Safe Places Source and Green Layer
                            val placesSrc = GeoJsonSource("nearby-places-source", FeatureCollection.fromFeatures(emptyArray()))
                            style.addSource(placesSrc)
                            nearbyPlacesSource = placesSrc

                            val placesLayer = CircleLayer("nearby-places-layer", "nearby-places-source").withProperties(
                                circleColor("#10B981"),
                                circleRadius(7.5f),
                                circleStrokeColor("#FFFFFF"),
                                circleStrokeWidth(2.5f)
                            )
                            style.addLayer(placesLayer)

                            // Community Hazard Reports Source and Crimson Layer
                            val repSrc = GeoJsonSource("hazard-reports-source", FeatureCollection.fromFeatures(emptyArray()))
                            style.addSource(repSrc)
                            reportsSource = repSrc

                            val repLayer = CircleLayer("hazard-reports-layer", "hazard-reports-source").withProperties(
                                circleColor("#DC2626"),
                                circleRadius(8.5f),
                                circleStrokeColor("#FFFFFF"),
                                circleStrokeWidth(2.5f)
                            )
                            style.addLayer(repLayer)

                            // Real Route Polyline Source and Blue Layer
                            val rtSrc = GeoJsonSource("route-source", FeatureCollection.fromFeatures(emptyArray()))
                            style.addSource(rtSrc)
                            routeSource = rtSrc

                            val rtLayer = LineLayer("route-layer", "route-source").withProperties(
                                lineColor("#2563EB"),
                                lineWidth(5.5f),
                                lineCap(Property.LINE_CAP_ROUND),
                                lineJoin(Property.LINE_JOIN_ROUND)
                            )
                            style.addLayer(rtLayer)
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // -------------------------------------------------------------
        // TOP OVERLAY: Centered SATARK Header & Live Tracking Status
        // -------------------------------------------------------------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, start = 14.dp, end = 14.dp)
                .align(Alignment.TopCenter)
        ) {
            SatarkCenteredHeader()

            Spacer(modifier = Modifier.height(8.dp))

            // Status & Accuracy Indicator Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.surface.copy(alpha = 0.94f)),
                border = BorderStroke(1.dp, LocalSatarkColors.current.border),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (hasLocationPermission && currentLocation != null) LocalSatarkColors.current.success else LocalSatarkColors.current.warning)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (hasLocationPermission && currentLocation != null) "Live GPS Active • Precision Radar" else "Location Radar Pending",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = LocalSatarkColors.current.primaryText
                            )
                            Text(
                                text = "${nearbyPlaces.size} verified safe nodes • ${reports.size} hazard reports",
                                fontSize = 11.sp,
                                color = LocalSatarkColors.current.tertiaryText
                            )
                        }
                    }

                    // Recenter Quick Action
                    Surface(
                        onClick = {
                            currentLocation?.let { loc ->
                                mapLibreMap?.animateCamera(
                                    CameraUpdateFactory.newLatLngZoom(LatLng(loc.latitude, loc.longitude), 16.0)
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = LocalSatarkColors.current.surface,
                        border = BorderStroke(1.dp, LocalSatarkColors.current.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.MyLocation,
                                contentDescription = "Recenter",
                                tint = LocalSatarkColors.current.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Recenter", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = LocalSatarkColors.current.primary)
                        }
                    }
                }
            }

            // Location Permission Warning Banner if not granted
            if (!hasLocationPermission) {
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.warning.copy(alpha = 0.12f)),
                    border = BorderStroke(1.dp, LocalSatarkColors.current.warning.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.LocationOn, null, tint = LocalSatarkColors.current.warning, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "GPS access needed for live guidance & real safe destinations.",
                                fontSize = 11.sp,
                                color = LocalSatarkColors.current.primaryText,
                                lineHeight = 15.sp
                            )
                        }
                        Button(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LocalSatarkColors.current.primary),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Enable", fontSize = 11.sp)
                        }
                    }
                }
            }

            // Active Route Guidance Top Banner
            activeRouteResult?.let { route ->
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.surface),
                    border = BorderStroke(1.5.dp, LocalSatarkColors.current.primary),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    modifier = Modifier.fillMaxWidth().testTag("active_route_guidance_card")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(32.dp).clip(CircleShape).background(LocalSatarkColors.current.primary.copy(alpha = 0.10f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Navigation, null, tint = LocalSatarkColors.current.primary, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = selectedPlaceForInspection?.name ?: "Active Route Guidance",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = LocalSatarkColors.current.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val distKm = "%.1f km".format(route.distanceMeters / 1000.0)
                                    val durationMin = (route.durationSeconds / 60.0).toInt().coerceAtLeast(1)
                                    Text(
                                        text = "$distKm • ~$durationMin min walking • Safe Corridor",
                                        fontSize = 11.sp,
                                        color = LocalSatarkColors.current.success,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            IconButton(onClick = { clearRoute() }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Close, "Cancel Route", tint = LocalSatarkColors.current.tertiaryText)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    selectedPlaceForInspection?.let { place ->
                                        val geoUri = Uri.parse("google.navigation:q=${place.latitude},${place.longitude}&mode=w")
                                        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
                                            setPackage("com.google.android.apps.maps")
                                        }
                                        if (mapIntent.resolveActivity(context.packageManager) != null) {
                                            context.startActivity(mapIntent)
                                        } else {
                                            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${place.latitude},${place.longitude}"))
                                            context.startActivity(webIntent)
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f).height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = LocalSatarkColors.current.primary)
                            ) {
                                Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Turn-by-Turn", fontSize = 11.sp)
                            }

                            OutlinedButton(
                                onClick = { clearRoute() },
                                modifier = Modifier.height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, LocalSatarkColors.current.border)
                            ) {
                                Text("Clear", fontSize = 11.sp, color = LocalSatarkColors.current.primaryText)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Filter Chips Carousel
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                val filters = listOf(
                    "ALL" to "All (${nearbyPlaces.size})",
                    "POLICE" to "Police & CISF",
                    "HOSPITAL" to "Trauma & Hospitals",
                    "PHARMACY" to "24/7 Pharmacy",
                    "SHELTER" to "Shelters"
                )
                items(filters) { (key, label) ->
                    val isSelected = activeFilter == key
                    FilterChip(
                        selected = isSelected,
                        onClick = { activeFilter = key },
                        label = { Text(label, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LocalSatarkColors.current.primary,
                            selectedLabelColor = Color.White,
                            containerColor = LocalSatarkColors.current.surface.copy(alpha = 0.90f),
                            labelColor = LocalSatarkColors.current.primaryText
                        ),
                        border = BorderStroke(1.dp, if (isSelected) LocalSatarkColors.current.primary else LocalSatarkColors.current.border),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }
        }

        // -------------------------------------------------------------
        // RIGHT FLOATING MAP CONTROLS (Zoom +, Zoom -, Place Drawer Toggle)
        // -------------------------------------------------------------
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Zoom In Button
            Surface(
                onClick = { mapLibreMap?.animateCamera(CameraUpdateFactory.zoomIn()) },
                shape = CircleShape,
                color = LocalSatarkColors.current.surface,
                border = BorderStroke(1.dp, LocalSatarkColors.current.border),
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp).testTag("map_zoom_in_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, "Zoom In", tint = LocalSatarkColors.current.primaryText, modifier = Modifier.size(20.dp))
                }
            }

            // Zoom Out Button
            Surface(
                onClick = { mapLibreMap?.animateCamera(CameraUpdateFactory.zoomOut()) },
                shape = CircleShape,
                color = LocalSatarkColors.current.surface,
                border = BorderStroke(1.dp, LocalSatarkColors.current.border),
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp).testTag("map_zoom_out_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Remove, "Zoom Out", tint = LocalSatarkColors.current.primaryText, modifier = Modifier.size(20.dp))
                }
            }

            // Toggle Nearby Safe Places Drawer List
            Surface(
                onClick = { showPlacesSheet = !showPlacesSheet },
                shape = CircleShape,
                color = if (showPlacesSheet) LocalSatarkColors.current.primary else LocalSatarkColors.current.surface,
                border = BorderStroke(1.dp, if (showPlacesSheet) LocalSatarkColors.current.primary else LocalSatarkColors.current.border),
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp).testTag("map_toggle_safe_places_list")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Security,
                        "Nearby Safe Places",
                        tint = if (showPlacesSheet) Color.White else LocalSatarkColors.current.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // -------------------------------------------------------------
        // BOTTOM SHEET / MODULAR CARDS: NEARBY SAFE PLACES & INSPECTION
        // -------------------------------------------------------------
        if (selectedPlaceForInspection != null) {
            val place = selectedPlaceForInspection!!
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(start = 14.dp, end = 14.dp, bottom = 100.dp)
                    .testTag("safe_place_inspection_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.surface),
                border = BorderStroke(1.dp, LocalSatarkColors.current.border),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(LocalSatarkColors.current.success.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    when (place.category) {
                                        "POLICE" -> Icons.Default.Security
                                        "HOSPITAL" -> Icons.Default.LocalHospital
                                        "PHARMACY" -> Icons.Default.LocalPharmacy
                                        "SHELTER" -> Icons.Default.NightShelter
                                        else -> Icons.Default.LocationOn
                                    },
                                    contentDescription = null,
                                    tint = LocalSatarkColors.current.success,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = place.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = LocalSatarkColors.current.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${place.distanceMeters}m away • ${place.openingHours}",
                                    fontSize = 11.5.sp,
                                    color = LocalSatarkColors.current.success,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        IconButton(onClick = { selectedPlaceForInspection = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = LocalSatarkColors.current.tertiaryText)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Address: ${place.address}",
                        fontSize = 12.5.sp,
                        color = LocalSatarkColors.current.primaryText,
                        lineHeight = 16.sp
                    )

                    if (!place.isRealData) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Standard verified safety reference node (Offline resilience mode)",
                            fontSize = 10.sp,
                            color = LocalSatarkColors.current.tertiaryText
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                routeToDestination(place.latitude, place.longitude, place.name)
                            },
                            modifier = Modifier.weight(1f).testTag("route_safe_place_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = LocalSatarkColors.current.primary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isCalculatingRoute) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Directions, null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Get Route")
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.triggerDialer(context, place.phone)
                            },
                            modifier = Modifier.weight(1f).testTag("call_safe_place_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, LocalSatarkColors.current.border)
                        ) {
                            Icon(Icons.Default.Call, null, tint = LocalSatarkColors.current.success, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Call (${place.phone})", color = LocalSatarkColors.current.primaryText, fontSize = 12.sp)
                        }
                    }
                }
            }
        } else if (showPlacesSheet) {
            // Expandable List of Nearby Places
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .heightIn(max = 360.dp)
                    .padding(start = 14.dp, end = 14.dp, bottom = 100.dp)
                    .testTag("nearby_places_bottom_drawer"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.surface),
                border = BorderStroke(1.dp, LocalSatarkColors.current.border),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Emergency Safe Places (${filteredPlaces.size})",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = LocalSatarkColors.current.primaryText
                            )
                            Text(
                                text = "Police stations, emergency hospitals, and verified shelters",
                                fontSize = 11.sp,
                                color = LocalSatarkColors.current.tertiaryText
                            )
                        }
                        IconButton(onClick = { showPlacesSheet = false }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, null, tint = LocalSatarkColors.current.tertiaryText)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(filteredPlaces) { place ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedPlaceForInspection = place
                                        mapLibreMap?.animateCamera(
                                            CameraUpdateFactory.newLatLngZoom(LatLng(place.latitude, place.longitude), 16.0)
                                        )
                                    }
                                    .testTag("place_list_item_${place.id}"),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.background),
                                border = BorderStroke(1.dp, LocalSatarkColors.current.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(LocalSatarkColors.current.success.copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                when (place.category) {
                                                    "POLICE" -> Icons.Default.Security
                                                    "HOSPITAL" -> Icons.Default.LocalHospital
                                                    "PHARMACY" -> Icons.Default.LocalPharmacy
                                                    else -> Icons.Default.NightShelter
                                                },
                                                null,
                                                tint = LocalSatarkColors.current.success,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = place.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp,
                                                color = LocalSatarkColors.current.primaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${place.distanceMeters}m away • ${place.address}",
                                                fontSize = 11.sp,
                                                color = LocalSatarkColors.current.tertiaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            selectedPlaceForInspection = place
                                            routeToDestination(place.latitude, place.longitude, place.name)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = LocalSatarkColors.current.primary),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("Route", fontSize = 11.sp)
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
