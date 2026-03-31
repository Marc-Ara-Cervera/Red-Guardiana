package com.tfg.redguardiana

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Looper
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import android.telephony.SmsManager
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase
import com.google.firebase.messaging.FirebaseMessaging
import com.tfg.redguardiana.model.AlertPin
import com.tfg.redguardiana.model.EscortRequest
import com.tfg.redguardiana.model.FriendRequest
import com.tfg.redguardiana.model.SafeHaven
import com.tfg.redguardiana.model.StaticReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File

class MainViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "MainViewModel"
    }

    private val auth: FirebaseAuth = Firebase.auth
    private val database: FirebaseDatabase = Firebase.database("https://red-guardiana-1344a-default-rtdb.europe-west1.firebasedatabase.app")

    val myUid: String? get() = auth.currentUser?.uid

    private val _currentLocation = MutableStateFlow<LatLng?>(null)
    val currentLocation: StateFlow<LatLng?> = _currentLocation.asStateFlow()

    private val _isGuardian = MutableStateFlow(false)
    val isGuardian: StateFlow<Boolean> = _isGuardian.asStateFlow()

    private val _myPhoneNumber = MutableStateFlow<String?>(null)
    val myPhoneNumber: StateFlow<String?> = _myPhoneNumber.asStateFlow()

    private val _friendRequests = MutableStateFlow<List<FriendRequest>>(emptyList())
    val friendRequests: StateFlow<List<FriendRequest>> = _friendRequests.asStateFlow()

    private val _verifiedFriends = MutableStateFlow<Map<String, String>>(emptyMap())
    val verifiedFriends: StateFlow<Map<String, String>> = _verifiedFriends.asStateFlow()

    // Estado para feedback de búsqueda de usuario
    private val _searchCandidateStatus = MutableStateFlow<String?>(null) // "found", "not_found", "searching"
    val searchCandidateStatus: StateFlow<String?> = _searchCandidateStatus.asStateFlow()

    private val _isAnonymousLoginComplete = MutableStateFlow(false)
    val isAnonymousLoginComplete: StateFlow<Boolean> = _isAnonymousLoginComplete.asStateFlow()

    private val _guardianLocations = MutableStateFlow<Map<String, LatLng>>(emptyMap())
    val guardianLocations: StateFlow<Map<String, LatLng>> = _guardianLocations.asStateFlow()

    // Fase 3: Reportes anónimos de prevención
    private val _staticReports = MutableStateFlow<List<StaticReport>>(emptyList())
    val staticReports: StateFlow<List<StaticReport>> = _staticReports.asStateFlow()

    private val _safeHavens = MutableStateFlow<List<SafeHaven>>(emptyList())
    val safeHavens: StateFlow<List<SafeHaven>> = _safeHavens.asStateFlow()

    private val _emergencyContacts = MutableStateFlow<List<String>>(emptyList())
    val emergencyContacts: StateFlow<List<String>> = _emergencyContacts.asStateFlow()

    private val _pendingEscorts = MutableStateFlow<List<EscortRequest>>(emptyList())
    val pendingEscorts: StateFlow<List<EscortRequest>> = _pendingEscorts.asStateFlow()

    private val _myEscortRequest = MutableStateFlow<EscortRequest?>(null)
    val myEscortRequest: StateFlow<EscortRequest?> = _myEscortRequest.asStateFlow()

    // Issue 2: Alertas activas visibles en el mapa (últimas 2h)
    private val _activeAlertPins = MutableStateFlow<List<AlertPin>>(emptyList())
    val activeAlertPins: StateFlow<List<AlertPin>> = _activeAlertPins.asStateFlow()

    // Issue 3: Modo de alerta activo del usuario actual
    private val _activeAlertMode = MutableStateFlow<String?>(null)
    val activeAlertMode: StateFlow<String?> = _activeAlertMode.asStateFlow()

    // Issue 5: Mensajes de emergencia entrantes
    private val _incomingEmergencyMessage = MutableStateFlow<String?>(null)
    val incomingEmergencyMessage: StateFlow<String?> = _incomingEmergencyMessage.asStateFlow()

    // Issue 6: Ruta de la última grabación SOS disponible
    private val _lastRecordingPath = MutableStateFlow<String?>(null)
    val lastRecordingPath: StateFlow<String?> = _lastRecordingPath.asStateFlow()

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(application)

    private var locationCallback: LocationCallback? = null

    // Almacenamos los listeners para poder limpiarlos
    private var activeGuardiansListener: ValueEventListener? = null
    private var staticReportsListener: ValueEventListener? = null
    private var safeHavensListener: ValueEventListener? = null
    private var emergencyContactsListener: ValueEventListener? = null
    private var escortRequestsListener: ValueEventListener? = null
    private var alertPinsListener: ValueEventListener? = null
    private var emergencyMessagesListener: ValueEventListener? = null
    private var friendRequestsListener: ValueEventListener? = null
    private var myProfileListener: ValueEventListener? = null

    init {
        signInAnonymously()
    }

    private fun signInAnonymously() {
        viewModelScope.launch {
            try {
                if (auth.currentUser == null) {
                    auth.signInAnonymously().await()
                }
                _isAnonymousLoginComplete.value = true
                checkGuardianStatus()
                listenToIncomingEmergencyMessages()
                listenToMyProfile()
                listenToFriendRequests()
            } catch (e: Exception) {
                // En un MVP de TFG, si falla la red, logueamos el error.
                e.printStackTrace()
            }
        }
    }

    private fun checkGuardianStatus() {
        val uid = auth.currentUser?.uid ?: return
        database.reference.child("users").child(uid).child("isGuardian").get().addOnSuccessListener { snapshot ->
            val isGuardianVal = snapshot.getValue(Boolean::class.java) ?: false
            _isGuardian.value = isGuardianVal
        }
        listenToEmergencyContacts(uid)
    }

    private fun listenToActiveGuardians() {
        val myUid = auth.currentUser?.uid ?: return
        activeGuardiansListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val newLocations = mutableMapOf<String, LatLng>()
                for (child in snapshot.children) {
                    val uid = child.key ?: continue
                    if (uid == myUid) continue // Excluirnos a nosotros mismos

                    val lat = child.child("latitude").getValue(Double::class.java)
                    val lng = child.child("longitude").getValue(Double::class.java)

                    if (lat != null && lng != null) {
                        newLocations[uid] = LatLng(lat, lng)
                    }
                }
                _guardianLocations.value = newLocations
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        database.reference.child("active_guardians").addValueEventListener(activeGuardiansListener!!)
    }

    // ===============================
    // FASE 3: Escucha de reportes estáticos
    // ===============================

    /**
     * Escucha el nodo /static_reports en RTDB para renderizar los pines
     * naranja de reportes anónimos en el mapa.
     */
    private fun listenToStaticReports() {
        staticReportsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val reports = mutableListOf<StaticReport>()
                for (child in snapshot.children) {
                    val id = child.key ?: continue
                    val lat = child.child("latitude").getValue(Double::class.java) ?: continue
                    val lng = child.child("longitude").getValue(Double::class.java) ?: continue
                    val desc = child.child("description").getValue(String::class.java) ?: ""
                    val ts = child.child("timestamp").getValue(Long::class.java) ?: 0L

                    reports.add(StaticReport(id = id, latitude = lat, longitude = lng, description = desc, timestamp = ts))
                }
                _staticReports.value = reports
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Error escuchando reportes estáticos: ${error.message}")
            }
        }
        database.reference.child("static_reports").addValueEventListener(staticReportsListener!!)
    }

    private fun listenToSafeHavens() {
        safeHavensListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<SafeHaven>()
                for (child in snapshot.children) {
                    val id = child.key ?: continue
                    val name = child.child("name").getValue(String::class.java) ?: "Lugar Seguro"
                    val type = child.child("type").getValue(String::class.java) ?: "store"
                    val lat = child.child("latitude").getValue(Double::class.java) ?: continue
                    val lng = child.child("longitude").getValue(Double::class.java) ?: continue

                    list.add(SafeHaven(id = id, name = name, type = type, latitude = lat, longitude = lng))
                }
                _safeHavens.value = list
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Error escuchando safe havens: ${error.message}")
            }
        }
        database.reference.child("safe_havens").addValueEventListener(safeHavensListener!!)
    }

    private fun listenToEmergencyContacts(uid: String) {
        emergencyContactsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<String>()
                for (child in snapshot.children) {
                    child.getValue(String::class.java)?.let { list.add(it) }
                }
                _emergencyContacts.value = list
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        database.reference.child("users").child(uid).child("emergency_contacts").addValueEventListener(emergencyContactsListener!!)
    }

    // Issue 2: Escucha alertas activas para mostrar en el mapa (últimas 2h)
    private fun listenToActiveAlertPins() {
        val twoHoursAgo = System.currentTimeMillis() - (2 * 60 * 60 * 1000)
        alertPinsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val pins = mutableListOf<AlertPin>()
                for (child in snapshot.children) {
                    val id = child.key ?: continue
                    val type = child.child("type").getValue(String::class.java) ?: continue
                    val lat = child.child("latitude").getValue(Double::class.java) ?: continue
                    val lng = child.child("longitude").getValue(Double::class.java) ?: continue
                    val ts = child.child("timestamp").getValue(Long::class.java) ?: 0L
                    val senderUid = child.child("senderUid").getValue(String::class.java) ?: ""
                    val issuerType = child.child("issuerType").getValue(String::class.java) ?: "self"

                    // Solo mostrar alertas recientes (últimas 2h)
                    if (ts >= twoHoursAgo) {
                        pins.add(AlertPin(id, type, lat, lng, senderUid, issuerType, ts))
                    }
                }
                _activeAlertPins.value = pins
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Error escuchando alertas activas: ${error.message}")
            }
        }
        database.reference.child("alerts").addValueEventListener(alertPinsListener!!)
    }

    // Issue 5: Escucha mensajes de emergencia entrantes dirigidos al UID actual
    private fun listenToIncomingEmergencyMessages() {
        val uid = auth.currentUser?.uid ?: return
        emergencyMessagesListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val msg = snapshot.child("message").getValue(String::class.java)
                if (msg != null) {
                    _incomingEmergencyMessage.value = msg
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        database.reference.child("emergency_messages").child(uid).addValueEventListener(emergencyMessagesListener!!)
    }

    fun clearIncomingEmergencyMessage() {
        val uid = auth.currentUser?.uid ?: return
        _incomingEmergencyMessage.value = null
        database.reference.child("emergency_messages").child(uid).removeValue()
    }

    fun addEmergencyContact(phone: String) {
        val uid = auth.currentUser?.uid ?: return
        val currentList = _emergencyContacts.value.toMutableList()
        if (!currentList.contains(phone)) {
            currentList.add(phone)
            database.reference.child("users").child(uid).child("emergency_contacts").setValue(currentList)
        }
    }

    // ===============================
    // SISTEMA DE AMIGOS (VERIFICACIÓN)
    // ===============================

    private fun listenToMyProfile() {
        val uid = auth.currentUser?.uid ?: return
        myProfileListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                _myPhoneNumber.value = snapshot.child("phoneNumber").getValue(String::class.java)
                
                val friendsMap = mutableMapOf<String, String>()
                val friendsSnap = snapshot.child("friends")
                for (friendChild in friendsSnap.children) {
                    val fUid = friendChild.key ?: continue
                    val fPhone = friendChild.getValue(String::class.java) ?: "Usuario App"
                    friendsMap[fUid] = fPhone
                }
                _verifiedFriends.value = friendsMap
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        database.reference.child("users").child(uid).addValueEventListener(myProfileListener!!)
    }

    private fun listenToFriendRequests() {
        val uid = auth.currentUser?.uid ?: return
        // Filtramos por toUid para eficiencia
        val query = database.reference.child("friend_requests").orderByChild("toUid").equalTo(uid)
        friendRequestsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val requests = mutableListOf<FriendRequest>()
                for (child in snapshot.children) {
                    val req = child.getValue(FriendRequest::class.java) ?: continue
                    if (req.status == "pending") {
                        requests.add(req.copy(id = child.key ?: ""))
                    }
                }
                _friendRequests.value = requests
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        query.addValueEventListener(friendRequestsListener!!)
    }

    fun updateMyPhoneNumber(phone: String) {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            try {
                // 1. Guardar en el perfil
                database.reference.child("users").child(uid).child("phoneNumber").setValue(phone).await()
                // 2. Crear entrada en búsqueda inversa
                database.reference.child("phone_to_uid").child(phone).setValue(uid).await()
                Log.d(TAG, "Teléfono registrado: $phone")
            } catch (e: Exception) {
                Log.e(TAG, "Error registrando teléfono", e)
            }
        }
    }

    fun sendFriendRequest(targetPhone: String) {
        val myUid = auth.currentUser?.uid ?: return
        val myPhone = _myPhoneNumber.value ?: "Sin número"
        
        viewModelScope.launch {
            try {
                // Buscar UID del destinatario
                val snapshot = database.reference.child("phone_to_uid").child(targetPhone).get().await()
                val toUid = snapshot.getValue(String::class.java)
                
                if (toUid == null) {
                    Log.w(TAG, "Teléfono no encontrado en la app")
                    return@launch
                }
                
                if (toUid == myUid) return@launch

                val request = FriendRequest(
                    fromUid = myUid,
                    fromPhone = myPhone,
                    toUid = toUid,
                    toPhone = targetPhone,
                    status = "pending"
                )
                
                database.reference.child("friend_requests").push().setValue(request).await()
                Log.d(TAG, "Solicitud enviada a $targetPhone")
            } catch (e: Exception) {
                Log.e(TAG, "Error enviando solicitud", e)
            }
        }
    }

    fun acceptFriendRequest(request: FriendRequest) {
        viewModelScope.launch {
            try {
                val myUid = auth.currentUser?.uid ?: return@launch
                
                // 1. Actualizar estado de la solicitud
                database.reference.child("friend_requests").child(request.id).child("status").setValue("accepted").await()
                
                // 2. Añadir mutuamente a la lista de amigos/contactos verificados
                // Mi lista
                database.reference.child("users").child(myUid).child("friends").child(request.fromUid).setValue(request.fromPhone).await()
                // Su lista
                database.reference.child("users").child(request.fromUid).child("friends").child(myUid).setValue(request.toPhone).await()
                
                Log.d(TAG, "Solicitud aceptada de ${request.fromPhone}")
            } catch (e: Exception) {
                Log.e(TAG, "Error aceptando solicitud", e)
            }
        }
    }

    fun removeFriend(friendUid: String) {
        val myUid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            database.reference.child("users").child(myUid).child("friends").child(friendUid).removeValue()
            database.reference.child("users").child(friendUid).child("friends").child(myUid).removeValue()
        }
    }

    fun removeEmergencyContact(phone: String) {
        val uid = auth.currentUser?.uid ?: return
        val currentList = _emergencyContacts.value.toMutableList()
        if (currentList.contains(phone)) {
            currentList.remove(phone)
            database.reference.child("users").child(uid).child("emergency_contacts").setValue(currentList)
        }
    }

    fun searchUserByPhone(phone: String) {
        if (phone.length < 9) {
            _searchCandidateStatus.value = null
            return
        }
        _searchCandidateStatus.value = "searching"
        viewModelScope.launch {
            try {
                val snapshot = database.reference.child("phone_to_uid").child(phone).get().await()
                if (snapshot.exists()) {
                    _searchCandidateStatus.value = "found"
                } else {
                    _searchCandidateStatus.value = "not_found"
                }
            } catch (e: Exception) {
                _searchCandidateStatus.value = "not_found"
            }
        }
    }

    /**
     * Herramienta temporal para el TFG: 
     * Inyecta 3 negocios seguros alrededor de Madrid para visualizar en el mapa si la BD está vacía.
     */
    fun injectSimulatedSafeHavens(baseLat: Double = 40.4168, baseLng: Double = -3.7038) {
        viewModelScope.launch {
            try {
                val ref = database.reference.child("safe_havens")
                // Limpiamos los anteriores simulados (opcional)
                val data = mapOf(
                    "sim_1" to mapOf("name" to "Farmacia 24H Trébol", "type" to "pharmacy", "latitude" to baseLat + 0.002, "longitude" to baseLng + 0.002),
                    "sim_2" to mapOf("name" to "Pensión Estrella Segura", "type" to "hotel", "latitude" to baseLat - 0.001, "longitude" to baseLng + 0.003),
                    "sim_3" to mapOf("name" to "Kiosko Abierto", "type" to "store", "latitude" to baseLat + 0.003, "longitude" to baseLng - 0.001)
                )
                ref.updateChildren(data).await()
                Log.d(TAG, "Safe Havens simulados inyectados en BD")
            } catch (e: Exception) {
                Log.e(TAG, "Error inyectando Safe Havens", e)
            }
        }
    }

    @SuppressLint("MissingPermission") // Los permisos se piden en la Activity
    fun startLocationUpdates() {
        if (locationCallback != null) return

        // Iniciar Servicio de Foreground para telemetría
        val context = getApplication<Application>()
        val serviceIntent = Intent(context, LocationTrackingService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }

        // Empezar a escuchar a otros guardianes
        listenToActiveGuardians()

        // Fase 3: Empezar a escuchar reportes estáticos
        listenToStaticReports()
        listenToSafeHavens()
        listenToEscortRequests()
        listenToActiveAlertPins() // Issue 2

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
            .setMinUpdateDistanceMeters(5f)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                for (location in locationResult.locations) {
                    _currentLocation.value = LatLng(location.latitude, location.longitude)

                    // Issue 1: Si hay un acompañamiento activo, actualizar ubicación en Firebase
                    val escortReq = _myEscortRequest.value
                    val myUid = auth.currentUser?.uid
                    if (escortReq != null && escortReq.status == "active" && escortReq.victimUid == myUid) {
                        database.reference.child("escort_requests").child(escortReq.id)
                            .updateChildren(mapOf(
                                "latitude" to location.latitude,
                                "longitude" to location.longitude
                            ))
                    }

                    // NUEVO: Si hay una ALERTA activa (Naranja o Roja), actualizar ubicación en el nodo alerts
                    val currentAlertMode = _activeAlertMode.value
                    if (currentAlertMode != null && myUid != null) {
                        database.reference.child("alerts").child(myUid).updateChildren(mapOf(
                            "latitude" to location.latitude,
                            "longitude" to location.longitude,
                            "timestamp" to System.currentTimeMillis()
                        ))
                    }
                }
            }
        }

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback!!,
            Looper.getMainLooper()
        )
    }

    fun stopLocationUpdates() {
        // Parar el servicio
        val context = getApplication<Application>()
        val serviceIntent = Intent(context, LocationTrackingService::class.java)
        context.stopService(serviceIntent)

        activeGuardiansListener?.let {
            database.reference.child("active_guardians").removeEventListener(it)
        }

        staticReportsListener?.let {
            database.reference.child("static_reports").removeEventListener(it)
        }

        safeHavensListener?.let {
            database.reference.child("safe_havens").removeEventListener(it)
        }

        auth.currentUser?.uid?.let { uid ->
            emergencyContactsListener?.let {
                database.reference.child("users").child(uid).child("emergency_contacts").removeEventListener(it)
            }
        }

        escortRequestsListener?.let {
            database.reference.child("escort_requests").removeEventListener(it)
        }

        alertPinsListener?.let {
            database.reference.child("alerts").removeEventListener(it)
        }

        auth.currentUser?.uid?.let { uid ->
            emergencyMessagesListener?.let {
                database.reference.child("emergency_messages").child(uid).removeEventListener(it)
            }
        }

        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
            locationCallback = null
        }
    }

    fun registerAsGuardian() {
        viewModelScope.launch {
            try {
                val uid = auth.currentUser?.uid ?: return@launch

                // Modo MVP simulado: Guardamos al usuario como guardián directamente en RTDB.
                database.reference.child("users").child(uid).child("isGuardian").setValue(true).await()

                // En lugar de poner solo 'true', pondremos la location en un hashmap si ya tenemos una actual,
                // si no la ServiceTracking la actualizará en su próximo tick.
                val currLoc = _currentLocation.value
                if (currLoc != null) {
                    val map = mapOf("latitude" to currLoc.latitude, "longitude" to currLoc.longitude)
                    database.reference.child("active_guardians").child(uid).setValue(map).await()
                } else {
                    database.reference.child("active_guardians").child(uid).setValue(true).await()
                }

                _isGuardian.value = true

                // Fase 3: Suscribirse al tópico FCM para alertas de guardianes
                FirebaseMessaging.getInstance().subscribeToTopic("guardian_alerts")
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            Log.d(TAG, "Suscrito al tópico guardian_alerts")
                        } else {
                            Log.e(TAG, "Error al suscribirse al tópico guardian_alerts", task.exception)
                        }
                    }

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // ===============================
    // FASE 3: Transmisión de Alertas
    // ===============================

    /**
     * Alerta Naranja: "modo inseguridad".
     * Escribe en /alerts un objeto con tipo "orange" y la ubicación actual.
     * Los dispositivos guardianes en un radio de 30m recibirán una notificación discreta.
     */
    fun triggerOrangeAlert() {
        viewModelScope.launch {
            try {
                val uid = auth.currentUser?.uid ?: return@launch
                val location = _currentLocation.value ?: return@launch

                val alertData = mapOf(
                    "type" to "orange",
                    "latitude" to location.latitude,
                    "longitude" to location.longitude,
                    "senderUid" to uid,
                    "timestamp" to System.currentTimeMillis()
                )

                // Usamos el UID directamente como clave para permitir seguimiento en vivo
                database.reference.child("alerts").child(uid).setValue(alertData).await()
                
                com.tfg.redguardiana.utils.FCMSender.sendAlertPayloadToTopic(
                    type = "orange",
                    lat = location.latitude,
                    lng = location.longitude
                )

                // Issue 3: Marcar modo activo
                _activeAlertMode.value = "orange"
                
                Log.d(TAG, "Alerta naranja emitida (Tracking activo) desde ${location.latitude}, ${location.longitude}")
            } catch (e: Exception) {
                Log.e(TAG, "Error emitiendo alerta naranja", e)
            }
        }
    }

    // Issue 3: Cancelar alerta activa
    fun cancelAlert() {
        val uid = auth.currentUser?.uid
        _activeAlertMode.value = null
        // Limpiamos de la BD para no saturar el mapa de otros
        if (uid != null) {
            database.reference.child("alerts").child(uid).removeValue()
        }
    }

    // ===============================
    // FASE 2 + 3: SOS y Grabación
    // ===============================

    private var mediaRecorder: android.media.MediaRecorder? = null

    fun triggerSos(context: Context) {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = android.net.Uri.parse("tel:112")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Issue 5: Mensajes internos en lugar de SMS
        sendEmergencyNotification()

        // Issue 3: Marcar modo SOS activo
        _activeAlertMode.value = "red"

        // Activamos la grabación de audio de fondo
        startAudioRecording(context)

        // Fase 3: Emitir alerta roja en RTDB
        emitRedAlert()
    }

    // Issue 5: Mensajes internos en la app (prioridad Amigos Verificados, fallback contactos externos)
    private fun sendEmergencyNotification() {
        val externalContacts = _emergencyContacts.value
        val verifiedFriends = _verifiedFriends.value

        val loc = _currentLocation.value
        val mapsUrl = if (loc != null) "https://maps.google.com/?q=${loc.latitude},${loc.longitude}" else "ubicación desconocida"
        val message = "🚨 SOS RED GUARDIANA: ${auth.currentUser?.uid?.take(6)} necesita ayuda urgente. Ubicación: $mapsUrl"

        viewModelScope.launch {
            // 1. Notificar a Amigos Verificados (vía UID)
            for (entry in verifiedFriends) {
                val fUid = entry.key
                val msgData = mapOf(
                    "message" to message,
                    "timestamp" to System.currentTimeMillis(),
                    "senderUid" to (auth.currentUser?.uid ?: "")
                )
                database.reference.child("emergency_messages").child(fUid).setValue(msgData)
            }

            // 2. Notificar a Contactos Externos (vía clave de teléfono)
            for (phone in externalContacts) {
                val safeKey = phone.replace("+", "plus").replace(" ", "_")
                val msgData = mapOf(
                    "message" to message,
                    "timestamp" to System.currentTimeMillis(),
                    "senderUid" to (auth.currentUser?.uid ?: "")
                )
                database.reference.child("emergency_messages").child(safeKey).setValue(msgData)
            }
            Log.d(TAG, "Notificaciones de emergencia enviadas a amigos (${verifiedFriends.size}) y externos (${externalContacts.size})")
        }
    }

    /**
     * Alerta Roja: "modo ¡AYUDA!".
     * Escribe en /alerts un objeto con tipo "red" y la ubicación actual.
     * Los dispositivos guardianes en un radio de 100m recibirán una alarma urgente con sirena.
     */
    private fun emitRedAlert() {
        viewModelScope.launch {
            try {
                val uid = auth.currentUser?.uid ?: return@launch
                val location = _currentLocation.value ?: return@launch

                val alertData = mapOf(
                    "type" to "red",
                    "latitude" to location.latitude,
                    "longitude" to location.longitude,
                    "senderUid" to uid,
                    "issuerType" to "self",
                    "timestamp" to System.currentTimeMillis()
                )

                // Tracking en tiempo real bajo el UID del emisor
                database.reference.child("alerts").child(uid).setValue(alertData).await()
                
                // 2. FASE 3: Transmisión Push Real vía FCM
                com.tfg.redguardiana.utils.FCMSender.sendAlertPayloadToTopic(
                    type = "red",
                    lat = location.latitude,
                    lng = location.longitude
                )
                
                Log.d(TAG, "¡ALERTA ROJA (SOS Tracking) emitida desde ${location.latitude}, ${location.longitude}!")
            } catch (e: Exception) {
                Log.e(TAG, "Error emitiendo alerta roja", e)
            }
        }
    }

    /**
     * Fase 5: El Guardián en seguimiento lanza SOS en nombre del acompañado (Tercero).
     */
    fun triggerSosForEscort(context: Context, request: EscortRequest) {
        // Lanzamos la llamada de emergencia genérica (Opcional, pero recomendable en peligros inminentes)
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = android.net.Uri.parse("tel:112")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        viewModelScope.launch {
            try {
                val guardUid = auth.currentUser?.uid ?: return@launch
                
                val alertData = mapOf(
                    "type" to "red", // En el mapa de otros saldrá una alerta roja
                    "latitude" to request.latitude,
                    "longitude" to request.longitude,
                    "senderUid" to request.victimUid, // Aparece como que viene de la víctima
                    "issuerType" to "third_party", // Informamos de que el causante es un Guardián
                    "guardianUid" to guardUid,
                    "timestamp" to System.currentTimeMillis()
                )

                database.reference.child("alerts").push().setValue(alertData).await()
                
                com.tfg.redguardiana.utils.FCMSender.sendAlertPayloadToTopic(
                    type = "red", // El resto del sistema solo tiene que saber que hay un peligro y su location
                    lat = request.latitude,
                    lng = request.longitude
                )
                
                Log.d(TAG, "¡SOS por TERCERO (Defendido) emitido!")
            } catch (e: Exception) {
                Log.e(TAG, "Error emitiendo alerta SOS por tercero", e)
            }
        }
    }

    private fun startAudioRecording(context: Context) {
        if (mediaRecorder != null) return
        try {
            val outputPath = context.cacheDir.absolutePath + "/sos_evidence.mp4"
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                android.media.MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                android.media.MediaRecorder()
            }

            mediaRecorder?.apply {
                setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
                setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
                setOutputFile(outputPath)
                prepare()
                start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // En un caso real se informaría al usuario, aquí lo dejamos en log por ser un MVP de fondo.
        }
    }

    fun stopAudioRecording() {
        mediaRecorder?.apply {
            try {
                stop()
            } catch (e: Exception) { }
            release()
        }
        mediaRecorder = null

        // Issue 6: Copiar grabación a la carpeta Downloads del dispositivo
        try {
            val context = getApplication<Application>()
            val src = File(context.cacheDir, "sos_evidence.mp4")
            if (src.exists()) {
                val ts = System.currentTimeMillis()
                val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
                val dst = File(downloadsDir, "SOS_RedGuardiana_$ts.mp4")
                src.copyTo(dst, overwrite = true)
                _lastRecordingPath.value = dst.absolutePath
                Log.d(TAG, "Grabación SOS guardada en: ${dst.absolutePath}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error copiando grabación a Downloads", e)
        }
    }
    // ===============================
    // FASE 4: Acompáñame a casa
    // ===============================

    private fun listenToEscortRequests() {
        escortRequestsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<EscortRequest>()
                for (child in snapshot.children) {
                    val req = child.getValue(EscortRequest::class.java)
                    if (req != null) {
                        list.add(req.copy(id = child.key ?: ""))
                    }
                }
                val uid = auth.currentUser?.uid
                _myEscortRequest.value = list.find { it.victimUid == uid || it.guardianUid == uid }
                _pendingEscorts.value = list.filter { it.status == "pending" && it.victimUid != uid }
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        database.reference.child("escort_requests").addValueEventListener(escortRequestsListener!!)
    }

    fun requestEscort() {
        viewModelScope.launch {
            try {
                val uid = auth.currentUser?.uid ?: return@launch
                val loc = _currentLocation.value ?: return@launch
                
                val requestInfo = mapOf(
                    "victimUid" to uid,
                    "status" to "pending",
                    "latitude" to loc.latitude,
                    "longitude" to loc.longitude,
                    "timestamp" to System.currentTimeMillis()
                )
                
                database.reference.child("escort_requests").push().setValue(requestInfo).await()
                
                // Alertar a guardianes (silencioso) vía FCM
                com.tfg.redguardiana.utils.FCMSender.sendAlertPayloadToTopic(
                    type = "escort_request",
                    lat = loc.latitude,
                    lng = loc.longitude
                )
                
            } catch (e: Exception) {
                Log.e(TAG, "Error pidiendo acompañamiento", e)
            }
        }
    }

    fun acceptEscort(requestId: String) {
        viewModelScope.launch {
            try {
                val uid = auth.currentUser?.uid ?: return@launch
                database.reference.child("escort_requests").child(requestId).updateChildren(
                    mapOf(
                        "guardianUid" to uid,
                        "status" to "active"
                    )
                ).await()
            } catch (e: Exception) {
                Log.e(TAG, "Error aceptando acompañamiento", e)
            }
        }
    }

    fun finishEscort(requestId: String, feedbackType: String? = null) {
        viewModelScope.launch {
            try {
                // Removemos la solicitud al terminar con éxito
                database.reference.child("escort_requests").child(requestId).get().addOnSuccessListener { snap ->
                    val req = snap.getValue(EscortRequest::class.java)
                    if (req?.guardianUid != null && feedbackType != null) {
                        // Calcular reputación cívica para el guardián
                        val points = when (feedbackType) {
                            "todo_en_orden" -> 10
                            "falsa_alarma" -> 1
                            "intervencion" -> 50
                            else -> 0
                        }
                        
                        database.reference.child("users").child(req.guardianUid).child("reputation").get().addOnSuccessListener { repSnap ->
                            val currentRep = repSnap.getValue(Int::class.java) ?: 0
                            database.reference.child("users").child(req.guardianUid).child("reputation").setValue(currentRep + points)
                            Log.d(TAG, "Reputación de Guardián sumada: +$points")
                        }
                    }
                    // Finalmente borrar
                    database.reference.child("escort_requests").child(requestId).removeValue()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error finalizando acompañamiento", e)
            }
        }
    }

    // ===============================
    // FASE 3: Reportes Anónimos (Mapa de Prevención)
    // ===============================

    /**
     * Envía un reporte anónimo al nodo /static_reports de RTDB.
     * Los pines se renderizan en el mapa para todos los usuarios.
     */
    fun submitStaticReport(latLng: LatLng, description: String) {
        viewModelScope.launch {
            try {
                val reportData = mapOf(
                    "latitude" to latLng.latitude,
                    "longitude" to latLng.longitude,
                    "description" to description,
                    "timestamp" to System.currentTimeMillis()
                )

                database.reference.child("static_reports").push().setValue(reportData).await()
                Log.d(TAG, "Reporte anónimo enviado: $description en ${latLng.latitude}, ${latLng.longitude}")
            } catch (e: Exception) {
                Log.e(TAG, "Error enviando reporte anónimo", e)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopLocationUpdates()
        stopAudioRecording()
    }
}
