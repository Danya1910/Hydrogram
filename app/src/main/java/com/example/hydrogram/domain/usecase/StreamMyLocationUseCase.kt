package com.example.hydrogram.domain.usecase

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
        durationMs: Int,
        myName: String,
    ) {
        val expiresAt = System.currentTimeMillis() + durationMs * 60_000L


        locationRepository.getDeviceLocationUpdates(intervalMs = 3000L)
            .takeWhile { System.currentTimeMillis() < expiresAt }
            .onCompletion {
                locationRepository.stopSharingLocation(
                    chatId = chatId,
                    userId = userId,
                )
            }
            .catch {
                locationRepository.stopSharingLocation(
                    chatId = chatId,
                    userId = userId,
                )
            }
            .collect { (lat, lng) ->
                val location = LiveLocation(
                    latitude = lat,
                    longitude = lng,
                    expiresTime = expiresAt,
                    senderName = myName,
                )
                locationRepository.updateMyLocation(
                    chatId = chatId,
                    userId = userId,
                    location = location,
                )
            }

    }

}