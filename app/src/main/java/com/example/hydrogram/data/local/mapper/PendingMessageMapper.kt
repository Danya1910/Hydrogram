package com.example.hydrogram.data.local.mapper

import com.example.hydrogram.data.local.entity.PendingMessageEntity
import com.example.hydrogram.domain.model.Message

fun PendingMessageEntity.toDomain(): Message {
    return when (type) {
        "text" -> Message.Text(
            messageId = messageId,
            senderId = senderId,
            type = type,
            status = status,
            timestamp = timestamp,
            replyData = replyData,
            text = text
        )
        "sticker" -> Message.Sticker(
            messageId = messageId,
            senderId = senderId,
            type = type,
            status = status,
            timestamp = timestamp,
            replyData = replyData,
            stickerPath = stickerPath
        )
        "image" -> Message.Image(
            messageId = messageId,
            senderId = senderId,
            type = type,
            status = status,
            timestamp = timestamp,
            replyData = replyData,
            image = image,
            images = images,
            caption = caption,
        )
        "voice" -> Message.Voice(
            messageId = messageId,
            senderId = senderId,
            type = type,
            status = status,
            timestamp = timestamp,
            replyData = replyData,
            audioUrl = audioUrl,
            durationSeconds = durationSeconds,
            recordingAmplitudes = recordingAmplitudes
        )
        "circleVideo" -> Message.CircleVideo(
            messageId = messageId,
            senderId = senderId,
            type = type,
            status = status,
            timestamp = timestamp,
            replyData = replyData,
            videoUrl = videoUrl,
            durationSeconds = durationSeconds
        )
        else -> Message.Text(
            messageId = messageId,
            senderId = senderId,
            status = status,
            timestamp = timestamp,
            text = text ?: ""
        )
    }
}

fun Message.toPendingEntity(chatId: String, status: String = "sending"): PendingMessageEntity {
    return PendingMessageEntity(
        messageId = messageId,
        chatId = chatId,
        senderId = senderId,
        type = type,
        status = status,
        timestamp = timestamp,
        replyData = replyData,
        text = (this as? Message.Text)?.text,
        stickerPath = (this as? Message.Sticker)?.stickerPath,
        image = (this as? Message.Image)?.image,
        images = (this as? Message.Image)?.images,
        audioUrl = (this as? Message.Voice)?.audioUrl,
        videoUrl = (this as? Message.CircleVideo)?.videoUrl,
        durationSeconds = (this as? Message.Voice)?.durationSeconds
            ?: (this as? Message.CircleVideo)?.durationSeconds,
        recordingAmplitudes = (this as? Message.Voice)?.recordingAmplitudes
    )
}