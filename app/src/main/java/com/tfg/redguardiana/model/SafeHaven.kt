package com.tfg.redguardiana.model

import com.google.android.gms.maps.model.LatLng

data class SafeHaven(
    val id: String = "",
    val name: String = "",
    val type: String = "store",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
) {
    fun toLatLng() = LatLng(latitude, longitude)
}
