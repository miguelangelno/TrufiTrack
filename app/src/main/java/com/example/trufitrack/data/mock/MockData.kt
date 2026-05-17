package com.example.trufitrack.data.mock

import com.example.trufitrack.data.model.*

private const val CBB_LAT = -17.3895
private const val CBB_LNG = -66.1568

object MockData {

    val trufiLines = listOf(
        TrufiLine(
            id = "line_134",
            number = "134",
            name = "Laguna Alalay - Terminal",
            description = "Conecta la Laguna Alalay con la Terminal de Buses pasando por el centro de Cochabamba",
            origin = "Laguna Alalay",
            destination = "Terminal de Buses",
            distanceKm = 8.5,
            estimatedMinutes = 35,
            colorHex = "#1565C0",
            totalVehicles = 12,
            stops = listOf(
                "Laguna Alalay", "Av. Potosí", "Plaza Colón", "Calle Heroínas",
                "Plaza 14 de Septiembre", "Av. Aroma", "Av. Blanco Galindo", "Terminal de Buses"
            )
        ),
        TrufiLine(
            id = "line_101",
            number = "101",
            name = "La Cancha - Norte",
            description = "Ruta que conecta el mercado La Cancha con la zona Norte de Cochabamba",
            origin = "Mercado La Cancha",
            destination = "Zona Norte (Cala Cala)",
            distanceKm = 6.2,
            estimatedMinutes = 28,
            colorHex = "#FF6D00",
            totalVehicles = 10,
            stops = listOf(
                "Mercado La Cancha", "Calle 25 de Mayo", "Plaza Principal",
                "Av. Libertador", "Cala Cala", "Zona Norte"
            )
        ),
        TrufiLine(
            id = "line_107",
            number = "107",
            name = "Villa Pagador - Centro",
            description = "Conecta Villa Pagador con el centro histórico de Cochabamba",
            origin = "Villa Pagador",
            destination = "Plaza 14 de Septiembre",
            distanceKm = 12.0,
            estimatedMinutes = 50,
            colorHex = "#2E7D32",
            totalVehicles = 15,
            stops = listOf(
                "Villa Pagador", "Av. República", "Rotonda Sur",
                "Av. Petrolera", "La Chimba", "Av. Aroma", "Plaza 14 de Septiembre"
            )
        ),
        TrufiLine(
            id = "line_112",
            number = "112",
            name = "Vinto - Cochabamba",
            description = "Ruta intermunicipal de Vinto hasta el centro de Cochabamba",
            origin = "Vinto",
            destination = "Centro Cochabamba",
            distanceKm = 18.3,
            estimatedMinutes = 65,
            colorHex = "#6A1B9A",
            totalVehicles = 8,
            stops = listOf(
                "Vinto", "Quillacollo Centro", "Av. Blanco Galindo km 8",
                "Av. Blanco Galindo km 5", "Terminal Regional", "Centro Cochabamba"
            )
        ),
        TrufiLine(
            id = "line_120",
            number = "120",
            name = "Sacaba - Centro",
            description = "Ruta de Sacaba al centro pasando por la Av. Villazón",
            origin = "Sacaba",
            destination = "La Cancha",
            distanceKm = 14.5,
            estimatedMinutes = 55,
            colorHex = "#C62828",
            totalVehicles = 11,
            stops = listOf(
                "Sacaba Plaza", "Av. Villazón", "Estadio Félix Capriles",
                "Av. Pando", "Calle Junín", "La Cancha"
            )
        ),
        TrufiLine(
            id = "line_201",
            number = "201",
            name = "Colcapirhua - Centro",
            description = "Conecta Colcapirhua con el centro de Cochabamba por la Av. Blanco Galindo",
            origin = "Colcapirhua",
            destination = "Plaza Principal",
            distanceKm = 9.8,
            estimatedMinutes = 42,
            colorHex = "#00838F",
            totalVehicles = 13,
            stops = listOf(
                "Colcapirhua", "Av. Blanco Galindo", "Puente Quillacollo",
                "Cala Cala", "Av. Circunvalación", "Plaza Principal"
            )
        ),
        TrufiLine(
            id = "line_301",
            number = "301",
            name = "Quillacollo - Sacaba",
            description = "Ruta transversal de Quillacollo a Sacaba cruzando toda la ciudad",
            origin = "Quillacollo",
            destination = "Sacaba",
            distanceKm = 22.0,
            estimatedMinutes = 80,
            colorHex = "#E65100",
            totalVehicles = 7,
            stops = listOf(
                "Quillacollo Centro", "Av. Blanco Galindo", "Centro Cochabamba",
                "Av. Ayacucho", "Av. Villazón", "Sacaba"
            )
        ),
        TrufiLine(
            id = "line_050",
            number = "50",
            name = "Tiquipaya - Terminal",
            description = "Conecta Tiquipaya con la Terminal de Buses",
            origin = "Tiquipaya",
            destination = "Terminal de Buses",
            distanceKm = 11.2,
            estimatedMinutes = 48,
            colorHex = "#1B5E20",
            totalVehicles = 9,
            stops = listOf(
                "Tiquipaya", "Av. Circunvalación Norte", "Cala Cala",
                "Av. América", "Plaza Colón", "Terminal de Buses"
            )
        )
    )

    val routes: Map<String, Route> = trufiLines.associate { line ->
        line.id to Route(
            id = "route_${line.id}",
            lineId = line.id,
            points = generateRoutePoints(line.id)
        )
    }

    // Conductores de demostración — solo para el flujo de login/registro.
    // Sus viajes aparecen para los pasajeros ÚNICAMENTE cuando presionan "Comenzar viaje".
    val drivers = listOf(
        Driver(
            id = "driver_001",
            name = "Carlos Mamani",
            email = "carlos@trufi.com",
            phone = "71234567",
            lineId = "line_134",
            lineName = "134 - Laguna Alalay",
            vehicleId = "veh_001",
            vehiclePlate = "1234ABC",
            licenseNumber = "LIC-001-CBB",
            verificationStatus = DriverVerificationStatus.VERIFIED,
            rating = 4.8f,
            totalTrips = 342,
            passwordHash = "123456"
        ),
        Driver(
            id = "driver_002",
            name = "Juan Flores",
            email = "juan@trufi.com",
            phone = "72345678",
            lineId = "line_101",
            lineName = "101 - La Cancha",
            vehicleId = "veh_002",
            vehiclePlate = "5678XYZ",
            licenseNumber = "LIC-002-CBB",
            verificationStatus = DriverVerificationStatus.PENDING,
            rating = 0f,
            totalTrips = 0,
            passwordHash = "123456"
        )
    )

    private fun generateRoutePoints(lineId: String): List<RoutePoint> {
        val seed = lineId.hashCode()
        return (0..10).map { i ->
            RoutePoint(
                latitude = CBB_LAT + (i * 0.002) + (seed % 100) * 0.00001,
                longitude = CBB_LNG + (i * 0.001) + (seed % 50) * 0.00002
            )
        }
    }

    val popularLineIds = listOf("line_134", "line_101", "line_107", "line_120")
}
