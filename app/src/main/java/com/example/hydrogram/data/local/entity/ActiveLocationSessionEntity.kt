package com.example.hydrogram.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.hydrogram.presentation.util.ActiveLocationSession

@Entity(tableName = "active_location_session")
data class ActiveLocationSessionEntity(
    @PrimaryKey val id: Int = 1,
    val chatId: String,
    val mineId: String,
    val friendId: String,
    val mineAvatar: String,
    val friendAvatar: String,
    val mineName: String,
    val expiresAt: Long
)

fun ActiveLocationSessionEntity.toDomain(): ActiveLocationSession {
    return ActiveLocationSession(
        chatId = chatId,
        mineId = mineId,
        friendId = friendId,
        mineAvatar = mineAvatar,
        friendAvatar = friendAvatar,
        mineName = mineName,
        expiresAt = expiresAt
    )
}

fun ActiveLocationSession.toEntity(): ActiveLocationSessionEntity {
    return ActiveLocationSessionEntity(
        id = 1,
        chatId = chatId,
        mineId = mineId,
        friendId = friendId,
        mineAvatar = mineAvatar ?: "",
        friendAvatar = friendAvatar ?: "",
        mineName = mineName,
        expiresAt = expiresAt
    )
}