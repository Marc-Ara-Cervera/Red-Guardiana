package com.tfg.redguardiana.model

data class AlertPin(
    val id: String = "",
    val type: String = "orange", // "orange" | "red"
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val senderUid: String = "",
    val issuerType: String = "self", // "self" | "third_party"
    val timestamp: Long = 0L
)
