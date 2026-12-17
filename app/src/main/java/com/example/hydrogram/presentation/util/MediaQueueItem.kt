package com.example.hydrogram.presentation.util

import com.example.hydrogram.domain.model.Message

data class MediaQueueItem(
    val message: Message,
    val senderName: String,
    val penpalId: String
)