package com.example.hydrogram.presentation.util

import android.content.Context
import android.util.Log
import android.view.TextureView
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

class VideoPlayerManager(
    context: Context,
    private val voicePlayerManager: VoicePlayerManager,
) {

    val exoPlayer = ExoPlayer.Builder(context).build()

    private var currentTextureView: TextureView? = null

    private val _state = MutableStateFlow(ActiveVoiceState())
    val state = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressJob: Job? = null

    private val _isCurrentVideoVisibleInChat = MutableStateFlow(false)
    val isCurrentVideoVisibleInChat = _isCurrentVideoVisibleInChat.asStateFlow()

    private var queue: List<MediaQueueItem> = emptyList()
    var onPlayNext: ((MediaQueueItem) -> Unit)? = null

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    startProgressUpdates()
                } else {
                    progressJob?.cancel()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val total = exoPlayer.duration.takeIf { it > 0L } ?: 0L
                    if (total > 0L) {
                        _state.update { it.copy(durationMs = total) }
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

    fun playCircleVideo(
        message: Message.CircleVideo,
        senderName: String = "",
        penpalId: String = "",
        initialSpeed: Float? = null,
    ) {

        val speedToUse = initialSpeed ?: _state.value.speed
        voicePlayerManager.stop()

        if (_state.value.message?.messageId == message.messageId) {
            _isCurrentVideoVisibleInChat.value = true
            if (!exoPlayer.isPlaying) {
                exoPlayer.play()
            }
            return
        }

        val url = message.videoUrl ?: return

        _isCurrentVideoVisibleInChat.value = true

        val initialDurationMs = (message.durationSeconds ?: 0) * 1000L

        _state.value = ActiveVoiceState(
            message = message,
            senderName = senderName,
            penpalId = penpalId,
            isPlaying = true,
            currentPositionMs = 0L,
            speed = speedToUse,
            durationMs = initialDurationMs
        )

        exoPlayer.setMediaItem(
            MediaItem.Builder()
                .setUri(url)
                .setMediaId(message.messageId)
                .build()
        )

        exoPlayer.setPlaybackSpeed(speedToUse)
        exoPlayer.repeatMode = Player.REPEAT_MODE_OFF
        exoPlayer.volume = 1f
        exoPlayer.prepare()
        exoPlayer.seekTo(0)
        exoPlayer.play()
    }


    fun stop() {
        progressJob?.cancel()
        try {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            exoPlayer.clearVideoSurface()
            exoPlayer.volume = 0f
        } catch (_: Exception) {
        }
        _state.value = ActiveVoiceState()
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else if (_state.value.message != null) {
            exoPlayer.play()
        }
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

    fun setCurrentVideoVisibleInChat(
        isVisible: Boolean,
    ) {
        _isCurrentVideoVisibleInChat.value = isVisible
    }

    fun attachSurface(textureView: TextureView) {
        try {
            currentTextureView = textureView
            exoPlayer.setVideoTextureView(textureView)
        } catch (e: Exception) {
            Log.e("VideoPlayerManager", "attachSurface failed", e)
        }
    }

    fun detachSurface(textureView: TextureView) {
        try {
            // Отвязываем ТОЛЬКО если поверх неё уже не привязался другой TextureView!
            if (currentTextureView == textureView) {
                exoPlayer.clearVideoTextureView(textureView)
                currentTextureView = null
            }
        } catch (e: Exception) {
            Log.e("VideoPlayerManager", "detachSurface failed", e)
        }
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