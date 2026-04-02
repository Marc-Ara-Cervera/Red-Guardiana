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
import com.google.android.gms.location.*
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.database.*
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase
import com.google.firebase.messaging.FirebaseMessaging
import com.tfg.redguardiana.model.*
import com.tfg.redguardiana.LocationTrackingService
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

    private val _guardianLocations = MutableStateFlow<Map<String, LatLng>>(emptyMap())
    val guardianLocations: StateFlow<Map<String, LatLng>> = _guardianLocations.asStateFlow()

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

    private val _activeAlertPins = MutableStateFlow<List<AlertPin>>(emptyList())
    val activeAlertPins: StateFlow<List<AlertPin>> = _activeAlertPins.asStateFlow()

    private val _activeAlertMode = MutableStateFlow<String?>(null)
    val activeAlertMode: StateFlow<String?> = _activeAlertMode.asStateFlow()

    // Campos esperados por MapScreen
    private val _lastRecordingPath = MutableStateFlow<String?>(null)
    val lastRecordingPath: StateFlow<String?> = _lastRecordingPath.asStateFlow()

    private val _incomingEmergencyMessage = MutableStateFlow<String?>(null)
    val incomingEmergencyMessage: StateFlow<String?> = _incomingEmergencyMessage.asStateFlow()

    private val _searchCandidateStatus = MutableStateFlow<String?>(null)
    val searchCandidateStatus: StateFlow<String?> = _searchCandidateStatus.asStateFlow()

    fun clearIncomingEmergencyMessage() {
        _incomingEmergencyMessage.value = null
    }

    // Estadísticas de perfil
    private val _userReputation = MutableStateFlow(0)
    val userReputation: StateFlow<Int> = _userReputation.asStateFlow()

    private val _helpsCount = MutableStateFlow(0)
    val helpsCount: StateFlow<Int> = _helpsCount.asStateFlow()

    private val _escortsCount = MutableStateFlow(0)
    val escortsCount: StateFlow<Int> = _escortsCount.asStateFlow()

    private val _isVerified = MutableStateFlow(false)
    val isVerified: StateFlow<Boolean> = _isVerified.asStateFlow()

    private val _avatarBase64 = MutableStateFlow<String?>(null)
    val avatarBase64: StateFlow<String?> = _avatarBase64.asStateFlow()

    private val _userName = MutableStateFlow<String>("Usuario")
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _totalRating = MutableStateFlow(0f)
    val totalRating: StateFlow<Float> = _totalRating.asStateFlow()

    private val _ratingCount = MutableStateFlow(0)
    val ratingCount: StateFlow<Int> = _ratingCount.asStateFlow()

    private val _needsOnboarding = MutableStateFlow<Boolean?>(null)
    val needsOnboarding: StateFlow<Boolean?> = _needsOnboarding.asStateFlow()

    private val _nearestGuardianInfo = MutableStateFlow<String?>("Buscando guardianes...")
    val nearestGuardianInfo: StateFlow<String?> = _nearestGuardianInfo.asStateFlow()

    private val fusedLocationClient: FusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(application)
    private var locationCallback: LocationCallback? = null

    // Listeners
    private var myProfileListener: ValueEventListener? = null
    private var friendRequestsListener: ValueEventListener? = null
    private var activeGuardiansListener: ValueEventListener? = null
    private var staticReportsListener: ValueEventListener? = null
    private var safeHavensListener: ValueEventListener? = null
    private var emergencyContactsListener: ValueEventListener? = null
    private var escortRequestsListener: ValueEventListener? = null
    private var alertPinsListener: ValueEventListener? = null

    init {
        listenToMyProfile()
        listenToFriendRequests()
        checkOnboarding()
    }

    private fun checkOnboarding() {
        viewModelScope.launch {
            if (auth.currentUser == null) {
                try {
                    auth.signInAnonymously().await()
                } catch (e: Exception) {
                    Log.e(TAG, "Anonymous sign-in failed: ${e.message}")
                    _needsOnboarding.value = true
                    return@launch
                }
            }
            val uid = auth.currentUser?.uid ?: run {
                _needsOnboarding.value = true
                return@launch
            }
            val nameSnap = database.reference.child("users").child(uid).child("name").get().await()
            val name = nameSnap.getValue(String::class.java)
            _needsOnboarding.value = name.isNullOrBlank()
        }
    }

    private fun listenToMyProfile() {
        val uid = auth.currentUser?.uid ?: return
        myProfileListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                _isGuardian.value = snapshot.child("isGuardian").getValue(Boolean::class.java) ?: false
                _myPhoneNumber.value = snapshot.child("phoneNumber").getValue(String::class.java)
                
                _userName.value = snapshot.child("name").getValue(String::class.java) ?: "Usuario"
                _isVerified.value = snapshot.child("isVerified").getValue(Boolean::class.java) ?: false
                _avatarBase64.value = snapshot.child("avatarBase64").getValue(String::class.java)
                
                // Stats
                _userReputation.value = snapshot.child("reputation").getValue(Int::class.java) ?: 0
                _helpsCount.value = snapshot.child("helpsCount").getValue(Int::class.java) ?: 0
                _escortsCount.value = snapshot.child("escortsCount").getValue(Int::class.java) ?: 0
                _totalRating.value = snapshot.child("totalRating").getValue(Float::class.java) ?: 0f
                _ratingCount.value = snapshot.child("ratingCount").getValue(Int::class.java) ?: 0

                val friendsMap = mutableMapOf<String, String>()
                snapshot.child("friends").children.forEach { child ->
                    friendsMap[child.key ?: ""] = child.getValue(String::class.java) ?: ""
                }
                _verifiedFriends.value = friendsMap
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Firebase listener cancelled: ${error.message}", error.toException())
            }
        }
        database.reference.child("users").child(uid).addValueEventListener(myProfileListener!!)
    }

    private fun listenToFriendRequests() {
        val uid = auth.currentUser?.uid ?: return
        val query = database.reference.child("friend_requests").orderByChild("toUid").equalTo(uid)
        friendRequestsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<FriendRequest>()
                snapshot.children.forEach { child ->
                    val req = child.getValue(FriendRequest::class.java)
                    if (req?.status == "pending") {
                        list.add(req.copy(id = child.key ?: ""))
                    }
                }
                _friendRequests.value = list
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Firebase listener cancelled: ${error.message}", error.toException())
            }
        }
        query.addValueEventListener(friendRequestsListener!!)
    }

    private fun listenToActiveGuardians() {
        activeGuardiansListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val newLocations = mutableMapOf<String, LatLng>()
                snapshot.children.forEach { child ->
                    val uid = child.key ?: return@forEach
                    if (uid == auth.currentUser?.uid) return@forEach
                    val lat = child.child("latitude").getValue(Double::class.java)
                    val lng = child.child("longitude").getValue(Double::class.java)
                    if (lat != null && lng != null) {
                        newLocations[uid] = LatLng(lat, lng)
                    }
                }
                _guardianLocations.value = newLocations
                updateNearestGuardian()
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Firebase listener cancelled: ${error.message}", error.toException())
            }
        }
        database.reference.child("active_guardians").addValueEventListener(activeGuardiansListener!!)
    }

    private fun listenToStaticReports() {
        staticReportsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<StaticReport>()
                snapshot.children.forEach { child ->
                    val report = child.getValue(StaticReport::class.java)
                    if (report != null) list.add(report.copy(id = child.key ?: ""))
                }
                _staticReports.value = list
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Firebase listener cancelled: ${error.message}", error.toException())
            }
        }
        database.reference.child("static_reports").addValueEventListener(staticReportsListener!!)
    }

    private fun listenToSafeHavens() {
        safeHavensListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<SafeHaven>()
                snapshot.children.forEach { child ->
                    val haven = child.getValue(SafeHaven::class.java)
                    if (haven != null) list.add(haven.copy(id = child.key ?: ""))
                }
                _safeHavens.value = list
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Firebase listener cancelled: ${error.message}", error.toException())
            }
        }
        database.reference.child("safe_havens").addValueEventListener(safeHavensListener!!)
    }

    private fun listenToEscortRequests() {
        escortRequestsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<EscortRequest>()
                snapshot.children.forEach { child ->
                    val req = child.getValue(EscortRequest::class.java)
                    if (req != null) list.add(req.copy(id = child.key ?: ""))
                }
                val uid = auth.currentUser?.uid
                _myEscortRequest.value = list.find { it.victimUid == uid || it.guardianUid == uid }
                _pendingEscorts.value = list.filter { it.status == "pending" && it.victimUid != uid }
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Firebase listener cancelled: ${error.message}", error.toException())
            }
        }
        database.reference.child("escort_requests").addValueEventListener(escortRequestsListener!!)
    }

    private fun listenToActiveAlertPins() {
        alertPinsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<AlertPin>()
                snapshot.children.forEach { child ->
                    val pin = child.getValue(AlertPin::class.java)
                    if (pin != null) list.add(pin.copy(id = child.key ?: ""))
                }
                _activeAlertPins.value = list
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Firebase listener cancelled: ${error.message}", error.toException())
            }
        }
        database.reference.child("alerts").addValueEventListener(alertPinsListener!!)
    }

    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
        if (locationCallback != null) return
        val context = getApplication<Application>()
        val serviceIntent = Intent(context, LocationTrackingService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }

        listenToActiveGuardians()
        listenToStaticReports()
        listenToSafeHavens()
        listenToEscortRequests()
        listenToActiveAlertPins()

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
            .setMinUpdateDistanceMeters(5f)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    _currentLocation.value = LatLng(location.latitude, location.longitude)
                    updateTrackingInRealtime(location.latitude, location.longitude)
                }
            }
        }
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback!!, Looper.getMainLooper())
    }

    private fun updateTrackingInRealtime(lat: Double, lng: Double) {
        val uid = myUid ?: return
        // Update alert tracking if active
        if (_activeAlertMode.value != null) {
            database.reference.child("alerts").child(uid).updateChildren(mapOf("latitude" to lat, "longitude" to lng, "timestamp" to System.currentTimeMillis()))
        }
        // Update escort tracking if active
        val escort = _myEscortRequest.value
        if (escort != null && escort.status == "active" && escort.victimUid == uid) {
            database.reference.child("escort_requests").child(escort.id).updateChildren(mapOf("latitude" to lat, "longitude" to lng))
        }
    }

    fun stopLocationUpdates() {
        val context = getApplication<Application>()
        val serviceIntent = Intent(context, LocationTrackingService::class.java)
        context.stopService(serviceIntent)
        locationCallback?.let { fusedLocationClient.removeLocationUpdates(it) }
        locationCallback = null
    }

    private fun updateNearestGuardian() {
        val myLoc = _currentLocation.value ?: return
        val guardians = _guardianLocations.value
        if (guardians.isEmpty()) {
            _nearestGuardianInfo.value = "No hay guardianes cerca"
            return
        }
        var minDistance = Float.MAX_VALUE
        for ((_, loc) in guardians) {
            val results = FloatArray(1)
            android.location.Location.distanceBetween(myLoc.latitude, myLoc.longitude, loc.latitude, loc.longitude, results)
            if (results[0] < minDistance) minDistance = results[0]
        }
        val distKm = (minDistance / 1000).toString().take(4)
        _nearestGuardianInfo.value = "Guardián a ${distKm}km de ti"
    }

    fun triggerSos(context: Context) {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = android.net.Uri.parse("tel:112")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        _activeAlertMode.value = "red"
        emitRedAlert()
        sendEmergencyNotification()
        startAudioRecording(context)
    }

    fun triggerOrangeAlert() {
        viewModelScope.launch {
            val uid = myUid ?: return@launch
            val loc = _currentLocation.value ?: return@launch
            val alertData = mapOf("type" to "orange", "latitude" to loc.latitude, "longitude" to loc.longitude, "senderUid" to uid, "timestamp" to System.currentTimeMillis())
            database.reference.child("alerts").child(uid).setValue(alertData).await()
            _activeAlertMode.value = "orange"
        }
    }

    fun cancelAlert() {
        val uid = myUid ?: return
        _activeAlertMode.value = null
        database.reference.child("alerts").child(uid).removeValue()
    }

    private fun emitRedAlert() {
        viewModelScope.launch {
            val uid = myUid ?: return@launch
            val loc = _currentLocation.value ?: return@launch
            val alertData = mapOf("type" to "red", "latitude" to loc.latitude, "longitude" to loc.longitude, "senderUid" to uid, "issuerType" to "self", "timestamp" to System.currentTimeMillis())
            database.reference.child("alerts").child(uid).setValue(alertData).await()
        }
    }

    private fun sendEmergencyNotification() {
        val loc = _currentLocation.value
        val mapsUrl = if (loc != null) "https://maps.google.com/?q=${loc.latitude},${loc.longitude}" else "ubicación desconocida"
        val message = "🚨 SOS RED GUARDIANA: Ayuda urgente en $mapsUrl"
        viewModelScope.launch {
            _verifiedFriends.value.keys.forEach { fUid ->
                val msgData = mapOf("message" to message, "timestamp" to System.currentTimeMillis(), "senderUid" to (myUid ?: ""))
                database.reference.child("emergency_messages").child(fUid).setValue(msgData)
            }
        }
    }

    fun registerAsGuardian() {
        viewModelScope.launch {
            val uid = myUid ?: return@launch
            database.reference.child("users").child(uid).child("isGuardian").setValue(true).await()
            _isGuardian.value = true
        }
    }

    fun unregisterAsGuardian() {
        viewModelScope.launch {
            val uid = myUid ?: return@launch
            database.reference.child("users").child(uid).child("isGuardian").setValue(false).await()
            database.reference.child("active_guardians").child(uid).removeValue().await()
            _isGuardian.value = false
        }
    }

    fun saveInitialProfile(name: String, avatarBase64: String?) {
        viewModelScope.launch {
            val uid = myUid ?: return@launch
            val ref = database.reference.child("users").child(uid)
            val initial = buildMap<String, Any> {
                put("name", name)
                if (avatarBase64 != null) put("avatarBase64", avatarBase64)
                put("isGuardian", false)
                put("isVerified", false)
                put("reputation", 0)
                put("helpsCount", 0)
                put("escortsCount", 0)
                put("totalRating", 0.0)
                put("ratingCount", 0)
            }
            ref.updateChildren(initial).await()
            _needsOnboarding.value = false
        }
    }

    fun updateName(name: String) {
        viewModelScope.launch {
            val uid = myUid ?: return@launch
            database.reference.child("users").child(uid).child("name").setValue(name).await()
            _userName.value = name
        }
    }

    fun requestEscort() {
        viewModelScope.launch {
            val uid = myUid ?: return@launch
            val loc = _currentLocation.value ?: return@launch
            val data = mapOf("victimUid" to uid, "status" to "pending", "latitude" to loc.latitude, "longitude" to loc.longitude, "timestamp" to System.currentTimeMillis())
            database.reference.child("escort_requests").push().setValue(data).await()
        }
    }

    fun acceptEscort(requestId: String) {
        viewModelScope.launch {
            val uid = myUid ?: return@launch
            database.reference.child("escort_requests").child(requestId).updateChildren(
                mapOf("guardianUid" to uid, "status" to "active")
            ).await()
        }
    }

    fun finishEscort(requestId: String, rating: Int) {
        viewModelScope.launch {
            val snapshot = database.reference.child("escort_requests").child(requestId).get().await()
            val req = snapshot.getValue(EscortRequest::class.java)
            if (req?.guardianUid != null) {
                // Modificado para usar sistema de ratings de 1 a 5 estrellas
                val points = if (rating >= 4) 15 else if (rating == 3) 5 else 0
                val repSnap = database.reference.child("users").child(req.guardianUid).child("reputation").get().await()
                val currentRep = repSnap.getValue(Int::class.java) ?: 0
                database.reference.child("users").child(req.guardianUid).child("reputation").setValue(currentRep + points)
                
                // Actualizar Total Rating y Count
                val tRatingSnap = database.reference.child("users").child(req.guardianUid).child("totalRating").get().await()
                val rCountSnap = database.reference.child("users").child(req.guardianUid).child("ratingCount").get().await()
                val totalRating = tRatingSnap.getValue(Float::class.java) ?: 0f
                val ratingCount = rCountSnap.getValue(Int::class.java) ?: 0
                
                database.reference.child("users").child(req.guardianUid).child("totalRating").setValue(totalRating + rating.toFloat())
                database.reference.child("users").child(req.guardianUid).child("ratingCount").setValue(ratingCount + 1)
                
                // Increment stats
                val escSnap = database.reference.child("users").child(req.guardianUid).child("escortsCount").get().await()
                database.reference.child("users").child(req.guardianUid).child("escortsCount").setValue((escSnap.getValue(Int::class.java) ?: 0) + 1)
            }
            database.reference.child("escort_requests").child(requestId).removeValue()
        }
    }

    fun submitStaticReport(latLng: LatLng, description: String) {
        viewModelScope.launch {
            val uid = myUid ?: return@launch
            val name = _userName.value
            val avatar = _avatarBase64.value
            
            val data = mapOf(
                "latitude" to latLng.latitude, 
                "longitude" to latLng.longitude, 
                "description" to description, 
                "timestamp" to System.currentTimeMillis(),
                "senderUid" to uid,
                "senderName" to name,
                "senderPhotoBase64" to avatar
            )
            database.reference.child("static_reports").push().setValue(data).await()
        }
    }

    fun confirmReport(reportId: String) {
        viewModelScope.launch {
            val uid = myUid ?: return@launch
            val ref = database.reference.child("static_reports").child(reportId)
            ref.runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val reportMap = currentData.value as? MutableMap<Any, Any> ?: return Transaction.success(currentData)
                    
                    val confirms = reportMap["confirms"] as? MutableMap<String, Boolean> ?: mutableMapOf()
                    if (confirms.containsKey(uid)) {
                        return Transaction.success(currentData) // Already confirmed
                    }
                    
                    confirms[uid] = true
                    reportMap["confirms"] = confirms
                    
                    val currentCount = (reportMap["confirmations"] as? Long) ?: 0L
                    reportMap["confirmations"] = currentCount + 1
                    
                    currentData.value = reportMap
                    return Transaction.success(currentData)
                }
                override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {}
            })
        }
    }

    fun verifyIdentity(dni: String) {
        viewModelScope.launch {
            val uid = myUid ?: return@launch
            database.reference.child("users").child(uid).child("isVerified").setValue(true).await()
            _isVerified.value = true
        }
    }

    fun updateAvatarUrl(base64Image: String) {
        viewModelScope.launch {
            val uid = myUid ?: return@launch
            database.reference.child("users").child(uid).child("avatarBase64").setValue(base64Image).await()
            _avatarBase64.value = base64Image
        }
    }

    private var mediaRecorder: android.media.MediaRecorder? = null
    private fun startAudioRecording(context: Context) {
        try {
            val outputPath = context.cacheDir.absolutePath + "/sos_evidence.mp4"
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) android.media.MediaRecorder(context) else android.media.MediaRecorder()
            mediaRecorder?.apply {
                setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
                setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
                setOutputFile(outputPath)
                prepare()
                start()
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    fun stopAudioRecording() {
        mediaRecorder?.apply {
            try { stop() } catch (e: Exception) {}
            release()
        }
        mediaRecorder = null
    }

    override fun onCleared() {
        super.onCleared()
        stopLocationUpdates()
        stopAudioRecording()
    }
}
