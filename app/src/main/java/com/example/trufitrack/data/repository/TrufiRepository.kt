package com.example.trufitrack.data.repository

import com.example.trufitrack.data.model.*
import kotlinx.coroutines.flow.Flow

interface TrufiRepository {
    suspend fun getAllLines(): List<TrufiLine>
    suspend fun getLineById(id: String): TrufiLine?
    suspend fun searchLines(query: String): List<TrufiLine>
    suspend fun getPopularLines(): List<TrufiLine>
    suspend fun getRouteByLineId(lineId: String): Route?
    suspend fun getActiveTrufisForLine(lineId: String): List<LiveLocation>
    fun streamActiveTrufisForLine(lineId: String): Flow<List<LiveLocation>>
    fun streamAllActiveTrips(): Flow<List<LiveLocation>>
    suspend fun loginDriver(email: String, password: String): Result<Driver>
    suspend fun registerDriver(form: DriverRegisterForm): Result<Driver>
    suspend fun getDriverById(id: String): Driver?
    suspend fun startTrip(initialLocation: LiveLocation): Result<Unit>
    // lineId requerido en FirebaseTrufiRepository para construir la ruta RTDB
    // /ubicaciones_activas/{lineaId}/{uid}. Default "" mantiene compatibilidad con Mock.
    suspend fun endTrip(driverId: String, lineId: String = ""): Result<Unit>
    // lineId y accuracy requeridos para el nodo RTDB y el payload de ubicación.
    // Defaults "" / 0f mantienen compatibilidad con MockTrufiRepository.
    suspend fun updateDriverLocation(
        driverId: String,
        lat: Double,
        lng: Double,
        speedKmh: Double = 0.0,
        heading: Float = 0f,
        lineId: String = "",
        accuracy: Float = 0f
    ): Result<Unit>
    // FirebaseAuth.signOut() es síncrono; MockTrufiRepository: no-op.
    fun signOut()
}
