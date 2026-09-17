package com.example.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object RoutingService {

    private const val TAG = "RoutingService"

    suspend fun getRouteCoordinates(
        startLat: Double,
        startLng: Double,
        destLat: Double,
        destLng: Double
    ): List<Pair<Double, Double>> = withContext(Dispatchers.IO) {
        try {
            // Must be HTTPS to comply with Android Network Security Policy
            val urlString = "https://router.project-osrm.org/route/v1/foot/$startLng,$startLat;$destLng,$destLat?overview=full&geometries=geojson"
            Log.d(TAG, "Fetching route: $urlString")

            val connection = URL(urlString).openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.setRequestProperty("User-Agent", "SATARK-Android-App")

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                Log.e(TAG, "OSRM Error Code: $responseCode")
                return@withContext emptyList()
            }

            val response = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(response)
            val routes = json.optJSONArray("routes") ?: return@withContext emptyList()

            if (routes.length() == 0) {
                Log.w(TAG, "No route found by OSRM")
                return@withContext emptyList()
            }

            val geometry = routes.getJSONObject(0).getJSONObject("geometry")
            val coordinates = geometry.getJSONArray("coordinates")

            val points = mutableListOf<Pair<Double, Double>>()
            for (i in 0 until coordinates.length()) {
                val coord = coordinates.getJSONArray(i)
                val lng = coord.getDouble(0)
                val lat = coord.getDouble(1)
                // Store as Pair(latitude, longitude)
                points.add(Pair(lat, lng))
            }

            Log.d(TAG, "Route points received: ${points.size}")
            points
        } catch (e: Exception) {
            Log.e(TAG, "Routing Exception: ${e.message}", e)
            emptyList()
        }
    }
}