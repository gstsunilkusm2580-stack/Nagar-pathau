package com.example.data.geo

import android.annotation.SuppressLint
import android.content.Context
import com.example.data.firebase.awaitResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

data class GpsReading(
    val lat: Double,
    val lng: Double,
    val insideBarbardiya: Boolean,
    val nearestLabel: String
)

class DeviceLocationHelper(private val context: Context) {
    private val fusedClient by lazy {
        LocationServices.getFusedLocationProviderClient(context.applicationContext)
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentGps(): Result<GpsReading> {
        return try {
            val cts = CancellationTokenSource()
            val loc = fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .awaitResult()
                ?: fusedClient.lastLocation.awaitResult()

            if (loc != null) {
                val inside = BarbardiyaGeo.isInsideBarbardiya(loc.latitude, loc.longitude)
                val label = if (inside) {
                    BarbardiyaGeo.nearestLandmarkLabel(loc.latitude, loc.longitude)
                } else {
                    "Outside Barbardiya (${String.format("%.4f", loc.latitude)}, ${String.format("%.4f", loc.longitude)})"
                }
                Result.success(
                    GpsReading(
                        lat = loc.latitude,
                        lng = loc.longitude,
                        insideBarbardiya = inside,
                        nearestLabel = label
                    )
                )
            } else {
                Result.failure(IllegalStateException("GPS signal unavailable. Select a Barbardiya ward landmark or tap the map."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
