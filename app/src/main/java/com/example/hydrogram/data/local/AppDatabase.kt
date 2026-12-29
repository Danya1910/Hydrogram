package com.example.hydrogram.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.hydrogram.data.local.dao.LocationSessionDao
import com.example.hydrogram.data.local.dao.PendingMessageDao
import com.example.hydrogram.data.local.entity.ActiveLocationSessionEntity
import com.example.hydrogram.data.local.entity.PendingMessageEntity

@Database(
    entities = [
        PendingMessageEntity::class,
        ActiveLocationSessionEntity::class,
    ],
    version = 3,
    exportSchema = false
)

@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pendingMessageDao(): PendingMessageDao

    abstract fun locationSessionDao(): LocationSessionDao

    companion object {

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pending_messages ADD COLUMN caption TEXT")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `active_location_session` (
                        `id` INTEGER NOT NULL,
                        `chatId` TEXT NOT NULL,
                        `mineId` TEXT NOT NULL,
                        `friendId` TEXT NOT NULL,
                        `mineAvatar` TEXT NOT NULL,
                        `friendAvatar` TEXT NOT NULL,
                        `mineName` TEXT NOT NULL,
                        `expiresAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }
    }
}