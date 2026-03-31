package com.tfg.redguardiana.model

data class EscortRequest(
    val id: String = "",
    val victimUid: String = "",
    val guardianUid: String? = null,
    val status: String = "pending", // "pending", "active", "finished"
    val timestamp: Long = 0L,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)
