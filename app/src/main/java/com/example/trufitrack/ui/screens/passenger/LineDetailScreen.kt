package com.example.trufitrack.ui.screens.passenger

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.trufitrack.ui.components.*
import com.example.trufitrack.ui.theme.*
import com.example.trufitrack.ui.viewmodel.PassengerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LineDetailScreen(
    lineId: String,
    viewModel: PassengerViewModel,
    onViewMap: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.lineDetailState.collectAsStateWithLifecycle()

    LaunchedEffect(lineId) {
        viewModel.loadLineDetail(lineId)
    }

    val line = state.line
    val lineColor = if (line != null) {
        try { Color(android.graphics.Color.parseColor(line.colorHex)) }
        catch (e: Exception) { TrufiBlue }
    } else TrufiBlue

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        line?.let { "Línea ${it.number}" } ?: "Detalle",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = lineColor)
            )
        },
        floatingActionButton = {
            if (line != null) {
                ExtendedFloatingActionButton(
                    onClick = onViewMap,
                    icon = { Icon(Icons.Default.Map, contentDescription = null) },
                    text = { Text("Ver en mapa") },
                    containerColor = lineColor,
                    contentColor = Color.White
                )
            }
        }
    ) { padding ->
        when {
            state.isLoading -> LoadingScreen()
            state.error != null -> ErrorScreen(state.error!!) { viewModel.loadLineDetail(lineId) }
            line == null -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Línea no encontrada")
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(padding),
                    contentPadding = PaddingValues(bottom = 100.dp)
                ) {
                    // ── Header card ──────────────────────────────────────────────
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    LineNumberBadge(number = line.number, colorHex = line.colorHex, size = 60.dp)
                                    Column {
                                        Text(
                                            line.name,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "${line.stops.size} paradas · ${line.distanceKm} km",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(Modifier.height(16.dp))
                                TrufiDivider()
                                Spacer(Modifier.height(16.dp))

                                Text(
                                    line.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(Modifier.height(16.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.TripOrigin, contentDescription = null,
                                        tint = StatusActive, modifier = Modifier.size(18.dp)
                                    )
                                    Text(line.origin, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .height(2.dp)
                                            .clip(RoundedCornerShape(1.dp))
                                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                    )
                                    Icon(
                                        Icons.Default.LocationOn, contentDescription = null,
                                        tint = lineColor, modifier = Modifier.size(18.dp)
                                    )
                                    Text(line.destination, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }

                    // ── Stats (duración + distancia) — sin tarifa ───────────────
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatCard(
                                modifier = Modifier.weight(1f),
                                label = "Duración aprox.",
                                value = "${line.estimatedMinutes} min",
                                icon = Icons.Default.Schedule,
                                containerColor = lineColor.copy(alpha = 0.1f),
                                contentColor = lineColor
                            )
                            StatCard(
                                modifier = Modifier.weight(1f),
                                label = "Distancia",
                                value = "${line.distanceKm} km",
                                icon = Icons.Default.Straighten,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    // ── Trufis Activos ────────────────────────────────────────
                    item {
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SectionTitle("Trufis en Viaje")
                            if (state.activeTrufis.isNotEmpty()) {
                                Surface(
                                    shape = CircleShape,
                                    color = StatusActive.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        "${state.activeTrufis.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StatusActive,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (state.activeTrufis.isEmpty() && !state.isLoading) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.DirectionsBus,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        "Ningún trufi en viaje ahora",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        "Los trufis aparecerán aquí en tiempo real cuando un conductor inicie su viaje para esta línea.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(state.activeTrufis) { _, trufi ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(lineColor.copy(alpha = 0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.DirectionsBus,
                                            contentDescription = null,
                                            tint = lineColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            trufi.driverName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "Placa: ${trufi.vehiclePlate}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        StatusChip(
                                            label = "EN VIAJE",
                                            color = StatusActive,
                                            containerColor = StatusActive.copy(alpha = 0.1f)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        if (trufi.speedKmh > 0) {
                                            Text(
                                                "${trufi.speedKmh.toInt()} km/h",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── Paradas ────────────────────────────────────────────────
                    item {
                        Spacer(Modifier.height(16.dp))
                        SectionTitle("Paradas", Modifier.padding(horizontal = 16.dp))
                        Spacer(Modifier.height(8.dp))
                    }

                    itemsIndexed(line.stops) { index, stop ->
                        StopItem(
                            name = stop,
                            index = index,
                            total = line.stops.size,
                            lineColor = lineColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StopItem(name: String, index: Int, total: Int, lineColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (index == 0 || index == total - 1) 16.dp else 12.dp)
                    .clip(CircleShape)
                    .background(if (index == 0 || index == total - 1) lineColor else lineColor.copy(alpha = 0.5f))
            )
            if (index < total - 1) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(32.dp)
                        .background(lineColor.copy(alpha = 0.3f))
                )
            }
        }
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (index == 0 || index == total - 1) FontWeight.SemiBold else FontWeight.Normal,
            color = if (index == 0 || index == total - 1)
                MaterialTheme.colorScheme.onBackground
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 0.dp, bottom = 16.dp)
        )
    }
}
