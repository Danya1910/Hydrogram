package com.example.hydrogram.domain.repository

interface ImageSaverRepository {

    suspend fun saveImageToGallery(
        imageUrl: String,
        fileName: String,
    ): Result<Unit>

}