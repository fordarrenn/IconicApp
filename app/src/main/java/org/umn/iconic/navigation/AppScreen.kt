package org.umn.iconic.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector

sealed class AppScreen(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    object Maps: AppScreen(
        "maps",
        "Explore Map",
        Icons.Default.Explore
    )
    object MainPages: AppScreen(
        "main",
        "Flash Match",
        Icons.Default.Home
    )
    object Chat: AppScreen(
        "chat",
        "Chat",
        Icons.Default.ChatBubble
    )
    object Profile: AppScreen(
        "profile",
        "Profile",
        Icons.Default.Person
    )
}

sealed class AuthScreen(val route: String) {
    object Login: AuthScreen("login")
    object SignUp: AuthScreen("signup")
}

sealed class SubScreen(val route: String) {
    object Settings : SubScreen("settings")
    object Notifications : SubScreen("notifications")
    object UserProfile : SubScreen("user_profile/{userId}") {
        fun createRoute(userId: String) = "user_profile/$userId"
    }
}
