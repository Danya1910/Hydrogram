package com.example.hydrogram.data.repository

import android.util.Log
import com.example.hydrogram.data.dto.MessageDto
import com.example.hydrogram.data.local.dao.PendingMessageDao
import com.example.hydrogram.data.local.mapper.toDomain
import com.example.hydrogram.data.local.mapper.toPendingEntity
import com.example.hydrogram.data.wrapper.toDomain
import com.example.hydrogram.domain.model.Message
import com.example.hydrogram.domain.repository.ChatRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class ChatRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val pendingMessageDao: PendingMessageDao,
) : ChatRepository {

    override fun generateMessageId(chatId: String): String {
        return firestore.collection("chats")
            .document(chatId)
            .collection("messages")
            .document().id
    }

    override suspend fun sendMessage(
        senderId: String,
        chatId: String,
        message: Message,
    ): Result<Unit> {
        val msgId = message.messageId.ifBlank { generateMessageId(chatId) }
        val messageWithId = when (message) {
            is Message.Text -> message.copy(messageId = msgId, status = "sending")
            is Message.Sticker -> message.copy(messageId = msgId, status = "sending")
            is Message.Image -> message.copy(messageId = msgId, status = "sending")
            is Message.Voice -> message.copy(messageId = msgId, status = "sending")
            is Message.CircleVideo -> message.copy(messageId = msgId, status = "sending")
            is Message.LiveLocation -> message.copy(messageId = msgId, status = "sending")
        }

        if (messageWithId !is Message.LiveLocation) {
            pendingMessageDao.insertMessage(messageWithId.toPendingEntity(chatId, status = "sending"))
        }

        return try {
            val chatRef = firestore.collection("chats").document(chatId)
            val messageRef = chatRef.collection("messages").document(msgId)
            val currentTime = System.currentTimeMillis()
            val targetUserId = chatId.split("_").firstOrNull { it != senderId } ?: ""

            val (lastMessagePreview, lastMessageType) = when (messageWithId) {
                is Message.Text -> messageWithId.text to "text"
                is Message.Sticker -> "Стикер" to "sticker"
                is Message.Image -> "Фото" to "image"
                is Message.Voice -> "Голосовое сообщение" to "voice"
                is Message.CircleVideo -> "Видеосообщение" to "circleVideo"
                is Message.LiveLocation -> "Трансляция геолокации" to "liveLocation"
            }

            val messageDto = when (messageWithId) {
                is Message.Sticker -> MessageDto(
                    messageId = msgId,
                    senderId = messageWithId.senderId,
                    timestamp = messageWithId.timestamp,
                    status = "sending",
                    type = "sticker",
                    reactions = null,
                    replyData = messageWithId.replyData,
                    stickerPath = messageWithId.stickerPath,
                )
                is Message.Text -> MessageDto(
                    messageId = msgId,
                    senderId = messageWithId.senderId,
                    timestamp = messageWithId.timestamp,
                    status = "sending",
                    type = "text",
                    reactions = null,
                    replyData = messageWithId.replyData,
                    text = messageWithId.text,
                )
                is Message.Image -> MessageDto(
                    messageId = msgId,
                    senderId = messageWithId.senderId,
                    timestamp = messageWithId.timestamp,
                    status = "sending",
                    type = "image",
                    reactions = null,
                    replyData = messageWithId.replyData,
                    image = messageWithId.image,
                    images = messageWithId.images,
                    caption = messageWithId.caption,
                )
                is Message.Voice -> MessageDto(
                    messageId = msgId,
                    senderId = messageWithId.senderId,
                    timestamp = messageWithId.timestamp,
                    status = "sending",
                    type = "voice",
                    reactions = null,
                    replyData = messageWithId.replyData,
                    durationSeconds = messageWithId.durationSeconds,
                    audioUrl = messageWithId.audioUrl,
                    recordingAmplitudes = messageWithId.recordingAmplitudes,
                )
                is Message.CircleVideo -> MessageDto(
                    messageId = msgId,
                    senderId = messageWithId.senderId,
                    timestamp = messageWithId.timestamp,
                    status = "sending",
                    type = "circleVideo",
                    reactions = null,
                    replyData = messageWithId.replyData,
                    durationSeconds = messageWithId.durationSeconds,
                    videoUrl = messageWithId.videoUrl,
                )
                is Message.LiveLocation -> MessageDto(
                    messageId = msgId,
                    senderId = messageWithId.senderId,
                    timestamp = messageWithId.timestamp,
                    status = "sending",
                    type = "liveLocation",
                    reactions = null,
                    replyData = messageWithId.replyData,
                    shareId =messageWithId.shareId ,
                    durationMinutes = messageWithId.durationMinutes,
                    startedAt = messageWithId.startedAt,
                    isActive = messageWithId.isActive,

                )
            }

            val chatUpdate = mapOf(
                "chatId" to chatId,
                "members" to listOf(senderId, targetUserId),
                "lastMessage" to lastMessagePreview,
                "lastMessageType" to lastMessageType,
                "lastMessageSenderId" to senderId,
                "lastMessageTimestamp" to currentTime
            )

            val batch = firestore.batch()
            batch.set(messageRef, messageDto)
            batch.set(chatRef, chatUpdate, SetOptions.merge())

            batch.commit().await()

            messageRef.update("status", "sent").await()

            Result.success(Unit)
        } catch (e: Exception) {
            pendingMessageDao.updateStatus(msgId, "error")
            Result.failure(e)
        }
    }

    override suspend fun savePendingMessage(chatId: String, message: Message) {
        pendingMessageDao.insertMessage(message.toPendingEntity(chatId, status = "sending"))
    }

    override suspend fun markMessageAsError(messageId: String) {
        pendingMessageDao.updateStatus(messageId, "error")
    }


    override fun getChatHistory(chatId: String): Flow<List<Message>> {
        val firestoreFlow: Flow<List<Message>> = callbackFlow {
            val listener = firestore.collection("chats")
                .document(chatId)
                .collection("messages")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                // ВАЖНО: MetadataChanges.INCLUDE заставит слушатель сработать заново,
                // когда документ реально долетит до сервера!
                .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val domainMessages = snapshot.documents.mapNotNull { doc ->
                            val dto = doc.toObject(MessageDto::class.java) ?: return@mapNotNull null
                            val domain = dto.toDomain()

                            // Если документ еще висит в локальном кэше Firestore и не дошел до сервера
                            if (doc.metadata.hasPendingWrites()) {
                                when (domain) {
                                    is Message.Text -> domain.copy(status = "sending")
                                    is Message.Sticker -> domain.copy(status = "sending")
                                    is Message.Image -> domain.copy(status = "sending")
                                    is Message.Voice -> domain.copy(status = "sending")
                                    is Message.CircleVideo -> domain.copy(status = "sending")
                                    is Message.LiveLocation -> domain.copy(status = "sending")
                                }
                            } else {
                                domain
                            }
                        }
                        trySend(domainMessages)
                    }
                }
            awaitClose { listener.remove() }
        }

        val pendingFlow = pendingMessageDao.observePendingMessages(chatId)

        return combine(firestoreFlow, pendingFlow) { serverMessages, pendingEntities ->
            val serverIds = serverMessages.map { it.messageId }.toSet()

            // Удаляем из Room только те сообщения, которые реально подтверждены сервером!
            val confirmedIds = serverMessages
                .filter { it.status != "sending" }
                .map { it.messageId }
                .toSet()

            pendingEntities.filter { it.messageId in confirmedIds }.forEach { confirmed ->
                CoroutineScope(Dispatchers.IO).launch {
                    pendingMessageDao.deleteMessage(confirmed.messageId)
                }
            }

            val stillPending = pendingEntities
                .filter { it.messageId !in serverIds }
                .map { it.toDomain() }

            (serverMessages + stillPending).sortedBy { it.timestamp }
        }
    }



    override suspend fun changeMessageStatus(
        chatId: String,
        messageId: String,
        status: String
    ): Result<Unit> {
        return try {
            Log.d("ChatRepositoryImpl", "change message called для ID: $messageId")

            val messageRef = firestore.collection("chats")
                .document(chatId)
                .collection("messages")
                .document(messageId)

            val snapshot = messageRef.get().await()

            if (snapshot.exists()) {
                messageRef.update("status", status).await()
                Log.d("ChatRepositoryImpl", "Статус успешно обновлен через update()")
            } else {
                Log.d("ChatRepositoryImpl", "Документ $messageId еще не создан на сервере. Пропускаем.")
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ChatRepositoryImpl", "Ошибка смены статуса", e)
            Result.failure(e)
        }
    }


    override suspend fun toggleReaction(
        reaction: String?,
        chatId: String,
        messageId: String,
    ): Result<Unit> {
        return try {

            val currentUserId = FirebaseAuth.getInstance().currentUser?.uid
                ?: return Result.failure(Exception("User not authenticated"))

            firestore.collection("chats")
                .document(chatId)
                .collection("messages")
                .document(messageId)
                .update("reactions.$currentUserId", reaction)
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteMessage(chatId: String, messageId: String): Result<Unit> {
        return try {
            firestore.collection("chats")
                .document(chatId)
                .collection("messages")
                .document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deletePhotoFromCollage(
        chatId: String,
        messageId: String,
        photoUrl: String
    ): Result<Unit> {
        return try {
            val messageRef = firestore.collection("chats")
                .document(chatId)
                .collection("messages")
                .document(messageId)

            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(messageRef)

                val currentImage = snapshot.getString("image")
                val rawImages = snapshot.get("images") as? List<*>
                val currentImages: List<String> = rawImages
                    ?.mapNotNull { it as? String }
                    ?.filter { it.isNotBlank() }
                    .orEmpty()

                val allUrls = buildList {
                    if (!currentImage.isNullOrBlank()) add(currentImage)
                    addAll(currentImages)
                }

                val newUrls = allUrls.filterNot { it == photoUrl }

                when {
                    newUrls.isEmpty() -> {
                        transaction.delete(messageRef)
                    }

                    newUrls.size == 1 -> {
                        transaction.update(
                            messageRef,
                            mapOf(
                                "image" to newUrls.first(),
                                "images" to FieldValue.delete(),
                                "isEdited" to true,
                            )
                        )
                    }

                    else -> {
                        transaction.update(
                            messageRef,
                            mapOf(
                                "image" to FieldValue.delete(),
                                "images" to newUrls,
                                "isEdited" to true,
                            )
                        )
                    }
                }
            }.await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun changeMessage(
        chatId: String,
        messageId: String,
        currentMessageType: String,
        typeOfChange: String,
        change: String,
    ): Result<Unit> {
        return try {
            Log.d("EditDebug", "Repository: Начало изменения")
            val docRef = firestore.collection("chats")
                .document(chatId)
                .collection("messages")
                .document(messageId)

            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                Log.e("EditDebug", "Сообщение не найдено: $messageId")
                return Result.failure(Exception("Message not found"))
            }

            val batch = firestore.batch()

            val updates = mutableMapOf<String, Any>()

            updates["type"] = typeOfChange

            when (typeOfChange) {
                "text" -> {
                    updates["text"] = change
                    Log.d("EditDebug", "Обновляем text на: $change")
                }
                "sticker" -> {
                    updates["stickerPath"] = change
                    Log.d("EditDebug", "Обновляем stickerPath на: $change")
                }
                "image" -> {
                    updates["image"] = change
                    Log.d("EditDebug", "Обновляем image на: $change")
                }
            }

            updates["isEdited"] = true

            if (currentMessageType != typeOfChange) {
                when (currentMessageType) {
                    "text" -> {
                        updates["text"] = FieldValue.delete()
                        Log.d("EditDebug", "Удаляем старое поле text")
                    }
                    "sticker" -> {
                        updates["stickerPath"] = FieldValue.delete()
                        Log.d("EditDebug", "Удаляем старое поле stickerPath")
                    }
                    "image" -> {
                        updates["image"] = FieldValue.delete()
                        Log.d("EditDebug", "Удаляем старое поле image")
                    }
                }
            }

            Log.d("EditDebug", "Обновления: $updates")

            batch.update(docRef, updates)
            batch.commit().await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deactivateLiveLocationMessages(
        chatId: String,
        senderId: String
    ): Result<Unit> {
        return try {
            val snapshot = firestore.collection("chats")
                .document(chatId)
                .collection("messages")
                .whereEqualTo("senderId", senderId)
                .whereEqualTo("type", "liveLocation")
                .get()
                .await()

            val batch = firestore.batch()
            for (doc in snapshot.documents) {
                val active = doc.getBoolean("isActive") ?: doc.getBoolean("active") ?: true
                if (active) {
                    batch.update(doc.reference, "isActive", false)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ChatRepositoryImpl", "Ошибка деактивации liveLocation", e)
            Result.failure(e)
        }
    }

}