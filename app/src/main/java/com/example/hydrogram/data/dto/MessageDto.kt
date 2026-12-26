package com.example.hydrogram.data.dto

import com.example.hydrogram.domain.model.ReplyData

data class MessageDto(
    val messageId: String = "",
    val senderId: String = "",
    val timestamp: Long = 0L,
    val status: String = "",
    val type: String = "",
    val reactions: Map<String, String>? = null,
    val replyData: ReplyData? = null,
    @JvmField
    val isEdited: Boolean = false,
    val text: String? = null,
    val stickerPath: String? = null,
    val image: String? = null,
    val images: List<String>? = emptyList(),
    val caption: String? = null,
    val audioUrl: String? = "",
    val videoUrl: String? = "",
    val durationSeconds: Int? = 0,
    val recordingAmplitudes: List<Float>? = emptyList(),
    val shareId: String = "",
    val durationMinutes: Int = 0,
    val startedAt: Long = 0L,
    val isActive: Boolean = true,
)
