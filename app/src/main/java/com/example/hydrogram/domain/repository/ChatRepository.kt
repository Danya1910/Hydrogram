package com.example.hydrogram.domain.repository

import com.example.hydrogram.domain.model.Message
import kotlinx.coroutines.flow.Flow

interface ChatRepository {

    fun generateMessageId(chatId: String): String

    suspend fun sendMessage(
        senderId: String,
        chatId: String,
        message: Message,
    ): Result<Unit>

    suspend fun savePendingMessage(chatId: String, message: Message)
    suspend fun markMessageAsError(messageId: String)

    fun getChatHistory(chatId: String): Flow<List<Message>>

    suspend fun changeMessageStatus(
        chatId: String,
        messageId: String,
        status: String,
    ): Result<Unit>

    suspend fun toggleReaction(
        reaction: String?,
        chatId: String,
        messageId: String,
    ): Result<Unit>

    suspend fun deleteMessage(
        chatId: String,
        messageId: String,
    ): Result<Unit>

    suspend fun deletePhotoFromCollage(
        chatId: String,
        messageId: String,
        photoUrl: String,
    ) : Result<Unit>

    suspend fun changeMessage(
        chatId: String,
        messageId: String,
        currentMessageType: String,
        typeOfChange: String,
        change: String,
    ): Result<Unit>

    suspend fun deactivateLiveLocationMessages(chatId: String, senderId: String): Result<Unit>


}