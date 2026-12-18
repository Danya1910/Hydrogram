package com.example.hydrogram.domain.usecase

import com.example.hydrogram.domain.repository.ImageSaverRepository
import javax.inject.Inject

class SaveImageUseCase @Inject constructor(
    private val imageSaverRepository: ImageSaverRepository
) {

    suspend operator fun invoke(
        imageUrl: String,
    ): Result<Unit> {
        val fileName = "IMG_${System.currentTimeMillis()}.jpg"
        return imageSaverRepository.saveImageToGallery(
            imageUrl = imageUrl,
            fileName = fileName,
        )
    }

}