package com.example.hydrogram.presentation.util

import com.example.hydrogram.domain.model.Message

data class SharedMediaState(
    val photos: List<Message> = emptyList(),
    val voices: List<Message> = emptyList(),
)