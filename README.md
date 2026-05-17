# TrufiTrack — Configuración Firebase (Sprint 1)

## Prerequisitos

El proyecto **compila y se puede abrir sin `google-services.json`**.  
Sin el archivo, Firebase falla silenciosamente en runtime (errores capturados con `Result.failure()`).  
Para que la comunicación conductor ↔ pasajero funcione entre dispositivos reales, completa los pasos siguientes.

---

## Paso 1 — Crear proyecto en Firebase Console

1. Ve a [console.firebase.google.com](https://console.firebase.google.com)
2. Crea un proyecto: **TrufiTrack** (Analytics opcional)
3. Agrega una app Android:
   - Package name: `com.example.trufitrack`
   - App nickname: TrufiTrack Android
4. Descarga `google-services.json` y colócalo en **`app/google-services.json`**
5. Sync Gradle → el plugin `google-services` se aplica automáticamente

---

## Paso 2 — Activar servicios en Firebase Console

### Authentication
- Authentication → Sign-in method → **Email/Password** → Habilitar → Guardar

### Firestore Database
- Firestore Database → Crear base de datos → **Modo de producción** → Ubicación: nam5
- Reglas de Firestore (Rules tab):

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /conductores/{uid} {
      allow read: if true;
      allow write: if request.auth != null && request.auth.uid == uid;
    }
  }
}
```

### Realtime Database
- Realtime Database → Crear base de datos → **Sudamérica (us-central1)**
- Reglas (Rules tab):

```json
{
  "rules": {
    "ubicaciones_activas": {
      ".read": true,
      "$lineaId": {
        "$uid": {
          ".write": "auth != null && auth.uid == $uid"
        }
      }
    }
  }
}
```

> `.read: true` en `/ubicaciones_activas` permite a los pasajeros leer sin login.  
> `.write` con `auth.uid == $uid` garantiza que cada conductor solo puede escribir/eliminar su propio nodo.

---

## Paso 3 — Compilar

```bash
./gradlew assembleDebug
```

---

## Estructura RTDB

```
ubicaciones_activas/
  {lineaId}/           ← ej. "line_134"
    {uid}/             ← Firebase Auth UID del conductor
      uid:             String
      conductorNombre: String
      vehiclePlate:    String
      vehicleId:       String
      lineaId:         String
      lat:             Double
      lng:             Double
      speedKmh:        Double
      heading:         Double
      accuracy:        Double   (metros)
      timestamp:       Long     (millis)
      activo:          Boolean
```

**Conductor escribe en:** `/ubicaciones_activas/{lineaId}/{uid}`  
**Pasajero escucha (stream):** `/ubicaciones_activas/{lineaId}`

---

## Prueba con dos dispositivos

### Dispositivo A — Conductor

1. TrufiTrack → **Conductor**
2. Regístrate con email + password → selecciona una línea (ej. Línea 134)
3. Pulsa **Comenzar viaje**
4. El chip muestra **ESPERANDO GPS** mientras accuracy > 50 m
5. Cuando GPS es válido → chip cambia a **EN VIAJE** y apareces en RTDB

### Dispositivo B — Pasajero (sin login)

1. TrufiTrack → **Pasajero**
2. Selecciona la misma línea (Línea 134) → **Ver en mapa**
3. El marcador del conductor aparece en cuanto RTDB propaga el `setValue()`

---

## Validación GPS (3 capas)

| Capa | Archivo | Filtro |
|------|---------|--------|
| 1 | `LocationTracker.kt` | Descarta null, accuracy > 50 m, timestamp > 5 s |
| 2 | `DriverViewModel.kt` | Descarta (0.0, 0.0) |
| 3 | `FirebaseTrufiRepository.kt` | Bloquea (0,0), fuera de rango global, fuera bbox Cochabamba `lat ∈ [-17.6, -17.2]  lng ∈ [-66.4, -66.0]` |

---

## Troubleshooting

**El proyecto no abre / error de Gradle**  
→ Asegúrate de que `google-services.json` no tiene errores JSON. Si lo borraste accidentalmente, el plugin no se aplica y el proyecto sigue compilando (ver condicional en `app/build.gradle.kts`).

**"Ningún trufi en viaje"**  
→ Verifica que el conductor tenga GPS válido (accuracy ≤ 50 m).  
En emulador: Extended Controls → **Location** → lat: `-17.3895`, lng: `-66.1568` → **Send**.

**Error de autenticación en login**  
→ Verifica que Firebase Auth → Email/Password esté habilitado en Firebase Console.

**El conductor aparece en RTDB pero el pasajero no lo ve**  
→ Verifica las reglas RTDB: `/ubicaciones_activas` debe tener `.read: true`.  
→ Verifica que el pasajero esté viendo la misma `lineId` que usa el conductor.

**`FirebaseTrufiRepository.updateDriverLocation` retorna fallo**  
→ Revisa Logcat con tag `FirebaseRepo`. Los motivos comunes son:  
   - Ubicación fuera del bbox de Cochabamba (pruebas en otro país)  
   - Firebase Auth token expirado (reinicia sesión)  
   - Sin conexión a Internet
