package com.example.data

import android.location.Location
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class RoutePoint(
    val latitude: Double,
    val longitude: Double
)

data class RouteCalculationResult(
    val points: List<RoutePoint>,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val travelMode: String,
    val isOfflineFallback: Boolean = false,
    val summary: String = ""
)

object RoutingService {

    suspend fun calculateRoute(
        startLat: Double,
        startLon: Double,
        destLat: Double,
        destLon: Double,
        mode: String = "walking" // "walking" or "driving"
    ): RouteCalculationResult = withContext(Dispatchers.IO) {
        val osrmMode = if (mode.equals("driving", ignoreCase = true)) "driving" else "walking"
        val urlStr = String.format(
            Locale.US,
            "https://router.project-osrm.org/route/v1/%s/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson",
            osrmMode,
            startLon,
            startLat,
            destLon,
            destLat
        )

        try {
            val url = URL(urlStr)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 10000
                setRequestProperty("User-Agent", "SATARK-Android-Router/2.0")
            }

            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()

                val json = JSONObject(body)
                val routes = json.optJSONArray("routes")
                if (routes != null && routes.length() > 0) {
                    val primaryRoute = routes.getJSONObject(0)
                    val distance = primaryRoute.optDouble("distance", 0.0)
                    val duration = primaryRoute.optDouble("duration", 0.0)
                    val geometry = primaryRoute.optJSONObject("geometry")
                    val coordsArray = geometry?.optJSONArray("coordinates")

                    val routePoints = mutableListOf<RoutePoint>()
                    if (coordsArray != null) {
                        for (i in 0 until coordsArray.length()) {
                            val coord = coordsArray.getJSONArray(i)
                            val lon = coord.getDouble(0)
                            val lat = coord.getDouble(1)
                            routePoints.add(RoutePoint(lat, lon))
                        }
                    }

                    if (routePoints.isNotEmpty()) {
                        return@withContext RouteCalculationResult(
                            points = routePoints,
                            distanceMeters = distance,
                            durationSeconds = duration,
                            travelMode = osrmMode.uppercase(),
                            isOfflineFallback = false,
                            summary = "Real-time road network route via open routing engine"
                        )
                    }
                }
            } else {
                connection.disconnect()
            }
        } catch (e: Exception) {
            // Network or timeout failure; fall back to interpolated path
        }

        // Geometric Interpolation Fallback for offline resilience
        val results = FloatArray(1)
        Location.distanceBetween(startLat, startLon, destLat, destLon, results)
        val directDistance = results[0].toDouble()
        val estimatedDuration = if (osrmMode == "driving") directDistance / 8.3 else directDistance / 1.4 // ~30 km/h or ~5 km/h

        val interpolated = mutableListOf<RoutePoint>()
        val steps = 10
        for (i in 0..steps) {
            val fraction = i.toDouble() / steps.toDouble()
            val lat = startLat + (destLat - startLat) * fraction
            val lon = startLon + (destLon - startLon) * fraction
            interpolated.add(RoutePoint(lat, lon))
        }

        RouteCalculationResult(
            points = interpolated,
            distanceMeters = directDistance,
            durationSeconds = estimatedDuration,
            travelMode = osrmMode.uppercase(),
            isOfflineFallback = true,
            summary = "Direct emergency line route (Network routing engine unavailable)"
        )
    }
}
