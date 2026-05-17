package com.example.trufitrack.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.trufitrack.data.model.*
import com.example.trufitrack.data.repository.RepositoryProvider
import com.example.trufitrack.data.repository.TrufiRepository
import com.example.trufitrack.ui.location.LocationTracker
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DriverViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TrufiRepository = RepositoryProvider.instance
    private val locationTracker = LocationTracker(application)

    private val _authState = MutableStateFlow(DriverAuthUiState())
    val authState: StateFlow<DriverAuthUiState> = _authState.asStateFlow()

    private val _dashboardState = MutableStateFlow(DriverDashboardUiState())
    val dashboardState: StateFlow<DriverDashboardUiState> = _dashboardState.asStateFlow()

    private val _registerForm = MutableStateFlow(DriverRegisterForm())
    val registerForm: StateFlow<DriverRegisterForm> = _registerForm.asStateFlow()

    private val _availableLines = MutableStateFlow<List<TrufiLine>>(emptyList())
    val availableLines: StateFlow<List<TrufiLine>> = _availableLines.asStateFlow()

    private var realLocationJob: Job? = null

    // True en cuanto la primera ubicación válida se confirma escrita en RTDB.
    // Controla la transición WAITING_GPS → ACTIVE.
    private var firstPublishDone = false

    init {
        loadAvailableLines()
    }

    private fun loadAvailableLines() {
        viewModelScope.launch {
            _availableLines.value = repository.getAllLines()
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, error = null) }
            val result = repository.loginDriver(email, password)
            result.fold(
                onSuccess = { driver ->
                    _dashboardState.update { it.copy(driver = driver) }
                    _authState.update { it.copy(isLoading = false, isSuccess = true, driver = driver) }
                    loadDriverRoute(driver.lineId)
                },
                onFailure = { error ->
                    _authState.update {
                        it.copy(isLoading = false, error = error.message ?: "Error al iniciar sesión")
                    }
                }
            )
        }
    }

    fun register() {
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, error = null) }
            val result = repository.registerDriver(_registerForm.value)
            result.fold(
                onSuccess = { driver ->
                    _dashboardState.update { it.copy(driver = driver) }
                    _authState.update { it.copy(isLoading = false, isSuccess = true, driver = driver) }
                },
                onFailure = { error ->
                    _authState.update {
                        it.copy(isLoading = false, error = error.message ?: "Error en el registro")
                    }
                }
            )
        }
    }

    private fun loadDriverRoute(lineId: String) {
        viewModelScope.launch {
            val route = repository.getRouteByLineId(lineId)
            _dashboardState.update { it.copy(assignedRoute = route) }
        }
    }

    fun updateForm(form: DriverRegisterForm) {
        _registerForm.value = form
    }

    fun resetAuthState() {
        _authState.update { it.copy(error = null, isSuccess = false) }
    }

    /**
     * Inicia el viaje en estado WAITING_GPS.
     * NO escribe nada en RTDB aquí; la primera escritura ocurre cuando LocationTracker
     * entrega un fix válido (accuracy ≤ 50m, timestamp ≤ 5s) y el repositorio
     * confirma que está dentro del bbox de Cochabamba.
     */
    fun startTrip() {
        val driver = _dashboardState.value.driver ?: return
        if (driver.verificationStatus != DriverVerificationStatus.VERIFIED) {
            _dashboardState.update { it.copy(error = "Tu cuenta aún no ha sido verificada") }
            return
        }
        firstPublishDone = false
        _dashboardState.update {
            it.copy(
                tripStatus = TripStatus.WAITING_GPS,
                isLocationEnabled = true,
                totalTripsToday = it.totalTripsToday + 1,
                realLocation = null,
                error = null
            )
        }
        Log.d("TrufiDebug", "[DriverVM] startTrip() → WAITING_GPS. Sin escritura RTDB hasta primer GPS válido.")
        startRealLocationTracking(driver)
    }

    fun endTrip() {
        val driver = _dashboardState.value.driver ?: return
        Log.d("TrufiDebug", "[DriverVM] endTrip() driverId=${driver.id} firstPublishDone=$firstPublishDone")
        stopLocationTracking()
        val status = _dashboardState.value.tripStatus
        if (status == TripStatus.ACTIVE || status == TripStatus.WAITING_GPS) {
            viewModelScope.launch {
                repository.endTrip(driver.id, driver.lineId)
            }
        }
        firstPublishDone = false
        _dashboardState.update {
            it.copy(
                tripStatus = TripStatus.IDLE,
                isLocationEnabled = false,
                currentLocation = null,
                realLocation = null
            )
        }
    }

    /**
     * Recoge fixes de LocationTracker (ya filtrados: accuracy ≤ 50m, timestamp ≤ 5s).
     * Capa 2: rechaza (0,0) antes de llamar al repositorio.
     * Cuando la primera escritura a RTDB tiene éxito, transiciona a ACTIVE.
     */
    private fun startRealLocationTracking(driver: Driver) {
        realLocationJob?.cancel()
        realLocationJob = viewModelScope.launch {
            Log.d("TrufiDebug", "[DriverVM] GPS tracking iniciado para driverId=${driver.id}")
            locationTracker.trackLocation(3000L).collect { location ->
                val isValid = location.latitude != 0.0 || location.longitude != 0.0
                Log.d(
                    "TrufiDebug",
                    "[DriverVM] GPS fix: lat=${location.latitude} lng=${location.longitude} " +
                            "acc=${location.accuracy}m isValid=$isValid"
                )
                val userLoc = UserLocation(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    accuracy = location.accuracy,
                    speedMps = location.speed,
                    heading = location.bearing,
                    timestamp = location.time
                )
                _dashboardState.update { it.copy(realLocation = userLoc) }

                if (isValid) {
                    val result = repository.updateDriverLocation(
                        driverId = driver.id,
                        lat = location.latitude,
                        lng = location.longitude,
                        speedKmh = location.speed.toDouble() * 3.6,
                        heading = location.bearing,
                        lineId = driver.lineId,
                        accuracy = location.accuracy
                    )
                    if (result.isSuccess && !firstPublishDone) {
                        firstPublishDone = true
                        _dashboardState.update { it.copy(tripStatus = TripStatus.ACTIVE) }
                        Log.d(
                            "TrufiDebug",
                            "[DriverVM] ACTIVE: ubicación publicada en RTDB → " +
                                    "ubicaciones_activas/${driver.lineId}/${driver.id}"
                        )
                    } else if (result.isFailure) {
                        Log.w("TrufiDebug", "[DriverVM] updateDriverLocation rechazado: ${result.exceptionOrNull()?.message}")
                    }
                }
            }
        }
    }

    private fun stopLocationTracking() {
        realLocationJob?.cancel()
        realLocationJob = null
    }

    fun clearError() {
        _dashboardState.update { it.copy(error = null) }
    }

    fun logout() {
        val driver = _dashboardState.value.driver
        stopLocationTracking()
        val status = _dashboardState.value.tripStatus
        if (driver != null && (status == TripStatus.ACTIVE || status == TripStatus.WAITING_GPS)) {
            viewModelScope.launch { repository.endTrip(driver.id, driver.lineId) }
        }
        repository.signOut()
        firstPublishDone = false
        _dashboardState.value = DriverDashboardUiState()
        _authState.value = DriverAuthUiState()
        _registerForm.value = DriverRegisterForm()
    }

    override fun onCleared() {
        super.onCleared()
        stopLocationTracking()
    }
}
