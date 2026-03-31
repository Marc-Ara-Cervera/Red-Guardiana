package com.tfg.redguardiana

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.location.Location
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class AlertMessagingService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "AlertMessagingService"
        const val ALERT_CHANNEL_ID = "ALERT_CHANNEL"
        private const val ALERT_NOTIFICATION_ID = 2
        private const val ORANGE_ALERT_RADIUS_METERS = 30f
        private const val RED_ALERT_RADIUS_METERS = 100f
    }

    private var toneGenerator: ToneGenerator? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        createAlertNotificationChannel()
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Nuevo token FCM: $token")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        Log.d(TAG, "Mensaje de Emergencia FCM recibido: ${message.data}")

        // 1. Extraer payload del Topic
        val alertType = message.data["type"] ?: return
        val alertLat = message.data["latitude"]?.toDoubleOrNull() ?: return
        val alertLng = message.data["longitude"]?.toDoubleOrNull() ?: return

        // 2. Extraer última ubicación de guardián conocida
        val myLocation = LocationTrackingService.currentKnownLocation
        if (myLocation == null) {
            Log.w(TAG, "No se conoce la ubicación local. Imposible calcular distanceTo().")
            return
        }

        // 3. Cálculos Geoespaciales
        val alertLocation = Location("fcm_alert").apply {
            latitude = alertLat
            longitude = alertLng
        }
        val distance = myLocation.distanceTo(alertLocation)
        Log.d(TAG, "🚨 [FCM] Alerta $alertType detonada a ${distance}m de distancia viva")

        // 4. Lógica Funcional Fase 3
        when (alertType) {
            "orange" -> {
                if (distance <= ORANGE_ALERT_RADIUS_METERS) {
                    executeOrangeAlert(distance)
                }
            }
            "red" -> {
                // Modificado para TFG: Red expande su radio hasta los 100m.
                if (distance <= RED_ALERT_RADIUS_METERS) {
                    executeRedAlert(distance)
                }
            }
            "escort_request" -> {
                // Un aviso silencioso para guardianes en cercanía (ej. 200m)
                if (distance <= 200f) {
                    executeEscortRequestNotification(distance)
                }
            }
        }
    }

    // ===============================
    // CANAL DE EMERGENCIA
    // ===============================

    private fun createAlertNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val alertChannel = NotificationChannel(
                ALERT_CHANNEL_ID,
                "Alertas de Seguridad Red Guardiana",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones urgentes cuando alguien cercano necesita ayuda"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
                enableLights(true)
                lightColor = android.graphics.Color.RED
            }
            manager.createNotificationChannel(alertChannel)
        }
    }

    // ===============================
    // EJECUCIÓN GRÁFICA Y SONORA
    // ===============================

    private fun executeOrangeAlert(distance: Float) {
        val notification = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setContentTitle("⚠️ Alerta de Precaución (FCM)")
            .setContentText("Alguien a ${distance.toInt()}m de ti se siente insegura. Vigila tu entorno.")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 300, 200, 300))
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(ALERT_NOTIFICATION_ID, notification)
    }

    private fun executeRedAlert(distance: Float) {
        val notification = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setContentTitle("🚨 ¡ALERTA ROJA! ¡AYUDA! (FCM)")
            .setContentText("¡Alguien a ${distance.toInt()}m necesita ayuda URGENTE!")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 500, 200, 500, 200, 500))
            .setFullScreenIntent(null, true) // Activa el Heads-up forzado
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(ALERT_NOTIFICATION_ID + 1, notification)

        // TFG REQUERIMIENTO COMPLETO: Inicializar MediaPlayer (o equivalente) 
        // Primero intentamos MediaPlayer con el fichero local, y si hay problemas de compilación, fallaremos amigablemente hacia ToneGenerator
        playLocalSiren()
    }

    private fun executeEscortRequestNotification(distance: Float) {
        val notification = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setContentTitle("🚶 Solicitud de Acompañamiento")
            .setContentText("Alguien a ${distance.toInt()}m necesita que vigiles su trayecto de vuelta a casa.")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
            
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(ALERT_NOTIFICATION_ID + 2, notification)
    }

    /**
     * Inicializa un MediaPlayer con recurso de audio local como exige el requerimiento de TFG,
     * o hace fallback al sistema nativo en su defecto.
     */
    private fun playLocalSiren() {
        try {
            // Requerimiento Técnico Fase 3 de MVP
            val sirenResId = resources.getIdentifier("siren", "raw", packageName)
            
            if (sirenResId != 0) {
                // 1. Inicializa un MediaPlayer local 
                val mediaPlayer = MediaPlayer.create(this, sirenResId)
                mediaPlayer.isLooping = true
                mediaPlayer.start()
                
                // Detener en 5 segundos automáticamente para no agotar la batería
                handler.postDelayed({
                    try {
                        if (mediaPlayer.isPlaying) {
                            mediaPlayer.stop()
                        }
                        mediaPlayer.release()
                    } catch (e: Exception) {}
                }, 5000L)
            } else {
                // 2. Fallback de ToneGenerator si no compilaron el archivo de audio.
                triggerToneGeneratorFallback()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Excepción inicializando el MediaPlayer/Tono de Sirena", e)
        }
    }

    private fun triggerToneGeneratorFallback() {
        toneGenerator?.release()
        toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, ToneGenerator.MAX_VOLUME)

        var delay = 0L
        for (i in 0 until 6) {
            handler.postDelayed({
                try {
                    toneGenerator?.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 500)
                } catch (e: Exception) {}
            }, delay)
            delay += 700L
        }

        handler.postDelayed({
            toneGenerator?.release()
            toneGenerator = null
        }, delay + 500)
    }

    override fun onDestroy() {
        super.onDestroy()
        toneGenerator?.release()
        toneGenerator = null
    }
}
