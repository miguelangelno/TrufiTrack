package com.example.trufitrack.data.repository

import android.util.Log
import com.example.trufitrack.data.model.LiveLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

/**
 * Shared in-memory store for trips that are currently active.
 * A driver's entry exists here ONLY while they have an active trip.
 * Passengers read from here — no fake data ever enters this store.
 */
object ActiveTripsStore {
    private val _trips = MutableStateFlow<Map<String, LiveLocation>>(emptyMap())

    fun register(location: LiveLocation) {
        _trips.value = _trips.value + (location.driverId to location)
        Log.d("TrufiDebug", "[Store] REGISTER driverId=${location.driverId} name=${location.driverName} lineId=${location.lineId} lat=${location.latitude} lng=${location.longitude} | storeSize=${_trips.value.size}")
    }

    fun updateLocation(driverId: String, lat: Double, lng: Double, speedKmh: Double, heading: Float) {
        val current = _trips.value[driverId] ?: run {
            Log.w("TrufiDebug", "[Store] UPDATE ignorado — driverId=$driverId no está en store")
            return
        }
        _trips.value = _trips.value + (driverId to current.copy(
            latitude = lat,
            longitude = lng,
            speedKmh = speedKmh,
            heading = heading,
            timestamp = System.currentTimeMillis()
        ))
        Log.d("TrufiDebug", "[Store] UPDATE driverId=$driverId lat=$lat lng=$lng speed=${speedKmh.toInt()}km/h | storeSize=${_trips.value.size}")
    }

    fun unregister(driverId: String) {
        val existed = _trips.value.containsKey(driverId)
        _trips.value = _trips.value - driverId
        Log.d("TrufiDebug", "[Store] UNREGISTER driverId=$driverId (existía=$existed) | storeSize=${_trips.value.size}")
    }

    fun forLine(lineId: String): List<LiveLocation> =
        _trips.value.values.filter { it.lineId == lineId }

    fun streamForLine(lineId: String): Flow<List<LiveLocation>> =
        _trips.asStateFlow().map { map -> map.values.filter { it.lineId == lineId } }

    fun streamAll(): Flow<List<LiveLocation>> =
        _trips.asStateFlow().map { it.values.toList() }
}
