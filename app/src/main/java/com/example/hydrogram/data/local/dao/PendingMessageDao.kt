package com.example.hydrogram.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.hydrogram.data.local.entity.PendingMessageEntity
import kotlinx.coroutines.flow.Flow


@Dao
interface PendingMessageDao {

    @Query("SELECT * FROM pending_messages WHERE chatId = :chatId ORDER BY timestamp ASC")
    fun observePendingMessages(chatId: String): Flow<List<PendingMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: PendingMessageEntity)

    @Query("UPDATE pending_messages SET status = :status WHERE messageId = :messageId")
    suspend fun updateStatus(messageId: String, status: String)

    @Query("DELETE FROM pending_messages WHERE messageId = :messageId")
    suspend fun deleteMessage(messageId: String)

}