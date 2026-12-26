package com.example.hydrogram.domain.usecase

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.structuralEqualityPolicy
import com.example.hydrogram.domain.model.Message
import com.example.hydrogram.domain.model.ReplyData
import com.example.hydrogram.domain.repository.ChatRepository
import com.example.hydrogram.domain.repository.NotificationRepository
import com.example.hydrogram.domain.repository.StorageRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import kotlin.String

class SendMessageUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val chatRepository: ChatRepository,
    private val notificationRepository: NotificationRepository,
    private val storageRepository: StorageRepository,
) {

    suspend operator fun invoke(
        senderId: String,
        chatId: String,
        content: String = "",
        audio: File? = null,
        video: File? = null,
        voiceDuration: Int? = 0,
        videoDuration: Int? = 0,
        messageType: String,
        imageBytes: ByteArray? = null,
        imagesBytes: List<ByteArray>? = null,
        types: List<String>? = null,
        type: String? = null,
        replyData: ReplyData? = null,
        targetUserId: String,
        senderName: String,
        senderAvatar: String,
        recordingAmplitudes: List<Float>? = null,
        shareId: String = "",
        durationMinutes: Int = 0,
        startedAt: Long = 0L,
        isActive: Boolean = true,
    ): Result<Unit> = withContext(Dispatchers.IO) {

        val messageId = chatRepository.generateMessageId(chatId)
        val timestamp = System.currentTimeMillis()

        try {
            val pushMessageText = when (messageType) {
                "text" -> content
                "sticker" -> "Стикер"
                "image" -> "Фотография"
                "voice" -> "Голосовое сообщение"
                "circleVideo" -> "Видеосообщение"
                "liveLocation" -> "Трансляция геолокации"
                else -> "Сообщение"
            }

            val pendingMessage: Message = when (messageType) {
                "text" -> Message.Text(
                    messageId = messageId,
                    senderId = senderId,
                    status = "sending",
                    timestamp = timestamp,
                    text = content,
                    replyData = replyData,
                )
                "sticker" -> Message.Sticker(
                    messageId = messageId,
                    senderId = senderId,
                    status = "sending",
                    timestamp = timestamp,
                    stickerPath = content,
                    replyData = replyData,
                )
                "image" -> {
                    val localPaths = saveTempImagesForPreview(messageId, imageBytes, imagesBytes)
                    Message.Image(
                        messageId = messageId,
                        senderId = senderId,
                        status = "sending",
                        timestamp = timestamp,
                        image = localPaths.firstOrNull().orEmpty(),
                        images = if (localPaths.size > 1) localPaths else emptyList(),
                        caption = content,
                        replyData = replyData,
                    )
                }
                "circleVideo" -> Message.CircleVideo(
                    messageId = messageId,
                    senderId = senderId,
                    status = "sending",
                    timestamp = timestamp,
                    videoUrl = video?.absolutePath.orEmpty(),
                    durationSeconds = videoDuration,
                    replyData = replyData,
                )
                "voice" -> Message.Voice(
                    messageId = messageId,
                    senderId = senderId,
                    status = "sending",
                    timestamp = timestamp,
                    audioUrl = audio?.absolutePath.orEmpty(),
                    durationSeconds = voiceDuration,
                    replyData = replyData,
                    recordingAmplitudes = recordingAmplitudes,
                )
                "liveLocation" -> Message.LiveLocation(
                    messageId = messageId,
                    senderId = senderId,
                    status = "sending",
                    timestamp = timestamp,
                    replyData = replyData,
                    shareId = shareId,
                    durationMinutes = durationMinutes,
                    startedAt = startedAt,
                    isActive = isActive,
                )
                else -> return@withContext Result.failure(Exception("Неизвестный тип сообщения"))
            }

            if (messageType != "liveLocation") {
                chatRepository.savePendingMessage(chatId, pendingMessage)
            }

            val finalMessage: Message = when (messageType) {
                "text", "sticker" -> pendingMessage

                "image" -> {
                    val bytes = imagesBytes.orEmpty()
                    val urls = coroutineScope {
                        bytes.mapIndexed { index, byteArray ->
                            async {
                                runCatching {
                                    storageRepository.uploadImageMessage(
                                        imageBytes = byteArray,
                                        type = types?.getOrNull(index) ?: "image/jpeg",
                                        userId = senderId,
                                        chatId = chatId,
                                    )
                                }.getOrNull()
                            }
                        }.awaitAll().filterNotNull()
                    }

                    val imageUrl = imageBytes?.let {
                        storageRepository.uploadImageMessage(
                            imageBytes = it,
                            type = type ?: "",
                            userId = senderId,
                            chatId = chatId
                        )
                    }

                    if (imageUrl.isNullOrBlank()) {
                        Message.Image(
                            messageId = messageId,
                            senderId = senderId,
                            status = "sent",
                            timestamp = timestamp,
                            images = urls,
                            replyData = replyData,
                            caption = content,
                        )
                    } else {
                        Message.Image(
                            messageId = messageId,
                            senderId = senderId,
                            status = "sent",
                            timestamp = timestamp,
                            image = imageUrl,
                            replyData = replyData,
                            caption = content,
                        )
                    }
                }

                "circleVideo" -> {
                    val videoUrl = storageRepository.uploadCircleVideoMessage(
                        localFile = video,
                        messageId = messageId,
                    )
                    Message.CircleVideo(
                        messageId = messageId,
                        senderId = senderId,
                        status = "sent",
                        timestamp = timestamp,
                        videoUrl = videoUrl,
                        durationSeconds = videoDuration,
                        replyData = replyData,
                    )
                }

                "voice" -> {
                    val audioUrl = storageRepository.uploadVoiceMessage(
                        localFile = audio,
                        messageId = messageId,
                    )
                    Message.Voice(
                        messageId = messageId,
                        senderId = senderId,
                        status = "sent",
                        timestamp = timestamp,
                        audioUrl = audioUrl,
                        durationSeconds = voiceDuration,
                        replyData = replyData,
                        recordingAmplitudes = recordingAmplitudes,
                    )
                }

                "liveLocation" -> Message.LiveLocation(
                    messageId = messageId,
                    senderId = senderId,
                    status = "sending",
                    timestamp = timestamp,
                    replyData = replyData,
                    shareId = shareId,
                    durationMinutes = durationMinutes,
                    startedAt = startedAt,
                    isActive = isActive,
                )

                else -> pendingMessage
            }

            val sendResult = chatRepository.sendMessage(
                senderId = senderId,
                chatId = chatId,
                message = finalMessage,
            )

            if (sendResult.isSuccess) {
                deleteTempImages(messageId)
                notificationRepository.sendPushNotification(
                    targetUserId = targetUserId,
                    senderName = senderName,
                    messageText = pushMessageText,
                    chatId = chatId,
                    avatarBase64 = senderAvatar,
                )
                Result.success(Unit)
            } else {
                chatRepository.markMessageAsError(messageId)
                Result.failure(
                    sendResult.exceptionOrNull() ?: Exception("Ошибка сохранения сообщения")
                )
            }

        } catch (e: Exception) {
            chatRepository.markMessageAsError(messageId)
            return@withContext Result.failure(e)
        }
    }

    private fun saveTempImagesForPreview(
        messageId: String,
        singleBytes: ByteArray?,
        multiBytes: List<ByteArray>?
    ): List<String> {
        val list = when {
            !multiBytes.isNullOrEmpty() -> multiBytes
            singleBytes != null -> listOf(singleBytes)
            else -> emptyList()
        }
        return list.mapIndexedNotNull { index, bytes ->
            runCatching {
                val tempFile = File(context.cacheDir, "pending_${messageId}_$index.jpg")
                tempFile.writeBytes(bytes)
                tempFile.absolutePath
            }.getOrNull()
        }
    }

    private fun deleteTempImages(messageId: String) {
        runCatching {
            context.cacheDir.listFiles { file ->
                file.name.startsWith("pending_${messageId}_")
            }?.forEach { it.delete() }
        }
    }

}