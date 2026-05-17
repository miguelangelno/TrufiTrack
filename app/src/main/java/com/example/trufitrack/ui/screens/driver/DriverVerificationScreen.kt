package com.example.trufitrack.ui.screens.driver

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.trufitrack.data.model.DriverVerificationStatus
import com.example.trufitrack.ui.theme.*
import com.example.trufitrack.ui.viewmodel.DriverViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverVerificationScreen(
    viewModel: DriverViewModel,
    onBack: () -> Unit
) {
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val driver = dashboardState.driver
    val status = driver?.verificationStatus ?: DriverVerificationStatus.PENDING

    val (icon, title, message, bgColor, iconColor) = when (status) {
        DriverVerificationStatus.PENDING -> VerificationUi(
            icon = Icons.Default.HourglassEmpty,
            title = "Verificación pendiente",
            message = "Tu solicitud ha sido recibida. Nuestro equipo revisará tu información en las próximas 24-48 horas. Recibirás una notificación cuando tu cuenta sea aprobada.",
            bgColor = StatusPending.copy(alpha = 0.1f),
            iconColor = StatusPending
        )
        DriverVerificationStatus.VERIFIED -> VerificationUi(
            icon = Icons.Default.Verified,
            title = "¡Cuenta verificada!",
            message = "Tu cuenta ha sido verificada exitosamente. Ahora puedes iniciar sesión y comenzar a compartir tu ubicación.",
            bgColor = StatusActive.copy(alpha = 0.1f),
            iconColor = StatusActive
        )
        DriverVerificationStatus.REJECTED -> VerificationUi(
            icon = Icons.Default.Cancel,
            title = "Cuenta rechazada",
            message = "Lo sentimos, tu solicitud no pudo ser aprobada. Esto puede deberse a información incorrecta o documentos no válidos. Por favor contáctanos para más información.",
            bgColor = StatusRejected.copy(alpha = 0.1f),
            iconColor = StatusRejected
        )
        DriverVerificationStatus.SUSPENDED -> VerificationUi(
            icon = Icons.Default.Block,
            title = "Cuenta suspendida",
            message = "Tu cuenta ha sido temporalmente suspendida. Contacta al equipo de soporte de TrufiTrack para más información.",
            bgColor = StatusPending.copy(alpha = 0.1f),
            iconColor = StatusPending
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Estado de verificación", color = Color.White, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = TrufiBlue)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Spacer(Modifier.height(16.dp))

            // Status icon
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(64.dp)
                )
            }

            // Title & message
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = iconColor
                )
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Driver info card
            if (driver != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Datos del registro", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        VerificationRow(Icons.Default.Person, "Nombre", driver.name)
                        VerificationRow(Icons.Default.Email, "Email", driver.email)
                        VerificationRow(Icons.Default.Phone, "Teléfono", driver.phone)
                        VerificationRow(Icons.Default.Route, "Línea", driver.lineName)
                        VerificationRow(Icons.Default.Badge, "Licencia", driver.licenseNumber)
                        VerificationRow(Icons.Default.DirectionsCar, "Placa", driver.vehiclePlate)
                    }
                }
            }

            // Steps card for PENDING
            if (status == DriverVerificationStatus.PENDING) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("¿Qué sigue?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        VerificationStep("1", "Revisión de documentos — 1-2 días hábiles")
                        VerificationStep("2", "Verificación de licencia y datos del vehículo")
                        VerificationStep("3", "Notificación de aprobación o rechazo")
                        VerificationStep("4", "Inicio de actividad en la línea asignada")
                    }
                }
            }

            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TrufiBlue)
            ) {
                Text("Volver al inicio")
            }
        }
    }
}

@Composable
private fun VerificationRow(icon: ImageVector, label: String, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = TrufiBlue)
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun VerificationStep(number: String, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(TrufiBlue),
            contentAlignment = Alignment.Center
        ) {
            Text(number, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
        }
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private data class VerificationUi(
    val icon: ImageVector,
    val title: String,
    val message: String,
    val bgColor: Color,
    val iconColor: Color
)
