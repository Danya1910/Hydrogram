package com.example.hydrogram.domain.model

data class LiveLocation (
    val latitude: Double,
    val longitude: Double,
    val expiresTime: Long,
    val senderName: String,
    val shareId: String = "",
)