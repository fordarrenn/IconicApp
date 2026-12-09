package org.umn.iconic.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.jan.supabase.gotrue.auth
import org.umn.iconic.network.SupabaseNetwork
import org.umn.iconic.screens.authentication.LoginScreen
import org.umn.iconic.screens.authentication.SignupScreen
import org.umn.iconic.screens.chat.ChatRoomScreen
import org.umn.iconic.screens.chat.getChatRoomId
import org.umn.iconic.screens.notifications.NotificationScreen
import org.umn.iconic.screens.profile.ProfileScreen
import org.umn.iconic.screens.settings.SettingsScreen
import org.umn.iconic.viewmodel.MainViewModel

@Composable
fun AppNavGraph(
    viewModel: MainViewModel = viewModel()
) {
    val navController = rememberNavController()
    val appNavigator = rememberAppNavigator(navController)
    val loginRouteWithArg = "${AuthScreen.Login.route}?email={email}"

    NavHost(
        navController = navController,
        startDestination = loginRouteWithArg
    ) {
        composable(
            route = loginRouteWithArg,
            arguments = listOf(
                navArgument("email") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val prefilledEmail = backStackEntry.arguments?.getString("email").orEmpty()

            LoginScreen(
                initialEmail = prefilledEmail,
                onLoginSuccess = {
                    appNavigator.navigateToMainAfterAuth()
                },
                onNavigateToSignup = {
                    appNavigator.navigateTo(AuthScreen.SignUp.route)
                }
            )
        }

        composable(AuthScreen.SignUp.route) {
            SignupScreen(
                onSignupSuccess = { registeredEmail ->
                    val encodedEmail = Uri.encode(registeredEmail)
                    appNavigator.navigateTo("${AuthScreen.Login.route}?email=$encodedEmail")
                },
                onNavigateToLogin = {
                    appNavigator.back()
                }
            )
        }

        composable(AppScreen.MainPages.route) {
            MainScreenWithBottomBar(
                rootNavController = navController,
                appNavigator = appNavigator,
                isGpsBlurEnabled = viewModel.isGpsBlurEnabled,
                isDarkModeEnabled = viewModel.isDarkModeEnabled,
                onDarkModeChanged = { viewModel.updateDarkMode(it) }
            )
        }

        composable(SubScreen.Settings.route) {
            SettingsScreen(
                isDarkModeEnabled = viewModel.isDarkModeEnabled,
                isGpsBlurEnabled = viewModel.isGpsBlurEnabled,
                onBack = { appNavigator.back() },
                onDarkModeChanged = { viewModel.updateDarkMode(it) },
                onGpsBlurChanged = { viewModel.updateGpsBlur(it) },
                onLogout = {
                    appNavigator.logout()
                }
            )
        }

        composable(SubScreen.Notifications.route) {
            NotificationScreen(
                onNotificationClick = { notification ->
                    if (notification.referenceId != null && notification.type == "chat") {
                        appNavigator.navigateTo("chat_room/Chat/${notification.referenceId}")
                    }
                }
            )
        }

        composable(
            route = SubScreen.UserProfile.route,
            arguments = listOf(
                navArgument("userId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId") ?: ""
            val currentUserId = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: ""

            ProfileScreen(
                isDarkModeEnabled = viewModel.isDarkModeEnabled,
                onDarkModeChanged = { viewModel.updateDarkMode(it) },
                onOpenSettings = { appNavigator.navigateTo(SubScreen.Settings.route) },
                targetUserId = userId,
                onOpenChat = { targetUser ->
                    val roomId = getChatRoomId(currentUserId, targetUser)
                    appNavigator.navigateTo("chat_room/User/$roomId")
                }
            )
        }

        composable(
            route = "chat_room/{userName}/{chatRoomId}",
            arguments = listOf(
                navArgument("userName") { type = NavType.StringType },
                navArgument("chatRoomId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val userName = backStackEntry.arguments?.getString("userName") ?: ""
            val chatRoomId = backStackEntry.arguments?.getString("chatRoomId") ?: ""
            val currentUserId = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: ""

            ChatRoomScreen(
                userName = userName,
                onBackClick = { appNavigator.back() },
                chatRoomId = chatRoomId,
                currentUserId = currentUserId
            )
        }
    }
}
