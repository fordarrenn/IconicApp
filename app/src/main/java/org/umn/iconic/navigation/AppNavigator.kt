package org.umn.iconic.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController

class AppNavigator(val navController: NavHostController) {

    // Navigasi standar antar halaman
    fun navigateTo(route: String) {
        navController.navigate(route)
    }

    // Navigasi khusus Bottom Navigation Bar (Maps, MainPages, Chat, Profile)
    fun navigateToTab(screen: AppScreen) {
        navController.navigate(screen.route) {
            popUpTo(AppScreen.MainPages.route) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Navigasi setelah Login/SignUp berhasil (menghapus halaman Auth dari riwayat back)
    fun navigateToMainAfterAuth() {
        navController.navigate(AppScreen.MainPages.route) {
            popUpTo(AuthScreen.Login.route) { inclusive = true }
        }
    }

    // Navigasi Logout (menghapus semua riwayat halaman dan kembali ke Login)
    fun logout() {
        navController.navigate(AuthScreen.Login.route) {
            popUpTo(0) { inclusive = true }
        }
    }

    // Kembali ke halaman sebelumnya
    fun back() {
        navController.popBackStack()
    }
}

@Composable
fun rememberAppNavigator(
    navController: NavHostController = rememberNavController()
): AppNavigator = remember(navController) {
    AppNavigator(navController)
}