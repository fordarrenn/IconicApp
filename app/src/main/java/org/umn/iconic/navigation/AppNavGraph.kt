package org.umn.iconic.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.umn.iconic.screens.authentication.LoginScreen
import org.umn.iconic.screens.authentication.SignupScreen
import org.umn.iconic.screens.chat.ChatRoomScreen
import org.umn.iconic.screens.settings.SettingsScreen
import org.umn.iconic.viewmodel.MainViewModel
import io.github.jan.supabase.gotrue.auth
import org.umn.iconic.network.SupabaseNetwork

@Composable
fun AppNavGraph(
    viewModel: MainViewModel = viewModel()
) {
    val navController = rememberNavController()
    // INI DIA: Kita panggil AppNavigator yang dibuat temanmu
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
                    // Gunakan fungsi dari AppNavigator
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
                appNavigator = appNavigator, // Kirim appNavigator ke MainScreenWithBottomBar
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