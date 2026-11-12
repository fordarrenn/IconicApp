package org.umn.iconic.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.umn.iconic.screens.chat.ChatListScreen
import org.umn.iconic.screens.chat.ChatRoomScreen

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "chat_list"
    ) {

        composable("chat_list") {
            ChatListScreen(
                onChatClick = { userName ->
                    navController.navigate("chat_room/$userName")
                }
            )
        }


        composable(
            route = "chat_room/{userName}",
            arguments = listOf(navArgument("userName") { type = NavType.StringType })
        ) { backStackEntry ->
            val userName = backStackEntry.arguments?.getString("userName") ?: ""

            ChatRoomScreen(
                userName = userName,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
    }
}