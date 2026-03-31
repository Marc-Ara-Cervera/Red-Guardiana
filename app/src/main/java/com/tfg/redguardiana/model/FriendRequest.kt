package com.tfg.redguardiana.model

data class FriendRequest(
    val id: String = "",
    val fromUid: String = "",
    val fromPhone: String = "",
    val toUid: String = "",
    val toPhone: String = "",
    val status: String = "pending", // "pending", "accepted", "denied"
    val timestamp: Long = System.currentTimeMillis()
)
