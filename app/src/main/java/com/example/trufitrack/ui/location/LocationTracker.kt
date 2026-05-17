package com.example.trufitrack.ui.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Looper
import android.util.Log
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private const val MAX_ACCURACY_M = 50f
private const val MAX_AGE_MS = 5_000L

class LocationTracker(context: Context) {

    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    /**
     * Emite solo fixes GPS que pasen las 3 reglas de validación (capa 1):
     *  - No null
     *  - accuracy ≤ 50 m
     *  - timestamp no más viejo que 5 s
     *
     * Los fixes descartados se loguean pero NO se emiten; DriverViewModel y
     * FirebaseTrufiRepository aplican sus propias capas adicionales (2 y 3).
     */
    @SuppressLint("MissingPermission")
    fun trackLocation(intervalMs: Long = 3000L): Flow<Location> = callbackFlow {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(intervalMs / 2)
            .setMinUpdateDistanceMeters(5f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                val ageMs = System.currentTimeMillis() - loc.time
                when {
                    loc.accuracy > MAX_ACCURACY_M ->
                        Log.d("GPS", "Descartado: accuracy=${loc.accuracy}m > ${MAX_ACCURACY_M}m")
                    ageMs > MAX_AGE_MS ->
                        Log.d("GPS", "Descartado: fix tiene ${ageMs}ms > ${MAX_AGE_MS}ms")
                    else -> trySend(loc)
                }
            }
        }

        fusedLocationClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        awaitClose { fusedLocationClient.removeLocationUpdates(callback) }
    }
}
