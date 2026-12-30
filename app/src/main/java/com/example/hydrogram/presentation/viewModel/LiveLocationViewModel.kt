package com.example.hydrogram.presentation.viewModel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hydrogram.domain.model.LiveLocation
import com.example.hydrogram.domain.repository.ChatRepository
import com.example.hydrogram.domain.repository.LocationRepository
import com.example.hydrogram.domain.usecase.GetDeviceLocationUseCase
import com.example.hydrogram.domain.usecase.ObserveFriendLocationUseCase
import com.example.hydrogram.domain.usecase.SendMessageUseCase
import com.example.hydrogram.domain.usecase.StreamMyLocationUseCase
import com.example.hydrogram.presentation.states.LocationUiState
import com.example.hydrogram.presentation.util.ActiveLocationSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject


@HiltViewModel
class LiveLocationViewModel @Inject constructor(
    private val observeLocationUseCase: ObserveFriendLocationUseCase,
    private val streamMyLocationUseCase: StreamMyLocationUseCase,
    private val getDeviceLocationUseCase: GetDeviceLocationUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val locationRepository: LocationRepository,
    private val chatRepository: ChatRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LocationUiState())
    val uiState = _uiState.asStateFlow()

    private val _activeSession = MutableStateFlow<ActiveLocationSession?>(null)
    val activeSession = _activeSession.asStateFlow()

    private val _myLocating = MutableStateFlow<LiveLocation?>(null)
    val myLocation = _myLocating.asStateFlow()

    private var sharingJob: Job? = null
    private var sharingMyLocationJob: Job? = null
    private var observingJob: Job? = null
    private var observingMyLocationJob: Job? = null

    init {
        viewModelScope.launch {
            val savedSession = locationRepository.getActiveSession()
            if (savedSession != null) {
                _activeSession.value = savedSession
                observeChatLocations(
                    savedSession.chatId,
                    savedSession.mineId,
                    savedSession.friendId
                )

                if (savedSession.expiresAt > System.currentTimeMillis()) {
                    launchLocationStream(savedSession)
                }
            }
        }
    }

    fun syncSessionFromChat(
        chatId: String,
        mineId: String,
        friendId: String,
        mineAvatar: String,
        friendAvatar: String,
        mineName: String
    ) {
        val currentUiState = _uiState.value
        val hasActiveLocation = currentUiState.myLocation != null ||
                currentUiState.friendLocation != null ||
                currentUiState.isSharingMyLocation

        if (hasActiveLocation) {
            _activeSession.value = ActiveLocationSession(
                chatId = chatId,
                mineId = mineId,
                friendId = friendId,
                mineAvatar = mineAvatar,
                friendAvatar = friendAvatar,
                mineName = mineName
            )
        } else if (_activeSession.value?.chatId == chatId) {
            _activeSession.value = null
        }
    }

    fun observeChatLocations(chatId: String, myUserId: String, friendId: String) {
        observingJob?.cancel()
        observingJob = viewModelScope.launch {
            combine(
                observeLocationUseCase(chatId, myUserId),
                observeLocationUseCase(chatId, friendId)
            ) { myLoc, friendLoc ->
                myLoc to friendLoc
            }.collect { (myLoc, friendLoc) ->
                val validMyLoc = myLoc?.takeIf { it.expiresTime > System.currentTimeMillis() }
                val isCurrentlySharing = validMyLoc != null || sharingJob?.isActive == true

                _uiState.update {
                    it.copy(
                        myLocation = validMyLoc,
                        friendLocation = friendLoc,
                        isSharingMyLocation = isCurrentlySharing
                    )
                }
            }
        }
    }

    fun observeMyLocating() {
        observingMyLocationJob?.cancel()
        observingMyLocationJob = viewModelScope.launch {
            getDeviceLocationUseCase()
                .catch { e ->
                    Log.d("Location", "Error getting location: ${e.message}")
                }
                .collect { location ->
                    _myLocating.value = location
                }
        }
    }

    fun startSharing(
        chatId: String,
        userId: String,
        myName: String,
        myAvatar: String,
        friendId: String,
        friendAvatar: String,
        durationMinutes: Int = 15,
    ) {

        val previousSession = _activeSession.value
        sharingJob?.cancel()

        val now = System.currentTimeMillis()
        val expiresAt = now + durationMinutes * 60_000L
        val shareId = now.toString()

        val newSession = ActiveLocationSession(
            chatId = chatId,
            mineId = userId,
            friendId = friendId,
            mineAvatar = myAvatar,
            friendAvatar = friendAvatar,
            mineName = myName,
            expiresAt = expiresAt,
            shareId = shareId,
        )
        _activeSession.value = newSession

        sharingJob = viewModelScope.launch {
            val savedSession = previousSession ?: locationRepository.getActiveSession()
            if (savedSession != null && savedSession.chatId != chatId) {
                chatRepository.deactivateLiveLocationMessages(
                    savedSession.chatId,
                    savedSession.mineId
                )
                locationRepository.stopSharingLocation(savedSession.chatId, savedSession.mineId)
            }

            chatRepository.deactivateLiveLocationMessages(chatId, userId)

            locationRepository.saveActiveSession(newSession)
            observeChatLocations(chatId, userId, friendId)
            _uiState.update { it.copy(isSharingMyLocation = true) }

            try {
                sendMessageUseCase(
                    senderId = userId,
                    chatId = chatId,
                    content = "Трансляция геопозиции",
                    messageType = "liveLocation",
                    targetUserId = friendId,
                    senderName = myName,
                    senderAvatar = myAvatar,
                    shareId = shareId,
                    durationMinutes = durationMinutes,
                    startedAt = now,
                    isActive = true,
                )
                streamMyLocationUseCase(
                    chatId = chatId,
                    userId = userId,
                    expiresAt = expiresAt,
                    myName = myName,
                    shareId = shareId,
                )
            } finally {
                _uiState.update { it.copy(isSharingMyLocation = false) }
                if (System.currentTimeMillis() >= newSession.expiresAt) {
                    _activeSession.value = null
                    withContext(NonCancellable) {
                        chatRepository.deactivateLiveLocationMessages(chatId, userId)
                        locationRepository.clearActiveSession()
                    }
                }
            }
        }
    }

    private fun launchLocationStream(session: ActiveLocationSession) {
        sharingJob?.cancel()
        sharingJob = viewModelScope.launch {
            _uiState.update { it.copy(isSharingMyLocation = true) }
            try {
                streamMyLocationUseCase(
                    chatId = session.chatId,
                    userId = session.mineId,
                    expiresAt = session.expiresAt,
                    myName = session.mineName,
                    shareId = session.shareId,
                )
            } finally {
                _uiState.update { it.copy(isSharingMyLocation = false) }
                if (System.currentTimeMillis() >= session.expiresAt) {
                    _activeSession.value = null
                    withContext(NonCancellable) {
                        chatRepository.deactivateLiveLocationMessages(
                            session.chatId,
                            session.mineId
                        )
                        locationRepository.clearActiveSession()
                    }
                }
            }
        }
    }

    fun stopSharing() {
        val session = _activeSession.value
        _activeSession.value = null
        sharingJob?.cancel()

        _uiState.update {
            it.copy(
                myLocation = null,
                isSharingMyLocation = false,
            )
        }

        viewModelScope.launch {
            if (session != null) {
                chatRepository.deactivateLiveLocationMessages(session.chatId, session.mineId)
                locationRepository.stopSharingLocation(session.chatId, session.mineId)
            } else {
                locationRepository.clearActiveSession()
            }
        }
    }


}