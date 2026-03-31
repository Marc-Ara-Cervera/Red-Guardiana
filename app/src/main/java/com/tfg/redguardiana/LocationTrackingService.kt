package com.tfg.redguardiana

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.auth.ktx.auth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase

class LocationTrackingService : Service() {

    companion object {
        private const val TAG = "LocationTrackingService"
        const val LOCATION_CHANNEL_ID = "LOCATION_CHANNEL"
        private const val LOCATION_NOTIFICATION_ID = 1

        // Exponemos la última ubicación conocida de forma global para que el servicio FCM
        // pueda acceder a ella instantáneamente para cálculos de distancia (Fase 3).
        var currentKnownLocation: Location? = null
            private set
    }

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var locationCallback: LocationCallback? = null

    private val auth = Firebase.auth
    private val database = Firebase.database("https://red-guardiana-1344a-default-rtdb.europe-west1.firebasedatabase.app")

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        createNotificationChannel()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                LOCATION_NOTIFICATION_ID,
                buildLocationNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(LOCATION_NOTIFICATION_ID, buildLocationNotification())
        }

        startLocationUpdates()
    }

    // ========================
    // CANALES DE NOTIFICACIÓN
    // ========================

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Canal de baja prioridad para telemetría de ubicación
            val locationChannel = NotificationChannel(
                LOCATION_CHANNEL_ID,
                "Seguimiento de Ubicación Red Guardiana",
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(locationChannel)
        }
    }

    private fun buildLocationNotification() = NotificationCompat.Builder(this, LOCATION_CHANNEL_ID)
        .setContentTitle("Red Guardiana")
        .setContentText("Telemetría en segundo plano activa y escuchando en FCM.")
        .setSmallIcon(R.mipmap.ic_launcher)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .build()

    // ===============================
    // TELEMETRÍA DE UBICACIÓN (FASE 2)
    // ===============================

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val uid = auth.currentUser?.uid ?: return

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
            .setMinUpdateDistanceMeters(0f)
            .build()

        var isGuardian = false
        database.reference.child("users").child(uid).child("isGuardian")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    isGuardian = snapshot.getValue(Boolean::class.java) ?: false
                }
                override fun onCancelled(error: DatabaseError) {}
            })

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    // Guardamos la última ubicación para uso del servicio FCM
                    currentKnownLocation = location

                    val locationData = mapOf(
                        "latitude" to location.latitude,
                        "longitude" to location.longitude,
                        "timestamp" to System.currentTimeMillis()
                    )
                    database.reference.child("users").child(uid).child("location").setValue(locationData)

                    if (isGuardian) {
                        database.reference.child("active_guardians").child(uid).setValue(locationData)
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

    // ===============================
    // CLEANUP
    // ===============================

    override fun onDestroy() {
        super.onDestroy()

        // Limpiar listener de ubicación
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
        }
    }
}
