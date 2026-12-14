package com.example.hydrogram.presentation.states

import com.example.hydrogram.domain.model.Message

data class ActiveVoiceState(
    val message: Message? = null,
    val senderName: String = "",
    val penpalId: String = "",
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1f,
) {
    val progress: Float
        get() = if(durationMs > 0L) {
            (currentPositionMs.toFloat() / durationMs).coerceIn(0f,1f)
        } else 0f
}