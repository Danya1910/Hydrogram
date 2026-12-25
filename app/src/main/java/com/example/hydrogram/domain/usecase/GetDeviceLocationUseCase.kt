package com.example.hydrogram.domain.usecase

import com.example.hydrogram.domain.model.LiveLocation
import com.example.hydrogram.domain.repository.LocationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import kotlin.math.ln

class GetDeviceLocationUseCase @Inject constructor(
    private val locationRepository: LocationRepository
) {

    operator fun invoke(
        intervalMs: Long = 3000L
    ): Flow<LiveLocation> {
        return locationRepository.getDeviceLocation(
            intervalMs = intervalMs
        ).map { (lat, lng)  ->
            LiveLocation(
                latitude = lat,
                longitude = lng,
                expiresTime = 0L
            )
        }
    }

}