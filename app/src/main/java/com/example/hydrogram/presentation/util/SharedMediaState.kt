package com.example.hydrogram.presentation.util

import com.example.hydrogram.domain.model.Message

data class SharedPhotoItem(
    val id: String,
    val messageId: String,
    val imageUrl: String,
    val timestamp: Long,
    val senderId: String,
    val senderName: String
)

data class SharedMediaState(
    val photos: List<SharedPhotoItem> = emptyList(),
    val voices: List<Message> = emptyList(),
)