package org.umn.iconic.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.iconic.screens.authentication.LoginScreen
import org.umn.iconic.screens.authentication.SignupScreen
import org.umn.iconic.screens.settings.SettingsScreen
import org.umn.iconic.screens.chat.ChatRoomScreen
import org.umn.iconic.viewmodel.MainViewModel

@Composable
fun AppNavGraph(
    viewModel: MainViewModel = viewModel()
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = AuthScreen.Login.route
    ) {
        // 1. Rute Autentikasi
        composable(AuthScreen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(AppScreen.MainPages.route) {
                        popUpTo(AuthScreen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToSignup = { navController.navigate(AuthScreen.SignUp.route) }
            )
        }

        composable(AuthScreen.SignUp.route) {
            SignupScreen(
                onSignupSuccess = { navController.popBackStack() },
                onNavigateToLogin = { navController.popBackStack() }
            )
        }

        // 2. Rute Menu Utama (Mengirim parameter sesuai fungsi MainScreenWithBottomBar aslimu)
        composable(AppScreen.MainPages.route) {
            MainScreenWithBottomBar(
                rootNavController = navController,
                isGpsBlurEnabled = viewModel.isGpsBlurEnabled,
                isDarkModeEnabled = viewModel.isDarkModeEnabled,
                onDarkModeChanged = { viewModel.updateDarkMode(it) }
            )
        }

        // 3. Rute Sub-Screen (Settings)
        composable(SubScreen.Settings.route) {
            SettingsScreen(
                isDarkModeEnabled = viewModel.isDarkModeEnabled,
                isGpsBlurEnabled = viewModel.isGpsBlurEnabled,
                onBack = { navController.popBackStack() },
                onDarkModeChanged = { viewModel.updateDarkMode(it) },
                onGpsBlurChanged = { viewModel.updateGpsBlur(it) }
            )
        }

        // 4. Rute Detail Chat Room
        composable(
            route = "chat_room/{userName}",
            arguments = listOf(navArgument("userName") { type = NavType.StringType })
        ) { backStackEntry ->
            val userName = backStackEntry.arguments?.getString("userName") ?: ""
            ChatRoomScreen(
                userName = userName,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}