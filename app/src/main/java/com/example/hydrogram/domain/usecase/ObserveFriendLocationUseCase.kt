package com.example.hydrogram.domain.usecase

import com.example.hydrogram.domain.model.LiveLocation
import com.example.hydrogram.domain.repository.LocationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ObserveFriendLocationUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
) {

    operator fun invoke(
        chatId: String,
        userId: String,
    ) : Flow<LiveLocation?> {
        return locationRepository.observeFriendLocation(
            chatId = chatId,
            friendId = userId,
        ).map { location ->
            if(location != null && location.expiresTime > System.currentTimeMillis()) {
                location
            } else null
        }
    }

}