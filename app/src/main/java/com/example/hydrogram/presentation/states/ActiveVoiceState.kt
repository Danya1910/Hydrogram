package com.example.hydrogram.presentation.states

import com.example.hydrogram.domain.model.Message

data class ActiveVoiceState(
    val message: Message? = null,
    val senderName: String = "",
    val isPlaying: Boolean = false,
    val progress: Float = 0f,
    val speed: Float = 1f,
)