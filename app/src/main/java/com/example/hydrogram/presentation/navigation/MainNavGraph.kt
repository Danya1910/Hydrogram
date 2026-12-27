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
import com.example.hydrogram.presentation.screen.LiveLocationScreen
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
        val chatViewModel: ChatViewModel = hiltViewModel()
        val userViewModel: UserViewModel = hiltViewModel()
        val locationViewModel: LiveLocationViewModel = hiltViewModel()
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

        val inboxViewModel: InboxViewModel = hiltViewModel(
            parentEntry
        )

        val locationViewModel: LiveLocationViewModel = hiltViewModel(
            parentEntry
        )

        ChatListScreen(
            inboxViewModel = inboxViewModel,
            locationViewModel = locationViewModel,
            navController = navController,
            pendingChatId = pendingChatId,
            onPendingChatNavigated = onPendingChatNavigated,
            voicePlayerManager = voicePlayerManager,
            videoPlayerManager = videoPlayerManager,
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

    composable(
        route = Screen.LiveLocation.route,
        arguments = listOf(
            navArgument("chatId") { type = NavType.StringType },
            navArgument("myUserId") { type = NavType.StringType },
            navArgument("friendUserId") { type = NavType.StringType },
            navArgument("myAvatar") {
                type = NavType.StringType
                defaultValue = ""
            },
            navArgument("friendAvatar") {
                type = NavType.StringType
                defaultValue = ""
            }
        )
    ) { backStackEntry ->
        val liveLocationViewModel: LiveLocationViewModel = hiltViewModel(backStackEntry)
        val chatViewModel: ChatViewModel = hiltViewModel(backStackEntry)
        val chatId = backStackEntry.arguments?.getString("chatId") ?: ""
        val myUserId = backStackEntry.arguments?.getString("myUserId") ?: ""
        val friendUserId = backStackEntry.arguments?.getString("friendUserId") ?: ""
        val myAvatarUrl = backStackEntry.arguments?.getString("myAvatar")?.takeIf { it.isNotEmpty() }
        val friendAvatarUrl = backStackEntry.arguments?.getString("friendAvatar")?.takeIf { it.isNotEmpty() }

        LiveLocationScreen(
            chatId = chatId,
            myUserId = myUserId,
            friendUserId = friendUserId,
            viewModel = liveLocationViewModel,
            chatViewModel = chatViewModel,
            myAvatarUrl = myAvatarUrl ?: "",
            friendAvatarUrl = friendAvatarUrl ?: "",
            onDismiss = {},
            myName = "123"
        )
    }

}