package com.example.hydrogram.domain.repository

import com.example.hydrogram.domain.model.LiveLocation
import com.example.hydrogram.presentation.util.ActiveLocationSession
import kotlinx.coroutines.flow.Flow

interface LocationRepository {

    fun getDeviceLocationUpdates(intervalMs: Long) : Flow<Pair<Double, Double>>

    suspend fun updateMyLocation(chatId: String, userId: String, location: LiveLocation)

    suspend fun stopSharingLocation(chatId: String, userId: String)

    fun observeFriendLocation(chatId: String, friendId: String,) : Flow<LiveLocation?>

    fun getDeviceLocation(intervalMs: Long = 3000L): Flow<LiveLocation>

    suspend fun saveActiveSession(session: ActiveLocationSession)

    suspend fun getActiveSession(): ActiveLocationSession?

    suspend fun clearActiveSession()

}