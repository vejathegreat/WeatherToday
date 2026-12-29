package com.velaphi.weathertoday.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import com.velaphi.weathertoday.domain.model.Coordinates
import com.velaphi.weathertoday.domain.repository.LocationProvider
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

private const val LOCATION_TIMEOUT_MS = 10_000L

class FusedLocationProvider(private val context: Context) : LocationProvider {

    private val client by lazy { LocationServices.getFusedLocationProviderClient(context) }

    /** Approximate location is accurate enough for weather, so either permission will do. */
    override fun hasPermission(): Boolean =
        isGranted(Manifest.permission.ACCESS_FINE_LOCATION) ||
            isGranted(Manifest.permission.ACCESS_COARSE_LOCATION)

    private fun isGranted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    override suspend fun currentLocation(): Coordinates? {
        if (!hasPermission()) return null
        val location = freshLocation() ?: client.lastLocation.awaitOrNull()
        return location?.let { Coordinates(it.latitude, it.longitude) }
    }

    @SuppressLint("MissingPermission")
    private suspend fun freshLocation(): Location? {
        // Balanced accuracy may never turn on GPS, which leaves nothing to go by when there is no
        // Wi-Fi or cell position. GPS needs the precise permission.
        val priority = if (isGranted(Manifest.permission.ACCESS_FINE_LOCATION)) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }
        val cancellation = CancellationTokenSource()
        return try {
            withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
                client.getCurrentLocation(priority, cancellation.token).awaitOrNull()
            }
        } finally {
            cancellation.cancel()
        }
    }

    private suspend fun Task<Location>.awaitOrNull(): Location? =
        suspendCancellableCoroutine { continuation ->
            addOnCompleteListener { task ->
                if (continuation.isActive) {
                    continuation.resume(if (task.isSuccessful) task.result else null)
                }
            }
        }
}
