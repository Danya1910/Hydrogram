package com.example.hydrogram.presentation.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.Log
import android.view.TextureView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.gif.AnimatedImageDecoder
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.hydrogram.R
import com.example.hydrogram.domain.model.Message
import com.example.hydrogram.domain.model.ReplyData
import com.example.hydrogram.domain.model.User
import com.example.hydrogram.presentation.navigation.Screen
import com.example.hydrogram.presentation.states.ActiveVoiceState
import com.example.hydrogram.presentation.states.ChatUiState
import com.example.hydrogram.presentation.states.LocationUiState
import com.example.hydrogram.presentation.states.MineState
import com.example.hydrogram.presentation.states.UserState
import com.example.hydrogram.presentation.util.ActiveLocationSession
import com.example.hydrogram.presentation.util.CameraHolder
import com.example.hydrogram.presentation.util.CopyTextToClipboard
import com.example.hydrogram.presentation.util.GlassBorder
import com.example.hydrogram.presentation.util.MediaQueueItem
import com.example.hydrogram.presentation.util.MessageCallbacks
import com.example.hydrogram.presentation.util.MessageData
import com.example.hydrogram.presentation.util.VideoPlayerManager
import com.example.hydrogram.presentation.util.VoicePlayerManager
import com.example.hydrogram.presentation.util.formatDeleteText
import com.example.hydrogram.presentation.util.formatHeaderDate
import com.example.hydrogram.presentation.util.generateChatId
import com.example.hydrogram.presentation.util.getStartOfDay
import com.example.hydrogram.presentation.util.glassEffect
import com.example.hydrogram.presentation.util.openAppSettings
import com.example.hydrogram.presentation.viewModel.ChatViewModel
import com.example.hydrogram.presentation.viewModel.LiveLocationViewModel
import com.example.hydrogram.presentation.viewModel.UserViewModel
import com.example.hydrogram.presentation.widgets.ChatInputField
import com.example.hydrogram.presentation.widgets.CloseTranslationButtons
import com.example.hydrogram.presentation.widgets.CurrentVoiceMessageAndLocationWidget
import com.example.hydrogram.presentation.widgets.MessageActionMenu
import com.example.hydrogram.presentation.widgets.SaveImageBanner
import com.example.hydrogram.presentation.widgets.TopChatBar
import com.example.hydrogram.presentation.widgets.VideoMessageRecorder
import com.example.hydrogram.presentation.widgets.messages.LiveLocationMessage
import com.example.hydrogram.presentation.widgets.messages.image.ImageCollage
import com.example.hydrogram.presentation.widgets.messages.image.MineImageMessage
import com.example.hydrogram.presentation.widgets.messages.image.MineReplyImageMessage
import com.example.hydrogram.presentation.widgets.messages.image.PenpalImageMessage
import com.example.hydrogram.presentation.widgets.messages.image.PenpalReplyImageMessage
import com.example.hydrogram.presentation.widgets.messages.sticker.MineStickerMessage
import com.example.hydrogram.presentation.widgets.messages.sticker.MineStickerReplyMessage
import com.example.hydrogram.presentation.widgets.messages.sticker.PenpalStickerMessage
import com.example.hydrogram.presentation.widgets.messages.sticker.PenpalStickerReplyMessage
import com.example.hydrogram.presentation.widgets.messages.text.MineReplyTextMessage
import com.example.hydrogram.presentation.widgets.messages.text.MineTextMessage
import com.example.hydrogram.presentation.widgets.messages.text.PenpalReplyTextMessage
import com.example.hydrogram.presentation.widgets.messages.text.PenpalTextMessage
import com.example.hydrogram.presentation.widgets.messages.video.CircleVideoMessage
import com.example.hydrogram.presentation.widgets.messages.voice.VoiceReplyWidget
import com.example.hydrogram.presentation.widgets.messages.voice.VoiceWidget
import com.example.hydrogram.ui.theme.Blue
import com.example.hydrogram.ui.theme.DateSeparatorGreen
import com.example.hydrogram.ui.theme.LightBlack
import com.example.hydrogram.ui.theme.LightGrayBackground
import com.example.hydrogram.ui.theme.Red
import com.example.hydrogram.ui.theme.Separator
import com.example.hydrogram.ui.theme.SfProText
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.roundToInt


@OptIn(ExperimentalHazeMaterialsApi::class)
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@RequiresApi(Build.VERSION_CODES.S)
@Composable
fun ChatScreen(
    navController: NavController,
    chatViewModel: ChatViewModel,
    userViewModel: UserViewModel,
    locationViewModel: LiveLocationViewModel,
    penpalId: String?,
    messageId: String? = "",
    voicePlayerManager: VoicePlayerManager,
    videoPlayerManager: VideoPlayerManager,
    onOpenLiveLocation: (String, String, String, String, String, String) -> Unit,
) {
    val uiState by chatViewModel.uiState.collectAsStateWithLifecycle()
    val mineId by chatViewModel.currentId.collectAsStateWithLifecycle()
    val presenceState by userViewModel.opponentPresenceState.collectAsStateWithLifecycle()

    val locationState by locationViewModel.uiState.collectAsStateWithLifecycle()

    var bannerText by remember { mutableStateOf<String?>(null) }

    val voiceState by voicePlayerManager.state.collectAsStateWithLifecycle()
    val videoState by videoPlayerManager.state.collectAsStateWithLifecycle()

    val activeMediaState = remember(voiceState, videoState) {
        when {
            voiceState.message != null -> voiceState
            videoState.message != null -> videoState
            else -> ActiveVoiceState()
        }
    }
    val isVideoActive = activeMediaState.message is Message.CircleVideo

    var currentMessageAnswer by remember { mutableStateOf<Message?>(null) }

    val coroutineScope = rememberCoroutineScope()

    var currentFullSizeImageData by remember {
        mutableStateOf<FullSizeImageData?>(null)
    }

    var contextMenuState by remember { mutableStateOf<ContextMenuState?>(null) }

    var editingMessageFromMenu by remember { mutableStateOf<Message?>(null) }

    BackHandler(enabled = contextMenuState != null) {
        contextMenuState = null
    }

    val screenBlurRadius by animateDpAsState(
        targetValue = if (contextMenuState != null) 14.dp else 0.dp,
        animationSpec = tween(durationMillis = 220),
        label = "screenBlur"
    )

    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeightPx = remember(configuration) {
        with(density) { configuration.screenHeightDp.dp.toPx() }
    }
    val screenWidthPx = remember(configuration) {
        with(density) { configuration.screenWidthDp.dp.toPx() }
    }

    var scrollToMessageId by remember { mutableStateOf(messageId?.takeIf { it.isNotEmpty() }) }

    LaunchedEffect(messageId) {
        if (!messageId.isNullOrEmpty()) {
            scrollToMessageId = messageId
        }
    }

    var chatsImages by remember {
        mutableStateOf<List<FullSizeImageData?>?>(null)
    }

    var showButtonsDuringViewingImages by remember {
        mutableStateOf(true)
    }

    var dragOffsetY by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val isGalleryOpen = currentFullSizeImageData != null

    val context = LocalContext.current
    val cameraHolder = remember { CameraHolder(context) }

    val hazeState = remember { HazeState() }

    val chatId = remember(mineId, penpalId) {
        if (mineId.isNotEmpty() && !penpalId.isNullOrEmpty()) {
            generateChatId(userId1 = mineId, userId2 = penpalId)
        } else ""
    }

    var showCloseTranslationButtons by remember { mutableStateOf(false) }

    val activeSession by locationViewModel.activeSession.collectAsStateWithLifecycle()


    LaunchedEffect(Unit) {
        chatViewModel.loadStatus.collectLatest { message ->
            bannerText = message
            delay(3000)
            bannerText = null
        }
    }

    LaunchedEffect(penpalId) {
        userViewModel.setTargetUserId(uid = penpalId ?: "")
    }

    LaunchedEffect(mineId) {
        if (mineId.isNotBlank()) {
            userViewModel.setTargetMineId(uid = mineId)
        }
    }

    DisposableEffect(Unit) {
        onDispose { cameraHolder.release() }
    }

    val mineData by userViewModel.mineState.collectAsStateWithLifecycle()
    val penpalData by userViewModel.userState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        chatViewModel.getCurrentUserId()
    }

    LaunchedEffect(chatId) {
        if (chatId.isNotEmpty()) {
            chatViewModel.observeChatHistory(chatId = chatId)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (showCloseTranslationButtons)
                    showCloseTranslationButtons = false
            }
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            modifier = Modifier
                .blur(radius = screenBlurRadius),
            topBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hazeChild(
                            state = hazeState,
                            style = HazeDefaults.style(
                                backgroundColor = Color.White.copy(alpha = 0.01f),
                                blurRadius = 2.dp
                            )
                        )
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.7f),
                                    Color.White.copy(alpha = 0.3f),
                                    Color.White.copy(alpha = 0.0f)
                                )
                            )
                        )
                        .padding(bottom = 5.dp)
                ) {
                    when (val state = penpalData) {
                        is UserState.Loading -> {
                            TopChatBar(
                                user = User(name = "Loading"),
                                onUserClick = {},
                                onBackClick = { navController.popBackStack() },
                                presenceState = presenceState,
                                isFavorites = penpalId == mineId,
                                hazeState = hazeState,
                            )
                        }

                        is UserState.Error -> {
                            TopChatBar(
                                user = User(name = "Error"),
                                onUserClick = {},
                                onBackClick = { navController.popBackStack() },
                                presenceState = presenceState,
                                isFavorites = penpalId == mineId,
                                hazeState = hazeState,
                            )
                        }

                        is UserState.Success -> {
                            val user = state.user
                            TopChatBar(
                                user = user ?: User(),
                                onBackClick = { navController.popBackStack() },
                                onUserClick = {
                                    if (penpalId != mineId) {
                                        navController.navigate(
                                            Screen.UserProfile.createRoute(id = penpalId ?: "")
                                        )
                                    }
                                },
                                presenceState = presenceState,
                                isFavorites = penpalId == mineId,
                                hazeState = hazeState,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                }
            },
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .haze(hazeState)
            ) {
                Image(
                    painter = painterResource(R.drawable.light_bg),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            Column(modifier = Modifier.fillMaxSize()) {
                when (val state = uiState) {
                    is ChatUiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Blue)
                        }
                    }

                    is ChatUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = state.message, color = Color.Red)
                        }
                    }

                    is ChatUiState.Success -> {
                        val messages = state.messages
                        val mineUser = (mineData as? MineState.Success)?.user
                        val penpalUser = (penpalData as? UserState.Success)?.user

                        if (penpalUser != null) {
                            Content(
                                messages = messages,
                                chatViewModel = chatViewModel,
                                cameraHolder = cameraHolder,
                                bottomPadding = paddingValues.calculateBottomPadding(),
                                mineId = mineId,
                                chatId = chatId,
                                penpalName = penpalUser.name,
                                mineName = mineUser?.name ?: "",
                                mineData = mineUser,
                                penpalData = penpalUser,
                                hazeState = hazeState,
                                setCurrentFullSizeImage = { url, senderName,
                                                            messageTimestamp, messageId,
                                                            isCollage, imagesCount,
                                                            message ->
                                    currentFullSizeImageData = FullSizeImageData(
                                        imageUrl = url,
                                        senderName = senderName,
                                        messageTimestamp = messageTimestamp,
                                        messageId = messageId,
                                        isCollage = isCollage == true,
                                        imagesInCollageCount = imagesCount ?: 0,
                                        message = message,
                                    )
                                },
                                getAllImages = {
                                    chatsImages = it
                                },
                                scrollToMessageId = scrollToMessageId,
                                onScrollToMessageConsumed = { scrollToMessageId = null },
                                currentMessageAnswer = currentMessageAnswer,
                                currentMessageAnswerChange = {
                                    currentMessageAnswer = it
                                },
                                voicePlayerManager = voicePlayerManager,
                                videoPlayerManager = videoPlayerManager,
                                navController = navController,
                                activeContextMenuMessageId = contextMenuState?.message?.messageId,
                                onOpenContextMenu = { state -> contextMenuState = state },
                                externalEditingMessage = editingMessageFromMenu,
                                onExternalEditingConsumed = { editingMessageFromMenu = null },
                                onOpenLiveLocation = {
                                    onOpenLiveLocation(
                                        chatId,
                                        mineId,
                                        penpalId ?: "",
                                        (mineData as MineState.Success).user?.avatarUrl ?: "",
                                        (penpalData as UserState.Success).user?.avatarUrl ?: "",
                                        (mineData as MineState.Success).user?.name ?: "",
                                    )
                                },
                                locationViewModel = locationViewModel,
                            )
                        }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = activeMediaState.message != null ||
                    locationState.myLocation != null ||
                    locationState.friendLocation != null ||
                    locationState.isSharingMyLocation,
            enter = slideInVertically(
                initialOffsetY = { -it },
                animationSpec = tween(300)
            ) + fadeIn(animationSpec = tween(300)),
            exit = slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = tween(250)
            ) + fadeOut(animationSpec = tween(250)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp)
                    .padding(top = 57.dp)
            ) {
                CurrentVoiceMessageAndLocationWidget(
                    voiceState = activeMediaState,
                    locationState = locationState,
                    onPlayPauseClick = {
                        if (isVideoActive) videoPlayerManager.togglePlayPause()
                        else voicePlayerManager.togglePlayPause()
                    },
                    onSpeedClick = {
                        if (isVideoActive) videoPlayerManager.toggleSpeed()
                        else voicePlayerManager.toggleSpeed()
                    },
                    onCloseClick = {
                        if (isVideoActive) videoPlayerManager.stop()
                        else voicePlayerManager.stop()
                    },
                    onCloseTranslationClick = {
                        showCloseTranslationButtons = true
                    },
                    onSeekTo = { progress ->
                        if (isVideoActive) videoPlayerManager.seekTo(progress)
                        else voicePlayerManager.seekTo(progress)
                    },
                    onWidgetClick = {
                        val targetPenpalId = activeMediaState.penpalId
                        val targetMessageId = activeMediaState.message?.messageId
                        val currentChatUserId = (penpalData as? UserState.Success)?.user?.uid

                        if (targetPenpalId.isNotEmpty() && targetPenpalId == currentChatUserId) {
                            targetMessageId?.let { scrollToMessageId = it }
                        } else if (targetPenpalId.isNotEmpty() && !targetMessageId.isNullOrEmpty()) {
                            navController.navigate(
                                Screen.Chat.createRoute(
                                    id = targetPenpalId,
                                    messageId = targetMessageId
                                )
                            ) {
                                launchSingleTop = true
                            }
                        }
                    },
                    hazeState = hazeState,
                    onTranslationClick = {
                        onOpenLiveLocation(
                            chatId,
                            mineId,
                            penpalId ?: "",
                            (mineData as MineState.Success).user?.avatarUrl ?: "",
                            (penpalData as UserState.Success).user?.avatarUrl ?: "",
                            (mineData as MineState.Success).user?.name ?: "",
                        )
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = contextMenuState != null,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(150))
        ) {
            contextMenuState?.let { state ->
                val mineUser = (mineData as? MineState.Success)?.user
                val penpalUser = (penpalData as? UserState.Success)?.user

                var menuSize by remember(state.message.messageId) { mutableStateOf(IntSize.Zero) }

                val spacingPx = with(density) { 8.dp.roundToPx() }
                val topSafeMarginPx = with(density) { 56.dp.roundToPx() }
                val bottomSafeMarginPx = with(density) { 24.dp.roundToPx() }
                val sideMarginPx = with(density) { 12.dp.roundToPx() }

                val rawMenuX = if (state.isMine) {
                    (state.position.x + state.size.width) - menuSize.width
                } else {
                    state.position.x
                }
                val maxMenuX =
                    (screenWidthPx.toInt() - menuSize.width - sideMarginPx).coerceAtLeast(
                        sideMarginPx
                    )
                val menuOffsetX = rawMenuX.coerceIn(sideMarginPx, maxMenuX)

                val spaceBelow =
                    screenHeightPx.toInt() - (state.position.y + state.size.height + spacingPx) - bottomSafeMarginPx
                val spaceAbove = state.position.y - spacingPx - topSafeMarginPx

                val rawMenuY = when {
                    menuSize.height <= spaceBelow -> {
                        state.position.y + state.size.height + spacingPx
                    }

                    menuSize.height <= spaceAbove -> {
                        state.position.y - menuSize.height - spacingPx
                    }

                    else -> {
                        screenHeightPx.toInt() - menuSize.height - bottomSafeMarginPx
                    }
                }

                val maxMenuY =
                    (screenHeightPx.toInt() - menuSize.height - bottomSafeMarginPx).coerceAtLeast(
                        topSafeMarginPx
                    )
                val menuOffsetY = rawMenuY.coerceIn(topSafeMarginPx, maxMenuY)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            contextMenuState = null
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .offset { state.position }
                            .size(
                                width = with(density) { state.size.width.toDp() },
                                height = with(density) { state.size.height.toDp() }
                            )
                    ) {
                        MessageItem(
                            message = state.message,
                            isMine = state.isMine,
                            senderAvatar = if (state.message.senderId == mineId)
                                (mineData as MineState.Success).user?.avatarUrl
                                    ?: "" else (penpalData as UserState.Success).user?.avatarUrl
                                ?: "",
                            mineId = mineId,
                            mineName = mineUser?.name ?: "",
                            penpalName = penpalUser?.name ?: "",
                            mineData = mineUser,
                            penpalData = penpalUser,
                            chatId = chatId,
                            chatViewModel = chatViewModel,
                            context = context,
                            gifImageLoader = remember(context) {
                                ImageLoader.Builder(context)
                                    .components { add(AnimatedImageDecoder.Factory()) }
                                    .build()
                            },
                            voicePlayerManager = voicePlayerManager,
                            videoPlayerManager = videoPlayerManager,
                            listState = rememberLazyListState(),
                            totalBottomPaddingPx = 0,
                            globalIndex = null,
                            currentPlayingMessageId = "",
                            onSetCurrentVideo = {},
                            onAnswer = {},
                            onLongClick = { _, _, _ -> },
                            onScrollToMessage = {},
                            setCurrentFullSizeImage = { _, _, _ -> },
                            mediaQueue = emptyList(),
                            onOpenLiveLocation = {
                                onOpenLiveLocation(
                                    chatId,
                                    mineId,
                                    penpalId ?: "",
                                    (mineData as MineState.Success).user?.avatarUrl ?: "",
                                    (penpalData as UserState.Success).user?.avatarUrl ?: "",
                                    (mineData as MineState.Success).user?.name ?: "",
                                )
                            },
                            locationState = locationState,
                            activeSession = activeSession,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .onSizeChanged { measuredSize ->
                                menuSize = measuredSize
                            }
                            .offset {
                                IntOffset(x = menuOffsetX, y = menuOffsetY)
                            }
                            .alpha(if (menuSize == IntSize.Zero) 0f else 1f)
                    ) {
                        val isLiveLocation = state.message is Message.LiveLocation
                        MessageActionMenu(
                            onReactionClick = if (!isLiveLocation) {
                                { reaction ->
                                    chatViewModel.toggleReaction(
                                        reaction = reaction,
                                        chatId = chatId,
                                        messageId = state.message.messageId,
                                    )
                                    contextMenuState = null
                                }
                            } else null,
                            onCopyClick = if (state.message.type == "text") {
                                {
                                    CopyTextToClipboard(
                                        context = context,
                                        text = (state.message as Message.Text).text ?: "",
                                    )
                                    contextMenuState = null
                                }
                            } else null,
                            onAnswerClick = if (!isLiveLocation) {
                                {
                                    currentMessageAnswer = state.message
                                    contextMenuState = null
                                }
                            } else null,
                            onDeleteClick = {
                                chatViewModel.deleteMessage(
                                    chatId = chatId,
                                    messageId = state.message.messageId,
                                )
                                contextMenuState = null
                            },
                            onEditClick = if (state.message.type == "text" && state.isMine) {
                                {
                                    editingMessageFromMenu = state.message
                                    contextMenuState = null
                                }
                            } else null,
                            hazeState = hazeState,
                        )
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = showCloseTranslationButtons,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(300)
            ) + fadeIn(animationSpec = tween(300)),
            exit = slideOutVertically(
                targetOffsetY = { it }, // Уход вниз
                animationSpec = tween(250)
            ) + fadeOut(animationSpec = tween(250)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            CloseTranslationButtons(
                onStopClick = {
                    locationViewModel.stopSharing()
                    showCloseTranslationButtons = false
                },
                onCancelClick = {
                    showCloseTranslationButtons = false
                }
            )
        }
    }

    if (isGalleryOpen && chatsImages?.isNotEmpty() == true) {

        val galleryHaze = remember { HazeState() }

        val startIndex = remember(currentFullSizeImageData, chatsImages) {
            chatsImages!!.indexOfFirst {
                it?.imageUrl == currentFullSizeImageData?.imageUrl
            }.coerceAtLeast(0)
        }

        var showMore by remember { mutableStateOf(false) }

        var showDeleteSelectionWidget by remember { mutableStateOf(false) }

        BackHandler(enabled = true) {
            if (showDeleteSelectionWidget) {
                showDeleteSelectionWidget = false
            } else if (showMore) {
                showMore = false
            } else {
                currentFullSizeImageData = null
            }
        }



        val pagerState = rememberPagerState(
            initialPage = startIndex,
            pageCount = { chatsImages!!.size }
        )

        LaunchedEffect(chatsImages, pagerState.currentPage) {
            val images = chatsImages.orEmpty().filterNotNull()

            if (images.isEmpty()) {
                currentFullSizeImageData = null
                showMore = false
                showDeleteSelectionWidget = false
            } else if (pagerState.currentPage >= images.size) {
                pagerState.animateScrollToPage(images.lastIndex)
            } else {
                currentFullSizeImageData = images[pagerState.currentPage]
            }
        }

        LaunchedEffect(pagerState.currentPage) {
            showMore = false
            showDeleteSelectionWidget = false
        }

        val activeImageData = chatsImages?.getOrNull(pagerState.currentPage)

        val liveImageNumber = pagerState.currentPage + 1
        val liveTotalCount = chatsImages?.size ?: 0
        val liveImageOfImagesText = "$liveImageNumber из $liveTotalCount"


        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = {
                            isDragging = false
                            val threshold = size.height * 0.25f
                            if (abs(dragOffsetY) > threshold) {
                                currentFullSizeImageData = null
                            }
                            dragOffsetY = 0f
                        },
                        onDragCancel = {
                            isDragging = false
                            dragOffsetY = 0f
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            dragOffsetY += dragAmount
                        }

                    )
                }
                .graphicsLayer {
                    alpha = (1f - (abs(dragOffsetY) / size.height)).coerceIn(0f, 1f)
                }
        ) {
            Scaffold(
                containerColor = LightBlack,
                topBar = {
                    AnimatedVisibility(
                        visible = showButtonsDuringViewingImages,
                        enter = fadeIn(animationSpec = tween(300)) + slideInVertically(
                            initialOffsetY = { -it },
                            animationSpec = tween(300)
                        ),
                        exit = fadeOut(animationSpec = tween(300)) + slideOutVertically(
                            targetOffsetY = { -it },
                            animationSpec = tween(300)
                        ),
                    ) {
                        FullSizeImageTopBar(
                            data = activeImageData,
                            onClose = {
                                currentFullSizeImageData = null
                            },
                            text = liveImageOfImagesText,
                            onMoreClick = {
                                showMore = !showMore
                            },
                            hazeState = galleryHaze,
                        )
                    }
                },
                bottomBar = {
                    AnimatedVisibility(
                        visible = showButtonsDuringViewingImages,
                        enter = fadeIn(animationSpec = tween(300)) + slideInVertically(
                            initialOffsetY = { it },
                            animationSpec = tween(300)
                        ),
                        exit = fadeOut(animationSpec = tween(300)) + slideOutVertically(
                            targetOffsetY = { it },
                            animationSpec = tween(300)
                        ),
                    ) {
                        FullSizeImageBottomBar(
                            onDeleteClick = {
                                showDeleteSelectionWidget = !showDeleteSelectionWidget
                            },
                            onReplyClick = {
                                currentMessageAnswer = currentFullSizeImageData?.message
                            },
                            hazeState = galleryHaze,
                        )
                    }
                }
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .haze(galleryHaze)
                        .graphicsLayer {
                            translationY = dragOffsetY
                            alpha = (1f - (abs(dragOffsetY) / size.height)).coerceIn(0f, 1f)
                        }
                ) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = !isDragging,
                        beyondViewportPageCount = 1,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                showMore = false
                                showButtonsDuringViewingImages = !showButtonsDuringViewingImages
                            }
                    ) { page ->
                        val imageData = chatsImages!![page]
                        if (imageData != null) {

                            val offset =
                                ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                                    .absoluteValue
                                    .coerceIn(0f, 1f)

                            val sidePadding = (offset * 24).dp

                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = imageData.imageUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = sidePadding)
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(
                                Alignment.CenterStart
                            )
                            .fillMaxWidth(0.1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (pagerState.currentPage > 0 && !pagerState.isScrollInProgress) {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                }
                            }
                    )
                    Box(
                        modifier = Modifier
                            .align(
                                Alignment.CenterEnd
                            )
                            .fillMaxWidth(0.1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (pagerState.currentPage < pagerState.pageCount - 1 && !pagerState.isScrollInProgress) {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                }
                            }
                    )

                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
            ) {
                AnimatedVisibility(
                    visible = showMore,
                    enter = fadeIn(animationSpec = tween(200)) +
                            scaleIn(
                                initialScale = 0.85f,
                                transformOrigin = TransformOrigin(1f, 0f),
                                animationSpec = tween(200)
                            ) +
                            slideInVertically(
                                initialOffsetY = { -it / 4 },
                                animationSpec = tween(200)
                            ),
                    exit = fadeOut(animationSpec = tween(150)) +
                            scaleOut(
                                targetScale = 0.85f,
                                transformOrigin = TransformOrigin(1f, 0f),
                                animationSpec = tween(150)
                            ) +
                            slideOutVertically(
                                targetOffsetY = { -it / 4 },
                                animationSpec = tween(150)
                            ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(y = 48.dp)
                ) {
                    ImageMore(
                        onToMessageClick = {
                            Log.d("ImageMore", "Click")
                            val targetId = activeImageData?.messageId
                            if (targetId != null) {
                                scrollToMessageId = targetId
                                currentFullSizeImageData = null
                            }
                            showMore = false
                        },
                        onLoadClick = {
                            chatViewModel.saveImage(
                                imageUrl = activeImageData?.imageUrl ?: "",
                            )
                        },
                        onDeleteClick = {
                            if (currentFullSizeImageData?.isCollage == true) {
                                showDeleteSelectionWidget = true
                            } else {
                                chatViewModel.deleteMessage(
                                    chatId = chatId,
                                    messageId = currentFullSizeImageData?.messageId ?: "",
                                )
                            }
                            chatsImages?.size?.let {
                                if (it <= 1) {
                                    currentFullSizeImageData = null
                                }
                            }
                            showMore = false
                        },
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(
                        bottom = 46.dp
                    )
            ) {
                AnimatedVisibility(
                    visible = showDeleteSelectionWidget,
                    enter = fadeIn(animationSpec = tween(200)) +
                            scaleIn(
                                initialScale = 0.85f,
                                transformOrigin = TransformOrigin(1f, 1f),
                                animationSpec = tween(200)
                            ) +
                            slideInVertically(
                                initialOffsetY = { it / 4 },
                                animationSpec = tween(200)
                            ),
                    exit = fadeOut(animationSpec = tween(150)) +
                            scaleOut(
                                targetScale = 0.85f,
                                transformOrigin = TransformOrigin(1f, 1f),
                                animationSpec = tween(150)
                            ) +
                            slideOutVertically(
                                targetOffsetY = { it / 4 },
                                animationSpec = tween(150)
                            ),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(y = (-48).dp)
                ) {
                    DeleteImageSelection(
                        onDeleteAllClick = {
                            chatViewModel.deleteMessage(
                                chatId = chatId,
                                messageId = currentFullSizeImageData?.messageId ?: "",
                            )
                            showDeleteSelectionWidget = false
                            currentFullSizeImageData = null
                        },
                        onDeleteImageClick = {
                            if (currentFullSizeImageData?.isCollage == true) {
                                chatViewModel.deleteImageFromCollage(
                                    chatId = chatId,
                                    messageId = currentFullSizeImageData?.messageId ?: "",
                                    photoUrl = currentFullSizeImageData?.imageUrl ?: "",
                                )
                            }
                            chatsImages?.size?.let {
                                if (it <= 1) {
                                    currentFullSizeImageData = null
                                }
                            }
                            showDeleteSelectionWidget = false
                        },
                        imagesCount = currentFullSizeImageData?.imagesInCollageCount ?: 0,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            AnimatedVisibility(
                visible = bannerText != null,
                enter = fadeIn(
                    animationSpec = tween(durationMillis = 250)
                ) + scaleIn(
                    initialScale = 0.85f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
                exit = fadeOut(
                    animationSpec = tween(durationMillis = 200)
                ) + scaleOut(
                    targetScale = 0.85f,
                    animationSpec = tween(durationMillis = 200)
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        bottom = 35.dp
                    )
                    .navigationBarsPadding()
                    .zIndex(10f),
            ) {
                SaveImageBanner(
                    text = bannerText ?: "Изображение сохранено в галерею.",
                    hazeState = galleryHaze,
                )
            }
        }
    }
}

@Composable
private fun ImageMore(
    onToMessageClick: () -> Unit,
    onLoadClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(
                shape = RoundedCornerShape(30.dp)
            )
            .background(
                color = Color.DarkGray
            )
            .padding(vertical = 5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .height(45.dp)
                .clickable {
                    onToMessageClick()
                }
                .padding(
                    start = 28.dp,
                    end = 20.dp
                )
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_to_message),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Показать в чате",
                fontFamily = SfProText,
                fontWeight = FontWeight.Normal,
                fontSize = 17.sp,
                color = Color.White,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .height(45.dp)
                .clickable {
                    onLoadClick()
                }
                .padding(
                    start = 28.dp,
                    end = 20.dp
                )
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_download),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Сохранить фото",
                fontFamily = SfProText,
                fontWeight = FontWeight.Normal,
                fontSize = 17.sp,
                color = Color.White,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .height(45.dp)
                .clickable {
                    onDeleteClick()
                }
                .padding(
                    start = 28.dp,
                    end = 20.dp
                )
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_trashbox),
                contentDescription = null,
                tint = Red,
                modifier = Modifier
                    .size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Удалить",
                fontFamily = SfProText,
                fontWeight = FontWeight.Normal,
                fontSize = 17.sp,
                color = Red,
            )
        }
    }
}

@Composable
private fun DeleteImageSelection(
    onDeleteAllClick: () -> Unit,
    onDeleteImageClick: () -> Unit,
    imagesCount: Int,
) {

    val imagesInCollage = formatDeleteText(
        countOfImages = imagesCount
    )

    Column(
        modifier = Modifier
            .clip(
                shape = RoundedCornerShape(30.dp)
            )
            .background(
                color = LightGrayBackground
            )
            .padding(vertical = 5.dp)
    ) {
        if (imagesCount == 1) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(45.dp)
                    .clickable {
                        onDeleteAllClick()
                    }
                    .padding(
                        start = 28.dp,
                        end = 20.dp
                    )
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_trashbox),
                    contentDescription = null,
                    tint = Red,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Удалить сообщение",
                    fontFamily = SfProText,
                    fontWeight = FontWeight.Normal,
                    fontSize = 17.sp,
                    color = Red,
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(45.dp)
                    .clickable {
                        onDeleteImageClick()
                    }
                    .padding(
                        start = 28.dp,
                        end = 20.dp
                    )
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_trashbox),
                    contentDescription = null,
                    tint = Red,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Выбрать эту \nфотографию ",
                    fontFamily = SfProText,
                    fontWeight = FontWeight.Normal,
                    fontSize = 17.sp,
                    color = Red,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(45.dp)
                    .clickable {
                        onDeleteAllClick()
                    }
                    .padding(
                        start = 28.dp,
                        end = 20.dp
                    )
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_trashbox),
                    contentDescription = null,
                    tint = Red,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = imagesInCollage,
                    fontFamily = SfProText,
                    fontWeight = FontWeight.Normal,
                    fontSize = 17.sp,
                    color = Red,
                )
            }
        }

    }
}


@OptIn(ExperimentalPermissionsApi::class, ExperimentalHazeMaterialsApi::class)
@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun Content(
    messages: List<Message>,
    chatViewModel: ChatViewModel,
    locationViewModel: LiveLocationViewModel,
    cameraHolder: CameraHolder,
    bottomPadding: Dp,
    mineId: String,
    chatId: String,
    penpalName: String,
    mineName: String,
    mineData: User?,
    penpalData: User?,
    hazeState: HazeState,
    setCurrentFullSizeImage: (String?, String?, Long?, String?, Boolean?, Int?, Message?) -> Unit,
    getAllImages: (List<FullSizeImageData?>?) -> Unit,
    scrollToMessageId: String?,
    onScrollToMessageConsumed: () -> Unit,
    currentMessageAnswer: Message?,
    currentMessageAnswerChange: (Message?) -> Unit,
    voicePlayerManager: VoicePlayerManager,
    videoPlayerManager: VideoPlayerManager,
    navController: NavController,
    activeContextMenuMessageId: String?,
    onOpenContextMenu: (ContextMenuState) -> Unit,
    externalEditingMessage: Message?,
    onExternalEditingConsumed: () -> Unit,
    onOpenLiveLocation: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    val videoState by videoPlayerManager.state.collectAsStateWithLifecycle()
    val isVisibleInChat by videoPlayerManager.isCurrentVideoVisibleInChat.collectAsStateWithLifecycle()
    var savedTextureView by remember { mutableStateOf<TextureView?>(null) }
    val activeVideoId = videoState.message?.messageId

    var highlightedMessageId by remember { mutableStateOf<String?>(null) }

    val activeSession by locationViewModel.activeSession.collectAsStateWithLifecycle()

    val locationState by locationViewModel.uiState.collectAsStateWithLifecycle()

    var textState by remember { mutableStateOf("") }
    var isVideoRecording by remember { mutableStateOf(false) }
    var isCancelVideo by remember { mutableStateOf(false) }
    var isVideoButton by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var isStickerWidgetVisible by remember { mutableStateOf(false) }
    var currentEditingMessage by remember { mutableStateOf<Message?>(null) }
    var currentPlayingMessageId by remember {
        mutableStateOf(
            videoPlayerManager.state.value.message?.messageId
                ?: voicePlayerManager.state.value.message?.messageId ?: ""
        )
    }
    var circleVideoDuration by remember { mutableStateOf(0L) }
    var firstUnreadMessageId by remember { mutableStateOf<String?>(null) }
    var hasInitializedUnreadId by remember { mutableStateOf(false) }
    var allChatsImages by remember { mutableStateOf<List<FullSizeImageData?>?>(null) }

    var selectedImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }


    val isExpanded = currentMessageAnswer != null

    var audioPermissionDenied by remember { mutableStateOf(false) }

    var audioPermissionAsked by remember { mutableStateOf(false) }
    var videoPermissionAsked by remember { mutableStateOf(false) }

    var isAttachSelectionActive by remember { mutableStateOf(false) }

    val mediaQueue = remember(
        messages,
        mineId,
        mineName,
        penpalName,
        penpalData?.uid
    ) {
        messages
            .filter { it is Message.Voice || it is Message.CircleVideo }
            .map { msg ->
                val name = if (msg.senderId == mineId) "Вы" else penpalName
                MediaQueueItem(msg, name, penpalData?.uid ?: "")
            }
    }

    val audioPermissionsState = rememberMultiplePermissionsState(
        permissions = listOf(Manifest.permission.RECORD_AUDIO)
    )

    val videoPermissionsState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )
    )

    LaunchedEffect(videoState.message?.messageId) {
        currentPlayingMessageId = videoState.message?.messageId ?: ""
    }

    LaunchedEffect(audioPermissionsState.allPermissionsGranted) {
        if (!audioPermissionsState.allPermissionsGranted &&
            audioPermissionsState.permissions.any { it.status.isGranted.not() } &&
            audioPermissionAsked
        ) {
            audioPermissionDenied = true
        } else if (audioPermissionsState.allPermissionsGranted) {
            audioPermissionDenied = false
        }
    }


    val gifImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                add(AnimatedImageDecoder.Factory())
            }
            .build()
    }

    val groupedMessages = remember(messages) {
        messages.groupBy { getStartOfDay(it.timestamp) }
    }
    val messagesById = remember(messages) { messages.associateBy { it.messageId } }

    val messageIndices = remember(groupedMessages) {
        val map = HashMap<String, Int>(messagesById.size)
        var currentIndex = 0
        groupedMessages.forEach { (_, dayMessages) ->
            currentIndex++
            dayMessages.forEach { message ->
                map[message.messageId] = currentIndex
                currentIndex++
            }
        }
        map
    }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val isChatReady by remember {
        derivedStateOf {
            listState.layoutInfo.totalItemsCount > 0 && !listState.isScrollInProgress
        }
    }

    if (!hasInitializedUnreadId && messages.isNotEmpty()) {
        firstUnreadMessageId = messages
            .asSequence()
            .filter { it.senderId != mineId && it.status != "read" }
            .minByOrNull { it.timestamp }
            ?.messageId
        hasInitializedUnreadId = true
    }

    LaunchedEffect(chatId) {
        val unreadId = firstUnreadMessageId
        if (unreadId != null) {
            val target = messageIndices[unreadId]
            if (target != null) {
                val fastJump = (target - 10).coerceAtLeast(0)
                listState.scrollToItem(fastJump)
                listState.animateScrollToItem(target)
            }
        } else if (messages.isNotEmpty()) {
            val total = listState.layoutInfo.totalItemsCount
            if (total > 0) {
                val intermediate = (total - 20).coerceAtLeast(0)
                listState.scrollToItem(intermediate)
                listState.animateScrollToItem(total - 1)
            }
        }
    }

    val scrollToMessage: (String) -> Unit = remember(messageIndices) {
        { targetReplyId ->
            val index = messageIndices[targetReplyId]
            if (index != null) {
                coroutineScope.launch {
                    listState.scrollToItem(index = index, scrollOffset = -150)
                    if (highlightedMessageId == targetReplyId) {
                        highlightedMessageId = null
                        delay(16)
                    }
                    highlightedMessageId = targetReplyId
                }
            } else {
                Toast.makeText(context, "Сообщение не найдено", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(scrollToMessageId) {
        val targetId = scrollToMessageId ?: return@LaunchedEffect
        val index = messageIndices[targetId]
        if (index != null) {
            listState.scrollToItem(index = index, scrollOffset = -150)
            if (highlightedMessageId == targetId) {
                highlightedMessageId = null
                delay(16)
            }
            highlightedMessageId = targetId
        } else {
            Toast.makeText(context, "Сообщение не найдено", Toast.LENGTH_SHORT).show()
        }
        onScrollToMessageConsumed()
    }

    val visibleMessageIds by remember {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo
                .asSequence()
                .mapNotNull { it.key as? String }
                .filterNot { it.startsWith("date_") }
                .toList()
        }
    }
    val isHighlightedMessageVisible = highlightedMessageId != null
            && highlightedMessageId in visibleMessageIds

    LaunchedEffect(highlightedMessageId, isHighlightedMessageVisible) {
        if (isHighlightedMessageVisible) {
            delay(300)
            highlightedMessageId = null
        }
    }

    LaunchedEffect(visibleMessageIds, activeVideoId) {
        if (activeVideoId != null) {
            val isVisible = activeVideoId in visibleMessageIds
            videoPlayerManager.setCurrentVideoVisibleInChat(
                isVisible = isVisible
            )
        } else {
            videoPlayerManager.setCurrentVideoVisibleInChat(
                isVisible = false
            )
        }
    }

    LaunchedEffect(isVisibleInChat, savedTextureView) {
        if (isVisibleInChat && savedTextureView != null) {
            videoPlayerManager.attachSurface(savedTextureView!!)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            videoPlayerManager.setCurrentVideoVisibleInChat(
                isVisible = false
            )
        }
    }

    LaunchedEffect(isChatReady, isVideoRecording) {
        if (!isChatReady && !isVideoRecording) return@LaunchedEffect
        if (cameraHolder.isReady) return@LaunchedEffect

        val hasCamera = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCamera) return@LaunchedEffect

        if (!isVideoRecording) delay(1500)

        cameraHolder.warmUp(
            lifecycleOwner = lifecycleOwner,
            onReady = {},
            onError = { Log.e("ChatScreen", "Camera warmUp failed", it) },
        )
    }

    LaunchedEffect(messages) {
        if (messages.isNotEmpty()) {
            val imagesList = messages
                .filter { it.type == "image" }
                .flatMap { message ->
                    val image = message as Message.Image
                    val senderName = if (message.senderId == mineId) mineName else penpalName

                    val urls: List<String?> = buildList {
                        if (!image.image.isNullOrEmpty()) add(image.image)
                        image.images?.forEach { add(it) }
                    }

                    val isCollage = urls.isNotEmpty()

                    urls.map { url ->
                        FullSizeImageData(
                            imageUrl = url,
                            senderName = senderName,
                            messageTimestamp = message.timestamp,
                            messageId = message.messageId,
                            isCollage = isCollage,
                            imagesInCollageCount = if (isCollage) urls.size else 0,
                            message = message,
                        )
                    }
                }
            allChatsImages = imagesList
        }
    }

    LaunchedEffect(allChatsImages) {
        if (allChatsImages?.isNotEmpty() == true) {
            getAllImages(allChatsImages)
        }
    }

    LaunchedEffect(listState, messagesById, mineId, chatId) {
        snapshotFlow { visibleMessageIds }
            .collect { ids ->
                ids.forEach { id ->
                    val msg = messagesById[id] ?: return@forEach
                    if (msg.senderId != mineId && msg.status != "read") {
                        chatViewModel.changeMessageStatus(
                            chatId = chatId,
                            messageId = msg.messageId,
                            status = "read",
                        )
                    }
                }
            }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty() && messages.lastOrNull()?.senderId == mineId) {
            delay(50)
            val total = listState.layoutInfo.totalItemsCount
            if (total > 0) {
                listState.animateScrollToItem(total - 1)
            }
        }
    }

    LaunchedEffect(externalEditingMessage) {
        externalEditingMessage?.let { msg ->
            currentEditingMessage = msg
            textState = (msg as? Message.Text)?.text ?: ""
            currentMessageAnswerChange(null)
            onExternalEditingConsumed()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult

        if (currentEditingMessage != null) {
            val imageData = try {
                convertImageToOptimizedBase64(context, uris.first())
            } catch (e: Exception) {
                Toast.makeText(context, "Ошибка обработки изображения", Toast.LENGTH_SHORT)
                    .show()
                return@rememberLauncherForActivityResult
            }
            chatViewModel.changeMessage(
                chatId = chatId,
                messageId = currentEditingMessage?.messageId ?: "",
                currentMessageType = currentEditingMessage?.type ?: "",
                typeOfChange = "image",
                change = imageData
            )
            currentEditingMessage = null
            return@rememberLauncherForActivityResult
        }

        selectedImageUris = (selectedImageUris + uris).distinct().take(5)
    }

    val animatedBottomPadding by animateDpAsState(
        targetValue = if (isExpanded) 54.dp else 0.dp,
        animationSpec = tween(durationMillis = 300),
        label = "bottomPadding"
    )
    val bottomBarExtraPadding by animateDpAsState(
        targetValue = if (isRecording || isVideoRecording) 17.dp else 4.dp,
        animationSpec = tween(durationMillis = 200),
        label = "bottomBarPadding"
    )

    val totalBottomPaddingPx = remember(animatedBottomPadding, bottomBarExtraPadding) {
        with(density) { (47.dp + animatedBottomPadding + bottomBarExtraPadding).roundToPx() }
    }

    val isAtBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            if (info.totalItemsCount == 0) true
            else {
                val last = info.visibleItemsInfo.lastOrNull()
                last != null && last.index >= info.totalItemsCount - 2
            }
        }
    }

    val thresholdPx = with(density) { 100.dp.toPx() }
    val isScrollToBottomVisible by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull() ?: return@derivedStateOf false
            if (last.index != info.totalItemsCount - 1) return@derivedStateOf false
            val bottom = last.offset + last.size
            (bottom - info.viewportEndOffset) <= thresholdPx
        }
    }

    LaunchedEffect(isExpanded, messages.size) {
        if (isAtBottom && messages.isNotEmpty()) {
            delay(100)
            val total = listState.layoutInfo.totalItemsCount
            if (total > 0) {
                val offset = with(density) { 5.dp.roundToPx() }
                listState.animateScrollToItem(total - 1, -offset)
            }
        }
    }

    LaunchedEffect(isVideoRecording) {
        if (!isVideoRecording) circleVideoDuration = 0L
    }

    var stickerDragOffset by remember { mutableStateOf(0f) }

    val threshold = with(density) { 60.dp.toPx() }



    LaunchedEffect(
        chatId,
        mineId,
        penpalData,
        mineData,
        penpalData,
        locationState.myLocation,
        locationState.friendLocation,
        locationState.isSharingMyLocation
    ) {
        val mineUser = (mineData as? MineState.Success)?.user
        val penpalUser = (penpalData as? UserState.Success)?.user

        if (chatId.isNotEmpty() && mineId.isNotEmpty() && !penpalData?.uid.isNullOrEmpty() &&
            mineUser != null && penpalUser != null) {
            locationViewModel.syncSessionFromChat(
                chatId = chatId,
                mineId = mineId,
                friendId = penpalData.uid,
                mineAvatar = mineUser.avatarUrl ?: "",
                friendAvatar = penpalUser.avatarUrl ?: "",
                mineName = mineUser.name ?: ""
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (isAttachSelectionActive)
                    isAttachSelectionActive = false
            }
    ) {

        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(
                    hazeState
                )
        ) {
            if (messages.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    NewChatWidget(
                        onGreetingClick = {
                            chatViewModel.sendSticker(
                                senderId = mineId,
                                chatId = chatId,
                                stickerPath = R.raw.duck_greeting_sticker.toString(),
                                targetUserId = penpalData?.uid ?: "",
                                senderName = mineName,
                                senderAvatar = mineData?.avatarUrl ?: "",
                            )
                        },
                        context = context,
                        gifImageLoader = gifImageLoader,
                    )
                }
            }

            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(
                    top = 96.dp,
                    bottom = 47.dp + animatedBottomPadding + bottomBarExtraPadding,
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .clickable(
                        enabled = isStickerWidgetVisible,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (isStickerWidgetVisible) isStickerWidgetVisible = false
                    },
            ) {
                groupedMessages.forEach { (dayTimestamp, dayMessages) ->
                    item(key = "date_$dayTimestamp") {
                        DateSeparator(text = formatHeaderDate(dayTimestamp))
                    }

                    items(
                        items = dayMessages,
                        key = { it.messageId },
                        contentType = { it.type }
                    ) { message ->
                        val isSelectedForMenu = activeContextMenuMessageId == message.messageId
                        val isHighlighted =
                            isHighlightedMessageVisible && highlightedMessageId == message.messageId


                        val messageScale by animateFloatAsState(
                            targetValue = if (isHighlighted) 1.035f else 1f,
                            animationSpec = spring(
                                dampingRatio = 0.35f,
                                stiffness = 300f,
                                visibilityThreshold = 0.001f
                            ),
                            label = "messageBounceScale"
                        )

                        Column(
                            modifier = Modifier
                                .alpha(if (isSelectedForMenu) 0f else 1f)
                                .graphicsLayer(
                                    scaleX = messageScale,
                                    scaleY = messageScale,
                                )
                        ) {
                            if (message.messageId == firstUnreadMessageId) {
                                Spacer(Modifier.height(8.dp))
                                UnreadMessageSeparator()
                                Spacer(Modifier.height(8.dp))
                            }

                            MessageItem(
                                message = message,
                                isMine = message.senderId == mineId,
                                senderAvatar = if (message.senderId == mineId) mineData?.avatarUrl
                                    ?: "" else penpalData?.avatarUrl ?: "",
                                mineId = mineId,
                                mineName = mineName,
                                penpalName = penpalName,
                                mineData = mineData,
                                penpalData = penpalData,
                                chatId = chatId,
                                chatViewModel = chatViewModel,
                                context = context,
                                gifImageLoader = gifImageLoader,
                                voicePlayerManager = voicePlayerManager,
                                videoPlayerManager = videoPlayerManager,
                                listState = listState,
                                totalBottomPaddingPx = totalBottomPaddingPx,
                                globalIndex = messageIndices[message.messageId],
                                currentPlayingMessageId = currentPlayingMessageId,
                                onSetCurrentVideo = { currentPlayingMessageId = it },
                                onAnswer = { currentMessageAnswerChange(it) },
                                onLongClick = { msg, pos, size ->
                                    onOpenContextMenu(
                                        ContextMenuState(
                                            message = msg,
                                            position = pos,
                                            isMine = msg.senderId == mineId, // Передаем реальный isMine!
                                            size = size
                                        )
                                    )
                                },
                                onScrollToMessage = scrollToMessage,
                                setCurrentFullSizeImage = { url, senderName, messageTimestamp ->
                                    setCurrentFullSizeImage(
                                        url,
                                        senderName,
                                        messageTimestamp,
                                        message.messageId,
                                        (message as Message.Image).images?.isNotEmpty(),
                                        message.images?.size,
                                        message,
                                    )
                                },
                                mediaQueue = mediaQueue,
                                onOpenLiveLocation = {
                                    onOpenLiveLocation()
                                },
                                locationState = locationState,
                                activeSession = activeSession
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isVideoRecording,
            enter = fadeIn(animationSpec = tween(durationMillis = 250)),
            exit = fadeOut(animationSpec = tween(durationMillis = 250)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeChild(
                        state = hazeState,
                        style = HazeStyle(
                            backgroundColor = LightGrayBackground,
                            blurRadius = 10.dp,
                            tint = HazeTint(color = LightGrayBackground.copy(alpha = 0.65f)),
                            noiseFactor = 0.001f
                        ),
                    )
            )
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val isVideoUIOpen = isVideoRecording && !isCancelVideo
            AndroidView(
                factory = { cameraHolder.previewView },
                modifier = if (isVideoUIOpen) {
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .padding(horizontal = 16.dp)
                        .clip(CircleShape)
                } else {
                    Modifier
                        .size(1.dp)
                        .alpha(0f)
                }
            )
        }

        if (isVideoRecording && !isCancelVideo) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                val vc = cameraHolder.videoCapture
                if (cameraHolder.isReady && vc != null) {
                    VideoMessageRecorder(
                        videoCapture = vc,
                        isRecordingTriggered = isVideoRecording,
                        isCanceled = isCancelVideo,
                        onVideoRecorded = { file, duration ->
                            chatViewModel.sendCircleVideo(
                                senderId = mineId,
                                chatId = chatId,
                                video = file,
                                videoDuration = (duration / 1000).toInt(),
                                replyData = null,
                                targetUserId = penpalData?.uid ?: "",
                                senderName = mineName,
                                senderAvatar = mineData?.avatarUrl ?: "",
                            )
                        },
                        currentDuration = { duration -> circleVideoDuration = duration },
                    )
                } else {
                    CircularProgressIndicator(color = Color.White)
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if(isAttachSelectionActive) {
                        isAttachSelectionActive = false
                    }
                }
                .navigationBarsPadding()
                .imePadding()
        ) {

            AnimatedVisibility(
                visible = selectedImageUris.isNotEmpty()
            ) {
                SelectedImagesPreviewRow(
                    uris = selectedImageUris,
                    onRemoveUri = { uriToRemove ->
                        selectedImageUris = selectedImageUris.filterNot { it == uriToRemove }
                    },
                    onAddMoreClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }

            AnimatedVisibility(
                visible = !isScrollToBottomVisible,
                enter = fadeIn(tween(200)) + scaleIn(
                    initialScale = 0.5f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
                exit = fadeOut(tween(150)) + scaleOut(
                    targetScale = 0.5f,
                    animationSpec = tween(150)
                ),
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .graphicsLayer(clip = false)
            ) {
                ScrollToBottomButton(
                    onScrollToBottomClick = {
                        coroutineScope.launch {
                            val total = listState.layoutInfo.totalItemsCount
                            if (total > 0) listState.animateScrollToItem(total - 1)
                        }
                    },
                    hazeState = hazeState,
                )
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer(clip = false)
                    .hazeChild(
                        state = hazeState,
                        style = HazeDefaults.style(
                            backgroundColor = Color.White.copy(alpha = 0.01f),
                            blurRadius = 2.dp
                        )
                    )
                    .padding(top = if (isRecording) bottomBarExtraPadding else 0.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.0f),
                                Color.White.copy(alpha = 0.3f),
                                Color.White.copy(alpha = 0.7f)
                            )
                        )
                    )
            ) {
                ChatInputField(
                    inputText = textState,
                    onValueChange = { textState = it },
                    onSendClick = {
                        currentEditingMessage?.let { editing ->
                            chatViewModel.changeMessage(
                                chatId = chatId,
                                messageId = editing.messageId,
                                currentMessageType = editing.type,
                                typeOfChange = "text",
                                change = textState.trim()
                            )
                            currentEditingMessage = null
                            textState = ""
                            return@ChatInputField
                        }

                        val text = textState.trim()
                        val imagesToSend = selectedImageUris
                        val reply = currentMessageAnswer

                        if (imagesToSend.isNotEmpty()) {
                            textState = ""
                            selectedImageUris = emptyList()
                            currentMessageAnswerChange(null)

                            if (imagesToSend.size == 1) {
                                chatViewModel.sendImage(
                                    senderId = mineId,
                                    chatId = chatId,
                                    imageUri = imagesToSend.first(),
                                    caption = text, // <-- Передаем подпись!
                                    replyData = reply?.toReplyData(),
                                    targetUserId = penpalData?.uid ?: "",
                                    senderName = mineName,
                                    senderAvatar = mineData?.avatarUrl ?: "",
                                )
                            } else {
                                chatViewModel.sendListOfImages(
                                    senderId = mineId,
                                    chatId = chatId,
                                    imagesUri = imagesToSend,
                                    caption = text, // <-- Передаем подпись!
                                    replyData = reply?.toReplyData(),
                                    targetUserId = penpalData?.uid ?: "",
                                    senderName = mineName,
                                    senderAvatar = mineData?.avatarUrl ?: "",
                                )
                            }
                            return@ChatInputField
                        }

                        if (text.isNotBlank()) {
                            textState = ""
                            chatViewModel.sendText(
                                senderId = mineId,
                                chatId = chatId,
                                text = text,
                                replyData = reply?.toReplyData(),
                                targetUserId = penpalData?.uid ?: "",
                                senderName = mineName,
                                senderAvatar = mineData?.avatarUrl ?: "",
                            )
                            currentMessageAnswerChange(null)
                        }
                    },
                    onAttachClick = {
                        isAttachSelectionActive = true
                    },
                    onStickerClick = { isStickerWidgetVisible = !isStickerWidgetVisible },
                    isExpanded = isExpanded,
                    isEditing = currentEditingMessage != null,
                    replyMessage = currentMessageAnswer,
                    replyName = if (currentMessageAnswer?.senderId == mineId) mineName else penpalName,
                    onCancelClick = { currentMessageAnswerChange(null) },
                    onReplyMessageClick = scrollToMessage,
                    editingMessage = currentEditingMessage,
                    onCancelEditClick = { currentEditingMessage = null },
                    isRecording = isRecording,
                    isVideoRecording = isVideoRecording,
                    changeRecordState = { isRecording = it },
                    onRecordStart = {
                        videoPlayerManager.stop()
                        voicePlayerManager.stop()
                        chatViewModel.startRecording()
                    },
                    onRecordStop = {
                        val reply = currentMessageAnswer
                        chatViewModel.stopAndSendRecording(
                            senderId = mineId,
                            chatId = chatId,
                            replyData = reply?.toReplyData(),
                            targetUserId = penpalData?.uid ?: "",
                            senderName = mineName,
                            senderAvatar = mineData?.avatarUrl ?: "",
                        )
                        currentMessageAnswerChange(null)
                    },
                    onRecordCancel = { chatViewModel.cancelRecording() },
                    videoRecordingToggle = { isVideoNow ->
                        if (isVideoNow) {
                            videoPlayerManager.stop()
                            voicePlayerManager.stop()
                        }
                        isCancelVideo = false
                        isVideoRecording = isVideoNow
                    },
                    cancelVideo = {
                        isCancelVideo = true
                        isVideoRecording = false
                    },
                    isVideoButton = isVideoButton,
                    changeButton = { isVideoButton = !isVideoButton },
                    circleVideoDuration = circleVideoDuration,
                    canStartAudioRecording = {
                        audioPermissionsState.allPermissionsGranted
                    },
                    canStartVideoRecording = {
                        videoPermissionsState.allPermissionsGranted
                    },
                    requestAudioPermission = {
                        val perm = audioPermissionsState.permissions.firstOrNull()
                        val deniedPermanently = audioPermissionAsked &&
                                perm?.status is PermissionStatus.Denied &&
                                !(perm.status as PermissionStatus.Denied).shouldShowRationale

                        if (deniedPermanently) {
                            openAppSettings(context)
                        } else {
                            audioPermissionAsked = true
                            audioPermissionsState.launchMultiplePermissionRequest()
                        }
                    },
                    requestVideoPermission = {
                        val allDeniedPermanently = videoPermissionAsked &&
                                videoPermissionsState.permissions.any {
                                    it.status is PermissionStatus.Denied &&
                                            !(it.status as PermissionStatus.Denied).shouldShowRationale
                                }

                        if (allDeniedPermanently) {
                            openAppSettings(context)
                        } else {
                            videoPermissionAsked = true
                            videoPermissionsState.launchMultiplePermissionRequest()
                        }
                    },
                    isSendButtonActive = selectedImageUris.isNotEmpty(),
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 60.dp)
        ) {
            AnimatedVisibility(
                visible = isAttachSelectionActive,
                enter = slideInVertically(
                    animationSpec = spring(stiffness = 400f),
                    initialOffsetY = { it }
                ) + fadeIn(tween(200)),
                exit = slideOutVertically(
                    animationSpec = spring(stiffness = 400f),
                    targetOffsetY = { it }
                ) + fadeOut(tween(200)),
            ) {
                AttachSelection(
                    onGalleryClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                        isAttachSelectionActive = false
                    },
                    onGeoClick = {
                        onOpenLiveLocation()
                        isAttachSelectionActive = false
                    },
                    hazeState = hazeState
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            AnimatedVisibility(
                visible = isStickerWidgetVisible,
                enter = slideInVertically(
                    animationSpec = spring(stiffness = 400f),
                    initialOffsetY = { it }
                ) + fadeIn(tween(200)),
                exit = slideOutVertically(
                    animationSpec = spring(stiffness = 400f),
                    targetOffsetY = { it }
                ) + fadeOut(tween(200)),
            ) {
                Column(
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier
                        .fillMaxSize()
                ) {
                    StickerWidget(
                        context = context,
                        gifImageLoader = gifImageLoader,
                        onStickerClick = { stickerString ->
                            currentEditingMessage?.let { editing ->
                                chatViewModel.changeMessage(
                                    chatId = chatId,
                                    messageId = editing.messageId,
                                    currentMessageType = editing.type,
                                    typeOfChange = "sticker",
                                    change = stickerString
                                )
                                currentEditingMessage = null
                                isStickerWidgetVisible = false
                                return@StickerWidget
                            }
                            chatViewModel.sendSticker(
                                senderId = mineId,
                                chatId = chatId,
                                stickerPath = stickerString,
                                replyData = currentMessageAnswer?.toReplyData(),
                                targetUserId = penpalData?.uid ?: "",
                                senderName = mineName,
                                senderAvatar = mineData?.avatarUrl ?: "",
                            )
                            isStickerWidgetVisible = false
                            currentMessageAnswerChange(null)
                        },
                        modifier = Modifier
                            .offset { IntOffset(0, stickerDragOffset.roundToInt()) }
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        if (stickerDragOffset > threshold) {
                                            isStickerWidgetVisible = false
                                        }
                                        stickerDragOffset = 0f
                                    },
                                    onDragCancel = { stickerDragOffset = 0f },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        stickerDragOffset =
                                            (stickerDragOffset + dragAmount).coerceAtLeast(0f)
                                    }
                                )
                            }
                    )
                }
            }
        }

    }
}


@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun MessageItem(
    message: Message,
    isMine: Boolean,
    mineId: String,
    senderAvatar: String,
    mineName: String,
    penpalName: String,
    mineData: User?,
    penpalData: User?,
    chatId: String,
    chatViewModel: ChatViewModel,
    context: Context,
    gifImageLoader: ImageLoader,
    voicePlayerManager: VoicePlayerManager,
    videoPlayerManager: VideoPlayerManager,
    listState: LazyListState,
    totalBottomPaddingPx: Int,
    globalIndex: Int?,
    currentPlayingMessageId: String,
    onSetCurrentVideo: (String) -> Unit,
    onAnswer: (Message) -> Unit,
    onLongClick: (Message, IntOffset, IntSize) -> Unit,
    onScrollToMessage: (String) -> Unit,
    setCurrentFullSizeImage: (String?, String?, Long?) -> Unit,
    mediaQueue: List<MediaQueueItem>,
    onOpenLiveLocation: () -> Unit,
    locationState: LocationUiState,
    activeSession: ActiveLocationSession?,
) {
    var coordinates: LayoutCoordinates? = null
    val boxModifier = Modifier.onGloballyPositioned { coordinates = it }

    val messageData = remember(message.messageId, mineId, penpalName, mineName) {
        MessageData(
            replyName = if (message.replyData?.senderId == mineId) mineName else penpalName,
            mineId = mineId,
            mineAvatar = mineData?.avatarUrl ?: "",
            penpalAvatar = penpalData?.avatarUrl ?: "",
        )
    }

    val callbacks = remember(message.messageId, chatId) {
        MessageCallbacks(
            onReply = { onAnswer(it) },
            onDoubleClick = { hasReaction ->
                chatViewModel.toggleReaction(
                    reaction = if (hasReaction) null else "\u2764\uFE0F",
                    chatId = chatId,
                    messageId = message.messageId,
                )
            },
            onLongClick = {
                val coords = coordinates
                if (coords != null) {
                    val pos = coords.positionInRoot()
                    onLongClick(
                        message,
                        IntOffset(pos.x.toInt(), pos.y.toInt()),
                        coords.size
                    )
                }
            },
            onReactionClick = {
                val mineReaction = message.reactions?.get(mineId)
                chatViewModel.toggleReaction(
                    reaction = if (mineReaction == null) {
                        message.reactions?.get(penpalData?.uid)
                    } else null,
                    chatId = chatId,
                    messageId = message.messageId,
                )
            },
            onReplyMessageClick = { messageId -> onScrollToMessage(messageId) },
        )
    }

    Box(modifier = boxModifier) {
        when {
            isMine -> when (message.type) {
                "text" -> {
                    val text = message as Message.Text
                    if (text.replyData == null) {
                        MineTextMessage(
                            message = text,
                            messageCallbacks = callbacks,
                            messageData = messageData,
                        )
                    } else {
                        MineReplyTextMessage(
                            message = text,
                            messageCallbacks = callbacks,
                            messageData = messageData,
                        )
                    }
                }

                "liveLocation" -> {

                    val liveLocMsg = message as Message.LiveLocation
                    val activeShareId = locationState.myLocation?.shareId?.takeIf { it.isNotBlank() }
                        ?: activeSession?.shareId?.takeIf { it.isNotBlank() }

                    val isTranslatingNow = liveLocMsg.isActive &&
                            (locationState.isSharingMyLocation || locationState.myLocation != null) &&
                            (activeShareId == null || liveLocMsg.shareId == activeShareId)

                    LiveLocationMessage(
                        messageCallbacks = callbacks,
                        messageData = messageData,
                        message = message,
                        isMine = true,
                        senderAvatarUrl = senderAvatar,
                        onMapClick = {
                            onOpenLiveLocation()
                        },
                        isTranslating = isTranslatingNow
                    )
                }

                "sticker" -> {
                    val sticker = message as Message.Sticker
                    if (sticker.replyData == null) {
                        MineStickerMessage(
                            sticker = sticker,
                            context = context,
                            gifImageLoader = gifImageLoader,
                            onReply = { onAnswer(it) },
                            onDoubleClick = callbacks.onDoubleClick,
                            onLongClick = callbacks.onLongClick,
                            onReactionClick = callbacks.onReactionClick,
                            mineId = mineId,
                            mineAvatar = messageData.mineAvatar,
                            penpalAvatar = messageData.penpalAvatar,
                        )
                    } else {
                        MineStickerReplyMessage(
                            sticker = sticker,
                            context = context,
                            gifImageLoader = gifImageLoader,
                            replyName = messageData.replyName,
                            onReply = { onAnswer(it) },
                            onReplyMessageClick = { onScrollToMessage(it) },
                            onDoubleClick = callbacks.onDoubleClick,
                            onLongClick = callbacks.onLongClick,
                            onReactionClick = callbacks.onReactionClick,
                            mineId = mineId,
                            mineAvatar = messageData.mineAvatar,
                            penpalAvatar = messageData.penpalAvatar,
                        )
                    }
                }

                "voice" -> {
                    if (message.replyData == null) {
                        VoiceWidget(
                            audioPlayer = voicePlayerManager,
                            videoPlayer = videoPlayerManager,
                            message = message,
                            isMine = true,
                            messageCallbacks = callbacks,
                            messageData = messageData,
                            setCurrentVideo = onSetCurrentVideo,
                            penpalId = penpalData?.uid ?: "",
                            senderName = if (message.senderId == mineId) "Вы"
                            else penpalData?.name ?: "",
                            mediaQueue = mediaQueue,
                        )
                    } else {
                        VoiceReplyWidget(
                            audioPlayer = voicePlayerManager,
                            videoPlayer = videoPlayerManager,
                            message = message,
                            isMine = true,
                            context = context,
                            messageCallbacks = callbacks,
                            messageData = messageData,
                            penpalId = penpalData?.uid ?: "",
                            senderName = if (message.senderId == mineId) "Вы"
                            else penpalData?.name ?: "",
                            mediaQueue = mediaQueue,
                        )
                    }
                }

                "circleVideo" -> {
                    CircleVideoMessage(
                        videoPlayer = videoPlayerManager,
                        voicePlayer = voicePlayerManager,
                        isMine = true,
                        message = message,
                        globalIndex = globalIndex,
                        lazyListState = listState,
                        bottomPaddingPx = totalBottomPaddingPx,
                        setCurrentVideo = onSetCurrentVideo,
                        messageData = messageData,
                        messageCallbacks = callbacks,
                        currentVideoId = currentPlayingMessageId,
                        penpalId = penpalData?.uid ?: "",
                        senderName = if (message.senderId == mineId) "Вы"
                        else penpalData?.name ?: ""
                    )
                }

                else -> {
                    val image = message as Message.Image
                    if (image.replyData == null) {
                        if (image.image?.isEmpty() == false) {
                            MineImageMessage(
                                message = image,
                                onReply = { onAnswer(it) },
                                onDoubleClick = callbacks.onDoubleClick,
                                onLongClick = callbacks.onLongClick,
                                onReactionClick = callbacks.onReactionClick,
                                mineId = mineId,
                                mineAvatar = messageData.mineAvatar,
                                penpalAvatar = messageData.penpalAvatar,
                                senderName = mineName,
                                setCurrentFullSizeImage = { url, senderName, messageTimestamp ->
                                    setCurrentFullSizeImage(
                                        url, senderName, messageTimestamp
                                    )
                                },
                            )
                        } else {
                            ImageCollage(
                                message = image,
                                onReply = { onAnswer(it) },
                                onDoubleClick = callbacks.onDoubleClick,
                                onLongClick = callbacks.onLongClick,
                                onReactionClick = callbacks.onReactionClick,
                                mineId = mineId,
                                mineAvatar = messageData.mineAvatar,
                                penpalAvatar = messageData.penpalAvatar,
                                senderName = mineName,
                                setCurrentFullSizeImage = { url, senderName, messageTimestamp ->
                                    setCurrentFullSizeImage(
                                        url, senderName, messageTimestamp
                                    )
                                },
                                isMine = true,
                                replyName = messageData.replyName,
                                onReplyMessageClick = { onScrollToMessage(it) },
                            )
                        }
                    } else {
                        if (image.image?.isEmpty() == false) {
                            MineReplyImageMessage(
                                message = image,
                                onReply = { onAnswer(it) },
                                replyName = messageData.replyName,
                                onReplyMessageClick = { onScrollToMessage(it) },
                                onDoubleClick = callbacks.onDoubleClick,
                                onLongClick = callbacks.onLongClick,
                                onReactionClick = callbacks.onReactionClick,
                                mineId = mineId,
                                mineAvatar = messageData.mineAvatar,
                                penpalAvatar = messageData.penpalAvatar,
                                senderName = mineName,
                                setCurrentFullSizeImage = { url, senderName, messageTimestamp ->
                                    setCurrentFullSizeImage(
                                        url, senderName, messageTimestamp
                                    )
                                },
                            )
                        } else {
                            ImageCollage(
                                message = image,
                                onReply = { onAnswer(it) },
                                replyName = messageData.replyName,
                                onReplyMessageClick = { onScrollToMessage(it) },
                                onDoubleClick = callbacks.onDoubleClick,
                                onLongClick = callbacks.onLongClick,
                                onReactionClick = callbacks.onReactionClick,
                                mineId = mineId,
                                mineAvatar = messageData.mineAvatar,
                                penpalAvatar = messageData.penpalAvatar,
                                senderName = mineName,
                                setCurrentFullSizeImage = { url, senderName, messageTimestamp ->
                                    setCurrentFullSizeImage(
                                        url, senderName, messageTimestamp
                                    )
                                },
                                isMine = true,
                            )
                        }
                    }
                }
            }

            else -> when (message.type) {
                "text" -> {
                    val text = message as Message.Text
                    if (text.replyData == null) {
                        PenpalTextMessage(
                            message = text,
                            messageCallbacks = callbacks,
                            messageData = messageData,
                        )
                    } else {
                        PenpalReplyTextMessage(
                            message = text,
                            messageCallbacks = callbacks,
                            messageData = messageData,
                        )
                    }
                }

                "liveLocation" -> {

                    val liveLocMsg = message as Message.LiveLocation
                    val isTranslatingNow = liveLocMsg.isActive &&
                            locationState.friendLocation != null &&
                            liveLocMsg.shareId == locationState.friendLocation.shareId

                    LiveLocationMessage(
                        messageCallbacks = callbacks,
                        messageData = messageData,
                        message = message,
                        isMine = false,
                        senderAvatarUrl = senderAvatar,
                        onMapClick = {
                            onOpenLiveLocation()
                        },
                        isTranslating = isTranslatingNow,
                    )
                }

                "sticker" -> {
                    val sticker = message as Message.Sticker
                    if (sticker.replyData == null) {
                        PenpalStickerMessage(
                            sticker = sticker,
                            context = context,
                            gifImageLoader = gifImageLoader,
                            onReply = { onAnswer(it) },
                            onDoubleClick = callbacks.onDoubleClick,
                            onLongClick = callbacks.onLongClick,
                            onReactionClick = callbacks.onReactionClick,
                            mineId = mineId,
                            mineAvatar = messageData.mineAvatar,
                            penpalAvatar = messageData.penpalAvatar,
                        )
                    } else {
                        PenpalStickerReplyMessage(
                            sticker = sticker,
                            context = context,
                            gifImageLoader = gifImageLoader,
                            replyName = messageData.replyName,
                            onReply = { onAnswer(it) },
                            onReplyMessageClick = { onScrollToMessage(it) },
                            onDoubleClick = callbacks.onDoubleClick,
                            onLongClick = callbacks.onLongClick,
                            onReactionClick = callbacks.onReactionClick,
                            mineId = mineId,
                            mineAvatar = messageData.mineAvatar,
                            penpalAvatar = messageData.penpalAvatar,
                        )
                    }
                }

                "voice" -> {
                    if (message.replyData == null) {
                        VoiceWidget(
                            audioPlayer = voicePlayerManager,
                            videoPlayer = videoPlayerManager,
                            message = message,
                            isMine = false,
                            messageCallbacks = callbacks,
                            messageData = messageData,
                            setCurrentVideo = onSetCurrentVideo,
                            penpalId = penpalData?.uid ?: "",
                            senderName = if (message.senderId == mineId) "Вы"
                            else penpalData?.name ?: "",
                            mediaQueue = mediaQueue,
                        )
                    } else {
                        VoiceReplyWidget(
                            audioPlayer = voicePlayerManager,
                            videoPlayer = videoPlayerManager,
                            message = message,
                            isMine = false,
                            context = context,
                            messageCallbacks = callbacks,
                            messageData = messageData,
                            penpalId = penpalData?.uid ?: "",
                            senderName = if (message.senderId == mineId) "Вы"
                            else penpalData?.name ?: "",
                            mediaQueue = mediaQueue,

                            )
                    }
                }

                "circleVideo" -> {
                    CircleVideoMessage(
                        videoPlayer = videoPlayerManager,
                        voicePlayer = voicePlayerManager,
                        isMine = false,
                        message = message,
                        globalIndex = globalIndex,
                        lazyListState = listState,
                        bottomPaddingPx = totalBottomPaddingPx,
                        setCurrentVideo = onSetCurrentVideo,
                        messageData = messageData,
                        messageCallbacks = callbacks,
                        currentVideoId = currentPlayingMessageId,
                        penpalId = penpalData?.uid ?: "",
                        senderName = if (message.senderId == mineId) "Вы"
                        else penpalData?.name ?: ""
                    )
                }

                else -> {
                    val image = message as Message.Image
                    if (image.replyData == null) {
                        if (image.image?.isEmpty() == false) {
                            PenpalImageMessage(
                                message = image,
                                onReply = { onAnswer(it) },
                                onDoubleClick = callbacks.onDoubleClick,
                                onLongClick = callbacks.onLongClick,
                                onReactionClick = callbacks.onReactionClick,
                                mineId = mineId,
                                mineAvatar = messageData.mineAvatar,
                                penpalAvatar = messageData.penpalAvatar,
                                senderName = penpalName,
                                setCurrentFullSizeImage = { url, senderName, messageTimestamp ->
                                    setCurrentFullSizeImage(
                                        url, senderName, messageTimestamp
                                    )
                                },
                            )
                        } else {
                            ImageCollage(
                                message = image,
                                onReply = { onAnswer(it) },
                                onDoubleClick = callbacks.onDoubleClick,
                                onLongClick = callbacks.onLongClick,
                                onReactionClick = callbacks.onReactionClick,
                                mineId = mineId,
                                mineAvatar = messageData.mineAvatar,
                                penpalAvatar = messageData.penpalAvatar,
                                senderName = penpalName,
                                setCurrentFullSizeImage = { url, senderName, messageTimestamp ->
                                    setCurrentFullSizeImage(
                                        url, senderName, messageTimestamp
                                    )
                                },
                                replyName = messageData.replyName,
                                onReplyMessageClick = { onScrollToMessage(it) },
                                isMine = false,
                            )
                        }
                    } else {
                        if (image.image?.isEmpty() == false) {

                            PenpalReplyImageMessage(
                                message = image,
                                onReply = { onAnswer(it) },
                                replyName = messageData.replyName,
                                onReplyMessageClick = { onScrollToMessage(it) },
                                onDoubleClick = callbacks.onDoubleClick,
                                onLongClick = callbacks.onLongClick,
                                onReactionClick = callbacks.onReactionClick,
                                mineId = mineId,
                                mineAvatar = messageData.mineAvatar,
                                penpalAvatar = messageData.penpalAvatar,
                                senderName = penpalName,
                                setCurrentFullSizeImage = { url, senderName, messageTimestamp ->
                                    setCurrentFullSizeImage(
                                        url, senderName, messageTimestamp
                                    )
                                },
                            )
                        } else {
                            ImageCollage(
                                message = image,
                                onReply = { onAnswer(it) },
                                onDoubleClick = callbacks.onDoubleClick,
                                onLongClick = callbacks.onLongClick,
                                onReactionClick = callbacks.onReactionClick,
                                mineId = mineId,
                                mineAvatar = messageData.mineAvatar,
                                penpalAvatar = messageData.penpalAvatar,
                                senderName = penpalName,
                                setCurrentFullSizeImage = { url, senderName, messageTimestamp ->
                                    setCurrentFullSizeImage(
                                        url, senderName, messageTimestamp
                                    )
                                },
                                replyName = messageData.replyName,
                                onReplyMessageClick = { onScrollToMessage(it) },
                                isMine = false,
                            )
                        }
                    }
                }
            }
        }
    }
}


private fun Message.toReplyData(): ReplyData {

    val content = when (this) {
        is Message.Text -> text ?: ""
        is Message.Image -> when {
            !images.isNullOrEmpty() -> images.first()
            !image.isNullOrEmpty() -> image
            else -> ""
        }

        is Message.Sticker -> stickerPath ?: ""
        is Message.Voice -> audioUrl ?: ""
        else -> ""
    }
    return ReplyData(
        messageId = messageId,
        senderId = senderId,
        type = type,
        content = content,
    )
}


@Composable
private fun UnreadMessageSeparator() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(24.dp)
            .fillMaxWidth()
            .background(color = Separator.copy(alpha = 0.8f))
    ) {
        Text(
            text = "Непрочитанные сообщения",
            fontFamily = SfProText,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            color = Color.Gray,
        )
    }
}

@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun DateSeparator(text: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Box(
            modifier = Modifier.height(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .blur(radius = 1.dp)
                    .background(
                        color = DateSeparatorGreen.copy(alpha = 0.65f),
                        shape = CircleShape
                    )
            )
            Text(
                text = text,
                fontFamily = SfProText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp),
                letterSpacing = (-0.08).sp,
            )
        }
    }
}

fun decodeBase64Image(imageData: String?): Bitmap? {
    if (imageData.isNullOrBlank() || !imageData.startsWith("data:image/jpeg;base64,")) return null
    return try {
        val base64String = imageData.substringAfter("base64,")
        val imageBytes = Base64.decode(base64String, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

@Composable
fun PlaceholderContent() {
    Box(
        modifier = Modifier
            .size(104.dp)
            .background(Color.Gray)
    ) {
        Text(
            text = "Ошибка загрузки"
        )
    }
}

@Composable
private fun NewChatWidget(
    onGreetingClick: () -> Unit,
    context: Context,
    gifImageLoader: ImageLoader,
) {
    val brush = Brush.horizontalGradient(
        colors = listOf(
            DateSeparatorGreen,
            DateSeparatorGreen,
            DateSeparatorGreen,
            Color(0xFF72A167),
            Color(0xFF7DB270),
            Color(0xFF80B672),
            Color(0xFF7DB270),
            DateSeparatorGreen,
        )
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(brush = brush, shape = RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clickable { onGreetingClick() }
        ) {
            Text(
                textAlign = TextAlign.Center,
                text = "Сообщений пока нет...",
                fontFamily = SfProText,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                color = Color.White,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                textAlign = TextAlign.Center,
                text = "Отправьте сообщение или нажмите на приветствие ниже.",
                fontFamily = SfProText,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                color = Color.White,
            )
            Spacer(Modifier.height(10.dp))
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(R.raw.duck_greeting_sticker)
                    .crossfade(true)
                    .build(),
                imageLoader = gifImageLoader,
                contentDescription = null,
                modifier = Modifier.size(200.dp)
            )
        }
    }
}

@Composable
private fun StickerWidget(
    context: Context,
    gifImageLoader: ImageLoader,
    onStickerClick: (String) -> Unit,
    modifier: Modifier,
) {
    val list = listOf(
        R.raw.duck_greeting_sticker,
        R.raw.duck_crying_sticker,
        R.raw.duck_andry_sticker,
        R.raw.duck_puking_sticker,
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(300.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(color = LightGrayBackground)
            .border(width = 1.dp, brush = GlassBorder, shape = RoundedCornerShape(16.dp))
            .padding(vertical = 16.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "ИЗБРАННЫЕ СТИКЕРЫ",
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                fontFamily = SfProText,
                color = Color.Gray,
            )
            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 90.dp),
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(color = LightGrayBackground)
            ) {
                items(list.size) { index ->
                    StickerItem(
                        iconPath = list[index],
                        onStickerClick = onStickerClick,
                        context = context,
                        gifImageLoader = gifImageLoader,
                    )
                }
            }
        }
    }
}

@Composable
private fun StickerItem(
    iconPath: Int,
    onStickerClick: (String) -> Unit,
    context: Context,
    gifImageLoader: ImageLoader,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .aspectRatio(1f)
            .clickable { onStickerClick(iconPath.toString()) }
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(iconPath)
                .crossfade(true)
                .build(),
            imageLoader = gifImageLoader,
            contentDescription = null,
            modifier = Modifier.size(200.dp),
        )
    }
}

private fun convertImageToOptimizedBase64(context: Context, imageUri: Uri): String {
    val inputStream = context.contentResolver.openInputStream(imageUri)
        ?: throw Exception("Не удалось открыть поток изображения")

    val originalBitmap = BitmapFactory.decodeStream(inputStream)
    inputStream.close()

    if (originalBitmap == null) throw Exception("Не удалось декодировать изображение")

    try {
        val maxSideTarget = 800f
        val width = originalBitmap.width
        val height = originalBitmap.height
        val scaleFactor = if (width > height) maxSideTarget / width else maxSideTarget / height

        val bitmapToCompress = if (scaleFactor < 1f) {
            Bitmap.createScaledBitmap(
                originalBitmap,
                (width * scaleFactor).toInt(),
                (height * scaleFactor).toInt(),
                true
            )
        } else {
            originalBitmap.copy(Bitmap.Config.ARGB_8888, true)
        }

        originalBitmap.recycle()

        if (bitmapToCompress == null || bitmapToCompress.isRecycled) {
            throw Exception("Не удалось создать изображение для сжатия")
        }

        val outputStream = ByteArrayOutputStream()
        bitmapToCompress.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
        val byteArray = outputStream.toByteArray()
        outputStream.close()
        bitmapToCompress.recycle()

        val base64String = Base64.encodeToString(byteArray, Base64.NO_WRAP)
        return "data:image/jpeg;base64,$base64String"
    } catch (e: Exception) {
        if (!originalBitmap.isRecycled) originalBitmap.recycle()
        throw e
    }
}

@Composable
private fun ScrollToBottomButton(
    onScrollToBottomClick: () -> Unit,
    hazeState: HazeState,
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .shadow(
                elevation = 20.dp,
                shape = CircleShape,
                clip = true,
                ambientColor = Color.Black.copy(alpha = 0.9f),
            )
            .clip(
                shape = CircleShape
            )
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = LightGrayBackground,
                    blurRadius = 10.dp,
                    tint = HazeTint(color = LightGrayBackground.copy(alpha = 0.65f)),
                    noiseFactor = 0.001f
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.Black.copy(alpha = 0.06f),
                        Color.White.copy(alpha = 0.55f),
                    ),
                ),
                shape = RoundedCornerShape(40.dp)
            )
            .clickable { onScrollToBottomClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_arrow_down),
            contentDescription = null,
            tint = LightBlack,
        )
    }
}

@Composable
private fun FullSizeImageTopBar(
    data: FullSizeImageData?,
    onClose: () -> Unit,
    text: String,
    onMoreClick: () -> Unit,
    hazeState: HazeState,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .statusBarsPadding()
            .fillMaxWidth()
            .padding(
                horizontal = 16.dp
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                ) {
                    FullSizeImageTopBarButton(
                        icon = R.drawable.ic_arrow_left,
                        onClick = {
                            onClose()
                        },
                        hazeState = hazeState,
                    )
                }
                Box(
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    UserName(
                        onUserClick = {
                        },
                        name = data?.senderName,
                        messageTimestamp = data?.messageTimestamp,
                        hazeState = hazeState,
                    )
                }
                Box(
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    FullSizeImageTopBarButton(
                        icon = R.drawable.ic_ellipsis,
                        onClick = {
                            onMoreClick()
                        },
                        hazeState = hazeState,
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            ImageOfAllImagesWidget(
                text = text,
            )
        }
    }
}

@Composable
private fun FullSizeImageBottomBar(
    onDeleteClick: () -> Unit,
    onReplyClick: () -> Unit,
    hazeState: HazeState,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .navigationBarsPadding()
            .fillMaxWidth()
            .height(44.dp)
            .padding(
                horizontal = 16.dp
            )
            .padding(bottom = 2.dp)
    ) {
        Box(
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            FullSizeImageTopBarButton(
                icon = R.drawable.ic_reply,
                onClick = {
                    onReplyClick()
                },
                hazeState = hazeState,
            )
        }
        Box(
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            FullSizeImageTopBarButton(
                icon = R.drawable.ic_trashbox,
                onClick = {
                    onDeleteClick()
                },
                hazeState = hazeState,
            )
        }
    }
}

@Composable
private fun FullSizeImageTopBarButton(
    icon: Int,
    onClick: () -> Unit,
    hazeState: HazeState,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clip(
                shape = CircleShape
            )
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = LightGrayBackground,
                    blurRadius = 10.dp,
                    tint = HazeTint(color = LightGrayBackground.copy(alpha = 0.65f)),
                    noiseFactor = 0.001f
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.Black.copy(alpha = 0.06f),
                        Color.White.copy(alpha = 0.55f),
                    ),
                ),
                shape = RoundedCornerShape(40.dp)
            )
            .clickable {
                onClick()
            }
    ) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
        )
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .padding(1.dp)
                .clip(CircleShape)
                .background(
                    color = LightBlack.copy(alpha = 0.6f),
                )
        )
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = Color.White,
        )
    }
}

@Composable
private fun UserName(
    onUserClick: () -> Unit,
    name: String?,
    messageTimestamp: Long?,
    hazeState: HazeState,
) {

    val messageTime = formatHeaderDate(
        timestamp = messageTimestamp ?: 0L,
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth(0.6f)
            .height(44.dp)
            .clip(
                shape = CircleShape
            )
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = LightGrayBackground,
                    blurRadius = 10.dp,
                    tint = HazeTint(color = LightGrayBackground.copy(alpha = 0.65f)),
                    noiseFactor = 0.001f
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.Black.copy(alpha = 0.06f),
                        Color.White.copy(alpha = 0.55f),
                    ),
                ),
                shape = RoundedCornerShape(40.dp)
            )
            .clickable {
                onUserClick()
            }
    ) {
        Spacer(
            modifier = Modifier
                .height(44.dp)
                .matchParentSize()
                .glassEffect(
                    cornerRadius = 22.dp,
                    frost = 4f,
                    refraction = 20f,
                    depth = 6f,
                )
        )
        Spacer(
            modifier = Modifier
                .height(44.dp)
                .matchParentSize()
                .padding(1.dp)
                .clip(CircleShape)
                .background(
                    color = LightBlack.copy(alpha = 0.6f),
                )
        )
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 17.dp, vertical = 5.dp)
        ) {
            Text(
                text = name ?: "",
                fontFamily = SfProText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                letterSpacing = (-0.23).sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = messageTime,
                fontFamily = SfProText,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = Color.Gray,
            )
        }
    }
}

@Composable
private fun ImageOfAllImagesWidget(
    text: String,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(24.dp)
            .clip(
                shape = CircleShape
            )
    ) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .glassEffect(
                    cornerRadius = 22.dp,
                    frost = 4f,
                    refraction = 20f,
                    depth = 6f,
                )
        )
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .padding(1.dp)
                .clip(CircleShape)
                .background(
                    color = LightBlack.copy(alpha = 0.6f),
                )
        )
        Text(
            text = text,
            fontWeight = FontWeight.Normal,
            fontFamily = SfProText,
            fontSize = 13.sp,
            color = Color.White,
            modifier = Modifier
                .padding(horizontal = 8.dp)
        )
    }
}

@Composable
private fun SelectedImagesPreviewRow(
    uris: List<Uri>,
    onRemoveUri: (Uri) -> Unit,
    onAddMoreClick: () -> Unit,
) {

    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth(),
    ) {
        items(
            uris,
            key = { it.toString() }
        ) { uri ->
            Box(
                modifier = Modifier
                    .size(90.dp)
            ) {
                AsyncImage(
                    model = uri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .clickable { onRemoveUri(uri) }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_cross),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        if (uris.size < 5) {
            item {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(90.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.3f))
                        .clickable { onAddMoreClick() }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_plus),
                        contentDescription = "Добавить еще",
                        tint = LightBlack,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AttachSelection(
    onGalleryClick: () -> Unit,
    onGeoClick: () -> Unit,
    hazeState: HazeState,
) {
    Column(
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth(0.45f)
            .clip(
                shape = RoundedCornerShape(30.dp)
            )
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = LightGrayBackground,
                    blurRadius = 10.dp,
                    tint = HazeTint(color = LightGrayBackground.copy(alpha = 0.85f)),
                    noiseFactor = 0.001f
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.Black.copy(alpha = 0.06f),
                        Color.White.copy(alpha = 0.55f),
                    ),
                ),
                shape = RoundedCornerShape(30.dp)

            )
            .padding(all = 16.dp),
    ) {
        AttachItem(
            title = "Галерея",
            onClick = {
                onGalleryClick()
            }
        )
        AttachItem(
            title = "Геолокация",
            onClick = {
                onGeoClick()
            }
        )
    }
}

@Composable
private fun AttachItem(
    title: String,
    onClick: () -> Unit,
) {

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(
                shape = CircleShape
            )
            .clickable {
                onClick()
            }
            .padding(
                start = 15.dp,
                end = 30.dp
            ),
    ) {
        Text(
            textAlign = TextAlign.Start,
            text = title,
            fontFamily = SfProText,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            color = Color.Black,
        )
    }

}

data class FullSizeImageData(
    val imageUrl: String?,
    val senderName: String?,
    val messageTimestamp: Long?,
    val messageId: String?,
    val isCollage: Boolean,
    val imagesInCollageCount: Int,
    val message: Message?,
)

data class ContextMenuState(
    val message: Message,
    val position: IntOffset,
    val isMine: Boolean,
    val size: IntSize,
)

@Preview(showBackground = true)
@Composable
private fun NewChatWidgetPreview() {
}