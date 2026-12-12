package com.example.hydrogram.presentation.viewModel

import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hydrogram.domain.usecase.DeleteChatUseCase
import com.example.hydrogram.domain.usecase.GetCurrentUserIdUseCase
import com.example.hydrogram.domain.usecase.GetInboxChatsUseCase
import com.example.hydrogram.domain.usecase.StartTrackingPresenceUseCase
import com.example.hydrogram.presentation.states.InboxUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class InboxViewModel @Inject constructor(
    private val getInboxChatsUseCase: GetInboxChatsUseCase,
    private val deleteChatUseCase: DeleteChatUseCase,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val startTrackingPresenceUseCase: StartTrackingPresenceUseCase,
) : ViewModel() {

    private val _isLoading = mutableStateOf(false)
    val isSending = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private val _isSuccess = MutableStateFlow(false)
    val isSuccess = _isSuccess.asStateFlow()

    private val _uiState = MutableStateFlow<InboxUiState>(InboxUiState.Loading)
    val uiState = _uiState.asStateFlow()

    private val _currentId = MutableStateFlow("")
    val currentId = _currentId.asStateFlow()

    private var inboxJob: Job? = null

    val unreadCountText: StateFlow<String> = _uiState
        .map { state ->
            if (state is InboxUiState.Success) {
                val totalUnread = state.chats.sumOf { chat -> chat.unreadCount }

                if (totalUnread > 0) totalUnread.toString() else ""
            } else {
                ""
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ""
        )

    init{
        getCurrentUserId()
    }


    fun getCurrentUserId() {
        viewModelScope.launch {
            val result = getCurrentUserIdUseCase()
            if (!result.isNullOrEmpty()) {
                _currentId.value = result
                startTrackingPresenceUseCase(uid = result)
                observeInboxChats(userId = result)
            } else return@launch
        }
    }

    fun observeInboxChats(
        userId: String,
    ) {
        if (inboxJob != null) return

        inboxJob = viewModelScope.launch {
            Log.d("InboxViewModel", "collect started for userId=$userId")
            if (_uiState.value !is InboxUiState.Success) {
                _uiState.value = InboxUiState.Loading
            }

            getInboxChatsUseCase(userId = userId)
                .catch { exception ->
                    Log.e("InboxViewModel", "flow error", exception)
                    _uiState.value = InboxUiState.Error(
                        exception.localizedMessage ?: "Не удалось загрузить список чатов"
                    )
                }
                .collect { chats ->
                    Log.d("InboxViewModel", "collect chats size=${chats.size}")
                    _uiState.value = InboxUiState.Success(chats = chats)
                }
        }
    }

    fun deleteChat(
        chatId: String,
    ) {
        if (chatId.isEmpty()) {
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            val result = deleteChatUseCase(
                chatId = chatId
            )
            _isLoading.value = false

            result
                .onSuccess { _isSuccess.value = true }
                .onFailure { _errorMessage.value = it.localizedMessage ?: ""}
        }
    }

}