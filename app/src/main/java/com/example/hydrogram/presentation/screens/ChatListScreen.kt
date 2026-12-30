package com.example.hydrogram.presentation.screens

import android.content.Context
import android.os.Build.VERSION.SDK_INT
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.hydrogram.R
import com.example.hydrogram.domain.model.Chat
import com.example.hydrogram.domain.model.Message
import com.example.hydrogram.presentation.navigation.Screen
import com.example.hydrogram.presentation.states.ActiveVoiceState
import com.example.hydrogram.presentation.states.InboxUiState
import com.example.hydrogram.presentation.states.LocationUiState
import com.example.hydrogram.presentation.states.MineState
import com.example.hydrogram.presentation.states.UserState
import com.example.hydrogram.presentation.util.ChatTimeFormatter
import com.example.hydrogram.presentation.util.VideoPlayerManager
import com.example.hydrogram.presentation.util.VoicePlayerManager
import com.example.hydrogram.presentation.viewModel.InboxViewModel
import com.example.hydrogram.presentation.viewModel.LiveLocationViewModel
import com.example.hydrogram.presentation.widgets.ChatItem
import com.example.hydrogram.presentation.widgets.ChatListTopBar
import com.example.hydrogram.presentation.widgets.CloseTranslationButtons
import com.example.hydrogram.presentation.widgets.CurrentVoiceMessageAndLocationWidget
import com.example.hydrogram.presentation.widgets.SeparatorLine
import com.example.hydrogram.ui.theme.Gray
import com.example.hydrogram.ui.theme.LightBlack
import com.example.hydrogram.ui.theme.LightGrayBackground
import com.example.hydrogram.ui.theme.Red
import com.example.hydrogram.ui.theme.SfProDisplay
import com.example.hydrogram.ui.theme.SfProText
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild


@Composable
fun ChatListScreen(
    inboxViewModel: InboxViewModel,
    locationViewModel: LiveLocationViewModel,
    navController: NavController,
    pendingChatId: String?,
    onPendingChatNavigated: () -> Unit,
    voicePlayerManager: VoicePlayerManager,
    videoPlayerManager: VideoPlayerManager,
    onOpenLiveLocation: () -> Unit,
) {

    val mineId by inboxViewModel.currentId.collectAsStateWithLifecycle()

    val locationState by locationViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(pendingChatId, mineId) {
        if (!pendingChatId.isNullOrBlank() && mineId.isNotEmpty()) {
            val rawId = pendingChatId.trim()

            val penpalId = if (rawId.contains("_")) {
                val parts = rawId.split("_")
                parts.firstOrNull { it != mineId } ?: parts[0]
            } else {
                rawId
            }

            navController.navigate(Screen.Chat.createRoute(penpalId)) {
                launchSingleTop = true
            }

            onPendingChatNavigated()
        }
    }

    var unreadCount by remember { mutableStateOf(0) }

    var showCloseTranslationButtons by remember { mutableStateOf(false) }


    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (showCloseTranslationButtons)
                        showCloseTranslationButtons = false
                },
            topBar = {
                ChatListTopBar()
            },
        ) { paddingValues ->
            Content(
                inboxViewModel = inboxViewModel,
                navController = navController,
                paddingValues = paddingValues,
                addUnreadCount = {
                    unreadCount += it
                },
                voicePlayerManager = voicePlayerManager,
                videoPlayerManager = videoPlayerManager,
                locationState = locationState,
                onCloseTranslationClick = {
                    showCloseTranslationButtons = true
                },
                onOpenLiveLocation = {
                    onOpenLiveLocation()
                }
            )
        }
        AnimatedVisibility(
            visible = showCloseTranslationButtons,
            enter = scaleIn(
                initialScale = 0.8f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            ) + fadeIn(animationSpec = tween(250)),

            exit = scaleOut(
                targetScale = 0.8f,
                animationSpec = tween(200)
            ) + fadeOut(animationSpec = tween(200)),
            modifier = Modifier.align(Alignment.Center)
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
}

@Composable
private fun Content(
    inboxViewModel: InboxViewModel,
    navController: NavController,
    paddingValues: PaddingValues,
    addUnreadCount: (Int) -> Unit,
    voicePlayerManager: VoicePlayerManager,
    videoPlayerManager: VideoPlayerManager,
    locationState: LocationUiState,
    onCloseTranslationClick: () -> Unit,
    onOpenLiveLocation: () -> Unit,
) {

    val hazeState = remember { HazeState() }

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

    val context = LocalContext.current

    val gifImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                if (SDK_INT >= 28) {
                    add(AnimatedImageDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }

    val mineId by inboxViewModel.currentId.collectAsStateWithLifecycle()

    val uiState by inboxViewModel.uiState.collectAsStateWithLifecycle()

    var contextMenuState by remember { mutableStateOf<ChatContextMenuState?>(null) }
    var selectedChatCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var selectedChat by remember { mutableStateOf<Chat?>(null) }

    LaunchedEffect(uiState) {
        if (uiState is InboxUiState.Success) {
            val chats = (uiState as InboxUiState.Success).chats

            if (chats.isNotEmpty()) {
                for (chat in chats) {
                    addUnreadCount(chat.unreadCount)
                }
            }
        }
    }


    val hasActiveLocation = locationState.myLocation != null ||
            locationState.friendLocation != null ||
            locationState.isSharingMyLocation

    val animatedTopPadding by animateDpAsState(
        targetValue = if (activeMediaState.message != null || hasActiveLocation) 60.dp else 0.dp,
        animationSpec = tween(300),
    )

    when (val state = uiState) {
        is InboxUiState.Success -> {
            val chats = state.chats
            Log.d("ChatListScreen", "chats: $chats")
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues = paddingValues)
            ) {
                if (chats.isEmpty()) {
                    EmptyChatList(
                        onEmptyChatsClick = {
                            navController.navigate(Screen.Contacts.route)
                        },
                        context = context,
                        gifImageLoader = gifImageLoader,
                        topPadding = animatedTopPadding,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .haze(hazeState)
                    ) {
                        ChatsList(
                            chats = chats,
                            mineId = mineId,
                            navController = navController,
                            onChatLongClick = { chat, coordinates ->
                                selectedChat = chat
                                selectedChatCoordinates = coordinates

                                val positionInRoot = coordinates.positionInRoot()
                                contextMenuState = ChatContextMenuState(
                                    chat = chat,
                                    position = IntOffset(
                                        positionInRoot.x.toInt(),
                                        positionInRoot.y.toInt()
                                    ),
                                    size = coordinates.size.width,
                                    isMine = true
                                )
                            },
                            topPadding = animatedTopPadding,
                        )
                    }
                }
                AnimatedVisibility(
                    visible = activeMediaState.message != null || hasActiveLocation,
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
                            .align(Alignment.TopCenter)
                            .padding(
                                horizontal = 12.dp
                            )
                            .padding(
                                top = 10.dp
                            )
                    ) {
                        CurrentVoiceMessageAndLocationWidget(
                            voiceState = activeMediaState,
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
                            onSeekTo = { progress ->
                                if (isVideoActive) videoPlayerManager.seekTo(progress)
                                else voicePlayerManager.seekTo(progress)
                            },
                            onWidgetClick = {
                                val targetPenpalId = activeMediaState.penpalId
                                val targetMessageId = activeMediaState.message?.messageId

                                if (targetPenpalId.isNotEmpty() && !targetMessageId.isNullOrEmpty()) {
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
                            onTranslationClick = {
                                onOpenLiveLocation()
                            },
                            hazeState = hazeState,
                            locationState = locationState,
                            onCloseTranslationClick = onCloseTranslationClick,
                        )
                    }
                }
            }

        }

        else -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(text = "Загрузка...", color = Color.LightGray)
            }
        }
    }
    contextMenuState?.let { state ->
        Popup(
            alignment = Alignment.TopStart,
            offset = IntOffset(
                x = state.position.x + state.size / 2,
                y = state.position.y - 52,
            ),
            onDismissRequest = {
                contextMenuState = null
                selectedChat = null
                selectedChatCoordinates = null
            }
        ) {
            ChatActionRow(
                onDeleteClick = {
                    inboxViewModel.deleteChat(
                        chatId = selectedChat?.chatId ?: ""
                    )
                    contextMenuState = null
                    selectedChat = null
                    selectedChatCoordinates = null
                },
                hazeState = hazeState
            )
        }
    }
}


@Composable
private fun ChatsList(
    chats: List<Chat>,
    mineId: String,
    navController: NavController,
    onChatLongClick: (Chat, LayoutCoordinates) -> Unit,
    topPadding: Dp,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 5.dp)
            .padding(
                top = topPadding,
            )
    ) {
        itemsIndexed(
            items = chats,
            key = { _, state -> state.chatId }
        ) { index, chat ->
            val chatCoordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }

            Box(
                modifier = Modifier
                    .onGloballyPositioned { coordinates ->
                        chatCoordinates.value = coordinates
                    }
            ) {
                if (chat.chatId == "${mineId}_${mineId}") {
                    FavoriteChatItem(
                        chat = chat,
                        mineId = mineId,
                        navController = navController,
                        onLongClick = {
                            chatCoordinates.value?.let { coordinates ->
                                onChatLongClick(chat, coordinates)
                            }
                        },
                    )
                } else {
                    ChatItem(
                        chat = chat,
                        mineId = mineId,
                        navController = navController,
                        onLongClick = {
                            chatCoordinates.value?.let { coordinates ->
                                onChatLongClick(chat, coordinates)
                            }
                        },
                    )
                }
            }
            SeparatorLine(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 82.dp,
                        end = 16.dp
                    )
            )
        }
    }
}

@Composable
private fun EmptyChatList(
    onEmptyChatsClick: () -> Unit,
    context: Context,
    gifImageLoader: ImageLoader,
    topPadding: Dp,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                top = topPadding,
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(16.dp),
                    clip = true,
                    ambientColor = Color.Black.copy(alpha = 0.6f),
                    spotColor = Color.Black.copy(alpha = 0.4f),
                )
                .clip(
                    shape = RoundedCornerShape(16.dp)
                )
                .background(
                    color = LightGrayBackground,
                    shape = RoundedCornerShape(16.dp)
                )
                .clickable {
                    onEmptyChatsClick()
                    Log.d("NewChatWidget", "CLICKED")
                }
                .padding(
                    horizontal = 16.dp,
                    vertical = 10.dp,
                )
        ) {
            Text(
                textAlign = TextAlign.Center,
                text = "Нет переписок",
                fontFamily = SfProText,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                color = LightBlack,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                textAlign = TextAlign.Center,
                text = "Нажмите, чтобы выбрать собеседника и начать диалог.",
                fontFamily = SfProText,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                color = LightBlack,
            )
            Spacer(modifier = Modifier.height(10.dp))
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(R.raw.duck_greeting_sticker)
                    .crossfade(true)
                    .build(),
                imageLoader = gifImageLoader,
                contentDescription = null,
                modifier = Modifier
                    .size(200.dp)
            )
        }
    }
}

@Composable
private fun ChatActionRow(
    onDeleteClick: () -> Unit,
    hazeState: HazeState,
) {

    Column(
        horizontalAlignment = Alignment.End,
        modifier = Modifier
            .padding(end = 25.dp)
    ) {
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(238.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = RoundedCornerShape(34.dp),
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.9f),
                )
                .clip(
                    shape = RoundedCornerShape(34.dp)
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
                    RoundedCornerShape(34.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
            ) {

                RowMessageAction(
                    item = RowChatActionItem(
                        icon = R.drawable.ic_trashbox,
                        title = "Удалить",
                        onClick = {
                            onDeleteClick()
                        },
                        color = Red,
                    )
                )
            }
        }
    }
}

@Composable
private fun RowMessageAction(
    item: RowChatActionItem,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(40.dp)
            .clickable {
                item.onClick()
            }
            .padding(horizontal = 27.dp)

    ) {
        Icon(
            painter = painterResource(
                item.icon
            ),
            contentDescription = null,
            tint = item.color,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = item.title,
            fontFamily = SfProText,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            color = item.color,
            letterSpacing = -(0.43).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

data class RowChatActionItem(
    val icon: Int,
    val title: String,
    val onClick: () -> Unit,
    val color: Color,
)

@Composable
fun FavoriteChatItem(
    chat: Chat,
    mineId: String,
    navController: NavController,
    onLongClick: () -> Unit = {},
) {

    val penpalId = remember(chat.chatId, mineId) {
        val parts = chat.chatId.split("_")
        parts.firstOrNull { it != mineId } ?: parts.firstOrNull() ?: ""
    }

    val formattedTime = ChatTimeFormatter.format(chat.lastMessageTimestamp)

    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .height(78.dp)
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    navController.navigate(Screen.Chat.createRoute(id = penpalId))

                },
                onLongClick = {
                    onLongClick()
                }
            )
            .padding(
                start = 10.dp,
                end = 16.dp,
            )
            .padding(vertical = 8.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_favorites),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier
                .size(62.dp)
                .clip(
                    shape = CircleShape
                )
        )

        Spacer(modifier = Modifier.width(10.dp))
        Column(
            verticalArrangement = Arrangement.Top,
            modifier = Modifier
                .padding(top = 3.dp)
                .weight(1f)
        ) {
            Text(
                text = "Избранное",
                fontFamily = SfProDisplay,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = chat.lastMessage,
                fontFamily = SfProText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = Gray,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxHeight()
                .padding(top = 3.dp, bottom = 5.dp)
                .weight(0.35f)
        ) {
            Text(
                text = formattedTime,
                fontFamily = SfProText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = Gray,
                maxLines = 1,
            )
        }
    }
}

data class ChatContextMenuState(
    val chat: Chat,
    val position: IntOffset,
    val size: Int,
    val isMine: Boolean = true,
)

@Composable
@Preview(showBackground = true)
fun ChatListScreenPreview() {


}