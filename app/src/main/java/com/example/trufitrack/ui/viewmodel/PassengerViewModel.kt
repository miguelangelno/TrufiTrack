package com.example.trufitrack.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.trufitrack.data.model.LineDetailUiState
import com.example.trufitrack.data.model.LiveMapUiState
import com.example.trufitrack.data.model.PassengerHomeUiState
import com.example.trufitrack.data.repository.RepositoryProvider
import com.example.trufitrack.data.repository.TrufiRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PassengerViewModel : ViewModel() {

    private val repository: TrufiRepository = RepositoryProvider.instance

    private val _homeState = MutableStateFlow(PassengerHomeUiState())
    val homeState: StateFlow<PassengerHomeUiState> = _homeState.asStateFlow()

    private val _lineDetailState = MutableStateFlow(LineDetailUiState())
    val lineDetailState: StateFlow<LineDetailUiState> = _lineDetailState.asStateFlow()

    private val _liveMapState = MutableStateFlow(LiveMapUiState())
    val liveMapState: StateFlow<LiveMapUiState> = _liveMapState.asStateFlow()

    private var liveMapJob: Job? = null
    private var activeTripsObserverJob: Job? = null

    init {
        loadHome()
        observeActiveTrips()
    }

    fun loadHome() {
        viewModelScope.launch {
            _homeState.update { it.copy(isLoading = true, error = null) }
            try {
                val all = repository.getAllLines()
                val popular = repository.getPopularLines()
                _homeState.update {
                    it.copy(
                        isLoading = false,
                        allLines = all,
                        popularLines = popular,
                        filteredLines = all
                    )
                }
            } catch (e: Exception) {
                _homeState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    // Keeps totalActiveVehicles updated in real time from the shared trip store.
    private fun observeActiveTrips() {
        activeTripsObserverJob?.cancel()
        activeTripsObserverJob = viewModelScope.launch {
            repository.streamAllActiveTrips().collect { trips ->
                _homeState.update { it.copy(totalActiveVehicles = trips.size) }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _homeState.update { it.copy(searchQuery = query) }
        viewModelScope.launch {
            val filtered = repository.searchLines(query)
            _homeState.update { it.copy(filteredLines = filtered) }
        }
    }

    fun loadLineDetail(lineId: String) {
        viewModelScope.launch {
            _lineDetailState.update { it.copy(isLoading = true, error = null) }
            try {
                val line = repository.getLineById(lineId)
                val route = repository.getRouteByLineId(lineId)
                _lineDetailState.update {
                    it.copy(isLoading = false, line = line, route = route)
                }
            } catch (e: Exception) {
                _lineDetailState.update { it.copy(isLoading = false, error = e.message) }
            }
            // Stream en tiempo real para activeTrufis de esta línea
            repository.streamActiveTrufisForLine(lineId).collect { trufis ->
                _lineDetailState.update { it.copy(activeTrufis = trufis) }
            }
        }
    }

    fun startLiveMap(lineId: String) {
        liveMapJob?.cancel()
        _liveMapState.update { it.copy(isLoading = true, activeTrufis = emptyList()) }
        Log.d("TrufiDebug", "[PassengerVM] startLiveMap(lineId=$lineId) — iniciando colección del store")
        liveMapJob = viewModelScope.launch {
            // Cargar línea y ruta EN PARALELO con el collect del store.
            // Así activeTrufis se popula de inmediato sin esperar los delays de red.
            launch {
                val lineDeferred = async { repository.getLineById(lineId) }
                val routeDeferred = async { repository.getRouteByLineId(lineId) }
                val line = lineDeferred.await()
                val route = routeDeferred.await()
                _liveMapState.update { it.copy(isLoading = false, line = line, route = route) }
                Log.d("TrufiDebug", "[PassengerVM] Línea y ruta cargadas: line=${line?.number} routePoints=${route?.points?.size}")
            }
            // Suscripción al store: emite el estado actual inmediatamente y luego cada cambio.
            // No espera la carga de línea/ruta — arranca al mismo tiempo.
            repository.streamActiveTrufisForLine(lineId).collect { trufis ->
                Log.d("TrufiDebug", "[PassengerVM] activeTrufis recibido del store: count=${trufis.size} drivers=${trufis.map { it.driverId + "@" + it.lineId }}")
                _liveMapState.update { it.copy(activeTrufis = trufis) }
            }
        }
    }

    fun stopLiveMap() {
        liveMapJob?.cancel()
        liveMapJob = null
    }

    /**
     * El pasajero no comparte su ubicación. Solo actualiza si se puede mostrar
     * la ubicación propia en el mapa (después de aceptar el permiso).
     * La ubicación del pasajero NUNCA se envía al conductor.
     */
    fun onLocationPermissionResult(granted: Boolean) {
        _liveMapState.update { it.copy(hasLocationPermission = granted) }
    }

    override fun onCleared() {
        super.onCleared()
        liveMapJob?.cancel()
        activeTripsObserverJob?.cancel()
    }
}
