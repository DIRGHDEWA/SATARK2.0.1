package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat

import com.example.data.NearbyPlace
import com.example.data.OverpassService
import com.example.data.model.DangerReport
import com.example.data.model.SafePlace
import com.example.ui.SatarkViewModel
import com.example.ui.theme.*
import com.example.data.RoutingService

import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.sources.GeoJsonSource


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafetyMapScreen(
    viewModel: SatarkViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // ---------------------------------------------------------
    // LIVE LOCATION
    // ---------------------------------------------------------

    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    var currentLocation by remember {
        mutableStateOf<Location?>(null)
    }

    DisposableEffect(Unit) {

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            5000L
        )
            .setMinUpdateIntervalMillis(2000L)
            .build()

        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                currentLocation = result.lastLocation
            }
        }

        if (
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        }

        onDispose {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }
// ---------------------------------------------------------
    // NEARBY PLACES & ROUTING STATE (MAIN-THREAD SAFE)
    // ---------------------------------------------------------

    var nearbyPlaces by remember { mutableStateOf<List<NearbyPlace>>(emptyList()) }
    var selectedPlace by remember { mutableStateOf<NearbyPlace?>(null) }
    var routePoints by remember { mutableStateOf<List<Pair<Double, Double>>>(emptyList()) }

    var mapInstance by remember { mutableStateOf<org.maplibre.android.maps.MapLibreMap?>(null) }
    var hasFetchedInitialPlaces by remember { mutableStateOf(false) }

    fun refreshMapLayers() {
        mapInstance?.getStyle { style ->
            val placesSource = style.getSourceAs<GeoJsonSource>("nearby-places-source")
            val routeSource = style.getSourceAs<GeoJsonSource>("route-source")

            if (nearbyPlaces.isNotEmpty()) {
                val placeFeatures = nearbyPlaces.map { place ->
                    Feature.fromGeometry(Point.fromLngLat(place.longitude, place.latitude))
                }.toTypedArray()
                placesSource?.setGeoJson(FeatureCollection.fromFeatures(placeFeatures))
            }

            if (routePoints.isNotEmpty()) {
                val pointList = routePoints.map { Point.fromLngLat(it.second, it.first) }
                val lineGeometry = org.maplibre.geojson.LineString.fromLngLats(pointList)
                routeSource?.setGeoJson(FeatureCollection.fromFeature(Feature.fromGeometry(lineGeometry)))
            } else {
                routeSource?.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
            }
        }
    }

    // 1. Run ONCE on GPS lock to prevent the 7-second network spam
    LaunchedEffect(currentLocation != null) {
        val location = currentLocation ?: return@LaunchedEffect
        if (hasFetchedInitialPlaces) return@LaunchedEffect
        hasFetchedInitialPlaces = true

        val places = OverpassService.getNearbyPlaces(
            latitude = location.latitude,
            longitude = location.longitude
        )

        withContext(Dispatchers.Main) {
            nearbyPlaces = places
            selectedPlace = places.firstOrNull()
            refreshMapLayers()
        }
    }

    // 2. Query route on background thread, push to map on UI thread
    LaunchedEffect(selectedPlace) {
        val dest = selectedPlace ?: return@LaunchedEffect
        val curr = currentLocation ?: return@LaunchedEffect

        val points = RoutingService.getRouteCoordinates(
            startLat = curr.latitude,
            startLng = curr.longitude,
            destLat = dest.latitude,
            destLng = dest.longitude
        )

        withContext(Dispatchers.Main) {
            routePoints = points
            refreshMapLayers()
        }
    }



    // ---------------------------------------------------------
    // EXISTING SATARK DATA
    // ---------------------------------------------------------

    val reports by viewModel.reports.collectAsState()
    val safePlaces by viewModel.safePlaces.collectAsState()
    val inspectedReport by viewModel.inspectedReport.collectAsState()
    val inspectedSafePlace by viewModel.inspectedSafePlace.collectAsState()
    val selectedRoute by viewModel.selectedRoute.collectAsState()

    var activeFilter by remember {
        mutableStateOf("ALL")
    }

    var zoomScale by remember {
        mutableFloatStateOf(1.0f)
    }

    var panOffset by remember {
        mutableStateOf(Offset.Zero)
    }

    // ---------------------------------------------------------
    // LOCATION PERMISSION
    // ---------------------------------------------------------

    val locationPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { }

    LaunchedEffect(Unit) {

        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    // ---------------------------------------------------------
    // UI
    // ---------------------------------------------------------

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("safety_map_screen")
    ) {

        // -----------------------------------------------------
        // MAP
        // -----------------------------------------------------

        // -----------------------------------------------------
        // MAP
        // -----------------------------------------------------

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapLibre.getInstance(ctx)
                MapView(ctx).apply {
                    onCreate(null)
                    onStart()
                    onResume()

                    getMapAsync { map ->
                        mapInstance = map

                        map.setStyle("https://tiles.openfreemap.org/styles/liberty") { style ->
                            // Center Camera on User
                            currentLocation?.let { loc ->
                                map.cameraPosition = CameraPosition.Builder()
                                    .target(LatLng(loc.latitude, loc.longitude))
                                    .zoom(14.5)
                                    .build()
                            } ?: run {
                                map.cameraPosition = CameraPosition.Builder()
                                    .target(LatLng(28.6139, 77.2090))
                                    .zoom(14.0)
                                    .build()
                            }

                            // Live location blue dot
                            if (
                                ContextCompat.checkSelfPermission(
                                    ctx,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED ||
                                ContextCompat.checkSelfPermission(
                                    ctx,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                            ) {
                                map.locationComponent.apply {
                                    activateLocationComponent(
                                        LocationComponentActivationOptions.builder(ctx, style).build()
                                    )
                                    isLocationComponentEnabled = true
                                    cameraMode = CameraMode.TRACKING
                                    renderMode = RenderMode.COMPASS
                                }
                            }

                            // 1. SAFE PLACES (GREEN DOTS)
                            val initialPlaces = nearbyPlaces.map { place ->
                                Feature.fromGeometry(Point.fromLngLat(place.longitude, place.latitude))
                            }.toTypedArray()

                            val placesSource = GeoJsonSource(
                                "nearby-places-source",
                                FeatureCollection.fromFeatures(initialPlaces)
                            )
                            style.addSource(placesSource)

                            val placesLayer = CircleLayer("nearby-places-layer", "nearby-places-source")
                                .withProperties(
                                    circleColor("#22C55E"),
                                    circleRadius(9f),
                                    circleStrokeColor("#FFFFFF"),
                                    circleStrokeWidth(2.5f)
                                )
                            style.addLayer(placesLayer)

                            // 2. SAFE ROUTE LINE (CYAN)
                            val routeSource = GeoJsonSource(
                                "route-source",
                                FeatureCollection.fromFeatures(emptyArray())
                            )
                            style.addSource(routeSource)

                            val routeLayer = org.maplibre.android.style.layers.LineLayer("route-layer", "route-source")
                                .withProperties(
                                    org.maplibre.android.style.layers.PropertyFactory.lineColor("#00E5FF"),
                                    org.maplibre.android.style.layers.PropertyFactory.lineWidth(6f),
                                    org.maplibre.android.style.layers.PropertyFactory.lineCap(org.maplibre.android.style.layers.Property.LINE_CAP_ROUND),
                                    org.maplibre.android.style.layers.PropertyFactory.lineJoin(org.maplibre.android.style.layers.Property.LINE_JOIN_ROUND)
                                )
                            style.addLayer(routeLayer)

                            // Trigger an immediate sync in case data arrived before style loaded
                            refreshMapLayers()
                        }
                    }
                }
            }
        )

        // ---------------------------------------------------------
        // TOP CONTROLS
        // ---------------------------------------------------------

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopCenter)
        ) {

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor =
                        MaterialTheme.colorScheme.surface
                            .copy(alpha = 0.92f)
                ),
                elevation =
                    CardDefaults.cardElevation(
                        defaultElevation = 4.dp
                    )
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 12.dp,
                            vertical = 8.dp
                        ),
                    horizontalArrangement =
                        Arrangement.SpaceBetween,
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    Row(
                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {

                        Icon(
                            Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = SatarkCyan,
                            modifier = Modifier.size(18.dp)
                        )

                        Spacer(
                            modifier =
                                Modifier.width(8.dp)
                        )

                        Column {

                            Text(
                                text =
                                    "Live Safe Map • Active Tracking",
                                style =
                                    MaterialTheme.typography.labelLarge,
                                fontWeight =
                                    FontWeight.Bold
                            )

                            Text(
                                text =
                                    "GPS Active • Nearby places",
                                style =
                                    MaterialTheme.typography.bodySmall,
                                color =
                                    MaterialTheme.colorScheme
                                        .onSurfaceVariant
                            )
                        }
                    }

                    SuggestionChip(
                        onClick = {
                            panOffset = Offset.Zero
                            zoomScale = 1.0f
                        },
                        label = {
                            Text(
                                "Recenter",
                                fontSize = 11.sp
                            )
                        }
                    )
                }
            }

            Spacer(
                modifier =
                    Modifier.height(8.dp)
            )

            // -----------------------------------------------------
            // FILTER CHIPS
            // -----------------------------------------------------

            Row(
                modifier =
                    Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(6.dp)
            ) {

                FilterChip(
                    selected =
                        activeFilter == "ALL",
                    onClick = {
                        activeFilter = "ALL"
                    },
                    label = {
                        Text(
                            "All (${reports.size + safePlaces.size})",
                            fontSize = 11.sp
                        )
                    }
                )

                FilterChip(
                    selected =
                        activeFilter == "DANGER",
                    onClick = {
                        activeFilter = "DANGER"
                    },
                    label = {
                        Text(
                            "Danger Zones (${reports.size})",
                            fontSize = 11.sp
                        )
                    }
                )

                FilterChip(
                    selected =
                        activeFilter == "POLICE",
                    onClick = {
                        activeFilter = "POLICE"
                    },
                    label = {
                        Text(
                            "Police & CISF",
                            fontSize = 11.sp
                        )
                    }
                )

                FilterChip(
                    selected =
                        activeFilter == "HOSPITAL",
                    onClick = {
                        activeFilter = "HOSPITAL"
                    },
                    label = {
                        Text(
                            "Hospitals",
                            fontSize = 11.sp
                        )
                    }
                )
            }
        }

        // ---------------------------------------------------------
        // ZOOM CONTROLS
        // ---------------------------------------------------------

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement =
                Arrangement.spacedBy(8.dp)
        ) {

            FloatingActionButton(
                onClick = {
                    zoomScale =
                        (zoomScale * 1.25f)
                            .coerceAtMost(3.5f)
                },
                modifier =
                    Modifier
                        .size(44.dp)
                        .testTag("zoom_in_button"),
                containerColor =
                    MaterialTheme.colorScheme.surface
            ) {

                Icon(
                    Icons.Default.Add,
                    contentDescription =
                        "Zoom In"
                )
            }

            FloatingActionButton(
                onClick = {
                    zoomScale =
                        (zoomScale * 0.8f)
                            .coerceAtLeast(0.6f)
                },
                modifier =
                    Modifier
                        .size(44.dp)
                        .testTag("zoom_out_button"),
                containerColor =
                    MaterialTheme.colorScheme.surface
            ) {

                Icon(
                    Icons.Default.Remove,
                    contentDescription =
                        "Zoom Out"
                )
            }
        }

        // ---------------------------------------------------------
        // DANGER REPORT CARD
        // ---------------------------------------------------------

        if (inspectedReport != null) {

            val report = inspectedReport!!

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp)
                    .testTag("report_inspection_card"),

                shape =
                    RoundedCornerShape(20.dp),

                colors =
                    CardDefaults.cardColors(
                        containerColor =
                            MaterialTheme.colorScheme.surface
                    ),

                elevation =
                    CardDefaults.cardElevation(
                        defaultElevation = 8.dp
                    )
            ) {

                Column(
                    modifier =
                        Modifier.padding(16.dp)
                ) {

                    Row(
                        modifier =
                            Modifier.fillMaxWidth(),

                        horizontalArrangement =
                            Arrangement.SpaceBetween,

                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {

                        Row(
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {

                            Box(
                                modifier =
                                    Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (
                                                report.severity ==
                                                "HIGH"
                                            ) {
                                                SatarkDangerRed
                                            } else {
                                                SatarkWarningAmber
                                            }
                                        ),

                                contentAlignment =
                                    Alignment.Center
                            ) {

                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription =
                                        null,
                                    tint =
                                        Color.White,
                                    modifier =
                                        Modifier.size(20.dp)
                                )
                            }

                            Spacer(
                                modifier =
                                    Modifier.width(10.dp)
                            )

                            Column {

                                Text(
                                    text =
                                        report.title,
                                    style =
                                        MaterialTheme.typography
                                            .titleMedium,
                                    fontWeight =
                                        FontWeight.Bold
                                )

                                Text(
                                    text =
                                        "${report.category} • ${report.verificationStatus}",
                                    style =
                                        MaterialTheme.typography
                                            .bodySmall,
                                    color =
                                        MaterialTheme.colorScheme
                                            .onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                viewModel.clearInspection()
                            }
                        ) {

                            Icon(
                                Icons.Default.Close,
                                contentDescription =
                                    "Close"
                            )
                        }
                    }

                    Spacer(
                        modifier =
                            Modifier.height(10.dp)
                    )

                    Text(
                        text =
                            report.description,
                        style =
                            MaterialTheme.typography
                                .bodyMedium,
                        lineHeight =
                            20.sp
                    )

                    report.aiSummary?.let { ai ->

                        Spacer(
                            modifier =
                                Modifier.height(8.dp)
                        )

                        Text(
                            text =
                                "AI Safety Note: $ai",
                            style =
                                MaterialTheme.typography
                                    .bodySmall,
                            color =
                                SatarkCyan,
                            fontWeight =
                                FontWeight.Medium
                        )
                    }

                    Spacer(
                        modifier =
                            Modifier.height(12.dp)
                    )

                    Row(
                        modifier =
                            Modifier.fillMaxWidth(),

                        horizontalArrangement =
                            Arrangement.SpaceBetween,

                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {

                        Text(
                            text =
                                "Confidence: ${report.confidenceScore}% • ${report.upvotes} Upvotes",
                            style =
                                MaterialTheme.typography
                                    .labelSmall,
                            color =
                                MaterialTheme.colorScheme
                                    .onSurfaceVariant
                        )

                        Button(
                            onClick = {
                                viewModel.upvoteReport(
                                    report.id
                                )
                            },
                            modifier =
                                Modifier.testTag(
                                    "upvote_button_${report.id}"
                                )
                        ) {

                            Icon(
                                Icons.Default.ThumbUp,
                                contentDescription =
                                    null,
                                modifier =
                                    Modifier.size(16.dp)
                            )

                            Spacer(
                                modifier =
                                    Modifier.width(6.dp)
                            )

                            Text(
                                "Upvote / Confirm"
                            )
                        }
                    }
                }
            }

        } else if (inspectedSafePlace != null) {

            val place = inspectedSafePlace!!

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp)
                    .testTag(
                        "safe_place_inspection_card"
                    ),

                shape =
                    RoundedCornerShape(20.dp),

                colors =
                    CardDefaults.cardColors(
                        containerColor =
                            MaterialTheme.colorScheme.surface
                    ),

                elevation =
                    CardDefaults.cardElevation(
                        defaultElevation = 8.dp
                    )
            ) {

                Column(
                    modifier =
                        Modifier.padding(16.dp)
                ) {

                    Row(
                        modifier =
                            Modifier.fillMaxWidth(),

                        horizontalArrangement =
                            Arrangement.SpaceBetween,

                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {

                        Row(
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {

                            Box(
                                modifier =
                                    Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            SatarkPrimary
                                        ),

                                contentAlignment =
                                    Alignment.Center
                            ) {

                                Icon(
                                    Icons.Default.Security,
                                    contentDescription =
                                        null,
                                    tint =
                                        Color.White,
                                    modifier =
                                        Modifier.size(20.dp)
                                )
                            }

                            Spacer(
                                modifier =
                                    Modifier.width(10.dp)
                            )

                            Column {

                                Text(
                                    text =
                                        place.name,
                                    style =
                                        MaterialTheme.typography
                                            .titleMedium,
                                    fontWeight =
                                        FontWeight.Bold
                                )

                                Text(
                                    text =
                                        "${place.verificationStatus} • ${place.distanceMeters}m away",
                                    style =
                                        MaterialTheme.typography
                                            .bodySmall,
                                    color =
                                        SatarkSafeGreen
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                viewModel.clearInspection()
                            }
                        ) {

                            Icon(
                                Icons.Default.Close,
                                contentDescription =
                                    "Close"
                            )
                        }
                    }

                    Spacer(
                        modifier =
                            Modifier.height(10.dp)
                    )

                    Text(
                        text =
                            "Address: ${place.address}",
                        style =
                            MaterialTheme.typography
                                .bodyMedium
                    )

                    Spacer(
                        modifier =
                            Modifier.height(14.dp)
                    )

                    Row(
                        modifier =
                            Modifier.fillMaxWidth(),

                        horizontalArrangement =
                            Arrangement.spacedBy(10.dp)
                    ) {

                        Button(
                            onClick = {
                                viewModel.triggerDialer(
                                    context,
                                    place.phone
                                )
                            },

                            modifier =
                                Modifier
                                    .weight(1f)
                                    .testTag(
                                        "call_safe_place_button"
                                    ),

                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor =
                                        SatarkPrimary
                                )
                        ) {

                            Icon(
                                Icons.Default.Call,
                                contentDescription =
                                    null
                            )

                            Spacer(
                                modifier =
                                    Modifier.width(6.dp)
                            )

                            Text(
                                "Direct Call (${place.phone})"
                            )
                        }
                    }
                }
            }
        }
    }
}