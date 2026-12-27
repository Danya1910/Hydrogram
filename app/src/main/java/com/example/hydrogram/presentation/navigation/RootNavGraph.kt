package com.example.hydrogram.presentation.navigation

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import com.example.hydrogram.domain.model.Message
import com.example.hydrogram.presentation.screen.LiveLocationScreen
import com.example.hydrogram.presentation.util.VideoPlayerManager
import com.example.hydrogram.presentation.util.VoicePlayerManager
import com.example.hydrogram.presentation.viewModel.ChatViewModel
import com.example.hydrogram.presentation.viewModel.InboxViewModel
import com.example.hydrogram.presentation.viewModel.LiveLocationViewModel
import com.example.hydrogram.presentation.widgets.BottomBar
import com.example.hydrogram.presentation.widgets.CircleMessageWidget

@OptIn(ExperimentalMaterial3Api::class)
@RequiresApi(Build.VERSION_CODES.S)
@Composable
fun RootNavGraph(
    startDescription: String,
    navController: NavHostController,
    voicePlayerManager: VoicePlayerManager,
    videoPlayerManager: VideoPlayerManager,
    pendingChatId: String?,
    onPendingChatNavigated: () -> Unit
) {

    val videoState by videoPlayerManager.state.collectAsStateWithLifecycle()
    val activeCircleVideo = videoState.message as? Message.CircleVideo
    val isActiveVideoVisible by videoPlayerManager.isCurrentVideoVisibleInChat.collectAsStateWithLifecycle()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var showMap by remember { mutableStateOf(false) }

    var allowSheetDismiss by remember { mutableStateOf(false) }
    val mapSheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { targetValue ->
            if (targetValue == SheetValue.Hidden) allowSheetDismiss else true
        }
    )

    var chatId by remember { mutableStateOf<String?>(null) }
    var mineId by remember { mutableStateOf<String?>(null) }
    var friendId by remember { mutableStateOf<String?>(null) }
    var myAvatarUrl by remember { mutableStateOf<String?>(null) }
    var friendAvatarUrl by remember { mutableStateOf<String?>(null) }
    var myName by remember { mutableStateOf<String?>(null) }

    val showBottomBar = currentRoute in listOf(
        Screen.ChatList.route,
        Screen.Contacts.route,
        Screen.Settings.route
    )



    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        NavHost(
            navController = navController,
            startDestination = startDescription,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
        ) {
            navigation(
                startDestination = Screen.PhoneRegistration.route,
                route = "auth_graph"
            ) {
                AuthNavGraph(navController = navController)
            }
            navigation(
                startDestination = Screen.ChatList.route,
                route = "main_graph"
            ) {
                MainNavGraph(
                    navController = navController,
                    voicePlayerManager = voicePlayerManager,
                    videoPlayerManager = videoPlayerManager,
                    pendingChatId = pendingChatId,
                    onPendingChatNavigated = onPendingChatNavigated,
                    onOpenLiveLocation = { cId, mId, fId, mAvatar, fAvatar, mName ->
                        chatId = cId
                        mineId = mId
                        friendId = fId
                        myAvatarUrl = mAvatar
                        friendAvatarUrl = fAvatar
                        myName = mName
                    }
                )
            }
        }
        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val mainGraphEntry = remember(navBackStackEntry) {
                runCatching { navController.getBackStackEntry("main_graph") }.getOrNull()
            }

            val inboxViewModel: InboxViewModel? = mainGraphEntry?.let {
                hiltViewModel(it)
            }

            val unreadCount by inboxViewModel?.unreadCountText?.collectAsStateWithLifecycle()
                ?: remember { mutableStateOf("") }


            BottomBar(
                navController = navController,
                unreadCount = unreadCount,
            )
        }
        AnimatedVisibility(
            visible = activeCircleVideo != null && !isActiveVideoVisible,
            enter = scaleIn(initialScale = 0.6f) + fadeIn(),
            exit = scaleOut(targetScale = 0.6f) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            activeCircleVideo?.let { circleMsg ->
                CircleMessageWidget(
                    message = circleMsg,
                    videoPlayerManager = videoPlayerManager,
                    voiceState = videoState,
                    onPlayPauseClick = { videoPlayerManager.togglePlayPause() },
                    onCloseClick = { videoPlayerManager.stop() }
                )
            }
        }
        if (chatId != null) {
            val mainGraphEntry = remember(navBackStackEntry) {
                runCatching { navController.getBackStackEntry("main_graph") }.getOrNull()
            }
            val locationViewModel: LiveLocationViewModel = mainGraphEntry?.let {
                hiltViewModel(it)
            } ?: hiltViewModel()

            val chatViewModel: ChatViewModel = hiltViewModel()
            ModalBottomSheet(
                onDismissRequest = {
                    allowSheetDismiss = false
                    showMap = false
                    chatId = null
                    mineId = null
                    friendId = null
                    myAvatarUrl = null
                    friendAvatarUrl = null
                },
                sheetState = mapSheetState,
                containerColor = Color.Transparent,
                dragHandle = null,
                scrimColor = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = 60.dp
                    )
            ) {
                LiveLocationScreen(
                    chatId = chatId ?: "",
                    myUserId = mineId ?: "",
                    friendUserId = friendId ?: "",
                    viewModel = locationViewModel,
                    myAvatarUrl = myAvatarUrl ?: "",
                    friendAvatarUrl = friendAvatarUrl ?: "",
                    onDismiss = {
                        allowSheetDismiss = true
                        showMap = false
                        chatId = null
                        mineId = null
                        friendId = null
                        myAvatarUrl = null
                        friendAvatarUrl = null
                    },
                    chatViewModel = chatViewModel,
                    myName = myName ?: "",
                )
            }
        }

    }

}