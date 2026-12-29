package com.example.hydrogram.data.dto

data class LiveLocationDto(
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val expiresAt: Long = 0L,
    val senderName: String = "",
    val shareId: String = "",
)