package com.example.hydrogram.presentation.navigation

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.remember
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.hydrogram.presentation.screens.ChangeUserDataScreen
import com.example.hydrogram.presentation.screens.ChatListScreen
import com.example.hydrogram.presentation.screens.ChatScreen
import com.example.hydrogram.presentation.screens.ContactsScreen
import com.example.hydrogram.presentation.screens.SettingsScreen
import com.example.hydrogram.presentation.screens.UserProfileScreen
import com.example.hydrogram.presentation.util.VideoPlayerManager
import com.example.hydrogram.presentation.util.VoicePlayerManager
import com.example.hydrogram.presentation.viewModel.ChatViewModel
import com.example.hydrogram.presentation.viewModel.InboxViewModel
import com.example.hydrogram.presentation.viewModel.LiveLocationViewModel
import com.example.hydrogram.presentation.viewModel.SearchViewModel
import com.example.hydrogram.presentation.viewModel.UserViewModel

@RequiresApi(Build.VERSION_CODES.S)
fun NavGraphBuilder.MainNavGraph(
    navController: NavController,
    voicePlayerManager: VoicePlayerManager,
    videoPlayerManager: VideoPlayerManager,
    pendingChatId: String?,
    onPendingChatNavigated: () -> Unit,
    onOpenLiveLocation: (String, String, String, String, String, String) -> Unit,
) {
    composable(route = Screen.Contacts.route) { backStackEntry ->
        val parentEntry = remember(backStackEntry) {
            navController.getBackStackEntry("main_graph")
        }
        val searchViewModel: SearchViewModel = hiltViewModel(parentEntry)

        ContactsScreen(
            searchViewModel = searchViewModel,
            navController = navController,
        )
    }

    composable(
        route = Screen.Chat.route,
        arguments = listOf(
            navArgument("id") { type = NavType.StringType },
            navArgument("messageId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        val mainGraphEntry = remember(backStackEntry) {
            navController.getBackStackEntry("main_graph")
        }
        val chatViewModel: ChatViewModel = hiltViewModel()
        val userViewModel: UserViewModel = hiltViewModel()
        val locationViewModel: LiveLocationViewModel = hiltViewModel(mainGraphEntry)
        val penpalId = backStackEntry.arguments?.getString("id") ?: ""
        val messageId = backStackEntry.arguments?.getString("messageId") ?: ""

        ChatScreen(
            chatViewModel = chatViewModel,
            userViewModel = userViewModel,
            navController = navController,
            penpalId = penpalId,
            messageId = messageId,
            voicePlayerManager = voicePlayerManager,
            videoPlayerManager = videoPlayerManager,
            locationViewModel = locationViewModel,
            onOpenLiveLocation = { cId, mId, fId, mAvatar, fAvatar, mName ->
               onOpenLiveLocation(
                   cId, mId, fId, mAvatar, fAvatar, mName
               )
            }
        )
    }

    composable(route = Screen.ChatList.route) { backStackEntry ->

        val parentEntry = remember(backStackEntry) {
            navController.getBackStackEntry("main_graph")
        }

        val mainGraphEntry = remember(backStackEntry) {
            navController.getBackStackEntry("main_graph")
        }

        val inboxViewModel: InboxViewModel = hiltViewModel(
            parentEntry
        )

        val locationViewModel: LiveLocationViewModel = hiltViewModel(mainGraphEntry)

        ChatListScreen(
            inboxViewModel = inboxViewModel,
            locationViewModel = locationViewModel,
            navController = navController,
            pendingChatId = pendingChatId,
            onPendingChatNavigated = onPendingChatNavigated,
            voicePlayerManager = voicePlayerManager,
            videoPlayerManager = videoPlayerManager,
            onOpenLiveLocation = {
                val session = locationViewModel.activeSession.value
                if (session != null) {
                    onOpenLiveLocation(
                        session.chatId,
                        session.mineId,
                        session.friendId,
                        session.mineAvatar ?: "",
                        session.friendAvatar ?: "",
                        session.mineName
                    )
                }
            }
        )
    }

    composable(route = Screen.Settings.route) { backStackEntry ->

        val parentEntry = remember(backStackEntry) {
            navController.getBackStackEntry("main_graph")
        }

        val userViewModel: UserViewModel = hiltViewModel(
            parentEntry
        )

        SettingsScreen(
            userViewModel = userViewModel,
            navController = navController,
        )
    }

    composable(
        route = Screen.UserProfile.route,
        arguments = listOf(
            navArgument("id") {type = NavType.StringType}
        )
    ) { backStackEntry ->
        val userViewModel: UserViewModel = hiltViewModel(backStackEntry)
        val chatViewModel: ChatViewModel = hiltViewModel(backStackEntry)
        val userId = backStackEntry.arguments?.getString("id") ?: ""

        UserProfileScreen(
            userViewModel = userViewModel,
            chatViewModel = chatViewModel,
            navController = navController,
            userId = userId,
            voicePlayerManager = voicePlayerManager,
            videoPlayerManager = videoPlayerManager,
        )
    }

    composable(route = Screen.ChangeUserData.route) { backStackEntry ->
        val userViewModel: UserViewModel = hiltViewModel()

        ChangeUserDataScreen(
            userViewModel = userViewModel,
            navController = navController,
        )
    }



}