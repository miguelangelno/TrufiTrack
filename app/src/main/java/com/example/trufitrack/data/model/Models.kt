package com.example.trufitrack.data.model

// ─── Enums ────────────────────────────────────────────────────────────────────

enum class UserRole { PASSENGER, DRIVER }

enum class DriverVerificationStatus {
    PENDING,
    VERIFIED,
    REJECTED,
    SUSPENDED
}

enum class TripStatus {
    IDLE,
    WAITING_GPS,
    ACTIVE,
    PAUSED
}

// ─── Domain Models ────────────────────────────────────────────────────────────

data class TrufiLine(
    val id: String,
    val number: String,
    val name: String,
    val description: String,
    val origin: String,
    val destination: String,
    val distanceKm: Double,
    val estimatedMinutes: Int,
    val colorHex: String,
    val stops: List<String>,
    val totalVehicles: Int = 0
)

data class RoutePoint(
    val latitude: Double,
    val longitude: Double,
    val stopName: String = ""
)

data class Route(
    val id: String,
    val lineId: String,
    val points: List<RoutePoint>
)

data class Vehicle(
    val id: String,
    val licensePlate: String,
    val driverId: String,
    val lineId: String,
    val model: String,
    val capacity: Int,
    val isActive: Boolean
)

data class LiveLocation(
    val driverId: String,
    val driverName: String,
    val vehicleId: String,
    val vehiclePlate: String,
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Double,
    val heading: Float,
    val timestamp: Long,
    val lineId: String,
    val tripStatus: TripStatus,
    val accuracy: Float = 0f
)

data class Driver(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val ci: String = "",
    val lineId: String,
    val lineName: String,
    val vehicleId: String,
    val vehiclePlate: String,
    val licenseNumber: String,
    val verificationStatus: DriverVerificationStatus,
    val profileImageUrl: String = "",
    val rating: Float = 4.5f,
    val totalTrips: Int = 0,
    val passwordHash: String = ""
)

data class Passenger(
    val id: String,
    val name: String = "Visitante",
    val isAnonymous: Boolean = true
)

// ─── Location Models ──────────────────────────────────────────────────────────

data class UserLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float = 0f,
    val speedMps: Float = 0f,
    val heading: Float = 0f,
    val timestamp: Long = System.currentTimeMillis()
)

// ─── UI State Models ──────────────────────────────────────────────────────────

data class PassengerHomeUiState(
    val isLoading: Boolean = false,
    val allLines: List<TrufiLine> = emptyList(),
    val popularLines: List<TrufiLine> = emptyList(),
    val searchQuery: String = "",
    val filteredLines: List<TrufiLine> = emptyList(),
    val totalActiveVehicles: Int = 0,
    val error: String? = null
)

data class LineDetailUiState(
    val isLoading: Boolean = false,
    val line: TrufiLine? = null,
    val route: Route? = null,
    val activeTrufis: List<LiveLocation> = emptyList(),
    val error: String? = null
)

data class LiveMapUiState(
    val isLoading: Boolean = false,
    val line: TrufiLine? = null,
    val route: Route? = null,
    val activeTrufis: List<LiveLocation> = emptyList(),
    val hasLocationPermission: Boolean = false,
    val error: String? = null
)

data class DriverAuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false,
    val driver: Driver? = null
)

data class DriverDashboardUiState(
    val driver: Driver? = null,
    val tripStatus: TripStatus = TripStatus.IDLE,
    val isLocationEnabled: Boolean = false,
    val currentLocation: LiveLocation? = null,
    val realLocation: UserLocation? = null,
    val assignedRoute: Route? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val totalTripsToday: Int = 0
)

data class DriverRegisterForm(
    val name: String = "",
    val ci: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val lineId: String = "",
    val licenseNumber: String = "",
    val vehiclePlate: String = ""
)
