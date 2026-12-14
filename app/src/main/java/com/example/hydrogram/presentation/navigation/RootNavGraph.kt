package com.example.hydrogram.presentation.navigation

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import com.example.hydrogram.presentation.util.VoicePlayerManager
import com.example.hydrogram.presentation.viewModel.InboxViewModel
import com.example.hydrogram.presentation.widgets.BottomBar
import com.example.hydrogram.presentation.widgets.CurrentVoiceMessageWidget

@RequiresApi(Build.VERSION_CODES.S)
@Composable
fun RootNavGraph(
    startDescription: String,
    navController: NavHostController,
    voicePlayerManager: VoicePlayerManager,
    pendingChatId: String?,
    onPendingChatNavigated: () -> Unit
) {

    val voiceState by voicePlayerManager.state.collectAsStateWithLifecycle()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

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
                    pendingChatId = pendingChatId,
                    onPendingChatNavigated = onPendingChatNavigated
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
        Box(
            modifier = Modifier
                .align(Alignment.Center)
        ) {
            CurrentVoiceMessageWidget(
                voiceState = voiceState,
                onPlayPauseClick = { voicePlayerManager.togglePlayPause() },
                onSpeedClick = { voicePlayerManager.toggleSpeed() },
                onCloseClick = { voicePlayerManager.stop() },
                onSeekTo = { progress -> voicePlayerManager.seekTo(progress) },
                onWidgetClick = {
                    val targetPenpalId = voiceState.penpalId
                    val targetMessageId = voiceState.message?.messageId

                    if (targetPenpalId.isNotEmpty() && !targetMessageId.isNullOrEmpty()) {
                        navController.navigate(
                            Screen.Chat.createRoute(
                                id = targetPenpalId,
                                messageId = targetMessageId)
                        ) {
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

    }

}