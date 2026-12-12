package org.umn.iconic.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import org.umn.iconic.navigation.AuthScreen
import org.umn.iconic.navigation.AppScreen

class MainViewModel : ViewModel() {
    var isLoggedIn by mutableStateOf(false)
        private set
    var currentAuthScreen by mutableStateOf<AuthScreen>(AuthScreen.Login)
        private set

    var isDarkModeEnabled by mutableStateOf(false)
        private set
    var isGpsBlurEnabled by mutableStateOf(true)
        private set
    var showSettings by mutableStateOf(false)
        private set

    var currentScreen by mutableStateOf<AppScreen>(AppScreen.MainPages)
        private set

    fun loginSuccess() { isLoggedIn = true }
    fun navigateToAuth(screen: AuthScreen) { currentAuthScreen = screen }

    fun updateDarkMode(enabled: Boolean) { isDarkModeEnabled = enabled }
    fun updateGpsBlur(enabled: Boolean) { isGpsBlurEnabled = enabled }
    fun updateShowSettings(show: Boolean) { showSettings = show }
    fun updateCurrentScreen(screen: AppScreen) { currentScreen = screen }
}