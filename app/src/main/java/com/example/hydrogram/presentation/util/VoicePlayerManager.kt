package com.example.hydrogram.presentation.util

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.hydrogram.domain.model.Message
import com.example.hydrogram.presentation.states.ActiveVoiceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class VoicePlayerManager(
    context: Context,
) {

    val exoPlayer = ExoPlayer.Builder(context).build()

    private val _state = MutableStateFlow(ActiveVoiceState())
    val state = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressJob: Job? = null
    var onStartPlaying: (() -> Unit)? = null

    private var queue: List<MediaQueueItem> = emptyList()
    var onPlayNext: ((MediaQueueItem) -> Unit)? = null

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update {
                    it.copy(
                        isPlaying = isPlaying
                    )
                }
                if(isPlaying) {
                    startProgressUpdates()
                } else {
                    progressJob?.cancel()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if(playbackState == Player.STATE_READY) {
                    val total = exoPlayer.duration.takeIf { it > 0f } ?: 0L
                    if(total > 0L) {
                        _state.update {
                            it.copy(
                                durationMs = total
                            )
                        }
                    }
                } else if(playbackState == Player.STATE_ENDED) {
                    val currentId = _state.value.message?.messageId
                    val currentIndex = queue.indexOfFirst { it.message.messageId == currentId }
                    val nextItem = if (currentIndex != -1) queue.getOrNull(currentIndex + 1)
                    else null

                    if (nextItem != null) {
                        onPlayNext?.invoke(nextItem)
                    } else {
                        stop()
                    }
                }
            }

        })
    }

    fun togglePlay(
        message: Message,
        senderName: String,
        penpalId: String,
        initialSpeed: Float? = null,
    ) {
        val speedToUse = initialSpeed ?: _state.value.speed
        onStartPlaying?.invoke()

        val currentMsg = _state.value.message
        val url = when(message) {
            is Message.Voice -> message.audioUrl
            is Message.CircleVideo -> message.videoUrl
            else -> return
        } ?: return

        if(currentMsg?.messageId == message.messageId) {
            if(exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
        } else {

            val initialDurationMs = when (message) {
                is Message.Voice -> message.durationSeconds?.times(1000L) ?: 0L
                is Message.CircleVideo -> message.durationSeconds?.times(1000L) ?: 0L
                else -> 0L
            }

            _state.value = ActiveVoiceState(
                message = message,
                senderName = senderName,
                penpalId = penpalId,
                isPlaying = true,
                currentPositionMs = 0L,
                durationMs = initialDurationMs,
                speed = speedToUse
            )
            exoPlayer.setMediaItem(MediaItem.fromUri(url))
            exoPlayer.setPlaybackSpeed(speedToUse)
            exoPlayer.prepare()
            exoPlayer.play()
        }
    }

    fun togglePlayPause() {
        if(exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
    }

    fun toggleSpeed() {
        val nextSpeed = when (_state.value.speed) {
            1f -> 1.5f
            1.5f -> 2f
            else -> 1f
        }
        exoPlayer.setPlaybackSpeed(nextSpeed)
        _state.update { it.copy(speed = nextSpeed) }
    }

    fun seekTo(progress: Float) {
        val duration = _state.value.durationMs
        if (duration > 0L) {
            val targetMs = (duration * progress.coerceIn(0f, 1f)).toLong()
            exoPlayer.seekTo(targetMs)
            _state.update { it.copy(currentPositionMs = targetMs) }
        }
    }

    fun stop() {
        exoPlayer.stop()
        _state.value = ActiveVoiceState()
    }

    fun pauseIfPlaying() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        }
    }

    fun release() {
        progressJob?.cancel()
        scope.cancel()
        exoPlayer.release()
    }

    fun setQueue(items: List<MediaQueueItem>) { queue = items }

    fun getQueue(): List<MediaQueueItem> = queue

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && exoPlayer.isPlaying) {
                val total = exoPlayer.duration.takeIf { it > 0L } ?: _state.value.durationMs
                val current = exoPlayer.currentPosition.coerceAtLeast(0L)
                _state.update {
                    it.copy(
                        currentPositionMs = current,
                        durationMs = total
                    )
                }
                delay(50L)
            }
        }
    }
}