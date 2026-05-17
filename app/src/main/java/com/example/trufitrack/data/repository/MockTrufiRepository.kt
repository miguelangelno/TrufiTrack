package com.example.trufitrack.data.repository

import com.example.trufitrack.data.mock.MockData
import com.example.trufitrack.data.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlin.random.Random

class MockTrufiRepository : TrufiRepository {

    private val rng = Random(System.currentTimeMillis())

    // Lista mutable de conductores registrados — comienza con los datos semilla.
    // Los nuevos registros se añaden aquí y persisten durante la sesión de la app.
    private val registeredDrivers: MutableList<Driver> = MockData.drivers.toMutableList()

    override suspend fun getAllLines(): List<TrufiLine> {
        delay(400)
        return MockData.trufiLines
    }

    override suspend fun getLineById(id: String): TrufiLine? {
        delay(200)
        return MockData.trufiLines.find { it.id == id }
    }

    override suspend fun searchLines(query: String): List<TrufiLine> {
        delay(300)
        if (query.isBlank()) return MockData.trufiLines
        return MockData.trufiLines.filter { line ->
            line.number.contains(query, ignoreCase = true) ||
                    line.name.contains(query, ignoreCase = true) ||
                    line.origin.contains(query, ignoreCase = true) ||
                    line.destination.contains(query, ignoreCase = true) ||
                    line.stops.any { it.contains(query, ignoreCase = true) }
        }
    }

    override suspend fun getPopularLines(): List<TrufiLine> {
        delay(300)
        return MockData.trufiLines.filter { it.id in MockData.popularLineIds }
    }

    override suspend fun getRouteByLineId(lineId: String): Route? {
        delay(300)
        return MockData.routes[lineId]
    }

    // Returns only drivers who have an active trip for this line.
    override suspend fun getActiveTrufisForLine(lineId: String): List<LiveLocation> {
        delay(300)
        return ActiveTripsStore.forLine(lineId)
    }

    // Real-time stream from ActiveTripsStore — only shows trips that conductores started.
    override fun streamActiveTrufisForLine(lineId: String): Flow<List<LiveLocation>> =
        ActiveTripsStore.streamForLine(lineId)

    override fun streamAllActiveTrips(): Flow<List<LiveLocation>> =
        ActiveTripsStore.streamAll()

    override suspend fun loginDriver(email: String, password: String): Result<Driver> {
        delay(1200)
        if (email.isBlank() || password.isBlank()) {
            return Result.failure(Exception("Por favor ingresa tu correo y contraseña"))
        }
        if (password.length < 6) {
            return Result.failure(Exception("La contraseña debe tener al menos 6 caracteres"))
        }
        val driver = registeredDrivers.find {
            it.email.equals(email.trim(), ignoreCase = true) && it.passwordHash == password
        } ?: return Result.failure(
            Exception("Correo o contraseña incorrectos. Si no tienes cuenta, regístrate primero.")
        )
        return Result.success(driver)
    }

    override suspend fun registerDriver(form: DriverRegisterForm): Result<Driver> {
        delay(1500)
        if (form.name.isBlank()) return Result.failure(Exception("El nombre completo es obligatorio"))
        if (form.email.isBlank()) return Result.failure(Exception("El correo electrónico es obligatorio"))
        if (form.ci.isBlank()) return Result.failure(Exception("La cédula de identidad es obligatoria"))
        if (form.password.length < 6) return Result.failure(Exception("La contraseña debe tener al menos 6 caracteres"))
        if (form.password != form.confirmPassword) return Result.failure(Exception("Las contraseñas no coinciden"))
        if (form.lineId.isBlank()) return Result.failure(Exception("Debes seleccionar una línea"))
        // Rechazar email duplicado
        if (registeredDrivers.any { it.email.equals(form.email.trim(), ignoreCase = true) }) {
            return Result.failure(Exception("Ya existe una cuenta registrada con ese correo electrónico"))
        }
        val line = MockData.trufiLines.find { it.id == form.lineId }
        val newDriver = Driver(
            id = "driver_${System.currentTimeMillis()}",
            name = form.name.trim(),
            email = form.email.trim().lowercase(),
            phone = form.phone.trim(),
            ci = form.ci.trim(),
            lineId = form.lineId,
            lineName = "${line?.number ?: ""} - ${line?.name ?: ""}",
            vehicleId = "veh_${System.currentTimeMillis()}",
            vehiclePlate = form.vehiclePlate.trim().uppercase(),
            licenseNumber = form.licenseNumber.trim(),
            verificationStatus = DriverVerificationStatus.VERIFIED,
            rating = 0f,
            totalTrips = 0,
            passwordHash = form.password
        )
        // Guardar en la lista mutable para que pueda iniciar sesión después
        registeredDrivers.add(newDriver)
        return Result.success(newDriver)
    }

    override suspend fun getDriverById(id: String): Driver? {
        delay(200)
        return registeredDrivers.find { it.id == id }
    }

    // Registers the driver's live location in the shared store.
    // Passengers will see this driver from this moment onward.
    override suspend fun startTrip(initialLocation: LiveLocation): Result<Unit> {
        delay(600)
        ActiveTripsStore.register(initialLocation)
        return Result.success(Unit)
    }

    // Removes the driver from the shared store.
    // Passengers will stop seeing this driver immediately.
    override suspend fun endTrip(driverId: String, lineId: String): Result<Unit> {
        delay(400)
        ActiveTripsStore.unregister(driverId)
        return Result.success(Unit)
    }

    override suspend fun updateDriverLocation(
        driverId: String,
        lat: Double,
        lng: Double,
        speedKmh: Double,
        heading: Float,
        lineId: String,
        accuracy: Float
    ): Result<Unit> {
        ActiveTripsStore.updateLocation(driverId, lat, lng, speedKmh, heading)
        return Result.success(Unit)
    }

    override fun signOut() { /* no-op en modo mock */ }
}

object RepositoryProvider {
    val instance: TrufiRepository by lazy { FirebaseTrufiRepository() }
}
