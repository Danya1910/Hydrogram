package com.example.hydrogram.presentation.viewModel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hydrogram.domain.model.LiveLocation
import com.example.hydrogram.domain.usecase.GetDeviceLocationUseCase
import com.example.hydrogram.domain.usecase.ObserveFriendLocationUseCase
import com.example.hydrogram.domain.usecase.SendMessageUseCase
import com.example.hydrogram.domain.usecase.StreamMyLocationUseCase
import com.example.hydrogram.presentation.states.LocationUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class LiveLocationViewModel @Inject constructor(
    private val observeLocationUseCase: ObserveFriendLocationUseCase,
    private val streamMyLocationUseCase: StreamMyLocationUseCase,
    private val getDeviceLocationUseCase: GetDeviceLocationUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LocationUiState())
    val uiState = _uiState.asStateFlow()
    
    private val _myLocating = MutableStateFlow<LiveLocation?>(null)
    val myLocation = _myLocating.asStateFlow()

    private var sharingJob: Job? = null
    private var sharingMyLocationJob: Job? = null
    private var observingJob: Job? = null
    private var observingMyLocationJob: Job? = null

    init {
        observeMyLocating()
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
                _uiState.update {
                    it.copy(
                        myLocation = myLoc,
                        friendLocation = friendLoc,
                        isSharingMyLocation = myLoc != null || sharingJob?.isActive == true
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
        durationMinutes: Int = 15,
    ) {
        if (sharingJob?.isActive == true) return
        sharingJob = viewModelScope.launch {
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
                    shareId = "${System.currentTimeMillis()}",
                    durationMinutes = durationMinutes,
                    startedAt = System.currentTimeMillis(),
                    isActive = true
                )
                streamMyLocationUseCase(chatId, userId, durationMinutes)
            } finally {
                _uiState.update { it.copy(isSharingMyLocation = false) }
            }
        }
    }

    fun stopSharing() {
        sharingJob?.cancel()
    }

}