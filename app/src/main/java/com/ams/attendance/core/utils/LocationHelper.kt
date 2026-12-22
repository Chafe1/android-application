package com.ams.attendance.core.utils

import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class CapturedLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val isLiveDeviceReading: Boolean
)

/**
 * Foreground-only location helper using Google Play Services Location.
 * Never collects location silently in the background.
 */
object LocationHelper {

    fun isLocationEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): Result<CapturedLocation> {
        if (!isLocationEnabled(context)) {
            return Result.failure(IllegalStateException("Device location services are turned off."))
        }
        return suspendCancellableCoroutine { cont ->
            try {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val tokenSource = CancellationTokenSource()
                cont.invokeOnCancellation { tokenSource.cancel() }

                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
                    .addOnSuccessListener { location ->
                        if (location != null) {
                            cont.resume(
                                Result.success(
                                    CapturedLocation(
                                        latitude = location.latitude,
                                        longitude = location.longitude,
                                        accuracyMeters = location.accuracy,
                                        isLiveDeviceReading = true
                                    )
                                )
                            )
                        } else {
                            client.lastLocation
                                .addOnSuccessListener { last ->
                                    if (last != null) {
                                        cont.resume(
                                            Result.success(
                                                CapturedLocation(
                                                    latitude = last.latitude,
                                                    longitude = last.longitude,
                                                    accuracyMeters = last.accuracy,
                                                    isLiveDeviceReading = true
                                                )
                                            )
                                        )
                                    } else {
                                        cont.resume(
                                            Result.failure(
                                                IllegalStateException("Unable to determine current GPS coordinates.")
                                            )
                                        )
                                    }
                                }
                                .addOnFailureListener { err ->
                                    cont.resume(Result.failure(err))
                                }
                        }
                    }
                    .addOnFailureListener { err ->
                        cont.resume(Result.failure(err))
                    }
            } catch (e: SecurityException) {
                cont.resume(Result.failure(e))
            } catch (e: Exception) {
                cont.resume(Result.failure(e))
            }
        }
    }

    /**
     * Haversine distance in meters between two WGS-84 coordinates.
     * NOTE: Only used for local mock eligibility indication. Official proximity validation
     * must be performed on the backend server.
     */
    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadius = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadius * c
    }
}
