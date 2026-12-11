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
import org.umn.iconic.screens.authentication.AuthViewModel
import org.umn.iconic.screens.authentication.LoginScreen
import org.umn.iconic.screens.authentication.SignupScreen
import org.umn.iconic.screens.chat.ChatRoomScreen
import org.umn.iconic.screens.chat.getChatRoomId
import org.umn.iconic.screens.notifications.NotificationScreen
import org.umn.iconic.screens.profile.OtherUserProfileScreen
import org.umn.iconic.screens.settings.SettingsScreen
import org.umn.iconic.viewmodel.MainViewModel

@Composable
fun AppNavGraph(
    viewModel: MainViewModel = viewModel()
) {
    val navController = rememberNavController()
    val appNavigator = rememberAppNavigator(navController)
    val loginRouteWithArg = "${AuthScreen.Login.route}?email={email}"

    // PANGGIL AUTH VIEWMODEL UNTUK CEK SESI
    val authViewModel: AuthViewModel = viewModel()
    val isLoggedIn = authViewModel.isUserLoggedIn()

    // TENTUKAN HALAMAN AWAL
    val startDest = if (isLoggedIn) AppScreen.MainPages.route else loginRouteWithArg

    NavHost(
        navController = navController,
        startDestination = startDest // <-- PAKAI START DEST YANG BARU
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
                    // HAPUS SESI SAAT LOGOUT (OPSIONAL, TAPI DISARANKAN)
                    // authViewModel.clearLoginSession()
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
                },
                onBack = { appNavigator.back() }
            )
        }

        composable(
            route = SubScreen.UserProfile.route,
            arguments = listOf(
                navArgument("userId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId").orEmpty()
            val currentUserId = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: ""

            OtherUserProfileScreen(
                targetUserId = userId,
                onBack = { appNavigator.back() },
                onOpenChat = { targetName, roomId ->
                    val resolvedRoomId = if (roomId.isNotBlank()) {
                        roomId
                    } else if (currentUserId.isNotBlank() && userId.isNotBlank()) {
                        getChatRoomId(currentUserId, userId)
                    } else {
                        userId
                    }
                    appNavigator.navigateTo("chat_room/$targetName/$resolvedRoomId")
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
                currentUserId = currentUserId,
                onOpenUserProfile = { userId ->
                    appNavigator.navigateTo(SubScreen.UserProfile.createRoute(userId))
                }
            )
        }
    }
}