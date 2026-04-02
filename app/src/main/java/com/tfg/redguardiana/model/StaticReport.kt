package com.tfg.redguardiana.model

import com.google.android.gms.maps.model.LatLng

/**
 * Modelo de datos para un reporte anónimo de prevención.
 * Representa un pin en el mapa con una descripción de peligro/inseguridad.
 */
data class StaticReport(
    val id: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val description: String = "",
    val timestamp: Long = 0L,
    val senderUid: String = "",
    val senderName: String = "Anónimo",
    val senderPhotoBase64: String? = null,
    val confirmations: Int = 0
) {
    fun toLatLng(): LatLng = LatLng(latitude, longitude)
}
