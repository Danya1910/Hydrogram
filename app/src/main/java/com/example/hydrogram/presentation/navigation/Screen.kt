package com.example.hydrogram.presentation.navigation

sealed interface Screen {

    val route: String

    data object PhoneRegistration : Screen {
        override val route = "PhoneRegistration"
    }

    data object EmailRegistration : Screen {
        override val route = "EmailRegistration"
    }

    data object NameInput : Screen {
        override val route = "NameInput"
    }

    data object PasswordInput : Screen {
        override val route = "PasswordInput"
    }

    data object Contacts : Screen {
        override val route = "Contacts"
    }

    data object ChatList : Screen {
        override val route = "Chats"
    }

    data object Settings : Screen {
        override val route = "Settings"
    }

    data object Chat : Screen {
        override val route = "Chat/{id}?messageId={messageId}"

        fun createRoute(id: String, messageId: String? = null): String {
            return if (!messageId.isNullOrEmpty()) {
                "Chat/$id?messageId=$messageId"
            } else {
                "Chat/$id"
            }
        }
    }


    data object UserProfile : Screen {
        override val route = "User_Profile/{id}"

        fun createRoute(id: String): String {
            return "User_Profile/$id"
        }
    }

    data object ChangeUserData : Screen {
        override val route = "Change_User_Data"
    }

    data object LiveLocation : Screen {
        override val route =
            "Live_Location/{chatId}/{myUserId}/{friendUserId}?myAvatar={myAvatar}&friendAvatar={friendAvatar}"

        fun createRoute(
            chatId: String,
            myUserId: String,
            friendUserId: String,
            myAvatarUrl: String?,
            friendAvatarUrl: String?,
        ): String {
            val encodedMyAvatar = android.net.Uri.encode(myAvatarUrl ?: "")
            val encodedFriendAvatar = android.net.Uri.encode(friendAvatarUrl ?: "")
            return "Live_Location/$chatId/$myUserId/$friendUserId?myAvatar=$encodedMyAvatar&friendAvatar=$encodedFriendAvatar"
        }
    }


}