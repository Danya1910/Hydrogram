package com.example.hydrogram.presentation.screens

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.hydrogram.presentation.navigation.Screen
import com.example.hydrogram.presentation.util.VoicePlayerManager
import com.example.hydrogram.presentation.widgets.BottomBar


@RequiresApi(Build.VERSION_CODES.S)
@Composable
fun AppNavigation(
    rootNavController: NavHostController,
    voicePlayerManager: VoicePlayerManager,
) {

    val voiceState by voicePlayerManager.state.collectAsStateWithLifecycle()
    val navBackStackEntry by rootNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = if(
        currentDestination?.hasRoute<Screen.UserProfile>() == true ||
        currentDestination?.hasRoute<Screen.ChangeUserData>() == true ||
        currentDestination?.hasRoute<Screen.Chat>() == true ||
        currentDestination?.hasRoute<Screen.PhoneRegistration>() == true
    ) false else {
        true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        NavHost(
            navController = rootNavController,
            startDestination = Screen.ChatList,
            modifier = Modifier
                .fillMaxSize()
        ) {

            composable<Screen.Contacts> {
                ContactsScreen(
                    searchViewModel = TODO(),
                    navController = TODO()
                )
            }

            composable<Screen.ChatList> {
                ChatListScreen(
                    inboxViewModel = TODO(),
                    navController = TODO(),
                    pendingChatId = TODO(),
                    onPendingChatNavigated = TODO()
                ) 
            }

            composable<Screen.Settings> {
                SettingsScreen(
                    userViewModel = TODO(),
                    navController = TODO()
                )
            }

            composable<Screen.Chat> {
                ChatScreen(
                    navController = TODO(),
                    chatViewModel = TODO(),
                    userViewModel = TODO(),
                    penpalId = TODO()
                )
            }
            composable<Screen.UserProfile> {
                UserProfileScreen(
                    userViewModel = TODO(),
                    chatViewModel = TODO(),
                    navController = TODO(),
                    userId = TODO()
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
        ) {
            BottomBar(
                navController = TODO(),
                unreadCount = TODO()
            )
        }

    }

}