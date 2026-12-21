package com.example.hydrogram.presentation.viewModel

import android.content.Context
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hydrogram.domain.model.ReplyData
import com.example.hydrogram.domain.usecase.ChangeMessageStatusUseCase
import com.example.hydrogram.domain.usecase.ChangeMessageUseCase
import com.example.hydrogram.domain.usecase.DeleteMessageUseCase
import com.example.hydrogram.domain.usecase.DeletePhotoFromCollageUseCase
import com.example.hydrogram.domain.usecase.GetChatHistoryUseCase
import com.example.hydrogram.domain.usecase.GetCurrentUserIdUseCase
import com.example.hydrogram.domain.usecase.SaveImageUseCase
import com.example.hydrogram.domain.usecase.SendMessageUseCase
import com.example.hydrogram.domain.usecase.ToggleReactionUseCase
import com.example.hydrogram.presentation.states.ChatUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject


@HiltViewModel
class ChatViewModel @Inject constructor(
    private val sendMessageUseCase: SendMessageUseCase,
    private val getChatHistoryUseCase: GetChatHistoryUseCase,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val changeMessageStatusUseCase: ChangeMessageStatusUseCase,
    private val toggleReactionUseCase: ToggleReactionUseCase,
    private val deleteMessageUseCase: DeleteMessageUseCase,
    private val deletePhotoFromCollage: DeletePhotoFromCollageUseCase,
    private val changeMessageUseCase: ChangeMessageUseCase,
    private val saveImageUseCase: SaveImageUseCase,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ChatUiState>(ChatUiState.Loading)
    val uiState = _uiState.asStateFlow()

    private val _loadStatus = Channel<String>()
    val loadStatus = _loadStatus.receiveAsFlow()

    private val _isSending = mutableStateOf(false)
    val isSending = _isSending

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private val _isSuccess = MutableStateFlow(false)
    val isSuccess = _isSuccess.asStateFlow()


    private val _currentId = MutableStateFlow("")
    val currentId = _currentId.asStateFlow()

    private val updatingMessageIds = mutableSetOf<String>()

    private var mediaRecorder: MediaRecorder? = null
    private var currentRecordingFile: File? = null
    private var recordingTime = 0L

    private var isRecordingAmplitudes = false
    val voiceMessageAmplitudes = mutableListOf<Float>()


    fun sendText(
        senderId: String,
        chatId: String,
        text: String,
        replyData: ReplyData? = null,
        targetUserId: String,
        senderName: String,
        senderAvatar: String,
    ) {
        if (text.isBlank()) {
            _errorMessage.value = "Пустое сообщение"
            return
        }
        if (_isSending.value) {
            return
        }

        Log.d("ChatVM", "sent text message called")
        viewModelScope.launch {
            _isSending.value = true
            val result = sendMessageUseCase(
                senderId = senderId,
                chatId = chatId,
                content = text,
                messageType = "text",
                replyData = replyData,
                targetUserId = targetUserId,
                senderName = senderName,
                senderAvatar = senderAvatar,
            )
            _isSending.value = false
            Log.d("ChatVM", "sent text message result: $result")
            result
                .onSuccess { _isSuccess.value = true }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Ошибка отправки" }
        }
    }

    fun sendSticker(
        senderId: String,
        chatId: String,
        stickerPath: String,
        replyData: ReplyData? = null,
        targetUserId: String,
        senderName: String,
        senderAvatar: String,
    ) {
        if (stickerPath.isBlank()) {
            _errorMessage.value = "Пустой Стикер"
            return
        }
        if (_isSending.value) {
            return
        }
        Log.d("ChatVM", "relay data : $replyData")
        Log.d("ChatVM", "sent sticker message called")
        viewModelScope.launch {
            _isSending.value = true
            val result = sendMessageUseCase(
                senderId = senderId,
                chatId = chatId,
                content = stickerPath,
                messageType = "sticker",
                replyData = replyData,
                targetUserId = targetUserId,
                senderName = senderName,
                senderAvatar = senderAvatar,
            )
            _isSending.value = false
            Log.d("ChatVM", "sent sticker message result: $result")
            result
                .onSuccess { _isSuccess.value = true }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Ошибка отправки" }
        }
    }

    fun sendImage(
        senderId: String,
        chatId: String,
        imageUri: Uri,
        replyData: ReplyData? = null,
        targetUserId: String,
        senderName: String,
        senderAvatar: String,
        caption: String = "",
    ) {
        if (_isSending.value) {
            return
        }
        Log.d("ChatVM", "sent image message called")
        viewModelScope.launch {
            _isSending.value = true
            try {
                val type = context.contentResolver.getType(imageUri) ?: "image/jpeg"

                val imageBytes =
                    context.contentResolver.openInputStream(imageUri)?.use { inputStream ->
                        inputStream.readBytes()
                    } ?: throw Exception("Не удалось прочитать файл")


                val result = sendMessageUseCase(
                    senderId = senderId,
                    chatId = chatId,
                    messageType = "image",
                    imageBytes = imageBytes,
                    type = type,
                    replyData = replyData,
                    targetUserId = targetUserId,
                    senderName = senderName,
                    senderAvatar = senderAvatar,
                    content = caption,
                )
                _isSending.value = false
                Log.d("ChatVM", "sent image message result: $result")
                result
                    .onSuccess { _isSuccess.value = true }
                    .onFailure { _errorMessage.value = it.localizedMessage ?: "Ошибка отправки" }
            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = "Не удалось обработать выбранное изображение"
            } finally {
                _isSending.value = false
            }
        }
    }

    fun sendListOfImages(
        senderId: String,
        chatId: String,
        imagesUri: List<Uri>,
        replyData: ReplyData? = null,
        targetUserId: String,
        senderName: String,
        senderAvatar: String,
        caption: String = "",
    ) {
        if (_isSending.value) {
            return
        }
        Log.d("ChatVM", "sent image message called")
        viewModelScope.launch {
            _isSending.value = true
            try {

                val imageBytes = mutableListOf<ByteArray>()
                val types = mutableListOf<String>()

                imagesUri.forEach { uri ->
                    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw Exception("Не удалось прочитать файл: $uri")
                    imageBytes.add(bytes)
                    types.add(mime)
                }


                val result = sendMessageUseCase(
                    senderId = senderId,
                    chatId = chatId,
                    messageType = "image",
                    imagesBytes = imageBytes,
                    types = types,
                    replyData = replyData,
                    targetUserId = targetUserId,
                    senderName = senderName,
                    senderAvatar = senderAvatar,
                    content = caption,
                )
                _isSending.value = false
                Log.d("ChatVM", "sent image message result: $result")
                result
                    .onSuccess { _isSuccess.value = true }
                    .onFailure { _errorMessage.value = it.localizedMessage ?: "Ошибка отправки" }
            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = "Не удалось обработать выбранное изображение"
            } finally {
                _isSending.value = false
            }
        }
    }

    fun sendCircleVideo(
        senderId: String,
        chatId: String,
        video: File,
        videoDuration: Int,
        replyData: ReplyData? = null,
        targetUserId: String,
        senderName: String,
        senderAvatar: String,
    ) {
        if (_isSending.value) {
            return
        }
        Log.d("ChatVM", "sent circle video message called")
        viewModelScope.launch {
            _isSending.value = true
            try {

                val result = sendMessageUseCase(
                    senderId = senderId,
                    chatId = chatId,
                    messageType = "circleVideo",
                    video = video,
                    videoDuration = videoDuration,
                    type = "circleVideo",
                    replyData = replyData,
                    targetUserId = targetUserId,
                    senderName = senderName,
                    senderAvatar = senderAvatar,
                )
                _isSending.value = false
                Log.d("ChatVM", "sent circle video message result: $result")
                result
                    .onSuccess { _isSuccess.value = true }
                    .onFailure { _errorMessage.value = it.localizedMessage ?: "Ошибка отправки" }
            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = "Не удалось обработать снятое видео"
            } finally {
                _isSending.value = false
            }
        }
    }

    fun startRecording() {
        if (mediaRecorder != null) {
            Log.w("Recording", "startRecording called, but mediaRecorder != null — skip")
            return
        }

        try {
            voiceMessageAmplitudes.clear()
            Log.d("Recording", "recording starts")

            val file = File(context.cacheDir, "voice_msg_${System.currentTimeMillis()}.m4a")
            currentRecordingFile = file

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(48000)
                setAudioEncodingBitRate(96000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder

            recordingTime = System.currentTimeMillis()

            isRecordingAmplitudes = true
            viewModelScope.launch(Dispatchers.Default) {
                delay(50)
                while (isRecordingAmplitudes) {
                    val currentRecorder = mediaRecorder ?: break
                    if (!isRecordingAmplitudes) break

                    val maxAmplitude = try {
                        currentRecorder.maxAmplitude
                    } catch (e: Exception) {
                        0
                    }

                    val db = if (maxAmplitude > 0) {
                        20 * kotlin.math.log10(maxAmplitude.toDouble())
                    } else {
                        0.0
                    }

                    val minDb = 0.0
                    val maxDb = 90.0

                    val normalizedFloat = (1f + (db - minDb) / (maxDb - minDb) * (50f - 1f))
                        .toFloat()
                        .coerceIn(1f, 50f)

                    voiceMessageAmplitudes.add(normalizedFloat)

                    delay(100)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            try { mediaRecorder?.release() } catch (_: Exception) {}
            mediaRecorder = null
            currentRecordingFile?.delete()
            currentRecordingFile = null
            isRecordingAmplitudes = false
        }
    }

    fun stopAndSendRecording(
        senderId: String,
        chatId: String,
        replyData: ReplyData? = null,
        targetUserId: String,
        senderName: String,
        senderAvatar: String,
    ) {
        Log.d("Recording", "stopAndSendRecording вызвана!")

        isRecordingAmplitudes = false

        val recorder = mediaRecorder
        mediaRecorder = null

        val file = currentRecordingFile
        currentRecordingFile = null

        val startTime = recordingTime

        if (recorder == null) {
            Log.d("Recording", "recorder == null, уже остановлен")
            file?.delete()
            return
        }

        viewModelScope.launch(Dispatchers.Main) {
            val endTime = System.currentTimeMillis()
            val durationSeconds = ((endTime - startTime) / 1000).toInt()

            Log.d("Recording", "duration=$durationSeconds")

            if (durationSeconds < 1) {
                Log.d("Recording", "слишком короткая запись — release без stop")
                try { recorder.release() } catch (_: Exception) {}
                file?.delete()
                return@launch
            }

            var stopSucceeded = false
            try {
                recorder.stop()
                stopSucceeded = true
            } catch (e: Exception) {
                Log.e("Recording", "stop failed", e)
            } finally {
                try { recorder.release() } catch (_: Exception) {}
            }

            if (file == null) {
                Log.d("Recording", "file == null")
                return@launch
            }

            val fileSize = file.length()
            Log.d("Recording", "stopSucceeded=$stopSucceeded, size=$fileSize")

            if (!stopSucceeded || fileSize < 1000L) {
                Log.d("Recording", "файл битый — удаляем")
                file.delete()
                return@launch
            }

            val finalAmplitudes = voiceMessageAmplitudes.toList()
            voiceMessageAmplitudes.clear()

            _isSending.value = true

            val result = try {
                sendMessageUseCase(
                    senderId = senderId,
                    chatId = chatId,
                    messageType = "voice",
                    audio = file,
                    voiceDuration = durationSeconds,
                    replyData = replyData,
                    targetUserId = targetUserId,
                    senderName = senderName,
                    senderAvatar = senderAvatar,
                    recordingAmplitudes = finalAmplitudes,
                )
            } catch (e: Exception) {
                Log.e("Recording", "sendMessageUseCase threw", e)
                file.delete()
                _isSending.value = false
                _errorMessage.value = "Ошибка отправки голосового"
                return@launch
            }

            _isSending.value = false
            result
                .onSuccess { _isSuccess.value = true }
                .onFailure {
                    _errorMessage.value = it.localizedMessage ?: "Ошибка отправки"
                }
        }
    }

    fun cancelRecording() {
        Log.d("Recording", "cancelRecording вызвана!")

        isRecordingAmplitudes = false

        val recorder = mediaRecorder
        mediaRecorder = null

        val file = currentRecordingFile
        currentRecordingFile = null

        if (recorder == null) {
            file?.delete()
            voiceMessageAmplitudes.clear()
            return
        }

        viewModelScope.launch(Dispatchers.Main) {
            try { recorder.release() } catch (_: Exception) {}
            file?.delete()
            voiceMessageAmplitudes.clear()
        }
    }

    override fun onCleared() {
        super.onCleared()
        isRecordingAmplitudes = false
        voiceMessageAmplitudes.clear()
        mediaRecorder?.release()
        mediaRecorder = null
    }

    fun deleteMessage(
        chatId: String,
        messageId: String,
    ) {
        if (_isSending.value) {
            return
        }
        viewModelScope.launch {
            viewModelScope.launch {
                _isSending.value = true

                val result = deleteMessageUseCase(
                    chatId = chatId,
                    messageId = messageId,
                )

                _isSending.value = false

                result
                    .onSuccess { _isSuccess.value = true }
                    .onFailure { _errorMessage.value = it.localizedMessage ?: "Ошибка удаления" }
            }
        }
    }

    fun deleteImageFromCollage(
        chatId: String,
        messageId: String,
        photoUrl: String,
    ) {
        if (_isSending.value) {
            return
        }
        viewModelScope.launch {
            viewModelScope.launch {
                _isSending.value = true

                val result = deletePhotoFromCollage(
                    chatId = chatId,
                    messageId = messageId,
                    photoUrl = photoUrl,
                )

                _isSending.value = false

                result
                    .onSuccess { _isSuccess.value = true }
                    .onFailure { _errorMessage.value = it.localizedMessage ?: "Ошибка удаления" }
            }
        }
    }

    fun changeMessage(
        chatId: String,
        messageId: String,
        currentMessageType: String,
        typeOfChange: String,
        change: String,
    ) {
        if (_isSending.value) {
            return
        }
        viewModelScope.launch {
            _isSending.value = true

            val result = changeMessageUseCase(
                chatId = chatId,
                messageId = messageId,
                currentMessageType = currentMessageType,
                typeOfChange = typeOfChange,
                change = change,
            )

            _isSending.value = false

            result
                .onSuccess { _isSuccess.value = true }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Ошибка удаления" }
        }
    }

    fun toggleReaction(
        reaction: String?,
        chatId: String,
        messageId: String,
    ) {

        if (chatId.isEmpty() || messageId.isEmpty()) {
            return
        }

        if (_isSending.value) {
            return
        }

        viewModelScope.launch {
            _isSending.value = true

            Log.d("ChatVM", "chatId: $chatId, messageId: $messageId")

            val result = toggleReactionUseCase(
                reaction = reaction,
                chatId = chatId,
                messageId = messageId,
            )

            _isSending.value = false

            Log.d("ChatVM", "toggle reaction result: $result")

            result
                .onSuccess { _isSuccess.value = true }
                .onFailure {
                    _errorMessage.value = it.localizedMessage ?: "Ошибка изменения реакции"
                }

        }
    }

    fun changeMessageStatus(
        chatId: String,
        messageId: String,
        status: String,
    ) {
        if (updatingMessageIds.contains(messageId)) {
            return
        }
        if (chatId.isBlank() || messageId.isBlank()) {
            _errorMessage.value = "Такого сообщения нет"
            return
        }
        updatingMessageIds.add(messageId)
        viewModelScope.launch {
            _isSending.value = true
            val result = changeMessageStatusUseCase(
                chatId = chatId,
                messageId = messageId,
                status = status,
            )
            _isSending.value = false
            result
                .onSuccess { _isSuccess.value = true }
                .onFailure {
                    _errorMessage.value = it.localizedMessage ?: ("Ошибка изменения" +
                            " статуса сообщения")
                    updatingMessageIds.remove(messageId)
                }
        }
    }

    fun saveImage(
        imageUrl: String
    ) {
        viewModelScope.launch {
            saveImageUseCase(imageUrl = imageUrl)
                .onSuccess {
                    _loadStatus.send("Изображение сохранено в галерею.")
                }
                .onFailure {
                    _loadStatus.send("Ошибка загрузки изображения.")
                }
        }
    }


    fun resetSendStatus() {
        _isSuccess.value = false
    }

    fun getCurrentUserId() {
        viewModelScope.launch {
            val result = getCurrentUserIdUseCase()
            if (!result.isNullOrEmpty()) {
                _currentId.value = result
            } else return@launch
        }
    }

    fun observeChatHistory(
        chatId: String,
    ) {
        if (chatId.isBlank()) {
            _uiState.value = ChatUiState.Error("Чат не найден")
            return
        }
        viewModelScope.launch {
            getChatHistoryUseCase(
                chatId = chatId
            ).catch { exception ->
                _uiState.value = ChatUiState.Error(
                    exception.localizedMessage ?: "Не удалось загрузить сообщения"
                )
            }
                .collect { messages ->
                    _uiState.value = ChatUiState.Success(messages)
                }
        }
    }

}