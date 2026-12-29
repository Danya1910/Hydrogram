package com.example.hydrogram.data.di

import android.content.Context
import androidx.room.Room
import com.example.hydrogram.data.local.AppDatabase
import com.example.hydrogram.data.local.dao.LocationSessionDao
import com.example.hydrogram.data.local.dao.PendingMessageDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "hydrogram_database"
        )
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3
            )
            .build()
    }

    @Provides
    fun providePendingMessageDao(database: AppDatabase): PendingMessageDao {
        return database.pendingMessageDao()
    }

    @Provides
    fun provideLocationSessionDao(database: AppDatabase): LocationSessionDao {
        return database.locationSessionDao()
    }

}