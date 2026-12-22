package com.example.hydrogram.presentation.states

import com.example.hydrogram.domain.model.LiveLocation

data class LocationUiState(
    val friendLocation: LiveLocation? = null,
    val isSharingMyLocation: Boolean = false
)