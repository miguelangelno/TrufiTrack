package com.example.trufitrack.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.util.Log
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.trufitrack.data.model.LiveLocation
import com.example.trufitrack.data.model.RoutePoint
import com.example.trufitrack.data.model.UserLocation
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

private val PASSENGER_MARKER_COLOR = 0xFF1976D2.toInt()  // azul Material

private const val COCHABAMBA_LAT = -17.3895
private const val COCHABAMBA_LNG = -66.1568
private const val ZOOM_DEFAULT = 13.0
private const val ZOOM_TRIP = 15.0

/**
 * Mapa OpenStreetMap reutilizable — sin costo, sin API key.
 *
 * Pasajero: muestra punto azul (myLocationOverlay) si tiene permiso GPS.
 * Conductor: muestra su ubicación real como marcador naranja cuando el viaje está activo.
 * Ambos: ven la ruta de la línea como polilínea y los trufis activos como marcadores.
 */
@Composable
fun TrufiMapView(
    modifier: Modifier = Modifier,
    routePoints: List<RoutePoint> = emptyList(),
    activeTrufis: List<LiveLocation> = emptyList(),
    driverRealLocation: UserLocation? = null,
    passengerLocation: UserLocation? = null,
    lineColor: Color = Color(0xFF1565C0),
    hasLocationPermission: Boolean = false,
    autoFocusDriver: Boolean = false,
    onMapLoaded: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Flags para centrar el mapa solo una vez en cada referencia
    var centeredOnPassenger by remember { mutableStateOf(false) }
    var centeredOnFirstTrufi by remember { mutableStateOf(false) }
    var centeredOnRoute by remember { mutableStateOf(false) }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)  // OpenStreetMap tiles - gratuito
            setMultiTouchControls(true)
            controller.setZoom(ZOOM_DEFAULT)
            controller.setCenter(GeoPoint(COCHABAMBA_LAT, COCHABAMBA_LNG))
            isTilesScaledToDpi = true
        }
    }

    // Overlay de "mi ubicación" — punto azul nativo para el pasajero
    val myLocationOverlay = remember {
        MyLocationNewOverlay(GpsMyLocationProvider(context), mapView)
    }

    // Ciclo de vida del mapa (pausar/reanudar tiles)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    mapView.onPause()
                    myLocationOverlay.disableMyLocation()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            myLocationOverlay.disableMyLocation()
            mapView.onDetach()
        }
    }

    // Actualizar overlays cuando cambian los datos
    LaunchedEffect(routePoints, activeTrufis, driverRealLocation, passengerLocation, hasLocationPermission) {
        val lineArgb = lineColor.toArgb()

        mapView.overlays.clear()

        // 1. Ubicación del pasajero — FusedLocationProvider (confiable en emulador)
        val validPassengerLoc = passengerLocation?.takeIf {
            !it.latitude.isNaN() && !it.longitude.isNaN() &&
                    (it.latitude != 0.0 || it.longitude != 0.0)
        }
        if (hasLocationPermission && validPassengerLoc != null) {
            // Marcador azul en la posición real del dispositivo
            mapView.overlays.add(Marker(mapView).apply {
                position = GeoPoint(validPassengerLoc.latitude, validPassengerLoc.longitude)
                title = "Tu ubicación"
                icon = circleMarker(context, PASSENGER_MARKER_COLOR, 38)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            })
            myLocationOverlay.disableMyLocation()
        } else if (hasLocationPermission) {
            // Fallback: overlay nativo de osmdroid (usado por el conductor)
            myLocationOverlay.enableMyLocation()
            mapView.overlays.add(myLocationOverlay)
        } else {
            myLocationOverlay.disableMyLocation()
        }

        // 2. Ruta de la línea como polilínea
        if (routePoints.size >= 2) {
            val geoPoints = routePoints.map { GeoPoint(it.latitude, it.longitude) }

            mapView.overlays.add(Polyline().apply {
                setPoints(geoPoints)
                outlinePaint.color = lineArgb
                outlinePaint.strokeWidth = 12f
                outlinePaint.isAntiAlias = true
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
            })

            // Marcador inicio (verde)
            mapView.overlays.add(Marker(mapView).apply {
                position = geoPoints.first()
                title = routePoints.first().stopName.ifEmpty { "Inicio de ruta" }
                icon = circleMarker(context, 0xFF2E7D32.toInt(), 36)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            })

            // Marcador final (rojo)
            mapView.overlays.add(Marker(mapView).apply {
                position = geoPoints.last()
                title = routePoints.last().stopName.ifEmpty { "Final de ruta" }
                icon = circleMarker(context, 0xFFC62828.toInt(), 36)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            })
        }

        // 3. Marcadores de trufis activos (color de la línea) — filtrar coordenadas inválidas
        val validTrufis = activeTrufis.filter {
            !it.latitude.isNaN() && !it.longitude.isNaN() && (it.latitude != 0.0 || it.longitude != 0.0)
        }
        Log.d("TrufiDebug", "[TrufiMapView] Dibujando marcadores: total=${activeTrufis.size} válidos=${validTrufis.size} filtrados=${activeTrufis.size - validTrufis.size} (0,0 o NaN)")
        validTrufis.forEach { trufi ->
            Log.d("TrufiDebug", "[TrufiMapView] Marcador conductor: ${trufi.driverName} lat=${trufi.latitude} lng=${trufi.longitude} speed=${trufi.speedKmh.toInt()}km/h")
            mapView.overlays.add(Marker(mapView).apply {
                position = GeoPoint(trufi.latitude, trufi.longitude)
                title = trufi.driverName
                snippet = "Placa: ${trufi.vehiclePlate} · ${trufi.speedKmh.toInt()} km/h"
                icon = circleMarker(context, lineArgb, 42)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            })
        }

        // 4. Marcador del conductor con GPS real (naranja — solo visible en panel del conductor)
        val validDriverLoc = driverRealLocation?.takeIf {
            !it.latitude.isNaN() && !it.longitude.isNaN() &&
                    (it.latitude != 0.0 || it.longitude != 0.0)
        }
        validDriverLoc?.let { loc ->
            mapView.overlays.add(Marker(mapView).apply {
                position = GeoPoint(loc.latitude, loc.longitude)
                title = "Mi ubicación"
                snippet = "${(loc.speedMps * 3.6).toInt()} km/h"
                icon = circleMarker(context, 0xFFFF6D00.toInt(), 46)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            })
            if (autoFocusDriver) {
                mapView.controller.animateTo(
                    GeoPoint(loc.latitude, loc.longitude),
                    ZOOM_TRIP, 800L
                )
            }
        }

        // Centrado del mapa — por orden de prioridad, solo una vez cada referencia
        val firstTrufi = validTrufis.firstOrNull()
        when {
            // P1: primera ubicación del pasajero (consintió GPS)
            validPassengerLoc != null && !centeredOnPassenger -> {
                mapView.controller.animateTo(
                    GeoPoint(validPassengerLoc.latitude, validPassengerLoc.longitude),
                    ZOOM_DEFAULT, 800L
                )
                centeredOnPassenger = true
            }
            // P2: primer conductor activo visible — mueve el mapa a su posición para que el pasajero lo vea
            firstTrufi != null && !centeredOnFirstTrufi && !centeredOnPassenger -> {
                mapView.controller.animateTo(
                    GeoPoint(firstTrufi.latitude, firstTrufi.longitude),
                    ZOOM_DEFAULT, 900L
                )
                centeredOnFirstTrufi = true
                centeredOnRoute = true  // evita que luego salte al centro de la ruta
            }
            // P3: sin ninguna ubicación GPS — centrar en mitad de la ruta una sola vez
            validDriverLoc == null && validPassengerLoc == null && routePoints.size >= 2 && !centeredOnRoute -> {
                val mid = routePoints[routePoints.size / 2]
                mapView.controller.animateTo(
                    GeoPoint(mid.latitude, mid.longitude),
                    ZOOM_DEFAULT, 1000L
                )
                centeredOnRoute = true
            }
        }

        mapView.invalidate()
        onMapLoaded()
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier
    )
}

/**
 * Crea un marcador circular con borde blanco dibujado en Bitmap.
 * No usa ningún recurso externo ni Google Maps.
 */
private fun circleMarker(
    context: android.content.Context,
    fillColor: Int,
    sizeDp: Int
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (sizeDp * density).toInt().coerceAtLeast(24)

    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Sombra
    val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(70, 0, 0, 0)
    }
    canvas.drawCircle(sizePx / 2f, sizePx / 2f + sizePx * 0.06f, sizePx / 2f * 0.85f, shadow)

    // Relleno
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
    }
    canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f * 0.82f, fill)

    // Borde blanco
    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = sizePx * 0.1f
    }
    canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f * 0.72f, border)

    return BitmapDrawable(context.resources, bitmap)
}
