package com.example.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class RouteResult(
    val destination: NearbyPlace,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val points: List<Pair<Double, Double>>,
    val isNavigable: Boolean
)

object RoutingService {

    private const val TAG = "RoutingService"

    /**
     * Calculates straight-line (Haversine) distance in meters between two coordinates.
     * Used ONLY for initial candidate pruning/filtering (e.g. eliminating places > 5km away),
     * NEVER as the final selection decision.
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
     * Fetches detailed route information (distance in meters, duration in seconds, and geometry coordinates)
     * from OSRM for the specified travel mode (defaults to "foot" as per SATARK safety walking spec).
     */
    suspend fun getRouteDetails(
        startLat: Double,
        startLng: Double,
        destPlace: NearbyPlace,
        mode: String = "foot"
    ): RouteResult = withContext(Dispatchers.IO) {
        try {
            val destLat = destPlace.latitude
            val destLng = destPlace.longitude
            // Must be HTTPS to comply with Android Network Security Policy
            val urlString = "https://router.project-osrm.org/route/v1/$mode/$startLng,$startLat;$destLng,$destLat?overview=full&geometries=geojson"
            Log.d(TAG, "Fetching route for candidate ${destPlace.name}: $urlString")

            val connection = URL(urlString).openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 5000
            connection.readTimeout = 7000
            connection.setRequestProperty("User-Agent", "SATARK-Android-App")

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                Log.e(TAG, "OSRM Error Code $responseCode for ${destPlace.name}")
                return@withContext RouteResult(destPlace, Double.MAX_VALUE, Double.MAX_VALUE, emptyList(), false)
            }

            val response = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(response)
            val code = json.optString("code")
            if (code != "Ok") {
                Log.w(TAG, "OSRM route not found code: $code for ${destPlace.name}")
                return@withContext RouteResult(destPlace, Double.MAX_VALUE, Double.MAX_VALUE, emptyList(), false)
            }

            val routes = json.optJSONArray("routes")
            if (routes == null || routes.length() == 0) {
                Log.w(TAG, "No route geometry found by OSRM for ${destPlace.name}")
                return@withContext RouteResult(destPlace, Double.MAX_VALUE, Double.MAX_VALUE, emptyList(), false)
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
                    // Store as Pair(latitude, longitude)
                    points.add(Pair(lat, lng))
                }
            }

            val isValid = points.isNotEmpty() && distanceMeters < Double.MAX_VALUE
            Log.d(TAG, "Candidate ${destPlace.name}: Road distance=${distanceMeters}m, Time=${durationSeconds}s, Points=${points.size}")
            RouteResult(
                destination = destPlace,
                distanceMeters = distanceMeters,
                durationSeconds = durationSeconds,
                points = points,
                isNavigable = isValid
            )
        } catch (e: Exception) {
            Log.e(TAG, "Routing Exception for ${destPlace.name}: ${e.message}", e)
            RouteResult(destPlace, Double.MAX_VALUE, Double.MAX_VALUE, emptyList(), false)
        }
    }

    /**
     * Backward-compatible helper returning just coordinates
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
     * Evaluates actual navigable routes for multiple nearby safe places and selects the
     * one with the shortest PRACTICAL road/path distance.
     *
     * Selection Criteria:
     * 1. Filters candidate places to remove duplicates and unreasonably distant points (> 6km initial prune).
     * 2. Takes top candidate places (up to maxCandidates, e.g. 5-7) to optimize network calls.
     * 3. Concurrently queries the routing engine for each candidate.
     * 4. Discards unnavigable destinations (no route found / unreachable).
     * 5. Primary sort: Shortest actual navigable route distance (meters).
     * 6. Secondary sort: Estimated travel time (seconds) if distance is nearly identical (within 20m).
     */
    suspend fun findOptimalSafePlaceRoute(
        startLat: Double,
        startLng: Double,
        candidates: List<NearbyPlace>,
        maxCandidatesToEvaluate: Int = 6,
        travelMode: String = "foot"
    ): RouteResult? = coroutineScope {
        if (candidates.isEmpty()) return@coroutineScope null

        // 1. Deduplicate by unique coordinate signature (within ~5 meters)
        val deduplicated = mutableListOf<NearbyPlace>()
        for (place in candidates) {
            val isDuplicate = deduplicated.any { existing ->
                calculateStraightLineDistanceMeters(
                    place.latitude, place.longitude,
                    existing.latitude, existing.longitude
                ) < 5.0
            }
            if (!isDuplicate) {
                deduplicated.add(place)
            }
        }

        // 2. Initial filter: Only consider candidates within a reasonable walking/reachability radius (e.g. 5km)
        // Straight line distance is ONLY used here as a candidate pruning optimization
        val validPruned = deduplicated
            .map { place ->
                val straightLineDist = calculateStraightLineDistanceMeters(startLat, startLng, place.latitude, place.longitude)
                Pair(place, straightLineDist)
            }
            .filter { it.second <= 5000.0 }
            .sortedBy { it.second }
            .take(maxCandidatesToEvaluate)
            .map { it.first }

        if (validPruned.isEmpty()) {
            return@coroutineScope null
        }

        // 3. Compute actual navigable routes in parallel for all candidate safe places
        val deferredRoutes = validPruned.map { candidate ->
            async {
                getRouteDetails(startLat, startLng, candidate, travelMode)
            }
        }

        val evaluatedRoutes = deferredRoutes.awaitAll()

        // 4. Select the optimal safe place:
        // Must be navigable, with shortest route distance, tie-breaker: travel duration
        selectBestRoute(evaluatedRoutes)
    }

    /**
     * Pure comparison logic to facilitate unit testing:
     * - Filters out unnavigable routes.
     * - Selects the route with the shortest actual distance.
     * - Uses estimated travel duration as secondary criterion if distances are within 20m.
     */
    fun selectBestRoute(routes: List<RouteResult>): RouteResult? {
        val validRoutes = routes.filter { it.isNavigable && it.points.isNotEmpty() && it.distanceMeters < 9999999.0 }
        if (validRoutes.isEmpty()) return null

        return validRoutes.minWithOrNull(
            Comparator { r1, r2 ->
                val distDiff = r1.distanceMeters - r2.distanceMeters
                // If route distances are nearly identical (within 20 meters), break tie using travel time
                if (Math.abs(distDiff) < 20.0) {
                    r1.durationSeconds.compareTo(r2.durationSeconds)
                } else {
                    distDiff.compareTo(0.0)
                }
            }
        )
    }
}
