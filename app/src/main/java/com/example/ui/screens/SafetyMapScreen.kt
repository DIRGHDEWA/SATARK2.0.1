package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.NearbyPlace
import com.example.data.OverpassService
import com.example.data.RoutingService
import com.example.ui.SatarkViewModel
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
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

private data class CategoryChipData(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val iconTint: Color
)

@Composable
fun SafetyMapScreen(
    viewModel: SatarkViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // -------------------------------------------------------------------------
    // 1. GPS & LOCATION PERMISSION MANAGEMENT
    // -------------------------------------------------------------------------
    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    var currentLocation by remember { mutableStateOf<Location?>(null) }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val locationManager = remember { context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager }
    var isGpsEnabled by remember {
        mutableStateOf(
            locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
                    locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Live continuous GPS updates with reasonable power interval (5s)
    DisposableEffect(hasLocationPermission) {
        if (!hasLocationPermission) return@DisposableEffect onDispose {}

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L)
            .setMinUpdateIntervalMillis(2000L)
            .setMinUpdateDistanceMeters(4f)
            .build()

        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                // Reject stale locations older than 3 minutes
                val ageMillis = System.currentTimeMillis() - loc.time
                if (ageMillis < 180000L && loc.latitude != 0.0 && loc.longitude != 0.0) {
                    currentLocation = loc
                    isGpsEnabled = true
                }
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        } catch (_: SecurityException) {}

        onDispose {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }

    // -------------------------------------------------------------------------
    // 2. STATE: PLACES, TRAVEL MODE, ROUTING & SELECTION
    // -------------------------------------------------------------------------
    var allNearbyPlaces by remember { mutableStateOf<List<NearbyPlace>>(emptyList()) }
    var selectedPlace by remember { mutableStateOf<NearbyPlace?>(null) }
    var routePoints by remember { mutableStateOf<List<Pair<Double, Double>>>(emptyList()) }
    var routeDistanceMeters by remember { mutableDoubleStateOf(0.0) }
    var routeDurationSeconds by remember { mutableDoubleStateOf(0.0) }
    var isRoadRouteAvailable by remember { mutableStateOf(false) }
    var isCalculatingRoute by remember { mutableStateOf(false) }

    // Travel Mode: "foot" (Walk) or "driving" (Car)
    var travelMode by remember { mutableStateOf("foot") }
    var isNavigatingMode by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var mapBearing by remember { mutableFloatStateOf(0f) }

    var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }
    var lastFetchedLocation by remember { mutableStateOf<Location?>(null) }
    var isFetchingPlaces by remember { mutableStateOf(false) }

    // Synchronize Map Layers (Places markers, Optimal selected marker, Cyan route line)
    fun refreshMapLayers(placesToShow: List<NearbyPlace>) {
        mapInstance?.getStyle { style ->
            val placesSource = style.getSourceAs<GeoJsonSource>("nearby-places-source")
            val selectedPlaceSource = style.getSourceAs<GeoJsonSource>("selected-place-source")
            val routeSource = style.getSourceAs<GeoJsonSource>("route-source")

            if (placesToShow.isNotEmpty()) {
                val features = placesToShow.map { place ->
                    Feature.fromGeometry(Point.fromLngLat(place.longitude, place.latitude))
                }.toTypedArray()
                placesSource?.setGeoJson(FeatureCollection.fromFeatures(features))
            } else {
                placesSource?.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
            }

            val current = selectedPlace
            if (current != null) {
                val selectedFeature = Feature.fromGeometry(Point.fromLngLat(current.longitude, current.latitude))
                selectedPlaceSource?.setGeoJson(FeatureCollection.fromFeature(selectedFeature))
            } else {
                selectedPlaceSource?.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
            }

            if (routePoints.isNotEmpty() && isRoadRouteAvailable) {
                val pointList = routePoints.map { Point.fromLngLat(it.second, it.first) }
                val lineGeometry = LineString.fromLngLats(pointList)
                routeSource?.setGeoJson(FeatureCollection.fromFeature(Feature.fromGeometry(lineGeometry)))
            } else {
                routeSource?.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
            }
        }
    }

    // Function to calculate route to a specific destination
    fun computeRouteToPlace(place: NearbyPlace, mode: String = travelMode) {
        val location = currentLocation ?: return
        isCalculatingRoute = true
        selectedPlace = place

        coroutineScope.launch {
            val route = withContext(Dispatchers.IO) {
                RoutingService.getRouteDetails(
                    startLat = location.latitude,
                    startLng = location.longitude,
                    destPlace = place,
                    mode = mode
                )
            }

            isCalculatingRoute = false
            if (route.isNavigable && route.points.isNotEmpty()) {
                routePoints = route.points
                routeDistanceMeters = route.distanceMeters
                routeDurationSeconds = route.durationSeconds
                isRoadRouteAvailable = true
            } else {
                routePoints = emptyList()
                val straightDist = RoutingService.calculateStraightLineDistanceMeters(
                    location.latitude, location.longitude, place.latitude, place.longitude
                )
                routeDistanceMeters = straightDist
                val speed = if (mode == "driving") 8.0 else 1.25
                routeDurationSeconds = straightDist / speed
                isRoadRouteAvailable = false
            }
            refreshMapLayers(allNearbyPlaces)
        }
    }

    // Function to find the nearest reachable place and route to it
    fun findAndRouteToNearestCandidate(candidates: List<NearbyPlace>, mode: String = travelMode) {
        val location = currentLocation ?: return
        if (candidates.isEmpty()) return

        isCalculatingRoute = true

        coroutineScope.launch {
            val optimalRoute = withContext(Dispatchers.IO) {
                RoutingService.findOptimalSafePlaceRoute(
                    startLat = location.latitude,
                    startLng = location.longitude,
                    candidates = candidates,
                    maxCandidatesToEvaluate = 5,
                    travelMode = mode
                )
            }

            isCalculatingRoute = false
            if (optimalRoute != null && optimalRoute.isNavigable && optimalRoute.points.isNotEmpty()) {
                selectedPlace = optimalRoute.destination
                routePoints = optimalRoute.points
                routeDistanceMeters = optimalRoute.distanceMeters
                routeDurationSeconds = optimalRoute.durationSeconds
                isRoadRouteAvailable = true
            } else {
                val closest = candidates.minByOrNull {
                    RoutingService.calculateStraightLineDistanceMeters(location.latitude, location.longitude, it.latitude, it.longitude)
                } ?: candidates.firstOrNull()

                selectedPlace = closest
                routePoints = emptyList()
                if (closest != null) {
                    val straightDist = RoutingService.calculateStraightLineDistanceMeters(
                        location.latitude, location.longitude, closest.latitude, closest.longitude
                    )
                    routeDistanceMeters = straightDist
                    val speed = if (mode == "driving") 8.0 else 1.25
                    routeDurationSeconds = straightDist / speed
                }
                isRoadRouteAvailable = false
            }
            refreshMapLayers(allNearbyPlaces)
        }
    }

    // 1. Fetch nearby safety points whenever location is acquired or moved significantly (> 200m)
    LaunchedEffect(currentLocation) {
        val location = currentLocation ?: return@LaunchedEffect
        val lastLoc = lastFetchedLocation

        val shouldFetch = lastLoc == null ||
                RoutingService.calculateStraightLineDistanceMeters(lastLoc.latitude, lastLoc.longitude, location.latitude, location.longitude) > 200.0

        if (shouldFetch && !isFetchingPlaces) {
            isFetchingPlaces = true
            lastFetchedLocation = location

            val places = withContext(Dispatchers.IO) {
                OverpassService.getNearbyPlaces(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    radiusMeters = 3000
                )
            }

            isFetchingPlaces = false
            allNearbyPlaces = places
            refreshMapLayers(places)

            // If no destination is currently selected, automatically select the nearest safe haven
            if (selectedPlace == null && places.isNotEmpty()) {
                findAndRouteToNearestCandidate(places, travelMode)
            }
        }
    }

    // 2. React to Category Chip selection (Section 15, 16, 21):
    // Prioritizes and immediately routes to the nearest destination of that category!
    fun onSelectCategory(categoryId: String) {
        selectedCategory = categoryId
        val location = currentLocation

        coroutineScope.launch {
            val candidatePlaces = if (categoryId == "ALL") {
                allNearbyPlaces
            } else {
                val inMemoryFiltered = allNearbyPlaces.filter { place ->
                    when (categoryId) {
                        "HOSPITAL" -> place.category == "HOSPITAL"
                        "POLICE" -> place.category == "POLICE"
                        "MALL" -> place.category == "MALL"
                        "SAFE_SPOTS" -> place.category in listOf("SAFE_SPOTS", "PUBLIC")
                        "PHARMACY" -> place.category == "PHARMACY"
                        "PUBLIC" -> place.category in listOf("PUBLIC", "SAFE_SPOTS")
                        "TRANSPORT" -> place.category == "TRANSPORT"
                        "ATM" -> place.category == "ATM"
                        "CAFE" -> place.category == "CAFE"
                        else -> true
                    }
                }

                // If in-memory pool has few or no entries for this category, fetch real OSM items for it
                if (inMemoryFiltered.isEmpty() && location != null) {
                    val freshOsmPlaces = withContext(Dispatchers.IO) {
                        OverpassService.getCategoryPlaces(location.latitude, location.longitude, categoryId)
                    }
                    if (freshOsmPlaces.isNotEmpty()) {
                        allNearbyPlaces = (allNearbyPlaces + freshOsmPlaces).distinctBy { it.name }
                        freshOsmPlaces
                    } else {
                        inMemoryFiltered
                    }
                } else {
                    inMemoryFiltered
                }
            }

            if (candidatePlaces.isNotEmpty()) {
                findAndRouteToNearestCandidate(candidatePlaces, travelMode)
            } else {
                Toast.makeText(context, "No $categoryId places found nearby", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Filter places based on search query and active category
    val filteredPlaces = remember(allNearbyPlaces, selectedCategory, searchQuery) {
        allNearbyPlaces.filter { place ->
            val matchesCategory = when (selectedCategory) {
                "ALL" -> true
                "HOSPITAL" -> place.category == "HOSPITAL"
                "POLICE" -> place.category == "POLICE"
                "MALL" -> place.category == "MALL"
                "SAFE_SPOTS" -> place.category in listOf("SAFE_SPOTS", "PUBLIC")
                "PHARMACY" -> place.category == "PHARMACY"
                "PUBLIC" -> place.category in listOf("PUBLIC", "SAFE_SPOTS")
                "TRANSPORT" -> place.category == "TRANSPORT"
                "ATM" -> place.category == "ATM"
                "CAFE" -> place.category == "CAFE"
                else -> true
            }

            val matchesQuery = if (searchQuery.isBlank()) {
                true
            } else {
                place.name.contains(searchQuery, ignoreCase = true) ||
                        place.category.contains(searchQuery, ignoreCase = true) ||
                        place.address.contains(searchQuery, ignoreCase = true)
            }

            matchesCategory && matchesQuery
        }
    }

    LaunchedEffect(filteredPlaces) {
        refreshMapLayers(filteredPlaces)
    }

    // Fits map camera bounds cleanly to the route
    fun fitCameraToRoute(points: List<Pair<Double, Double>>) {
        if (points.size < 2) {
            selectedPlace?.let { p ->
                mapInstance?.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(LatLng(p.latitude, p.longitude), 15.2),
                    800
                )
            }
            return
        }

        try {
            val builder = LatLngBounds.Builder()
            currentLocation?.let { builder.include(LatLng(it.latitude, it.longitude)) }
            points.forEach { (lat, lng) ->
                builder.include(LatLng(lat, lng))
            }
            val bounds = builder.build()
            mapInstance?.animateCamera(
                CameraUpdateFactory.newLatLngBounds(bounds, 160),
                900
            )
        } catch (_: Exception) {}
    }

    // Functional Navigate Handler (Section 20)
    fun onNavigateClicked(place: NearbyPlace) {
        val location = currentLocation
        if (location == null) {
            Toast.makeText(context, "Acquiring your GPS location before routing...", Toast.LENGTH_SHORT).show()
            return
        }

        isNavigatingMode = true

        if (routePoints.isNotEmpty()) {
            fitCameraToRoute(routePoints)
        } else {
            computeRouteToPlace(place, travelMode)
        }
    }

    // Launch Google Maps navigation intent
    fun launchGoogleMapsNavigation(place: NearbyPlace) {
        val modeParam = if (travelMode == "driving") "d" else "w"
        val gmmIntentUri = Uri.parse("google.navigation:q=${place.latitude},${place.longitude}&mode=$modeParam")
        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
        mapIntent.setPackage("com.google.android.apps.maps")
        try {
            context.startActivity(mapIntent)
        } catch (_: Exception) {
            val browserUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${place.latitude},${place.longitude}&travelmode=$travelMode")
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, browserUri))
            } catch (_: Exception) {
                Toast.makeText(context, "Cannot open external maps", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // -------------------------------------------------------------------------
    // CATEGORY CHIP DEFINITIONS
    // -------------------------------------------------------------------------
    val categoryRow1 = remember {
        listOf(
            CategoryChipData("ALL", "All", Icons.Default.GridView, Color(0xFF38BDF8)),
            CategoryChipData("HOSPITAL", "Hospitals", Icons.Default.Add, Color(0xFFEF4444)),
            CategoryChipData("POLICE", "Police & CISF", Icons.Default.Shield, Color(0xFF3B82F6)),
            CategoryChipData("MALL", "Malls", Icons.Default.ShoppingCart, Color(0xFFFBBF24)),
            CategoryChipData("SAFE_SPOTS", "Safe Spots", Icons.Default.Park, Color(0xFF22C55E))
        )
    }

    val categoryRow2 = remember {
        listOf(
            CategoryChipData("PHARMACY", "Pharmacies", Icons.Default.LocalPharmacy, Color(0xFF34D399)),
            CategoryChipData("PUBLIC", "Public Places", Icons.Default.Groups, Color(0xFF38BDF8)),
            CategoryChipData("TRANSPORT", "Transport", Icons.Default.DirectionsBus, Color(0xFF60A5FA)),
            CategoryChipData("ATM", "ATM", Icons.Default.CreditCard, Color(0xFFA855F7)),
            CategoryChipData("CAFE", "Cafes", Icons.Default.LocalCafe, Color(0xFFFB923C))
        )
    }

    // -------------------------------------------------------------------------
    // UI COMPOSITION
    // -------------------------------------------------------------------------
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("safety_map_screen")
    ) {

        // =====================================================================
        // FULL SCREEN MAPLIBRE MAP VIEW
        // =====================================================================
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                try {
                    MapLibre.getInstance(ctx)
                } catch (_: Exception) {}

                val mapOptions = try {
                    MapLibreMapOptions.createFromAttributes(ctx).textureMode(true)
                } catch (_: Exception) {
                    MapLibreMapOptions()
                }

                val mapView = try {
                    MapView(ctx, mapOptions)
                } catch (_: Exception) {
                    MapView(ctx)
                }

                mapView.apply {
                    try {
                        onCreate(null)
                        onStart()
                        onResume()
                    } catch (_: Exception) {}

                    try {
                        getMapAsync { map ->
                            mapInstance = map

                            map.addOnCameraMoveListener {
                                mapBearing = map.cameraPosition.bearing.toFloat()
                            }

                            try {
                                map.setStyle("https://tiles.openfreemap.org/styles/liberty") { style ->
                                    try {
                                        // Center camera
                                        val loc = currentLocation
                                        val targetLatLng = if (loc != null) {
                                            LatLng(loc.latitude, loc.longitude)
                                        } else {
                                            LatLng(28.6139, 77.2090)
                                        }

                                        map.cameraPosition = CameraPosition.Builder()
                                            .target(targetLatLng)
                                            .zoom(14.8)
                                            .build()

                                        // Enable live location component
                                        if (hasLocationPermission) {
                                            map.locationComponent.apply {
                                                activateLocationComponent(
                                                    LocationComponentActivationOptions.builder(ctx, style).build()
                                                )
                                                isLocationComponentEnabled = true
                                                cameraMode = CameraMode.TRACKING
                                                renderMode = RenderMode.COMPASS
                                            }
                                        }

                                        // 1. Nearby Places Circle Layer
                                        val initialPlaces = filteredPlaces.map { place ->
                                            Feature.fromGeometry(Point.fromLngLat(place.longitude, place.latitude))
                                        }.toTypedArray()

                                        val placesSource = GeoJsonSource("nearby-places-source", FeatureCollection.fromFeatures(initialPlaces))
                                        style.addSource(placesSource)

                                        val placesLayer = CircleLayer("nearby-places-layer", "nearby-places-source")
                                            .withProperties(
                                                circleColor("#0288D1"),
                                                circleRadius(9f),
                                                circleStrokeColor("#FFFFFF"),
                                                circleStrokeWidth(2.5f)
                                            )
                                        style.addLayer(placesLayer)

                                        // 2. Selected Place Marker Layer
                                        val selectedPlaceSource = GeoJsonSource("selected-place-source", FeatureCollection.fromFeatures(emptyArray()))
                                        style.addSource(selectedPlaceSource)

                                        val selectedPlaceLayer = CircleLayer("selected-place-layer", "selected-place-source")
                                            .withProperties(
                                                circleColor("#FF2A4D"),
                                                circleRadius(14f),
                                                circleStrokeColor("#FFFFFF"),
                                                circleStrokeWidth(3.5f)
                                            )
                                        style.addLayer(selectedPlaceLayer)

                                        // 3. Electric Cyan Route Line Layer
                                        val routeSource = GeoJsonSource("route-source", FeatureCollection.fromFeatures(emptyArray()))
                                        style.addSource(routeSource)

                                        val routeLayer = LineLayer("route-layer", "route-source")
                                            .withProperties(
                                                lineColor("#00E5FF"),
                                                lineWidth(6f),
                                                lineCap(Property.LINE_CAP_ROUND),
                                                lineJoin(Property.LINE_JOIN_ROUND)
                                            )
                                        style.addLayer(routeLayer)

                                        refreshMapLayers(filteredPlaces)
                                    } catch (_: Exception) {}
                                }
                            } catch (_: Exception) {}
                        }
                    } catch (_: Exception) {}
                }
            },
            onReset = { mapView ->
                try {
                    mapView.onPause()
                    mapView.onStop()
                } catch (_: Exception) {}
            }
        )

        // =====================================================================
        // TOP OVERLAY: HEADER + SEARCH + TRACKING BANNER + CATEGORY CHIPS
        // =====================================================================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .align(Alignment.TopCenter)
        ) {

            // 1. BRANDING HEADER (Logo + Title + SOS Pill + Notifications)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Brand
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.satark_logo),
                        contentDescription = "SATARK Logo",
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row {
                            Text(
                                text = "SAT",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "ARK",
                                color = Color(0xFF38BDF8),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Text(
                            text = "You Are Safer With Awareness",
                            color = Color(0xFF94A3B8),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Right Emergency SOS & Notification Bell
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            viewModel.triggerEmergencySos("Safety Map SOS Button")
                        },
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFFE53935),
                        shadowElevation = 6.dp,
                        modifier = Modifier.testTag("map_header_sos_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Emergency,
                                contentDescription = "SOS",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SOS",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            Toast.makeText(context, "Active Safety Shield: All local safety monitors online", Toast.LENGTH_SHORT).show()
                        },
                        shape = CircleShape,
                        color = Color(0xFF0F2638),
                        border = BorderStroke(1.dp, Color(0xFF1E3A52)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.NotificationsNone,
                                contentDescription = "Notifications",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // 1B. LOCATION STATUS / WARNING BANNERS
            if (!hasLocationPermission) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xEB3B1D1D),
                    border = BorderStroke(1.dp, Color(0xFFEF4444)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            locationPermissionLauncher.launch(
                                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.LocationOff, null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Location permission needed for safe navigation. Tap to allow.",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else if (!isGpsEnabled) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xEB3B2A10),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            try {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            } catch (_: Exception) {}
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Device GPS is off. Tap to turn on Location Services.",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 2. ROUNDED SEARCH BAR
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xEC091F30),
                border = BorderStroke(1.dp, Color(0xFF1B3D58)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search nearby hospitals, police, transit...",
                                color = Color(0xFF64748B),
                                fontSize = 13.5.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(Color(0xFF38BDF8)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("map_search_input")
                        )
                    }

                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice Search",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 3. LIVE SAFE MAP • ACTIVE TRACKING BANNER WITH REAL METRICS & TRAVEL MODE
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xF2081C2B),
                border = BorderStroke(1.dp, Color(0xFF143B52)),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            // Target / Navigation Icon
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isNavigatingMode) Color(0x3038BDF8) else Color(0x2022C55E)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isNavigatingMode) Icons.Default.NearMe else Icons.Default.GpsFixed,
                                    contentDescription = null,
                                    tint = if (isNavigatingMode) Color(0xFF38BDF8) else Color(0xFF22C55E),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isNavigatingMode) "Active Navigation Guidance" else "Live Safe Map • Active Tracking",
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )

                                    currentLocation?.accuracy?.let { acc ->
                                        if (acc in 1f..35f) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color(0x2822C55E))
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            ) {
                                                Text("GPS ±${acc.toInt()}m", color = Color(0xFF22C55E), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                if (isCalculatingRoute) {
                                    Text(
                                        text = "Calculating real road path...",
                                        color = Color(0xFF38BDF8),
                                        fontSize = 11.5.sp
                                    )
                                } else if (selectedPlace != null) {
                                    val distStr = RoutingService.formatDistance(routeDistanceMeters)
                                    val timeStr = RoutingService.formatDuration(routeDurationSeconds)
                                    val arrivalStr = RoutingService.formatArrivalTime(routeDurationSeconds, context)
                                    val modeLabel = if (travelMode == "driving") "drive" else "walk"

                                    val line = if (isRoadRouteAvailable) {
                                        "Optimal: ${selectedPlace!!.name} • $distStr (~$timeStr $modeLabel) • $arrivalStr"
                                    } else {
                                        "Proximity: ${selectedPlace!!.name} • ~$distStr (direct) • Road Route N/A"
                                    }

                                    Text(
                                        text = line,
                                        color = if (isRoadRouteAvailable) Color(0xFF34D399) else Color(0xFFFBBF24),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text(
                                        text = "GPS Connected • ${filteredPlaces.size} safe havens in 3km",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        // Right: Navigate / Action Button
                        Surface(
                            onClick = {
                                selectedPlace?.let { onNavigateClicked(it) } ?: run {
                                    allNearbyPlaces.firstOrNull()?.let { onNavigateClicked(it) }
                                }
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = if (isNavigatingMode) Color(0xFF0D9488) else Color(0xFF0077C2),
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = if (isNavigatingMode) Icons.AutoMirrored.Filled.OpenInNew else Icons.Default.NearMe,
                                    contentDescription = "Navigate",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isNavigatingMode) "Live Nav" else "Navigate",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Travel Mode Toggle Row: 🚶 Walk vs 🚗 Drive
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Walk Button
                            Surface(
                                onClick = {
                                    travelMode = "foot"
                                    selectedPlace?.let { computeRouteToPlace(it, "foot") }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (travelMode == "foot") Color(0xFF0288D1) else Color(0xFF0F2638),
                                border = BorderStroke(1.dp, if (travelMode == "foot") Color(0xFF38BDF8) else Color(0xFF1B3D58))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.DirectionsWalk, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Walk", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Drive Button
                            Surface(
                                onClick = {
                                    travelMode = "driving"
                                    selectedPlace?.let { computeRouteToPlace(it, "driving") }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (travelMode == "driving") Color(0xFF0288D1) else Color(0xFF0F2638),
                                border = BorderStroke(1.dp, if (travelMode == "driving") Color(0xFF38BDF8) else Color(0xFF1B3D58))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.DirectionsCar, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Drive", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Exit navigation if active
                        if (isNavigatingMode) {
                            Text(
                                text = "Exit Nav",
                                color = Color(0xFFEF4444),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { isNavigatingMode = false }
                            )
                        } else if (selectedPlace?.isOfflineCached == true) {
                            Text("Offline Cached Mode", color = Color(0xFFFBBF24), fontSize = 10.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 4. TWO HORIZONTAL ROWS OF CATEGORY FILTER CHIPS
            // Row 1: All, Hospitals, Police & CISF, Malls, Safe Spots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categoryRow1.forEach { chip ->
                    CategoryFilterChip(
                        chip = chip,
                        isSelected = selectedCategory == chip.id,
                        onClick = { onSelectCategory(chip.id) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Row 2: Pharmacies, Public Places, Transport, ATM, Cafes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categoryRow2.forEach { chip ->
                    CategoryFilterChip(
                        chip = chip,
                        isSelected = selectedCategory == chip.id,
                        onClick = { onSelectCategory(chip.id) }
                    )
                }
            }
        }

        // =====================================================================
        // FLOATING MAP CONTROLS (RIGHT SIDE)
        // =====================================================================
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Compass Button
            Surface(
                onClick = {
                    mapInstance?.animateCamera(CameraUpdateFactory.bearingTo(0.0), 400)
                    mapBearing = 0f
                },
                shape = CircleShape,
                color = Color(0xEC091F30),
                border = BorderStroke(1.dp, Color(0xFF1B3D58)),
                shadowElevation = 6.dp,
                modifier = Modifier.size(42.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.rotate(-mapBearing)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(9.dp)
                                .background(Color(0xFFFF304F), RoundedCornerShape(1.dp))
                        )
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(9.dp)
                                .background(Color.White, RoundedCornerShape(1.dp))
                        )
                    }
                }
            }

            // Recenter GPS Button
            Surface(
                onClick = {
                    val loc = currentLocation
                    if (loc != null) {
                        mapInstance?.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(LatLng(loc.latitude, loc.longitude), 15.2),
                            600
                        )
                    } else {
                        Toast.makeText(context, "Acquiring GPS fix...", Toast.LENGTH_SHORT).show()
                    }
                },
                shape = CircleShape,
                color = Color(0xEC091F30),
                border = BorderStroke(1.dp, Color(0xFF1B3D58)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(42.dp)
                    .testTag("map_recenter_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Recenter",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Connected Zoom In / Zoom Out Container
            Surface(
                shape = RoundedCornerShape(21.dp),
                color = Color(0xEC091F30),
                border = BorderStroke(1.dp, Color(0xFF1B3D58)),
                shadowElevation = 6.dp,
                modifier = Modifier.width(42.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { mapInstance?.animateCamera(CameraUpdateFactory.zoomIn(), 300) },
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Zoom In",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0xFF1B3D58))
                    )

                    IconButton(
                        onClick = { mapInstance?.animateCamera(CameraUpdateFactory.zoomOut(), 300) },
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Zoom Out",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Map Layer Toggle Button
            Surface(
                onClick = {
                    Toast.makeText(context, "Tactical Liberty Style Loaded", Toast.LENGTH_SHORT).show()
                },
                shape = CircleShape,
                color = Color(0xEC091F30),
                border = BorderStroke(1.dp, Color(0xFF1B3D58)),
                shadowElevation = 6.dp,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Layers",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // =====================================================================
        // STREET VIEW / QUICK PREVIEW (BOTTOM-LEFT)
        // =====================================================================
        Surface(
            onClick = {
                val p = selectedPlace ?: allNearbyPlaces.firstOrNull()
                if (p != null) {
                    val streetUri = Uri.parse("google.streetview:cbll=${p.latitude},${p.longitude}")
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, streetUri))
                    } catch (_: Exception) {
                        Toast.makeText(context, "Street View: ${p.name}", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            color = Color(0xEC091F30),
            border = BorderStroke(1.dp, Color(0xFF1B3D58)),
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, bottom = 196.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                    contentDescription = "Street View",
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Street View",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // =====================================================================
        // SELECTED PLACE BOTTOM INFORMATION CARD (MATCHING REFERENCE IMAGE 2)
        // =====================================================================
        AnimatedVisibility(
            visible = selectedPlace != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 14.dp, end = 14.dp, bottom = 96.dp)
        ) {
            selectedPlace?.let { place ->
                val distStr = RoutingService.formatDistance(routeDistanceMeters)
                val timeStr = RoutingService.formatDuration(routeDurationSeconds)
                val arrivalStr = RoutingService.formatArrivalTime(routeDurationSeconds, context)
                val modeLabel = if (travelMode == "driving") "drive" else "walk"

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xF50A1D2B)),
                    border = BorderStroke(1.dp, Color(0xFF1E3A52)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("selected_safe_place_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Thumbnail Image / Facility Visual
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(BorderStroke(1.dp, Color(0xFF22435F)), RoundedCornerShape(14.dp))
                                .background(Color(0xFF0F2638)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.satark_hero_banner_1789220461767),
                                contentDescription = place.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Middle Information Column
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = place.name,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(3.dp))

                            // Real distance, travel duration, and arrival ETA
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isRoadRouteAvailable) "$distStr (~$timeStr $modeLabel)" else "~$distStr (direct proximity)",
                                    color = if (isRoadRouteAvailable) Color(0xFF34D399) else Color(0xFFFBBF24),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                if (isRoadRouteAvailable) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = arrivalStr,
                                        color = Color(0xFF38BDF8),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Safe Place Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x2822C55E))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = Color(0xFF22C55E),
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (place.isVerifiedEmergency) "Emergency Safe Haven" else "Safe Place",
                                        color = Color(0xFF22C55E),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Hours and Call Info Row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = place.openingHours,
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.sp
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable {
                                        viewModel.triggerDialer(context, place.phone)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Call,
                                        contentDescription = "Call",
                                        tint = Color(0xFF38BDF8),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Call (${place.phone})",
                                        color = Color(0xFF38BDF8),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Right Action Column (Close & Navigate)
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.height(76.dp)
                        ) {
                            IconButton(
                                onClick = { selectedPlace = null },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Dismiss",
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Button(
                                onClick = {
                                    if (isNavigatingMode) {
                                        launchGoogleMapsNavigation(place)
                                    } else {
                                        onNavigateClicked(place)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isNavigatingMode) Color(0xFF0D9488) else Color(0xFF0077C2),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .height(38.dp)
                                    .testTag("navigate_place_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isNavigatingMode) Icons.AutoMirrored.Filled.OpenInNew else Icons.Default.NearMe,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isNavigatingMode) "Open Maps" else "Navigate",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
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
private fun CategoryFilterChip(
    chip: CategoryChipData,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) Color(0xFF0077C2) else Color(0xEC091F30),
        border = BorderStroke(
            1.dp,
            if (isSelected) Color(0xFF38BDF8) else Color(0xFF1B3D58)
        ),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = chip.icon,
                contentDescription = null,
                tint = if (isSelected) Color.White else chip.iconTint,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = chip.label,
                color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                fontSize = 11.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}