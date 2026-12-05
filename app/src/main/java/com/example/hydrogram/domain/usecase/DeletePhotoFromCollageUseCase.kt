package com.example.hydrogram.domain.usecase

import com.example.hydrogram.domain.repository.ChatRepository
import javax.inject.Inject

class DeletePhotoFromCollageUseCase @Inject constructor(
    private val chatRepository: ChatRepository,
) {

    suspend operator fun invoke(
        chatId: String,
        messageId: String,
        photoUrl: String,
    ) : Result<Unit> {
        return chatRepository.deletePhotoFromCollage(
            chatId = chatId,
            messageId = messageId,
            photoUrl = photoUrl,
        )

    }

}