package com.tfg.redguardiana.utils

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object FCMSender {
    private const val TAG = "FCMSender"

    // IMPORTANTE: Para el MVP la clave Server Key está codificada aquí.
    // Firebase ha deprecado la API Legacy y recomienda V1, pero para un proyecto universitario y pruebas
    // que carecen de un backend Server-side propio, el endpoint `send` aún permite inyectar Server Keys
    // obtenidas de "Cloud Messaging API (Legacy)" en la configuración de Firebase Settings.
    private const val FCM_API = "https://fcm.googleapis.com/fcm/send"
    
    // Sustituir por la Clave del Servidor de Cloud Messaging alojada en Firebase Console > Configuración > Cloud Messaging
    private const val SERVER_KEY = "TU_SERVER_KEY_AQUI" 

    /**
     * Publica una alerta en el tópico global de guardianes (`guardian_alerts`).
     * 
     * @param type "orange" o "red"
     * @param lat Latitud del emisor
     * @param lng Longitud del emisor
     */
    suspend fun sendAlertPayloadToTopic(type: String, lat: Double, lng: Double) {
        withContext(Dispatchers.IO) {
            try {
                if (SERVER_KEY == "TU_SERVER_KEY_AQUI") {
                    Log.w(TAG, "FCMSender está deshabilitado. No se inyectó una Server Key válida.")
                    return@withContext
                }

                val url = URL(FCM_API)
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Authorization", "key=$SERVER_KEY")
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true

                // Formamos el payload apuntando al tópico.
                // En FCM, 'data' se envía para procesarse en segundo plano (onMessageReceived) 
                // independientemente del estado de la app, que es exactamente lo que pide Fase 3.
                val jsonBody = JSONObject().apply {
                    put("to", "/topics/guardian_alerts")
                    put("data", JSONObject().apply {
                        put("type", type)
                        put("latitude", lat.toString())
                        put("longitude", lng.toString())
                    })
                }

                val wr = OutputStreamWriter(conn.outputStream)
                wr.write(jsonBody.toString())
                wr.flush()
                wr.close()

                val responseCode = conn.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    Log.d(TAG, "Notificación push enviada correctamente vía FCM HTTP. Body: $jsonBody")
                } else {
                    Log.e(TAG, "Error enviando Push. Response Code: $responseCode - Message: ${conn.responseMessage}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Excepción en FCMSender invocando HTTP: ${e.message}", e)
            }
        }
    }
}
