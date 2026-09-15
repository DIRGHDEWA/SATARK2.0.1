package com.example.domain

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

data class EmergencyLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null,
    val provider: String = "GPS",
    val timestamp: Long = System.currentTimeMillis(),
    val isRealGps: Boolean = true,
    val readableCoordinates: String = String.format(Locale.US, "%.5f° N, %.5f° E", latitude, longitude),
    val mapsUrl: String = String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", latitude, longitude)
)

class EmergencyLocationManager(private val context: Context) {

    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    /**
     * Attempts to acquire current live GPS location with high accuracy within a 4-second timeout.
     * Falls back to last-known location or system LocationManager if Google Play Services times out.
     */
    suspend fun getCurrentLocation(): EmergencyLocation? = withContext(Dispatchers.IO) {
        if (!hasLocationPermission()) {
            return@withContext null
        }

        val cts = CancellationTokenSource()

        // 1. Try high-accuracy fresh location from FusedLocationProviderClient
        val freshLocation: Location? = try {
            withTimeoutOrNull(4000L) {
                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cts.token
                ).await()
            }
        } catch (e: Exception) {
            null
        }

        if (freshLocation != null && freshLocation.latitude != 0.0) {
            return@withContext EmergencyLocation(
                latitude = freshLocation.latitude,
                longitude = freshLocation.longitude,
                accuracyMeters = if (freshLocation.hasAccuracy()) freshLocation.accuracy else null,
                provider = "FusedLocation (High Accuracy)",
                timestamp = freshLocation.time,
                isRealGps = true
            )
        }

        // 2. Fallback to last known location from FusedLocationProviderClient
        val lastKnown: Location? = try {
            fusedLocationClient.lastLocation.await()
        } catch (e: Exception) {
            null
        }

        if (lastKnown != null && lastKnown.latitude != 0.0) {
            return@withContext EmergencyLocation(
                latitude = lastKnown.latitude,
                longitude = lastKnown.longitude,
                accuracyMeters = if (lastKnown.hasAccuracy()) lastKnown.accuracy else null,
                provider = "FusedLocation (Last Known)",
                timestamp = lastKnown.time,
                isRealGps = true
            )
        }

        // 3. Fallback to Android native LocationManager (GPS or Network)
        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (locationManager != null) {
                val gpsLoc = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                val netLoc = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                val best = when {
                    gpsLoc != null && netLoc != null -> if (gpsLoc.time >= netLoc.time) gpsLoc else netLoc
                    gpsLoc != null -> gpsLoc
                    else -> netLoc
                }
                if (best != null && best.latitude != 0.0) {
                    return@withContext EmergencyLocation(
                        latitude = best.latitude,
                        longitude = best.longitude,
                        accuracyMeters = if (best.hasAccuracy()) best.accuracy else null,
                        provider = "Native LocationManager (${best.provider})",
                        timestamp = best.time,
                        isRealGps = true
                    )
                }
            }
        } catch (e: Exception) {
            // Permission or security exception
        }

        return@withContext null
    }
}
