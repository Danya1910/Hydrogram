package com.example.hydrogram.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.hydrogram.data.local.dao.PendingMessageDao
import com.example.hydrogram.data.local.entity.PendingMessageEntity

@Database(
    entities = [PendingMessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pendingMessageDao(): PendingMessageDao
}