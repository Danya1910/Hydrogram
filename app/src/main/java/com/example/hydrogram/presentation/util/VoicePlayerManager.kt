package com.example.hydrogram.presentation.util

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.example.hydrogram.domain.model.Message
import com.example.hydrogram.presentation.states.ActiveVoiceState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.exp

class VoicePlayerManager(
    context: Context,
) {

    val exoPlayer = ExoPlayer.Builder(context).build()

    private val _state = MutableStateFlow(ActiveVoiceState())
    val state = _state.asStateFlow()


    fun togglePlay(
        message: Message,
        senderName: String,
    ) {
        val currentMsg = _state.value.message
        val url = when(message) {
            is Message.Voice -> message.audioUrl
            is Message.CircleVideo -> message.videoUrl
            else -> return
        } ?: return

        if(currentMsg?.messageId == message.messageId) {
            if(exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
        } else {
            _state.value = ActiveVoiceState(
                message = message,
                senderName = senderName,
                isPlaying = true,
            )
            exoPlayer.setMediaItem(MediaItem.fromUri(url))
            exoPlayer.prepare()
            exoPlayer.play()
        }
    }

    fun togglePlayPause() {
        if(exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
    }

    fun stop() {
        exoPlayer.stop()
        _state.value = ActiveVoiceState()
    }

}