package com.example.hydrogram.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.hydrogram.data.local.entity.ActiveLocationSessionEntity

@Dao
interface LocationSessionDao {
    @Query("SELECT * FROM active_location_session WHERE id = 1")
    suspend fun getSession(): ActiveLocationSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSession(session: ActiveLocationSessionEntity)

    @Query("DELETE FROM active_location_session")
    suspend fun clearSession()
}