package com.example.trufitrack.ui.screens.passenger

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.trufitrack.data.model.LiveLocation
import com.example.trufitrack.data.model.UserLocation
import kotlin.math.*
import com.example.trufitrack.ui.components.*
import com.example.trufitrack.ui.location.LocationTracker
import com.example.trufitrack.ui.theme.*
import com.example.trufitrack.ui.viewmodel.PassengerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveMapScreen(
    lineId: String,
    viewModel: PassengerViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.liveMapState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val locationTracker = remember { LocationTracker(context) }

    // ── OS-level permission (what the system granted before) ───────────────────
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    // ── Per-session choice: user explicitly said "Sí, mostrar mi ubicación" ───
    // Resets every time this composable enters composition (i.e., each visit).
    var locationActivatedInSession by remember { mutableStateOf(false) }

    // ── Ubicación real del pasajero (FusedLocationProvider) ───────────────────
    // null = sin fix todavía o ubicación no activada
    var passengerLocation by remember { mutableStateOf<UserLocation?>(null) }

    // ── Dialog state ──────────────────────────────────────────────────────────
    var showLocationConsentDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
        if (granted) {
            locationActivatedInSession = true
            viewModel.onLocationPermissionResult(true)
        }
    }

    // Always ask per session — consent dialog shows once each time user enters map.
    LaunchedEffect(lineId) {
        Log.d("TrufiDebug", "[LiveMapScreen] LaunchedEffect lineId=$lineId — llamando startLiveMap")
        viewModel.startLiveMap(lineId)
        showLocationConsentDialog = true
    }

    // Log cada vez que cambia la lista de trufis activos
    LaunchedEffect(state.activeTrufis) {
        Log.d("TrufiDebug", "[LiveMapScreen] activeTrufis actualizado: count=${state.activeTrufis.size} items=${state.activeTrufis.map { "${it.driverName}(${it.latitude},${it.longitude})" }}")
    }

    // Rastreo continuo con FusedLocationProvider — solo cuando el usuario activó la ubicación
    LaunchedEffect(locationActivatedInSession, hasLocationPermission) {
        if (locationActivatedInSession && hasLocationPermission) {
            locationTracker.trackLocation(3000L).collect { loc ->
                passengerLocation = UserLocation(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    accuracy = loc.accuracy,
                    speedMps = loc.speed,
                    heading = loc.bearing,
                    timestamp = loc.time
                )
            }
        } else {
            passengerLocation = null
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.stopLiveMap() }
    }

    // ── Diálogo de consentimiento ─────────────────────────────────────────────
    // Aparece siempre al entrar al mapa — no se activa ubicación sin que el usuario elija.
    if (showLocationConsentDialog) {
        AlertDialog(
            onDismissRequest = { showLocationConsentDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(TrufiBlue.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.MyLocation,
                        contentDescription = null,
                        tint = TrufiBlue,
                        modifier = Modifier.size(28.dp)
                    )
                }
            },
            title = {
                Text(
                    "¿Ver tu posición en el mapa?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Podemos mostrar tu posición actual como un punto azul en el mapa.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StatusActive.copy(alpha = 0.08f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = null,
                                tint = StatusActive,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                "Tu posición NO se comparte con nadie. Solo visible en tu pantalla.",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusActive,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLocationConsentDialog = false
                        if (hasLocationPermission) {
                            // OS permission already granted → activate directly
                            locationActivatedInSession = true
                            viewModel.onLocationPermissionResult(true)
                        } else {
                            // Request OS permission — callback sets locationActivatedInSession
                            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TrufiBlue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sí, mostrar mi posición", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showLocationConsentDialog = false },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Solo ver la ruta")
                }
            }
        )
    }

    // ── Colores ────────────────────────────────────────────────────────────────
    val lineColor = state.line?.colorHex?.let {
        try { Color(android.graphics.Color.parseColor(it)) }
        catch (e: Exception) { TrufiBlue }
    } ?: TrufiBlue

    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val liveDotAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_pulse"
    )

    var mapLoaded by remember { mutableStateOf(false) }
    val activeTrufiCount = state.activeTrufis.size

    // ── Scaffold ───────────────────────────────────────────────────────────────
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            state.line?.let { "Línea ${it.number} · En Vivo" } ?: "Mapa en Vivo",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            when {
                                activeTrufiCount == 0 -> "Sin trufis activos · Cochabamba"
                                activeTrufiCount == 1 -> "1 trufi en viaje · Cochabamba"
                                else -> "$activeTrufiCount trufis en viaje · Cochabamba"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                },
                actions = {
                    // LIVE badge — solo cuando hay trufis activos
                    if (activeTrufiCount > 0) {
                        Row(
                            modifier = Modifier
                                .padding(end = 14.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF4ADE80).copy(alpha = liveDotAlpha))
                            )
                            Text(
                                "LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = lineColor
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            // ── Mapa OSM ───────────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.55f)
            ) {
                TrufiMapView(
                    modifier = Modifier.fillMaxSize(),
                    routePoints = state.route?.points ?: emptyList(),
                    activeTrufis = state.activeTrufis,
                    lineColor = lineColor,
                    hasLocationPermission = hasLocationPermission && locationActivatedInSession,
                    passengerLocation = passengerLocation,
                    onMapLoaded = { mapLoaded = true }
                )

                // Overlay de carga inicial del mapa
                if (!mapLoaded) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = lineColor,
                                modifier = Modifier.size(38.dp),
                                strokeWidth = 3.dp
                            )
                            Text(
                                "Cargando mapa OpenStreetMap...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // ── Badge de estado de ubicación ─────────────────────────────
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.75f),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when {
                            locationActivatedInSession && hasLocationPermission && passengerLocation != null -> {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF4ADE80))
                                )
                                Text(
                                    "Tu posición está activa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            locationActivatedInSession && hasLocationPermission && passengerLocation == null -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 1.5.dp,
                                    color = TrufiBlue
                                )
                                Text(
                                    "Ubicación no disponible aún",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                            locationActivatedInSession && !hasLocationPermission -> {
                                Icon(
                                    Icons.Default.LocationOff,
                                    contentDescription = null,
                                    tint = StatusPending,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    "Permiso GPS denegado",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                            else -> {
                                Icon(
                                    Icons.Default.LocationOff,
                                    contentDescription = null,
                                    tint = TrufiOrangeLight,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    "Tu posición no está activa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                                TextButton(
                                    onClick = { showLocationConsentDialog = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        "Activar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TrufiOrangeLight,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Contador de trufis — esquina superior derecha ─────────────
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    shadowElevation = 8.dp
                ) {
                    if (activeTrufiCount == 0) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                Icons.Default.DirectionsBus,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                "Sin trufis",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "$activeTrufiCount",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = lineColor
                            )
                            Text(
                                if (activeTrufiCount == 1) "en viaje" else "en viaje",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // ── Panel inferior: lista de trufis ────────────────────────────────
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.45f),
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 12.dp,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    // Encabezado del panel
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(lineColor)
                                )
                                Text(
                                    "Trufis en Viaje",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                if (state.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = lineColor
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = lineColor.copy(alpha = 0.1f)
                            ) {
                                Text(
                                    "Tiempo real",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = lineColor,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Estado vacío — claro y honesto, sin datos inventados
                    if (state.activeTrufis.isEmpty() && !state.isLoading) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 28.dp, vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(70.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.DirectionsBus,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Text(
                                    "No hay trufis activos en este momento",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    "Aparecerán aquí cuando un conductor verificado inicie su viaje para esta línea.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Lista de trufis activos reales — solo vienen de ActiveTripsStore
                    items(state.activeTrufis, key = { it.vehicleId }) { trufi ->
                        LiveTrufiCard(
                            trufi = trufi,
                            lineColor = lineColor,
                            passengerLocation = passengerLocation,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

// ─── Tarjeta de trufi activo ──────────────────────────────────────────────────

@Composable
private fun LiveTrufiCard(
    trufi: LiveLocation,
    lineColor: Color,
    passengerLocation: UserLocation?,
    modifier: Modifier = Modifier
) {
    // Calcular distancia al conductor (solo si el pasajero compartió su ubicación)
    val trufiHasCoords = !trufi.latitude.isNaN() && !trufi.longitude.isNaN() &&
            (trufi.latitude != 0.0 || trufi.longitude != 0.0)
    val distKm: Double? = if (passengerLocation != null && trufiHasCoords) {
        haversineDistanceKm(
            passengerLocation.latitude, passengerLocation.longitude,
            trufi.latitude, trufi.longitude
        )
    } else null

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Accent lateral con el color de la línea
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
                    .background(lineColor)
            )
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(lineColor.copy(alpha = 0.2f), lineColor.copy(alpha = 0.06f))
                            )
                        )
                        .border(1.5.dp, lineColor.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.DirectionsBus,
                        contentDescription = null,
                        tint = lineColor,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        trufi.driverName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Placa ${trufi.vehiclePlate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (trufi.speedKmh > 0) {
                        Spacer(Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.Speed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                "${trufi.speedKmh.toInt()} km/h",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                    // Distancia y tiempo estimado al conductor
                    if (distKm != null) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TrufiBlue.copy(alpha = 0.08f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = TrufiBlue,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    formatDistanceEta(distKm, trufi.speedKmh),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TrufiBlue,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StatusActive.copy(alpha = 0.1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(StatusActive)
                            )
                            Text(
                                "EN VIAJE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = StatusActive,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─── Funciones de distancia (Haversine) ──────────────────────────────────────

private fun haversineDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val φ1 = lat1 * PI / 180
    val φ2 = lat2 * PI / 180
    val dφ = (lat2 - lat1) * PI / 180
    val dλ = (lon2 - lon1) * PI / 180
    val a = sin(dφ / 2).pow(2) + cos(φ1) * cos(φ2) * sin(dλ / 2).pow(2)
    return r * 2 * atan2(sqrt(a), sqrt(1 - a))
}

private fun formatDistanceEta(distKm: Double, speedKmh: Double): String {
    val distStr = when {
        distKm < 0.1  -> "< 100 m"
        distKm < 1.0  -> "${(distKm * 1000).toInt()} m"
        distKm < 10.0 -> "${"%.1f".format(distKm)} km"
        else          -> "${distKm.toInt()} km"
    }
    val speed = if (speedKmh >= 5) speedKmh else 20.0
    val etaMin = ((distKm / speed) * 60).toInt().coerceAtLeast(1)
    return "$distStr · ~$etaMin min"
}
