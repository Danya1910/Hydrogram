package com.example.hydrogram.presentation.util

data class ActiveLocationSession(
    val chatId: String,
    val mineId: String,
    val friendId: String,
    val mineAvatar: String?,
    val friendAvatar: String?,
    val mineName: String,
    val expiresAt: Long = 0L,
    val shareId: String = "",
)