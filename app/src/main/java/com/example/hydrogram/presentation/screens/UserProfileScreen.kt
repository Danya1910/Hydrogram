package com.example.hydrogram.presentation.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.hydrogram.R
import com.example.hydrogram.domain.model.Message
import com.example.hydrogram.domain.model.User
import com.example.hydrogram.domain.model.UserPresence
import com.example.hydrogram.presentation.states.MineState
import com.example.hydrogram.presentation.states.UserState
import com.example.hydrogram.presentation.util.GlassBackground
import com.example.hydrogram.presentation.util.GlassBorder
import com.example.hydrogram.presentation.util.MediaQueueItem
import com.example.hydrogram.presentation.util.SharedPhotoItem
import com.example.hydrogram.presentation.util.UserInfoRowItem
import com.example.hydrogram.presentation.util.VideoPlayerManager
import com.example.hydrogram.presentation.util.VoicePlayerManager
import com.example.hydrogram.presentation.util.buildChatId
import com.example.hydrogram.presentation.util.formatDeleteText
import com.example.hydrogram.presentation.util.formatHeaderDate
import com.example.hydrogram.presentation.util.formatLastSeen
import com.example.hydrogram.presentation.util.formatMessageDate
import com.example.hydrogram.presentation.util.formatPhoneNumber
import com.example.hydrogram.presentation.util.glassEffect
import com.example.hydrogram.presentation.viewModel.ChatViewModel
import com.example.hydrogram.presentation.viewModel.UserViewModel
import com.example.hydrogram.presentation.widgets.SaveImageBanner
import com.example.hydrogram.presentation.widgets.SeparatorLine
import com.example.hydrogram.ui.theme.Blue
import com.example.hydrogram.ui.theme.Gray
import com.example.hydrogram.ui.theme.LightBlack
import com.example.hydrogram.ui.theme.LightGrayBackground
import com.example.hydrogram.ui.theme.Red
import com.example.hydrogram.ui.theme.SfProText
import com.google.firebase.auth.auth
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun UserProfileScreen(
    userViewModel: UserViewModel,
    chatViewModel: ChatViewModel,
    navController: NavController,
    userId: String,
    voicePlayerManager: VoicePlayerManager,
    videoPlayerManager: VideoPlayerManager,
) {

    val mineData by userViewModel.mineState.collectAsStateWithLifecycle()
    val currentUserMedia by userViewModel.sharedMediaState.collectAsStateWithLifecycle()

    var bannerText by remember { mutableStateOf<String?>(null) }


    val mineId = (mineData as? MineState.Success)?.user?.uid
        ?: com.google.firebase.Firebase.auth.currentUser?.uid
        ?: ""

    val chatId = remember(mineId, userId) {
        if (mineId.isNotEmpty() && userId.isNotEmpty()) {
            buildChatId(myUid = mineId, targetUid = userId)
        } else ""
    }

    LaunchedEffect(userId) {
        userViewModel.setTargetUserId(uid = userId)
    }
    LaunchedEffect(mineId) {
        if (mineId.isNotEmpty()) {
            userViewModel.setTargetMineId(uid = mineId)
        }
    }

    LaunchedEffect(Unit) {
        chatViewModel.loadStatus.collectLatest { message ->
            bannerText = message
            delay(3000)
            bannerText = null
        }
    }

    var scrollToMessageId by remember { mutableStateOf<String?>(null) }
    var currentFullSizeImageData by remember { mutableStateOf<FullSizeImageData?>(null) }
    var currentMessageAnswer by remember { mutableStateOf<Message?>(null) }
    var chatsImages by remember { mutableStateOf<List<FullSizeImageData?>?>(null) }
    var showButtonsDuringViewingImages by remember { mutableStateOf(true) }

    val isGalleryOpen = currentFullSizeImageData != null
    var dragOffsetY by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val hazeState = remember { HazeState() }
    val galleryHaze = remember { HazeState() }

    LaunchedEffect(currentUserMedia.photos) {
        val countsByMessageId = currentUserMedia.photos.groupingBy { it.messageId }.eachCount()

        chatsImages = currentUserMedia.photos.map { photo ->
            val count = countsByMessageId[photo.messageId] ?: 1
            FullSizeImageData(
                imageUrl = photo.imageUrl,
                senderName = photo.senderName,
                messageTimestamp = photo.timestamp,
                messageId = photo.messageId,
                isCollage = count > 1,
                imagesInCollageCount = count,
                message = null
            )
        }
    }


    Scaffold { paddingValues ->
        Content(
            userViewModel = userViewModel,
            navController = navController,
            userId = userId,
            paddingValues = paddingValues,
            onOpenPhoto = { photoItem ->
                val count = currentUserMedia.photos.count { it.messageId == photoItem.messageId }
                currentFullSizeImageData = FullSizeImageData(
                    imageUrl = photoItem.imageUrl,
                    senderName = photoItem.senderName,
                    messageTimestamp = photoItem.timestamp,
                    messageId = photoItem.messageId,
                    isCollage = count > 1,
                    imagesInCollageCount = count,
                    message = null
                )
            },
            voicePlayerManager = voicePlayerManager,
            videoPlayerManager = videoPlayerManager,
        )

    }

    if (isGalleryOpen && chatsImages?.isNotEmpty() == true) {

        val galleryHaze = remember { HazeState() }

        val startIndex = remember(currentFullSizeImageData, chatsImages) {
            chatsImages!!.indexOfFirst {
                it?.imageUrl == currentFullSizeImageData?.imageUrl &&
                        it?.messageId == currentFullSizeImageData?.messageId
            }.coerceAtLeast(0)
        }


        var showMore by remember { mutableStateOf(false) }

        var showDeleteSelectionWidget by remember { mutableStateOf(false) }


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
                            }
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
                            }
                        )
                    }
                }
            ) {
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
                                coil3.compose.AsyncImage(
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

@Composable
private fun Content(
    userViewModel: UserViewModel,
    navController: NavController,
    userId: String,
    paddingValues: PaddingValues,
    onOpenPhoto: (SharedPhotoItem) -> Unit,
    voicePlayerManager: VoicePlayerManager,
    videoPlayerManager: VideoPlayerManager,
) {


    val context = LocalContext.current

    val voiceState by voicePlayerManager.state.collectAsStateWithLifecycle()
    val videoState by videoPlayerManager.state.collectAsStateWithLifecycle()

    val userData by userViewModel.userState.collectAsStateWithLifecycle()
    val presenceState by userViewModel.opponentPresenceState.collectAsStateWithLifecycle()
    val currentUserMedia by userViewModel.sharedMediaState.collectAsStateWithLifecycle()

    LaunchedEffect(userId) {
        userViewModel.setTargetUserId(uid = userId)
    }

    val audioPlayer = remember { ExoPlayer.Builder(context).build() }
    var playingMessageId by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }


    DisposableEffect(audioPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    playingMessageId = null
                    isPlaying = false
                }
            }
        }
        audioPlayer.addListener(listener)
        onDispose {
            audioPlayer.removeListener(listener)
            audioPlayer.release()
        }
    }

    val onToggleVoice: (Message) -> Unit = { message ->
        val url = when (message) {
            is Message.Voice -> message.audioUrl
            is Message.CircleVideo -> message.videoUrl
            else -> null
        }

        if (!url.isNullOrEmpty()) {
            if (playingMessageId == message.messageId) {
                if (audioPlayer.isPlaying) {
                    audioPlayer.pause()
                } else {
                    audioPlayer.play()
                }
            } else {
                playingMessageId = message.messageId
                audioPlayer.setMediaItem(MediaItem.fromUri(url))
                audioPlayer.prepare()
                audioPlayer.play()
            }
        }
    }

    var selectedTab by remember { mutableStateOf("Media") }

    val scrollState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val overScrollAnim = remember { Animatable(0f) }
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    val items = if (userData is UserState.Success) {
        val user = (userData as UserState.Success).user
        listOfNotNull(
            UserInfoRowItem("мобильный", formatPhoneNumber(user?.phone ?: ""), Blue, {}),
            if (!user?.userName.isNullOrEmpty()) {
                UserInfoRowItem("имя пользователя", "@${user.userName}", Blue, {})
            } else {
                null
            },
            if (!user?.birthdayDate.isNullOrEmpty()) {
                UserInfoRowItem("день рождения", user.birthdayDate, LightBlack, {})
            } else {
                null
            },
            if (!user?.aboutUser.isNullOrEmpty()) {
                UserInfoRowItem("о себе", user.aboutUser, LightBlack, {})
            } else {
                null
            },
        )
    } else {
        emptyList()
    }

    val actionRowTotalHeight = 76.dp
    val menuHeight = if (items.isEmpty()) 0.dp else (items.size * 68 + 16).dp
    val baseHatHeight = 56.dp + 104.dp + 12.dp + 56.dp + actionRowTotalHeight + menuHeight

    val expandedHatHeight = screenWidth + 8.dp + menuHeight
    val maxStretchPx = with(density) { (screenWidth - 104.dp).toPx().coerceAtLeast(300f) }

    val baseHatHeightPx = with(density) { baseHatHeight.toPx() }
    val expandedHatHeightPx = with(density) { expandedHatHeight.toPx() }
    val collapseThresholdPx = baseHatHeightPx.coerceAtLeast(1f)

    val nestedScrollConnection = remember(collapseThresholdPx, maxStretchPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val atTop = scrollState.firstVisibleItemIndex == 0 &&
                        scrollState.firstVisibleItemScrollOffset == 0

                if (!atTop && overScrollAnim.value > 0f) {
                    coroutineScope.launch {
                        overScrollAnim.snapTo(0f)
                    }
                }

                if (atTop && available.y > 0f) {
                    coroutineScope.launch {
                        val newValue =
                            (overScrollAnim.value + available.y * 0.65f).coerceIn(0f, maxStretchPx)
                        overScrollAnim.snapTo(newValue)
                    }
                    return Offset(0f, available.y)
                }

                if (overScrollAnim.value > 0f && available.y < 0f) {
                    coroutineScope.launch {
                        val newValue = (overScrollAnim.value + available.y).coerceAtLeast(0f)
                        overScrollAnim.snapTo(newValue)
                    }
                    return Offset(0f, available.y)
                }

                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (overScrollAnim.value > 0f) {
                    if (overScrollAnim.value > maxStretchPx * 0.35f) {
                        overScrollAnim.animateTo(
                            maxStretchPx,
                            spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)
                        )
                    } else {
                        overScrollAnim.animateTo(
                            0f,
                            spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)
                        )
                    }
                    return Velocity.Zero
                }

                val currentOffset = scrollState.firstVisibleItemScrollOffset.toFloat()
                val currentIndex = scrollState.firstVisibleItemIndex

                if (currentIndex == 0 && currentOffset > 0f && currentOffset < collapseThresholdPx) {
                    if (currentOffset < collapseThresholdPx * 0.5f) {
                        scrollState.animateScrollToItem(0, 0)
                    } else {
                        scrollState.animateScrollToItem(0, collapseThresholdPx.roundToInt())
                    }
                }
                return Velocity.Zero
            }
        }
    }
    val scrollOffsetPx by remember(collapseThresholdPx) {
        derivedStateOf {
            if (scrollState.firstVisibleItemIndex == 0) {
                scrollState.firstVisibleItemScrollOffset.toFloat().coerceIn(0f, collapseThresholdPx)
            } else {
                collapseThresholdPx
            }
        }
    }
    val collapseFraction by remember(collapseThresholdPx) {
        derivedStateOf {
            (scrollOffsetPx / collapseThresholdPx).coerceIn(0f, 1f)
        }
    }
    val overScrollPx by remember { derivedStateOf { overScrollAnim.value } }
    val stretchProgress by remember(maxStretchPx) {
        derivedStateOf { (overScrollPx / maxStretchPx).coerceIn(0f, 1f) }
    }
    val currentHatHeightPx =
        baseHatHeightPx + (expandedHatHeightPx - baseHatHeightPx) * stretchProgress
    val currentHatHeightDp = with(density) { currentHatHeightPx.toDp() }
    val audioVideoMessages = remember(currentUserMedia.voices) {
        currentUserMedia.voices.filter { it is Message.Voice || it is Message.CircleVideo }
    }

    val profileMediaQueue = remember(audioVideoMessages, userData, userId) {
        val penpalName = (userData as? UserState.Success)?.user?.name ?: ""
        audioVideoMessages.map { msg ->
            val sender = if (msg.senderId == userId) penpalName else "Вы"
            MediaQueueItem(
                message = msg,
                senderName = sender,
                penpalId = userId
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LightGrayBackground)
            .padding(paddingValues)
            .nestedScroll(nestedScrollConnection)
    ) {
        val currentUser = when (val state = userData) {
            is UserState.Loading -> User(name = "Loading...")
            is UserState.Error -> User(name = "Error...")
            is UserState.Success -> state.user
        }
        UserInfoHat(
            user = currentUser,
            presenceState = presenceState,
            collapseFraction = collapseFraction,
            stretchProgress = stretchProgress,
            modifier = Modifier.zIndex(1f),
            items = items.toTypedArray()
        )
        LazyColumn(
            state = scrollState,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(2f)
        ) {
            item(key = "header_spacer") {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(currentHatHeightDp)
                )
            }
            item(key = "chat_data_row") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LightGrayBackground)
                        .padding(vertical = 8.dp)
                ) {
                    ChatDataRow(
                        selectedTab = selectedTab,
                        onTabSelected = { newTab -> selectedTab = newTab }
                    )
                }
            }
            if (selectedTab == "Media") {
                item(key = "media_grid") {
                    MediaList(
                        onImageClick = { photoItem -> onOpenPhoto(photoItem) },
                        images = currentUserMedia.photos.toTypedArray()
                    )
                }
            } else if (selectedTab == "Voice") {
                items(
                    items = audioVideoMessages,
                    key = { it.messageId }
                ) { message ->

                    val senderName = if (message.senderId == userId) {
                        (userData as UserState.Success).user?.name ?: ""
                    } else {
                        "Вы"
                    }

                    val isThisPlaying = when (message) {
                        is Message.CircleVideo -> (videoState.message?.messageId == message.messageId) && videoState.isPlaying
                        else -> (voiceState.message?.messageId == message.messageId) && voiceState.isPlaying
                    }

                    VoiceMessageItem(
                        message = message,
                        onVoiceClick = {
                            if (message is Message.CircleVideo) {
                                if (videoState.message?.messageId == message.messageId) {
                                    videoPlayerManager.togglePlayPause()
                                } else {
                                    videoPlayerManager.setQueue(profileMediaQueue)
                                    videoPlayerManager.playCircleVideo(
                                        message = message,
                                        senderName = senderName,
                                        penpalId = userId
                                    )
                                    videoPlayerManager.setCurrentVideoVisibleInChat(
                                        isVisible = false
                                    )
                                }
                            } else {
                                voicePlayerManager.setQueue(profileMediaQueue)
                                videoPlayerManager.stop()
                                voicePlayerManager.togglePlay(
                                    message = message,
                                    senderName = senderName,
                                    penpalId = userId,
                                )
                            }
                        },
                        isPlaying = isThisPlaying
                    )
                }
            }
            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(300.dp))
            }
        }
        TopBarButtons(
            isExpanded = stretchProgress > 0.1f,
            onBackClick = {
                if (stretchProgress > 0.1f) {
                    coroutineScope.launch {
                        overScrollAnim.animateTo(
                            0f,
                            spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium)
                        )
                    }
                } else {
                    navController.popBackStack()
                }
            },
            onEditClick = {},
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(3f)
        )
    }
}

@Composable
private fun TopBarButtons(
    isExpanded: Boolean,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        GlassButton(
            icon = R.drawable.ic_arrow_left,
            onClick = onBackClick
        )
        Spacer(modifier = Modifier.weight(1f))
        if (!isExpanded) {
            GlassButton(text = "Edit", onClick = onEditClick)
        }
    }
}

@Composable
private fun UserInfoHat(
    user: User?,
    presenceState: UserPresence,
    collapseFraction: Float,
    stretchProgress: Float,
    modifier: Modifier = Modifier,
    vararg items: UserInfoRowItem
) {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidth = configuration.screenWidthDp.dp
    val targetScale = screenWidth.value / 104f
    val cornerRadius = 52f * (1f - stretchProgress)
    var nameWidthPx by remember { mutableFloatStateOf(0f) }
    var presenceWidthPx by remember { mutableFloatStateOf(0f) }
    val now by produceState(
        initialValue = System.currentTimeMillis(),
        presenceState.isOnline,
        presenceState.lastSeen,
        user,
    ) {
        if (presenceState.isOnline) return@produceState
        while (true) {
            value = System.currentTimeMillis()
            delay(30_000)
        }
    }
    val presenceText = remember(presenceState.lastSeen, now) {
        when {
            user == null -> "был(а) недавно"
            presenceState.isOnline -> "онлайн"
            else -> formatLastSeen(lastSeenTimestamp = presenceState.lastSeen, now = now)
        }
    }
    val collapseOffset = -collapseFraction * 300f
    val collapseAlpha = (1f - collapseFraction * 1.8f).coerceIn(0f, 1f)
    val startNameY = 172.dp
    val endNameY = screenWidth - 68.dp
    val currentNameY = startNameY + (endNameY - startNameY) * stretchProgress
    val startMenuY = 304.dp
    val endMenuY = screenWidth + 8.dp
    val currentMenuY = startMenuY + (endMenuY - startMenuY) * stretchProgress
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(color = LightGrayBackground)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp * (1f - stretchProgress))
                .graphicsLayer {
                    val collapse = collapseFraction * (1f - stretchProgress)
                    val collapseScale = 1f - collapse * 0.4f
                    val stretchScale = 1f + (targetScale - 1f) * stretchProgress
                    scaleX = collapseScale * stretchScale
                    scaleY = collapseScale * stretchScale
                    val expandedOffsetY = (screenWidth.toPx() - 104.dp.toPx()) / 2f
                    translationY = (collapse * -150f) + (stretchProgress * expandedOffsetY)
                    alpha = if (stretchProgress > 0f) 1f else collapseAlpha
                }
        ) {
            AsyncImage(
                model = user?.avatarUrl,
                contentDescription = null,
                placeholder = painterResource(R.drawable.ic_avatar),
                error = painterResource(R.drawable.ic_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(cornerRadius.dp)),
            )
            if (stretchProgress > 0.05f) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(cornerRadius.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.55f * stretchProgress)
                                ),
                                startY = 45f
                            )
                        )
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = currentNameY)
                .graphicsLayer {
                    translationY = collapseOffset
                    alpha = collapseAlpha
                }
        ) {
            val containerWidthPx = with(density) { (screenWidth - 32.dp).toPx() }
            Text(
                text = user?.name ?: "Unknown",
                fontFamily = SfProText,
                fontSize = 28.sp,
                color = lerp(LightBlack, Color.White, stretchProgress),
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.38.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                onTextLayout = { result ->
                    if (result.lineCount > 0) {
                        nameWidthPx = result.getLineRight(0) - result.getLineLeft(0)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .graphicsLayer {
                        val leftShift = -((containerWidthPx - nameWidthPx) / 2f).coerceAtLeast(0f)
                        translationX = leftShift * stretchProgress
                    }
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = presenceText,
                fontFamily = SfProText,
                fontSize = 15.sp,
                color = lerp(Color.Gray, Color.White.copy(alpha = 0.85f), stretchProgress),
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.25).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                onTextLayout = { result ->
                    if (result.lineCount > 0) {
                        presenceWidthPx = result.getLineRight(0) - result.getLineLeft(0)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .graphicsLayer {
                        val leftShift =
                            -((containerWidthPx - presenceWidthPx) / 2f).coerceAtLeast(0f)
                        translationX = leftShift * stretchProgress
                    }
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 228.dp, start = 16.dp, end = 16.dp, bottom = 8.dp)
                .graphicsLayer {
                    translationY = collapseOffset + (stretchProgress * 40f)
                    alpha = (collapseAlpha * (1f - stretchProgress * 2.5f)).coerceIn(0f, 1f)
                },
            contentAlignment = Alignment.Center
        ) {
            ActionRow()
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = currentMenuY)
                .graphicsLayer {
                    translationY = collapseOffset
                    alpha = collapseAlpha
                }
        ) {
            MenuRow(items = items)
        }
    }
}

@Composable
private fun GlassButton(
    icon: Int? = null,
    text: String? = null,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(44.dp)
            .widthIn(min = 44.dp)
            .shadow(
                elevation = 12.dp,
                shape = CircleShape,
                clip = true,
                ambientColor = Color.Black.copy(alpha = 0.9f)
            )
            .clip(shape = CircleShape)
            .background(brush = GlassBackground, shape = CircleShape)
            .border(width = 1.dp, shape = CircleShape, brush = GlassBorder)
            .clickable { onClick() }
            .padding(horizontal = 10.dp)
    ) {
        if (text != null) {
            Text(
                text = text,
                fontFamily = SfProText,
                color = Color.Black,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium
            )
        }
        if (icon != null) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = Color.Black
            )
        }
    }
}

@Composable
private fun MenuRow(vararg items: UserInfoRowItem) {
    if (items.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 16.dp)
            .clip(shape = RoundedCornerShape(26.dp))
            .background(color = Color.White)
    ) {
        items.forEachIndexed { index, item ->
            MenuRowItem(item = item)
            if (index != items.size - 1) {
                SeparatorLine(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                )
            }
        }
    }
}

@Composable
private fun MenuRowItem(item: UserInfoRowItem) {
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .height(68.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = item.title,
            fontFamily = SfProText,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            color = LightBlack,
            letterSpacing = (-0.23).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = item.text,
            fontFamily = SfProText,
            fontWeight = FontWeight.Medium,
            fontSize = 17.sp,
            color = item.textColor,
            letterSpacing = (-0.43).sp
        )
    }
}

@Composable
private fun ActionRow() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        ActionRowItem(R.drawable.ic_phone, "звонок", {}, Modifier.weight(1f))
        ActionRowItem(R.drawable.ic_camera, "видео", {}, Modifier.weight(1f))
        ActionRowItem(R.drawable.ic_bell, "звук", {}, Modifier.weight(1f))
        ActionRowItem(R.drawable.ic_search_action_row, "поиск", {}, Modifier.weight(1f))
        ActionRowItem(R.drawable.ic_ellipsis, "ещё", {}, Modifier.weight(1f))
    }
}

@Composable
private fun ActionRowItem(icon: Int, title: String, onClick: () -> Unit, modifier: Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(60.dp)
            .shadow(
                elevation = 12.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.9f),
                spotColor = Color.Black.copy(alpha = 0.2f)
            )
            .clip(shape = RoundedCornerShape(24.dp))
            .background(color = Color.White)
            .clickable { onClick() }
    ) {
        Column(
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 10.dp)
        ) {
            Icon(painterResource(icon), null, tint = Blue)
            Spacer(Modifier.height(5.dp))
            Text(
                text = title,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                fontFamily = SfProText,
                color = Blue
            )
        }
    }
}

@Composable
private fun ChatDataRow(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(41.dp)
            .padding(horizontal = 16.dp)
            .clip(shape = CircleShape)
            .background(brush = GlassBackground, shape = CircleShape)
            .border(width = 1.dp, brush = GlassBorder, shape = CircleShape)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 2.dp),
    ) {
        ChatDataItem(
            text = "Media",
            isSelected = selectedTab == "Media",
            onClick = { onTabSelected("Media") }
        )
        ChatDataItem(
            text = "Voice",
            isSelected = selectedTab == "Voice",
            onClick = { onTabSelected("Voice") }
        )
        ChatDataItem(
            text = "Posts",
            isSelected = selectedTab == "Posts",
            onClick = { onTabSelected("Posts") }
        )
        ChatDataItem(
            text = "Gifts",
            isSelected = selectedTab == "Gifts",
            onClick = { onTabSelected("Gifts") }
        )
        ChatDataItem(
            text = "Files",
            isSelected = selectedTab == "Files",
            onClick = { onTabSelected("Files") }
        )
        ChatDataItem(
            text = "Music",
            isSelected = selectedTab == "Music",
            onClick = { onTabSelected("Music") }
        )
    }
}

@Composable
private fun ChatDataItem(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(35.dp)
            .clip(shape = CircleShape)
            .background(color = if (isSelected) LightGrayBackground else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 19.dp)
    ) {
        Text(
            text = text,
            fontFamily = SfProText,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            color = LightBlack,
            letterSpacing = (-0.08).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MediaList(onImageClick: (SharedPhotoItem) -> Unit, vararg images: SharedPhotoItem) {
    if (images.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = LightGrayBackground),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        images.toList().chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                rowItems.forEach { photoItem ->
                    MediaListItem(
                        photoUrl = photoItem.imageUrl,
                        onClick = { onImageClick(photoItem) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MediaListItem(photoUrl: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AsyncImage(
        model = photoUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .aspectRatio(1f)
            .clickable { onClick() }
    )
}

@Composable
private fun VoiceMessageItem(
    message: Message,
    onVoiceClick: () -> Unit,
    isPlaying: Boolean,
) {
    val date = formatMessageDate(
        timestamp = message.timestamp
    )
    val voiceDuration = if (message is Message.Voice) {
        message.durationSeconds?.times(1000L)
    } else {
        (message as Message.CircleVideo).durationSeconds?.times(1000L)
    }


    val minutes = (voiceDuration?.div(1000))?.div(60)
    val seconds = (voiceDuration?.div(1000))?.rem(60)

    val duration = String.format(
        LocalLocale.current.platformLocale,
        "%02d:%02d",
        minutes,
        seconds
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .background(color = LightGrayBackground)
            .clickable { onVoiceClick() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(shape = CircleShape)
                .background(color = Blue)
        ) {
            if (message is Message.CircleVideo) {
                var thumbnail by remember(message.videoUrl) { mutableStateOf<Bitmap?>(null) }

                LaunchedEffect(message.videoUrl) {
                    withContext(Dispatchers.IO) {
                        val retriever = MediaMetadataRetriever()
                        try {
                            retriever.setDataSource(message.videoUrl, HashMap())
                            thumbnail = retriever.getFrameAtTime(
                                0,
                                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                            )
                        } catch (e: Exception) {
                            e.printStackTrace()
                        } finally {
                            retriever.release()
                        }
                    }
                }
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail!!.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Gray)
                    )
                }
            }
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.6f)) togetherWith
                            (fadeOut(animationSpec = tween(220)) + scaleOut(targetScale = 0.6f))
                },
                label = "PlayPauseAnimation"
            ) { pause ->
                Icon(
                    painter = painterResource(
                        if (pause) R.drawable.ic_pause else R.drawable.ic_play
                    ),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .padding(start = if (isPlaying) 0.dp else 3.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(15.dp))
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxHeight()
        ) {
            Text(
                text = "Голосовое сообщение",
                fontWeight = FontWeight.Medium,
                fontSize = 17.sp,
                fontFamily = SfProText,
                color = Color.Black
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$duration · $date",
                fontWeight = FontWeight.Normal,
                fontFamily = SfProText,
                fontSize = 15.sp,
                color = Gray,
                modifier = Modifier.basicMarquee()
            )
        }
    }
}

@Composable
private fun FullSizeImageTopBar(
    data: FullSizeImageData?,
    onClose: () -> Unit,
    text: String,
    onMoreClick: () -> Unit,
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
            )
        }
    }
}

@Composable
private fun FullSizeImageTopBarButton(
    icon: Int,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clip(
                shape = CircleShape
            )
            .clickable {
                onClick()
            }
    ) {
        Spacer(
            modifier = Modifier
                .matchParentSize()

                .glassEffect(
                    lightAngle = 0.45f,
                    cornerRadius = 22.dp,
                    frost = 14f,
                    refraction = 20f,
                    depth = 16f,
                    lightIntensity = 0.6f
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