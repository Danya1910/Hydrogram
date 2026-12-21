package com.example.hydrogram.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.hydrogram.data.local.dao.PendingMessageDao
import com.example.hydrogram.data.local.entity.PendingMessageEntity

@Database(
    entities = [PendingMessageEntity::class],
    version = 2,
    exportSchema = false
)

@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pendingMessageDao(): PendingMessageDao

    companion object {

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pending_messages ADD COLUMN caption TEXT")
            }
        }
    }
}