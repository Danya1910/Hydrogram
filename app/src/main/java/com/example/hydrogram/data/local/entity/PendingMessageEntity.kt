package com.example.hydrogram.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.hydrogram.domain.model.ReplyData


@Entity(tableName = "pending_messages")
data class PendingMessageEntity (
    @PrimaryKey val messageId: String,
    val chatId: String,
    val senderId: String,
    val type: String,
    val status: String,
    val timestamp: Long,
    val replyData: ReplyData? = null,

    val text: String? = null,
    val stickerPath: String? = null,
    val image: String? = null,
    val images: List<String>? = null,
    val caption: String? = null,
    val audioUrl: String? = null,
    val videoUrl: String? = null,
    val durationSeconds: Int? = 0,
    val recordingAmplitudes: List<Float>? = null
)