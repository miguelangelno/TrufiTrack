package com.example.trufitrack.ui.screens.driver

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.trufitrack.data.model.DriverVerificationStatus
import com.example.trufitrack.data.model.TripStatus
import com.example.trufitrack.ui.components.*
import com.example.trufitrack.ui.theme.*
import com.example.trufitrack.ui.viewmodel.DriverViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverDashboardScreen(
    viewModel: DriverViewModel,
    onLogout: () -> Unit
) {
    val state by viewModel.dashboardState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showLogoutDialog by remember { mutableStateOf(false) }
    var showEndTripDialog by remember { mutableStateOf(false) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
        if (granted) {
            val s = viewModel.dashboardState.value
            if (s.tripStatus == TripStatus.IDLE &&
                s.driver?.verificationStatus == DriverVerificationStatus.VERIFIED
            ) {
                viewModel.startTrip()
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    // ── Diálogos ─────────────────────────────────────────────────────────────
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = { Icon(Icons.Default.Logout, contentDescription = null) },
            title = { Text("Cerrar sesión") },
            text = { Text("¿Seguro que deseas cerrar sesión? Si tienes un viaje activo, se detendrá y dejarás de aparecer para los pasajeros.") },
            confirmButton = {
                Button(
                    onClick = { showLogoutDialog = false; viewModel.logout(); onLogout() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Cerrar sesión") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showLogoutDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showEndTripDialog) {
        AlertDialog(
            onDismissRequest = { showEndTripDialog = false },
            icon = {
                Icon(
                    Icons.Default.StopCircle,
                    contentDescription = null,
                    tint = StatusRejected
                )
            },
            title = { Text("Finalizar viaje") },
            text = {
                Text("¿Confirmas finalizar el viaje?\n\nTu ubicación dejará de compartirse y desaparecerás del mapa de pasajeros inmediatamente.")
            },
            confirmButton = {
                Button(
                    onClick = { showEndTripDialog = false; viewModel.endTrip() },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRejected)
                ) { Text("Sí, finalizar") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showEndTripDialog = false }) { Text("Cancelar") }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Panel del Conductor",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        state.driver?.lineName?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showLogoutDialog = true }) {
                        Icon(Icons.Default.Logout, contentDescription = "Salir", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = TrufiBlueDark)
            )
        }
    ) { padding ->
        val driver = state.driver
        if (driver == null) {
            LoadingScreen()
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // ── Header con perfil ───────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(TrufiBlueDark, TrufiBlue, TrufiBlueVivid)
                        )
                    )
                    .padding(24.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Avatar inicial
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                driver.name.take(1).uppercase(),
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                driver.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                driver.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Spacer(Modifier.height(6.dp))
                            VerificationBadge(status = driver.verificationStatus)
                        }
                    }

                    // Stats
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DriverStatChip(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Route,
                            label = "Línea",
                            value = driver.lineName.substringBefore(" -").trim()
                        )
                        DriverStatChip(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.LocalShipping,
                            label = "Viajes hoy",
                            value = "${state.totalTripsToday}"
                        )
                        DriverStatChip(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Star,
                            label = "Rating",
                            value = if (driver.rating > 0) "${driver.rating}★" else "—"
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ── Control del viaje ────────────────────────────────────────────
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = when (state.tripStatus) {
                            TripStatus.ACTIVE -> StatusActive.copy(alpha = 0.07f)
                            else -> MaterialTheme.colorScheme.surface
                        }
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "Estado del viaje",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    when {
                                        state.tripStatus == TripStatus.ACTIVE && state.realLocation != null ->
                                            "GPS activo · Visible para pasajeros"
                                        state.tripStatus == TripStatus.ACTIVE ->
                                            "GPS activo · Visible para pasajeros"
                                        state.tripStatus == TripStatus.WAITING_GPS ->
                                            "Esperando primera señal GPS · No visible aún"
                                        else ->
                                            "No estás en viaje · GPS inactivo"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TripStatusChip(tripStatus = state.tripStatus)
                        }

                        TrufiDivider()

                        // Indicador GPS: visible tanto en WAITING_GPS como en ACTIVE
                        if (state.tripStatus == TripStatus.ACTIVE || state.tripStatus == TripStatus.WAITING_GPS) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (state.realLocation != null)
                                    StatusActive.copy(alpha = 0.08f)
                                else
                                    StatusPending.copy(alpha = 0.08f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    PulsingDot(
                                        color = if (state.realLocation != null) StatusActive else StatusPending
                                    )
                                    Column {
                                        val currentLoc = state.realLocation
                                        if (currentLoc != null) {
                                            Text(
                                                "GPS activo · Compartiendo con pasajeros",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = StatusActive
                                            )
                                            Text(
                                                "${String.format(java.util.Locale.US, "%.5f", currentLoc.latitude)}°S, " +
                                                        "${String.format(java.util.Locale.US, "%.5f", -currentLoc.longitude)}°O · " +
                                                        "${(currentLoc.speedMps * 3.6).toInt()} km/h",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            Text(
                                                "Buscando señal GPS...",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = StatusPending
                                            )
                                            Text(
                                                if (state.tripStatus == TripStatus.WAITING_GPS)
                                                    "No visible aún · Aparecerás cuando el GPS sea válido (acc ≤ 50 m)"
                                                else
                                                    "Visible para pasajeros · Marcador en mapa cuando GPS confirme posición",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            TrufiDivider()
                        }

                        // Botón principal
                        if (state.tripStatus == TripStatus.IDLE) {
                            Button(
                                onClick = {
                                    if (!hasLocationPermission) {
                                        permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                    } else if (driver.verificationStatus == DriverVerificationStatus.VERIFIED) {
                                        viewModel.startTrip()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp),
                                shape = RoundedCornerShape(16.dp),
                                enabled = driver.verificationStatus == DriverVerificationStatus.VERIFIED && !state.isLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StatusActive,
                                    disabledContainerColor = StatusInactiveContainer
                                )
                            ) {
                                if (state.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        "Comenzar viaje",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            // Avisos de bloqueo
                            if (driver.verificationStatus != DriverVerificationStatus.VERIFIED) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            "Cuenta pendiente de verificación. No puedes iniciar viajes.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }

                            if (!hasLocationPermission) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = StatusPending.copy(alpha = 0.1f)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.LocationOff,
                                            contentDescription = null,
                                            tint = StatusPending,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            "Se necesita permiso de ubicación GPS para comenzar un viaje.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusPending
                                        )
                                    }
                                }
                            }
                        } else {
                            Button(
                                onClick = { showEndTripDialog = true },
                                modifier = Modifier.fillMaxWidth().height(58.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StatusRejected)
                            ) {
                                if (state.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.StopCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        "Finalizar viaje",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Mapa con ruta asignada ────────────────────────────────────
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(top = 18.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(TrufiBlue.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Map,
                                    contentDescription = null,
                                    tint = TrufiBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    "Tu ruta asignada",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    driver.lineName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))

                        TrufiMapView(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp),
                            routePoints = state.assignedRoute?.points ?: emptyList(),
                            activeTrufis = emptyList(),
                            driverRealLocation = state.realLocation,
                            lineColor = TrufiBlue,
                            // Mostrar ubicación del conductor en el mapa solo cuando está en viaje activo
                            hasLocationPermission = hasLocationPermission && state.tripStatus == TripStatus.ACTIVE,
                            autoFocusDriver = state.tripStatus == TripStatus.ACTIVE
                        )

                        if (state.tripStatus == TripStatus.IDLE) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.LocationOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        "Inicia un viaje para activar el GPS y aparecer para los pasajeros",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Start
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Datos del vehículo ─────────────────────────────────────────
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(TrufiOrange.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.DirectionsCar,
                                    contentDescription = null,
                                    tint = TrufiOrange,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                "Datos del vehículo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        TrufiDivider()
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            InfoItem(label = "Placa", value = driver.vehiclePlate, modifier = Modifier.weight(1f))
                            InfoItem(label = "Licencia", value = driver.licenseNumber, modifier = Modifier.weight(1f))
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            InfoItem(label = "Teléfono", value = driver.phone, modifier = Modifier.weight(1f))
                            if (driver.ci.isNotBlank()) {
                                InfoItem(label = "C.I.", value = driver.ci, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun VerificationBadge(status: DriverVerificationStatus) {
    val (color, label, icon) = when (status) {
        DriverVerificationStatus.VERIFIED -> Triple(StatusActive, "Verificado", Icons.Default.Verified)
        DriverVerificationStatus.PENDING -> Triple(StatusPending, "Pendiente de verificación", Icons.Default.HourglassEmpty)
        DriverVerificationStatus.REJECTED -> Triple(StatusRejected, "Rechazado", Icons.Default.Cancel)
        DriverVerificationStatus.SUSPENDED -> Triple(StatusInactive, "Suspendido", Icons.Default.Block)
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.2f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TripStatusChip(tripStatus: TripStatus) {
    val (color, label) = when (tripStatus) {
        TripStatus.ACTIVE -> Pair(StatusActive, "EN VIAJE")
        TripStatus.WAITING_GPS -> Pair(StatusPending, "ESPERANDO GPS")
        TripStatus.PAUSED -> Pair(StatusPending, "PAUSADO")
        TripStatus.IDLE -> Pair(StatusInactive, "INACTIVO")
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
private fun PulsingDot(color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    Box(
        modifier = Modifier
            .size((10 * scale).dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun DriverStatChip(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
        }
    }
}

@Composable
private fun InfoItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
