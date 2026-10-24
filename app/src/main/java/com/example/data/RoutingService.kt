package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class RouteResult(
    val destination: NearbyPlace,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val points: List<Pair<Double, Double>>,
    val isNavigable: Boolean,
    val travelMode: String = "foot",
    val isRoadRoute: Boolean = true,
    val failureReason: String? = null
)

object RoutingService {

    private const val TAG = "RoutingService"

    /**
     * Calculates straight-line (Haversine) distance in meters between two coordinates.
     */
    fun calculateStraightLineDistanceMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val earthRadius = 6371000.0 // meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadius * c
    }

    /**
     * Formats distance into meters or kilometers appropriately.
     */
    fun formatDistance(distanceMeters: Double): String {
        if (distanceMeters <= 0 || distanceMeters == Double.MAX_VALUE) return ""
        return if (distanceMeters >= 1000) {
            String.format(Locale.US, "%.1f km", distanceMeters / 1000.0)
        } else {
            "${distanceMeters.roundToInt()} m"
        }
    }

    /**
     * Formats travel duration into minutes or hours & minutes.
     */
    fun formatDuration(durationSeconds: Double): String {
        if (durationSeconds <= 0 || durationSeconds == Double.MAX_VALUE) return ""
        val totalMinutes = (durationSeconds / 60.0).roundToInt().coerceAtLeast(1)
        return if (totalMinutes < 60) {
            "$totalMinutes min"
        } else {
            val hours = totalMinutes / 60
            val mins = totalMinutes % 60
            if (mins > 0) "${hours} hr ${mins} min" else "${hours} hr"
        }
    }

    /**
     * Computes the arrival clock time using device locale and local time zone.
     * E.g. "ETA 1:45 PM"
     */
    fun formatArrivalTime(durationSeconds: Double, context: Context? = null): String {
        if (durationSeconds <= 0 || durationSeconds == Double.MAX_VALUE) return "ETA unavailable"
        val arrivalMillis = System.currentTimeMillis() + (durationSeconds * 1000).toLong()

        val timeString = if (context != null) {
            val timeFormat = android.text.format.DateFormat.getTimeFormat(context)
            timeFormat.format(Date(arrivalMillis))
        } else {
            val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
            sdf.format(Date(arrivalMillis))
        }
        return "ETA $timeString"
    }

    /**
     * Fetches real road-network route from OSRM for walking ("foot") or driving ("driving").
     */
    suspend fun getRouteDetails(
        startLat: Double,
        startLng: Double,
        destPlace: NearbyPlace,
        mode: String = "foot"
    ): RouteResult = withContext(Dispatchers.IO) {
        val osrmMode = if (mode.equals("driving", ignoreCase = true) || mode.equals("car", ignoreCase = true)) {
            "driving"
        } else {
            "foot"
        }

        val destLat = destPlace.latitude
        val destLng = destPlace.longitude

        val straightDist = calculateStraightLineDistanceMeters(startLat, startLng, destLat, destLng)

        try {
            val urlString = "https://router.project-osrm.org/route/v1/$osrmMode/$startLng,$startLat;$destLng,$destLat?overview=full&geometries=geojson"
            Log.d(TAG, "Requesting OSRM road route: mode=$osrmMode dest=${destPlace.name}")

            val connection = URL(urlString).openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 6000
            connection.readTimeout = 8000
            connection.setRequestProperty("User-Agent", "SatarkSafetyApp/1.0 (Android; Route Engine)")

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                Log.w(TAG, "OSRM returned HTTP $responseCode for ${destPlace.name}")
                return@withContext buildFallbackRoute(destPlace, straightDist, osrmMode, "OSRM HTTP $responseCode")
            }

            val response = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(response)
            val code = json.optString("code")
            if (code != "Ok") {
                Log.w(TAG, "OSRM code was not Ok: $code")
                return@withContext buildFallbackRoute(destPlace, straightDist, osrmMode, "Route not found ($code)")
            }

            val routes = json.optJSONArray("routes")
            if (routes == null || routes.length() == 0) {
                return@withContext buildFallbackRoute(destPlace, straightDist, osrmMode, "No routes returned")
            }

            val bestRoute = routes.getJSONObject(0)
            val distanceMeters = bestRoute.optDouble("distance", Double.MAX_VALUE)
            val durationSeconds = bestRoute.optDouble("duration", Double.MAX_VALUE)

            val geometry = bestRoute.optJSONObject("geometry")
            val coordinates = geometry?.optJSONArray("coordinates")

            val points = mutableListOf<Pair<Double, Double>>()
            if (coordinates != null) {
                for (i in 0 until coordinates.length()) {
                    val coord = coordinates.getJSONArray(i)
                    val lng = coord.getDouble(0)
                    val lat = coord.getDouble(1)
                    points.add(Pair(lat, lng))
                }
            }

            val isValid = points.isNotEmpty() && distanceMeters < Double.MAX_VALUE
            if (isValid) {
                RouteResult(
                    destination = destPlace,
                    distanceMeters = distanceMeters,
                    durationSeconds = durationSeconds,
                    points = points,
                    isNavigable = true,
                    travelMode = osrmMode,
                    isRoadRoute = true
                )
            } else {
                buildFallbackRoute(destPlace, straightDist, osrmMode, "Invalid road points")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Routing exception for ${destPlace.name}: ${e.message}")
            buildFallbackRoute(destPlace, straightDist, osrmMode, e.message)
        }
    }

    private fun buildFallbackRoute(
        destPlace: NearbyPlace,
        straightDist: Double,
        mode: String,
        reason: String?
    ): RouteResult {
        // Walking avg speed ~ 1.3 m/s (~4.7 km/h), driving ~ 8.0 m/s in city (~29 km/h)
        val estimatedDuration = if (mode == "driving") {
            (straightDist * 1.3) / 8.0
        } else {
            (straightDist * 1.25) / 1.3
        }

        return RouteResult(
            destination = destPlace,
            distanceMeters = straightDist,
            durationSeconds = estimatedDuration,
            points = emptyList(), // Never draw a fake polyline!
            isNavigable = false,
            travelMode = mode,
            isRoadRoute = false,
            failureReason = reason
        )
    }

    /**
     * Backward-compatible helper returning coordinates.
     */
    suspend fun getRouteCoordinates(
        startLat: Double,
        startLng: Double,
        destLat: Double,
        destLng: Double
    ): List<Pair<Double, Double>> {
        val dummyPlace = NearbyPlace("Target", "SAFE", destLat, destLng)
        return getRouteDetails(startLat, startLng, dummyPlace).points
    }

    /**
     * Evaluates actual navigable road routes for nearby candidate places
     * and selects the one with the shortest reachable road distance & travel time.
     */
    suspend fun findOptimalSafePlaceRoute(
        startLat: Double,
        startLng: Double,
        candidates: List<NearbyPlace>,
        maxCandidatesToEvaluate: Int = 5,
        travelMode: String = "foot"
    ): RouteResult? = coroutineScope {
        if (candidates.isEmpty()) return@coroutineScope null

        // 1. Deduplicate candidates by location (< 20m)
        val deduplicated = mutableListOf<NearbyPlace>()
        for (place in candidates) {
            val duplicate = deduplicated.any { existing ->
                calculateStraightLineDistanceMeters(
                    place.latitude, place.longitude,
                    existing.latitude, existing.longitude
                ) < 20.0
            }
            if (!duplicate) {
                deduplicated.add(place)
            }
        }

        // 2. Sort by straight line distance first to select top candidate evaluation pool
        val sortedCandidates = deduplicated
            .map { place ->
                val dist = calculateStraightLineDistanceMeters(startLat, startLng, place.latitude, place.longitude)
                Pair(place.copy(straightLineDistanceMeters = dist), dist)
            }
            .filter { it.second <= 6000.0 } // Within 6 km reachable corridor
            .sortedBy { it.second }
            .take(maxCandidatesToEvaluate)
            .map { it.first }

        if (sortedCandidates.isEmpty()) {
            val closest = deduplicated.minByOrNull {
                calculateStraightLineDistanceMeters(startLat, startLng, it.latitude, it.longitude)
            } ?: return@coroutineScope null
            return@coroutineScope getRouteDetails(startLat, startLng, closest, travelMode)
        }

        // 3. Concurrently calculate real road routes for the top candidates
        val deferredRoutes = sortedCandidates.map { candidate ->
            async {
                getRouteDetails(startLat, startLng, candidate, travelMode)
            }
        }

        val evaluatedRoutes = deferredRoutes.awaitAll()

        // 4. Select the optimal safe place:
        // Prioritizes true road-navigable routes with shortest road distance.
        selectBestRoute(evaluatedRoutes) ?: evaluatedRoutes.firstOrNull()
    }

    /**
     * Compares evaluated routes:
     * - Filters for navigable routes.
     * - Selects route with minimum road distance.
     * - Breaks ties (within 30m) using travel time.
     */
    fun selectBestRoute(routes: List<RouteResult>): RouteResult? {
        val validRoutes = routes.filter { it.isNavigable && it.points.isNotEmpty() && it.distanceMeters < Double.MAX_VALUE }
        if (validRoutes.isEmpty()) return null

        return validRoutes.minWithOrNull(
            Comparator { r1, r2 ->
                val distDiff = r1.distanceMeters - r2.distanceMeters
                if (Math.abs(distDiff) < 30.0) {
                    r1.durationSeconds.compareTo(r2.durationSeconds)
                } else {
                    distDiff.compareTo(0.0)
                }
            }
        )
    }
}
