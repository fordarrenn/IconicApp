package org.umn.iconic

import android.annotation.SuppressLint
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.umn.iconic.navigation.AppScreen
import org.umn.iconic.navigation.AuthScreen
import org.umn.iconic.screens.authentication.LoginScreen
import org.umn.iconic.screens.authentication.SignupScreen
import org.umn.iconic.screens.chat.ChatRootScreen
import org.umn.iconic.screens.main.MainPageScreen
import org.umn.iconic.screens.maps.MapsScreen
import org.umn.iconic.screens.profile.ProfileScreen
import org.umn.iconic.screens.settings.SettingsScreen
import org.umn.iconic.ui.theme.IconicTheme
import org.umn.iconic.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IconicTheme(darkTheme = viewModel.isDarkModeEnabled) {
                if (!viewModel.isLoggedIn) {
                    when (viewModel.currentAuthScreen) {
                        AuthScreen.Login -> LoginScreen(
                            onLoginSuccess = { viewModel.loginSuccess() },
                            onNavigateToSignup = { viewModel.navigateToAuth(AuthScreen.SignUp) }
                        )
                        AuthScreen.SignUp -> SignupScreen(
                            onSignupSuccess = { viewModel.navigateToAuth(AuthScreen.Login) },
                            onNavigateToLogin = { viewModel.navigateToAuth(AuthScreen.Login) }
                        )
                    }
                } else {
                    if (viewModel.showSettings) {
                        SettingsScreen(
                            isDarkModeEnabled = viewModel.isDarkModeEnabled,
                            onDarkModeChanged = { viewModel.updateDarkMode(it) }, // Diubah ke updateDarkMode
                            isGpsBlurEnabled = viewModel.isGpsBlurEnabled,
                            onGpsBlurChanged = { viewModel.updateGpsBlur(it) }, // Diubah ke updateGpsBlur
                            onBack = { viewModel.updateShowSettings(false) } // Diubah ke updateShowSettings
                        )
                    } else {
                        MainAppShell(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun MainAppShell(viewModel: MainViewModel) {
    val tabs = listOf(
        AppScreen.MainPages,
        AppScreen.Maps,
        AppScreen.Chat,
        AppScreen.Profile
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                tabs.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = viewModel.currentScreen == screen,
                        onClick = { viewModel.updateCurrentScreen(screen) } // Diubah ke updateCurrentScreen
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(Modifier.padding(innerPadding).fillMaxSize()) {
            when (viewModel.currentScreen) {
                AppScreen.MainPages -> MainPageScreen()
                AppScreen.Maps      -> MapsScreen(
                    isGpsBlurEnabled = viewModel.isGpsBlurEnabled,
                    onOpenChat = { /* TODO: cross-tab nav */ },
                    onOpenProfile = { /* TODO: cross-tab nav */ }
                )
                AppScreen.Chat      -> ChatRootScreen()
                AppScreen.Profile   -> ProfileScreen(
                    isDarkModeEnabled = viewModel.isDarkModeEnabled,
                    onDarkModeChanged = { viewModel.updateDarkMode(it) }, // Diubah ke updateDarkMode
                    onOpenSettings = { viewModel.updateShowSettings(true) } // Diubah ke updateShowSettings
                )
            }
        }
    }
}

@SuppressLint("ViewModelConstructorInComposable")
@Preview(showBackground = true)
@Composable
private fun MainAppShellPreview() {
    IconicTheme {
        MainAppShell(viewModel = MainViewModel())
    }
}