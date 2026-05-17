package com.example.trufitrack.ui.screens.passenger

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.trufitrack.data.model.TrufiLine
import com.example.trufitrack.ui.components.*
import com.example.trufitrack.ui.theme.*
import com.example.trufitrack.ui.viewmodel.PassengerViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassengerHomeScreen(
    viewModel: PassengerViewModel,
    onSearchClick: () -> Unit,
    onLineClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.homeState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "TrufiTrack",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            "Cochabamba, Bolivia",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadHome() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = TrufiBlueDark
                )
            )
        }
    ) { padding ->
        if (state.isLoading && state.allLines.isEmpty()) {
            LoadingScreen()
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            // ── Hero con gradiente rico ─────────────────────────────────────────
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(TrufiBlueDark, TrufiBlue, TrufiBlueVivid)
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        val greeting = remember { getTimeGreeting() }
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f),
                            fontWeight = FontWeight.Medium
                        )

                        // Stats row: trufis en viaje REAL + líneas disponibles
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // "En viaje ahora" — dato 100% real de ActiveTripsStore
                            ActiveTrufiStatCard(
                                modifier = Modifier.weight(1f),
                                count = state.totalActiveVehicles
                            )
                            HeroStatCard(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Default.Route,
                                value = "${state.allLines.size}",
                                label = "Líneas"
                            )
                            HeroStatCard(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Default.Place,
                                value = "CBB",
                                label = "Cochabamba"
                            )
                        }

                        // Barra de búsqueda
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onSearchClick),
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            shadowElevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = null,
                                    tint = TrufiBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    "Buscar línea, ruta o parada...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.weight(1f))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = TrufiBlue.copy(alpha = 0.1f)
                                ) {
                                    Text(
                                        "Buscar",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TrufiBlue,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── Aviso informativo ──────────────────────────────────────────────
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = TrufiBlueContainer.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = TrufiBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "Toca una línea para ver su ruta. Los trufis activos aparecen solo cuando un conductor está en viaje.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TrufiBlueDark,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // ── Líneas Populares ───────────────────────────────────────────────
            if (state.popularLines.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionTitle("Líneas Populares")
                        TextButton(onClick = onSearchClick) {
                            Text(
                                "Ver todas",
                                style = MaterialTheme.typography.labelMedium,
                                color = TrufiBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(state.popularLines) { line ->
                            PopularLineCard(line = line, onClick = { onLineClick(line.id) })
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                }
            }

            // ── Todas las líneas ───────────────────────────────────────────────
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionTitle("Todas las líneas")
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = TrufiBlue
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            if (state.filteredLines.isEmpty() && !state.isLoading) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            "No se encontraron líneas",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            items(state.filteredLines) { line ->
                CompactLineCard(
                    line = line,
                    onClick = { onLineClick(line.id) },
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 5.dp)
                )
            }
        }
    }
}

private fun getTimeGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Buenos días · ¿A dónde vas hoy?"
        hour < 19 -> "Buenas tardes · ¿A dónde vas?"
        else -> "Buenas noches · ¿A dónde vas?"
    }
}

// Stat card especial para trufis activos — muestra estado real o "Sin activos"
@Composable
private fun ActiveTrufiStatCard(modifier: Modifier = Modifier, count: Int) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Default.DirectionsBus,
                contentDescription = null,
                tint = if (count > 0) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp)
            )
            Text(
                if (count > 0) "$count" else "—",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Text(
                if (count > 0) "En viaje" else "Sin activos",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.75f),
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun HeroStatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    value: String,
    label: String
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f), maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PopularLineCard(line: TrufiLine, onClick: () -> Unit) {
    val lineColor = try {
        Color(android.graphics.Color.parseColor(line.colorHex))
    } catch (e: Exception) { TrufiBlue }

    Card(
        modifier = Modifier.width(182.dp),
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header con badge y color de línea
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LineNumberBadge(number = line.number, colorHex = line.colorHex, size = 48.dp)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = lineColor.copy(alpha = 0.1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            tint = lineColor,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            "~${line.estimatedMinutes} min",
                            style = MaterialTheme.typography.labelSmall,
                            color = lineColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                line.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(3.dp))
            Text(
                line.origin,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                "→ ${line.destination}",
                style = MaterialTheme.typography.bodySmall,
                color = lineColor.copy(alpha = 0.8f),
                maxLines = 1,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(10.dp))

            // Distancia
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Default.Straighten,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    "${line.distanceKm} km",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
private fun CompactLineCard(line: TrufiLine, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val lineColor = try {
        Color(android.graphics.Color.parseColor(line.colorHex))
    } catch (e: Exception) { TrufiBlue }

    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            // Accent lateral coloreado — IntrinsicSize.Min permite fillMaxHeight() en un Row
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
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LineNumberBadge(number = line.number, colorHex = line.colorHex, size = 48.dp)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        line.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${line.origin} → ${line.destination}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = lineColor.copy(alpha = 0.1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = lineColor,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    "~${line.estimatedMinutes} min",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = lineColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            "${line.distanceKm} km",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = lineColor.copy(alpha = 0.5f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
