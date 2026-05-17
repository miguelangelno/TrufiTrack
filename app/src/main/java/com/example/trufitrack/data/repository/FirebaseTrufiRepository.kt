package com.example.trufitrack.data.repository

import android.util.Log
import com.example.trufitrack.data.mock.MockData
import com.example.trufitrack.data.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

private const val TAG = "FirebaseRepo"

class FirebaseTrufiRepository : TrufiRepository {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    private val rtdb: FirebaseDatabase = FirebaseDatabase.getInstance()

    // Cacheado en login/register; evita lecturas extra a Firestore al publicar ubicación.
    private var cachedDriver: Driver? = null

    // ── RTDB paths ──────────────────────────────────────────────────────────────

    private fun activeRef(lineId: String, uid: String): DatabaseReference =
        rtdb.getReference("ubicaciones_activas").child(lineId).child(uid)

    private fun lineRef(lineId: String): DatabaseReference =
        rtdb.getReference("ubicaciones_activas").child(lineId)

    // ── Bbox Cochabamba (capa 3 de validación GPS) ──────────────────────────────
    private fun isInCochabamba(lat: Double, lng: Double): Boolean =
        lat in -17.6..-17.2 && lng in -66.4..-66.0

    // ── Líneas y rutas (Sprint 1: MockData; Sprint 2: Firestore) ────────────────

    override suspend fun getAllLines(): List<TrufiLine> = MockData.trufiLines

    override suspend fun getLineById(id: String): TrufiLine? =
        MockData.trufiLines.find { it.id == id }

    override suspend fun searchLines(query: String): List<TrufiLine> {
        if (query.isBlank()) return MockData.trufiLines
        return MockData.trufiLines.filter { line ->
            line.number.contains(query, ignoreCase = true) ||
                    line.name.contains(query, ignoreCase = true) ||
                    line.origin.contains(query, ignoreCase = true) ||
                    line.destination.contains(query, ignoreCase = true) ||
                    line.stops.any { it.contains(query, ignoreCase = true) }
        }
    }

    override suspend fun getPopularLines(): List<TrufiLine> =
        MockData.trufiLines.filter { it.id in MockData.popularLineIds }

    override suspend fun getRouteByLineId(lineId: String): Route? =
        MockData.routes[lineId]

    // ── Ubicaciones activas ─────────────────────────────────────────────────────

    override suspend fun getActiveTrufisForLine(lineId: String): List<LiveLocation> {
        return try {
            val snap = lineRef(lineId).get().await()
            snap.children.mapNotNull { it.toLiveLocation() }
        } catch (e: Exception) {
            Log.e(TAG, "getActiveTrufisForLine($lineId) falló: ${e.message}")
            emptyList()
        }
    }

    /**
     * Stream en tiempo real desde RTDB.
     * Pasajeros escuchan /ubicaciones_activas/{lineaId} — no requieren auth (reglas RTDB: .read true).
     */
    override fun streamActiveTrufisForLine(lineId: String): Flow<List<LiveLocation>> = callbackFlow {
        val ref = lineRef(lineId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                val list = snap.children.mapNotNull { it.toLiveLocation() }
                Log.d(TAG, "[RTDB stream] ubicaciones_activas/$lineId → ${list.size} conductor(es)")
                trySend(list)
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "[RTDB stream] cancelado: ${error.message}")
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    override fun streamAllActiveTrips(): Flow<List<LiveLocation>> = callbackFlow {
        val ref = rtdb.getReference("ubicaciones_activas")
        val listener = object : ValueEventListener {
            override fun onDataChange(snap: DataSnapshot) {
                val list = snap.children.flatMap { lineSnap ->
                    lineSnap.children.mapNotNull { it.toLiveLocation() }
                }
                trySend(list)
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    // ── Autenticación ───────────────────────────────────────────────────────────

    override suspend fun loginDriver(email: String, password: String): Result<Driver> {
        if (email.isBlank() || password.isBlank())
            return Result.failure(Exception("Por favor ingresa tu correo y contraseña"))
        if (password.length < 6)
            return Result.failure(Exception("La contraseña debe tener al menos 6 caracteres"))
        return try {
            val authResult = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val uid = authResult.user?.uid
                ?: return Result.failure(Exception("Error de autenticación"))
            val doc = firestore.collection("conductores").document(uid).get().await()
            val driver = doc.toDriver()
                ?: return Result.failure(Exception("Perfil de conductor no encontrado en Firestore"))
            cachedDriver = driver
            Log.d(TAG, "Login OK: uid=$uid lineId=${driver.lineId}")
            Result.success(driver)
        } catch (e: Exception) {
            Log.e(TAG, "loginDriver falló: ${e.message}")
            Result.failure(Exception("Correo o contraseña incorrectos. Verifica tus datos."))
        }
    }

    override suspend fun registerDriver(form: DriverRegisterForm): Result<Driver> {
        if (form.name.isBlank()) return Result.failure(Exception("El nombre completo es obligatorio"))
        if (form.email.isBlank()) return Result.failure(Exception("El correo electrónico es obligatorio"))
        if (form.ci.isBlank()) return Result.failure(Exception("La cédula de identidad es obligatoria"))
        if (form.password.length < 6) return Result.failure(Exception("La contraseña debe tener al menos 6 caracteres"))
        if (form.password != form.confirmPassword) return Result.failure(Exception("Las contraseñas no coinciden"))
        if (form.lineId.isBlank()) return Result.failure(Exception("Debes seleccionar una línea"))
        return try {
            val authResult = auth.createUserWithEmailAndPassword(
                form.email.trim(), form.password
            ).await()
            val uid = authResult.user?.uid
                ?: return Result.failure(Exception("Error al crear usuario en Firebase Auth"))

            val line = MockData.trufiLines.find { it.id == form.lineId }
            // Sprint 1: todos los conductores registrados quedan VERIFIED automáticamente.
            val driver = Driver(
                id = uid,
                name = form.name.trim(),
                email = form.email.trim().lowercase(),
                phone = form.phone.trim(),
                ci = form.ci.trim(),
                lineId = form.lineId,
                lineName = "${line?.number ?: ""} - ${line?.name ?: ""}",
                vehicleId = "veh_$uid",
                vehiclePlate = form.vehiclePlate.trim().uppercase(),
                licenseNumber = form.licenseNumber.trim(),
                verificationStatus = DriverVerificationStatus.VERIFIED,
                rating = 0f,
                totalTrips = 0,
                passwordHash = ""
            )
            firestore.collection("conductores").document(uid).set(driver.toFirestoreMap()).await()
            cachedDriver = driver
            Log.d(TAG, "Registro OK: uid=$uid lineId=${driver.lineId}")
            Result.success(driver)
        } catch (e: Exception) {
            val msg = when {
                e.message?.contains("email address is already in use", ignoreCase = true) == true ->
                    "Ese correo ya está registrado. Intenta iniciar sesión."
                else -> e.message ?: "Error al registrar. Intenta de nuevo."
            }
            Log.e(TAG, "registerDriver falló: ${e.message}")
            Result.failure(Exception(msg))
        }
    }

    override suspend fun getDriverById(id: String): Driver? {
        return try {
            firestore.collection("conductores").document(id).get().await().toDriver()
        } catch (e: Exception) {
            null
        }
    }

    // ── Ciclo de vida del viaje ─────────────────────────────────────────────────

    /**
     * No-op: la publicación en RTDB ocurre en updateDriverLocation cuando el GPS es válido.
     * El conductor pasa a WAITING_GPS en DriverViewModel; aquí no se escribe nada.
     */
    override suspend fun startTrip(initialLocation: LiveLocation): Result<Unit> =
        Result.success(Unit)

    /**
     * Elimina el nodo del conductor en RTDB.
     * El pasajero deja de ver el marcador en el instante en que Firebase propaga el removeValue().
     */
    override suspend fun endTrip(driverId: String, lineId: String): Result<Unit> {
        if (lineId.isBlank()) {
            Log.w(TAG, "endTrip: lineId vacío, no se puede construir la ruta RTDB")
            return Result.success(Unit)
        }
        val uid = auth.currentUser?.uid ?: driverId
        return try {
            activeRef(lineId, uid).removeValue().await()
            Log.d(TAG, "[RTDB] removeValue: ubicaciones_activas/$lineId/$uid")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "endTrip removeValue falló: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Escribe la ubicación del conductor en RTDB.
     * Capas de validación:
     *   Capa 1 — LocationTracker: accuracy ≤ 50m, timestamp ≤ 5s (antes de llegar aquí)
     *   Capa 2 — DriverViewModel: no (0,0) (antes de llegar aquí)
     *   Capa 3 — aquí: no (0,0), rango global, bbox Cochabamba
     */
    override suspend fun updateDriverLocation(
        driverId: String,
        lat: Double,
        lng: Double,
        speedKmh: Double,
        heading: Float,
        lineId: String,
        accuracy: Float
    ): Result<Unit> {
        if (lat == 0.0 && lng == 0.0)
            return Result.failure(Exception("Coordenadas (0,0) bloqueadas"))
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0)
            return Result.failure(Exception("Coordenadas fuera del rango global"))
        if (!isInCochabamba(lat, lng))
            return Result.failure(Exception("Ubicación fuera del bbox de Cochabamba (lat $lat, lng $lng)"))
        if (lineId.isBlank())
            return Result.failure(Exception("lineId vacío: no se puede construir la ruta RTDB"))

        val uid = auth.currentUser?.uid
            ?: return Result.failure(Exception("Conductor no autenticado en Firebase Auth"))

        val driver = cachedDriver
        val payload = mapOf(
            "uid" to uid,
            "conductorNombre" to (driver?.name ?: "Conductor"),
            "vehiclePlate" to (driver?.vehiclePlate ?: ""),
            "vehicleId" to (driver?.vehicleId ?: ""),
            "lineaId" to lineId,
            "lat" to lat,
            "lng" to lng,
            "speedKmh" to speedKmh,
            "heading" to heading.toDouble(),
            "accuracy" to accuracy.toDouble(),
            "timestamp" to System.currentTimeMillis(),
            "activo" to true
        )

        return try {
            activeRef(lineId, uid).setValue(payload).await()
            Log.d(TAG, "[RTDB] setValue: ubicaciones_activas/$lineId/$uid lat=$lat lng=$lng acc=${accuracy}m")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "updateDriverLocation falló: ${e.message}")
            Result.failure(e)
        }
    }

    override fun signOut() {
        auth.signOut()
        cachedDriver = null
        Log.d(TAG, "FirebaseAuth.signOut()")
    }

    // ── Helpers de conversión ───────────────────────────────────────────────────

    private fun DataSnapshot.toLiveLocation(): LiveLocation? {
        return try {
            LiveLocation(
                driverId = child("uid").getValue(String::class.java) ?: key ?: return null,
                driverName = child("conductorNombre").getValue(String::class.java) ?: "Conductor",
                vehicleId = child("vehicleId").getValue(String::class.java) ?: "",
                vehiclePlate = child("vehiclePlate").getValue(String::class.java) ?: "",
                latitude = child("lat").getValue(Double::class.java) ?: return null,
                longitude = child("lng").getValue(Double::class.java) ?: return null,
                speedKmh = child("speedKmh").getValue(Double::class.java) ?: 0.0,
                heading = (child("heading").getValue(Double::class.java) ?: 0.0).toFloat(),
                timestamp = child("timestamp").getValue(Long::class.java) ?: System.currentTimeMillis(),
                lineId = child("lineaId").getValue(String::class.java) ?: "",
                tripStatus = TripStatus.ACTIVE,
                accuracy = (child("accuracy").getValue(Double::class.java) ?: 0.0).toFloat()
            )
        } catch (e: Exception) {
            Log.e(TAG, "toLiveLocation() parse error en nodo $key: ${e.message}")
            null
        }
    }

    private fun DocumentSnapshot.toDriver(): Driver? {
        return try {
            Driver(
                id = getString("id") ?: id,
                name = getString("name") ?: return null,
                email = getString("email") ?: "",
                phone = getString("phone") ?: "",
                ci = getString("ci") ?: "",
                lineId = getString("lineId") ?: "",
                lineName = getString("lineName") ?: "",
                vehicleId = getString("vehicleId") ?: "",
                vehiclePlate = getString("vehiclePlate") ?: "",
                licenseNumber = getString("licenseNumber") ?: "",
                verificationStatus = DriverVerificationStatus.valueOf(
                    getString("verificationStatus") ?: DriverVerificationStatus.VERIFIED.name
                ),
                rating = (getDouble("rating") ?: 0.0).toFloat(),
                totalTrips = getLong("totalTrips")?.toInt() ?: 0,
                passwordHash = ""
            )
        } catch (e: Exception) {
            Log.e(TAG, "DocumentSnapshot.toDriver() error: ${e.message}")
            null
        }
    }

    private fun Driver.toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "name" to name,
        "email" to email,
        "phone" to phone,
        "ci" to ci,
        "lineId" to lineId,
        "lineName" to lineName,
        "vehicleId" to vehicleId,
        "vehiclePlate" to vehiclePlate,
        "licenseNumber" to licenseNumber,
        "verificationStatus" to verificationStatus.name,
        "rating" to rating.toDouble(),
        "totalTrips" to totalTrips.toLong()
    )
}
