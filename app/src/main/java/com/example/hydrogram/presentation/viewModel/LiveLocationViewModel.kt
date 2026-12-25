package com.example.hydrogram.presentation.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hydrogram.domain.model.LiveLocation
import com.example.hydrogram.domain.usecase.ObserveFriendLocationUseCase
import com.example.hydrogram.domain.usecase.StreamMyLocationUseCase
import com.example.hydrogram.presentation.states.LocationUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class LiveLocationViewModel @Inject constructor(
    private val observeLocationUseCase: ObserveFriendLocationUseCase,
    private val streamMyLocationUseCase: StreamMyLocationUseCase,
    private val observeMyLocationUseCase: StreamMyLocationUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LocationUiState())
    val uiState = _uiState.asStateFlow()
    
    private val _myLocating = MutableStateFlow(LiveLocation(
        latitude = 0.0,
        longitude = 0.0,
        expiresTime = 0L
    ))
    val myLocation = _myLocating.asStateFlow()

    private var sharingJob: Job? = null
    private var sharingMyLocationJob: Job? = null
    private var observingJob: Job? = null
    private var observingMyLocationJob: Job? = null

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

    fun startSharing(
        chatId: String,
        userId: String,
        durationMinutes: Int = 15,
    ) {
        if (sharingJob?.isActive == true) return
        sharingJob = viewModelScope.launch {
            _uiState.update { it.copy(isSharingMyLocation = true) }
            try {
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