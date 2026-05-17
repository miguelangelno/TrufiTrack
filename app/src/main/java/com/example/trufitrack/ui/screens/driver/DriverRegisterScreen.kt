package com.example.trufitrack.ui.screens.driver

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.trufitrack.data.model.DriverRegisterForm
import com.example.trufitrack.ui.theme.*
import com.example.trufitrack.ui.viewmodel.DriverViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverRegisterScreen(
    viewModel: DriverViewModel,
    onRegisterSuccess: () -> Unit,
    onBack: () -> Unit
) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val availableLines by viewModel.availableLines.collectAsStateWithLifecycle()
    val form by viewModel.registerForm.collectAsStateWithLifecycle()
    var passwordVisible by remember { mutableStateOf(false) }
    var lineDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(authState.isSuccess) {
        if (authState.isSuccess) {
            onRegisterSuccess()
            viewModel.resetAuthState()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Registro de Conductor", color = Color.White, fontWeight = FontWeight.SemiBold) },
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
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Info banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TrufiBlue.copy(alpha = 0.08f)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = TrufiBlue, modifier = Modifier.size(20.dp))
                    Text(
                        "Al completar el registro quedarás habilitado de inmediato para iniciar sesión y comenzar viajes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Error
            if (authState.error != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                        Text(authState.error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }

            SectionLabel("Información Personal")

            TrufiTextField(
                value = form.name,
                onValueChange = { viewModel.updateForm(form.copy(name = it)) },
                label = "Nombre completo",
                icon = Icons.Default.Person
            )

            TrufiTextField(
                value = form.ci,
                onValueChange = { viewModel.updateForm(form.copy(ci = it)) },
                label = "Cédula de Identidad (C.I.)",
                icon = Icons.Default.Badge,
                keyboardType = KeyboardType.Number
            )

            TrufiTextField(
                value = form.email,
                onValueChange = { viewModel.updateForm(form.copy(email = it)) },
                label = "Correo electrónico",
                icon = Icons.Default.Email,
                keyboardType = KeyboardType.Email
            )

            TrufiTextField(
                value = form.phone,
                onValueChange = { viewModel.updateForm(form.copy(phone = it)) },
                label = "Teléfono / Celular",
                icon = Icons.Default.Phone,
                keyboardType = KeyboardType.Phone
            )

            OutlinedTextField(
                value = form.password,
                onValueChange = { viewModel.updateForm(form.copy(password = it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Contraseña") },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null)
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                colors = trufiTextFieldColors()
            )

            OutlinedTextField(
                value = form.confirmPassword,
                onValueChange = { viewModel.updateForm(form.copy(confirmPassword = it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Confirmar contraseña") },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                isError = form.confirmPassword.isNotBlank() && form.password != form.confirmPassword,
                supportingText = {
                    if (form.confirmPassword.isNotBlank() && form.password != form.confirmPassword) {
                        Text("Las contraseñas no coinciden", color = MaterialTheme.colorScheme.error)
                    }
                },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                colors = trufiTextFieldColors()
            )

            SectionLabel("Información Profesional")

            // Line selector
            ExposedDropdownMenuBox(
                expanded = lineDropdownExpanded,
                onExpandedChange = { lineDropdownExpanded = it }
            ) {
                OutlinedTextField(
                    value = availableLines.find { it.id == form.lineId }?.let { "Línea ${it.number} - ${it.name}" } ?: "",
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    label = { Text("Línea asignada") },
                    leadingIcon = { Icon(Icons.Default.Route, contentDescription = null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = lineDropdownExpanded) },
                    shape = RoundedCornerShape(14.dp),
                    colors = trufiTextFieldColors()
                )
                ExposedDropdownMenu(
                    expanded = lineDropdownExpanded,
                    onDismissRequest = { lineDropdownExpanded = false }
                ) {
                    availableLines.forEach { line ->
                        DropdownMenuItem(
                            text = { Text("Línea ${line.number} - ${line.name}") },
                            onClick = {
                                viewModel.updateForm(form.copy(lineId = line.id))
                                lineDropdownExpanded = false
                            },
                            leadingIcon = {
                                Icon(Icons.Default.DirectionsBus, contentDescription = null)
                            }
                        )
                    }
                }
            }

            TrufiTextField(
                value = form.licenseNumber,
                onValueChange = { viewModel.updateForm(form.copy(licenseNumber = it)) },
                label = "Número de licencia",
                icon = Icons.Default.Badge
            )

            TrufiTextField(
                value = form.vehiclePlate,
                onValueChange = { viewModel.updateForm(form.copy(vehiclePlate = it.uppercase())) },
                label = "Placa del vehículo",
                icon = Icons.Default.DirectionsCar
            )

            Spacer(Modifier.height(8.dp))

            // Register button
            Button(
                onClick = { viewModel.register() },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                enabled = isFormValid(form) && !authState.isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TrufiBlue)
            ) {
                if (authState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = Color.White)
                } else {
                    Icon(Icons.Default.HowToReg, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Solicitar registro", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }

            Text(
                "Al registrarte aceptas los términos y condiciones de TrufiTrack",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun isFormValid(form: DriverRegisterForm): Boolean {
    return form.name.isNotBlank() &&
            form.ci.isNotBlank() &&
            form.email.isNotBlank() &&
            form.phone.isNotBlank() &&
            form.password.length >= 6 &&
            form.password == form.confirmPassword &&
            form.lineId.isNotBlank() &&
            form.licenseNumber.isNotBlank() &&
            form.vehiclePlate.isNotBlank()
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = TrufiBlue,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun TrufiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        singleLine = true,
        colors = trufiTextFieldColors()
    )
}

@Composable
private fun trufiTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = TrufiBlue,
    focusedLabelColor = TrufiBlue,
    focusedLeadingIconColor = TrufiBlue
)
