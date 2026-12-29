package com.example.hydrogram.domain.usecase

import android.util.Log
import com.example.hydrogram.domain.model.LiveLocation
import com.example.hydrogram.domain.repository.LocationRepository
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.takeWhile
import javax.inject.Inject

class StreamMyLocationUseCase @Inject constructor(
    private val locationRepository: LocationRepository
) {
    suspend operator fun invoke(
        chatId: String,
        userId: String,
        expiresAt: Long,
        myName: String,
        shareId: String,
    ) {
        locationRepository.getDeviceLocationUpdates(intervalMs = 3000L)
            .takeWhile { System.currentTimeMillis() < expiresAt }
            .onCompletion {
                if (System.currentTimeMillis() >= expiresAt) {
                    locationRepository.stopSharingLocation(chatId = chatId, userId = userId)
                }
            }
            .catch { e ->
                Log.e("StreamLocation", "Stream error", e)
            }
            .collect { (lat, lng) ->
                val location = LiveLocation(
                    latitude = lat,
                    longitude = lng,
                    expiresTime = expiresAt,
                    senderName = myName,
                    shareId = shareId,
                )
                locationRepository.updateMyLocation(
                    chatId = chatId,
                    userId = userId,
                    location = location,
                )
            }
    }
}
