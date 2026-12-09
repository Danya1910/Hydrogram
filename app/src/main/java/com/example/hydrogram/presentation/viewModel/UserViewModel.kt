package com.example.hydrogram.presentation.viewModel

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hydrogram.domain.model.Message
import com.example.hydrogram.domain.model.UserPresence
import com.example.hydrogram.domain.usecase.ChangeAvatarUseCase
import com.example.hydrogram.domain.usecase.GetChatHistoryUseCase
import com.example.hydrogram.domain.usecase.GetCurrentUserIdUseCase
import com.example.hydrogram.domain.usecase.GetUserByIdUseCase
import com.example.hydrogram.domain.usecase.LogoutUseCase
import com.example.hydrogram.domain.usecase.ObserveUserPresenceUseCase
import com.example.hydrogram.domain.usecase.SaveUserNameUseCase
import com.example.hydrogram.domain.usecase.SaveUserProfileUseCase
import com.example.hydrogram.presentation.states.MineState
import com.example.hydrogram.presentation.states.UserState
import com.example.hydrogram.presentation.util.SharedMediaState
import com.example.hydrogram.presentation.util.SharedPhotoItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val getUserByIdUseCase: GetUserByIdUseCase,
    private val saveUserProfileUseCase: SaveUserProfileUseCase,
    private val getCurrentUserIdUseCase: GetCurrentUserIdUseCase,
    private val saveUserNameUseCase: SaveUserNameUseCase,
    private val observeUserPresenceUseCase: ObserveUserPresenceUseCase,
    private val changeAvatarUseCase: ChangeAvatarUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val getChatHistoryUseCase: GetChatHistoryUseCase,
) : ViewModel() {

    private val auth = Firebase.auth

    val isCurrentUserIdInCache = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser != null)
        }
        auth.addAuthStateListener(listener)

        awaitClose { auth.removeAuthStateListener(listener) }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = auth.currentUser != null,
        )
    private val _targetUserId = MutableStateFlow("")
    private val _targetMineId = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val userState: StateFlow<UserState> = _targetUserId
        .flatMapLatest { uid ->
            if (uid.isBlank()) {
                flowOf(UserState.Loading)
            } else {
                getUserByIdUseCase(uid = uid)
                    .map { user -> UserState.Success(user = user) as UserState }
                    .catch { emit(UserState.Error(it.localizedMessage ?: "Ошибка")) }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = UserState.Loading
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val mineState: StateFlow<MineState> = _targetMineId
        .flatMapLatest { uid ->
            if (uid.isBlank()) {
                flowOf(MineState.Loading)
            } else {
                getUserByIdUseCase(uid = uid)
                    .map { user -> MineState.Success(user = user) as MineState }
                    .catch { emit(MineState.Error(it.localizedMessage ?: "Ошибка")) }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = MineState.Loading
        )


    @OptIn(ExperimentalCoroutinesApi::class)
    val sharedMediaState: StateFlow<SharedMediaState> = combine(
        _targetUserId,
        userState,
        mineState
    ) { targetUid, opponentState, myState ->
        Triple(targetUid, opponentState, myState)
    }.flatMapLatest { (targetUid, opponentState, myState) ->
        val myUid = auth.currentUser?.uid

        if (targetUid.isBlank() || myUid.isNullOrBlank() || targetUid == myUid) {
            flowOf(SharedMediaState())
        } else {
            val chatId = buildChatId(myUid, targetUid)

            val opponentName = (opponentState as? UserState.Success)?.user?.name ?: "Собеседник"
            val myName = (myState as? MineState.Success)?.user?.name ?: "Вы"

            getChatHistoryUseCase(chatId)
                .map { messages ->
                    val sortedMessages = messages.sortedByDescending { it.timestamp }

                    val photos = sortedMessages
                        .filterIsInstance<Message.Image>()
                        .flatMap { msg ->
                            val senderName = if (msg.senderId == myUid) myName else opponentName

                            val urls = when {
                                !msg.images.isNullOrEmpty() -> msg.images
                                !msg.image.isNullOrBlank() -> listOf(msg.image)
                                else -> emptyList()
                            }

                            urls.mapIndexed { index, url ->
                                SharedPhotoItem(
                                    id = "${msg.messageId}_$index",
                                    messageId = msg.messageId,
                                    imageUrl = url,
                                    timestamp = msg.timestamp,
                                    senderId = msg.senderId,
                                    senderName = senderName
                                )
                            }
                        }

                    SharedMediaState(
                        photos = photos,
                        voices = sortedMessages.filter { it.type == "voice" || it.type == "circleVideo" }
                    )
                }
                .catch { emit(SharedMediaState()) }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SharedMediaState()
    )





    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()


    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private val _isSaving = mutableStateOf(false)
    val isSaving = _isSaving.value

    private val _isSuccess = MutableStateFlow(false)
    val isSuccess = _isSuccess.asStateFlow()

    private val _currentId = MutableStateFlow("")
    val currentId = _currentId.asStateFlow()

    private val _saveResult = MutableStateFlow<Result<Unit>?>(null)
    val saveResult = _saveResult.asStateFlow()

    fun setTargetUserId(uid: String) {
        if (_targetUserId.value != uid) {
            _targetUserId.value = uid
        }
    }

    fun setTargetMineId(uid: String) {
        if (_targetMineId.value != uid) {
            _targetMineId.value = uid
        }
    }

    fun getCurrentUserId() {
        viewModelScope.launch {
            val result = getCurrentUserIdUseCase()
            if (!result.isNullOrEmpty()) {
                _currentId.value = result
            } else return@launch
        }
    }

    fun saveProfile(
        uid: String,
        name: String,
        avatarUrl: String,
        email: String,
        isOnline: Boolean,
        createdAt: Long,
        aboutUser: String,
        birthdayDate: String,
        userName: String,
        phone: String,
    ) {
        if (uid.isBlank()) {
            _errorMessage.value = "Пользователь не найден"
            return
        }
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            _isLoading.value = true
            _isSuccess.value = false
            val result = saveUserProfileUseCase(
                uid = uid,
                name = name,
                avatarUrl = avatarUrl,
                email = email,
                isOnline = isOnline,
                createdAt = System.currentTimeMillis(),
                birthdayDate = birthdayDate,
                aboutUser = aboutUser,
                userName = userName,
                phone = phone,
            )
            _isSaving.value = false
            _isLoading.value = false

            _saveResult.value = result

            result
                .onSuccess { _isSuccess.value = true }
                .onFailure { _errorMessage.value = "Ошибка обновления данных пользователя" }
        }
    }

    fun saveUserName(
        uid: String,
        userName: String,
    ) {
        if (uid.isBlank()) {
            _errorMessage.value = "Пользователь не найден"
            return
        }
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            _isLoading.value = true
            _isSuccess.value = false
            val result = saveUserNameUseCase(
                uid = uid,
                userName = userName,
            )
            _isSaving.value = false
            _isLoading.value = false

            result
                .onSuccess { _isSuccess.value = true }
                .onFailure { _errorMessage.value = "Ошибка обновления userName" }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val opponentPresenceState: StateFlow<UserPresence> = _targetUserId
        .flatMapLatest { uid ->
            if (uid.isBlank()) {
                kotlinx.coroutines.flow.flowOf(UserPresence(isOnline = false, lastSeen = 0L))
            } else {
                observeUserPresenceUseCase(userId = uid)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = UserPresence(isOnline = false, lastSeen = 0L)
        )

    fun changeAvatar(
        uid: String,
        imageUri: Uri,
    ) {
        if (uid.isBlank()) {
            _errorMessage.value = "Пользователь не найден"
            return
        }
        if (_isSaving.value) return
        viewModelScope.launch {

            _isSaving.value = true
            _isLoading.value = true
            _isSuccess.value = false

            try {
                val type = context.contentResolver.getType(imageUri) ?: "image/jpeg"

                val imageBytes =
                    context.contentResolver.openInputStream(imageUri)?.use { inputStream ->
                        inputStream.readBytes()
                    } ?: throw Exception("Не удалось прочитать файл")

                val result = changeAvatarUseCase(
                    imageBytes = imageBytes,
                    uid = uid,
                    type = type,
                )

                _isSaving.value = false
                _isLoading.value = false

                result
                    .onSuccess { _isSuccess.value = true }
                    .onFailure { _errorMessage.value = "Ошибка обновления аватара" }
            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = "Не удалось обработать выбранное изображение"
            } finally {
                _isSaving.value = false
                _isLoading.value = false
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            logoutUseCase()
        }
    }


    fun resetSaveResult() {
        _saveResult.value = null
    }

    private fun buildChatId(myUid: String, targetUid: String): String {
        return if (myUid < targetUid) "${myUid}_${targetUid}" else "${targetUid}_${myUid}"
    }

}