package org.umn.iconic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.umn.iconic.navigation.AppScreen
import org.umn.iconic.navigation.AuthScreen
import org.umn.iconic.navigation.SubScreen
import org.umn.iconic.screens.authentication.LoginScreen
import org.umn.iconic.screens.authentication.SignupScreen
import org.umn.iconic.screens.chat.ChatRootScreen
import org.umn.iconic.screens.main.MainPageScreen
import org.umn.iconic.screens.maps.MapsScreen
import org.umn.iconic.screens.profile.ProfileScreen
import org.umn.iconic.screens.settings.SettingsScreen
import org.umn.iconic.ui.theme.IconicTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // ── State Autentikasi ─────────────────────────────
            var isLoggedIn by remember { mutableStateOf(false) }
            var currentAuthScreen by remember { mutableStateOf<AuthScreen>(AuthScreen.Login) }

            // ── State Aplikasi ────────────────────────────────
            var isDarkModeEnabled by remember { mutableStateOf(false) }
            var isGpsBlurEnabled by remember { mutableStateOf(true) }
            var showSettings by remember { mutableStateOf(false) }

            IconicTheme(darkTheme = isDarkModeEnabled) {
                if (!isLoggedIn) {
                    // 1. Tampilkan Flow Auth jika belum login
                    when (currentAuthScreen) {
                        AuthScreen.Login -> LoginScreen(
                            onLoginSuccess = { isLoggedIn = true },
                            onNavigateToSignup = { currentAuthScreen = AuthScreen.SignUp }
                        )
                        AuthScreen.SignUp -> SignupScreen(
                            onSignupSuccess = { isLoggedIn = true },
                            onNavigateToLogin = { currentAuthScreen = AuthScreen.Login }
                        )
                    }
                } else {
                    // 2. Tampilkan Layar Utama jika sudah login
                    if (showSettings) {
                        SettingsScreen(
                            isDarkModeEnabled = isDarkModeEnabled,
                            onDarkModeChanged = { isDarkModeEnabled = it },
                            isGpsBlurEnabled = isGpsBlurEnabled,
                            onGpsBlurChanged = { isGpsBlurEnabled = it },
                            onBack = { showSettings = false }
                        )
                    } else {
                        MainAppShell(
                            isDarkModeEnabled = isDarkModeEnabled,
                            onDarkModeChanged = { isDarkModeEnabled = it },
                            isGpsBlurEnabled = isGpsBlurEnabled,
                            onOpenSettings = { showSettings = true }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MainAppShell(
    isDarkModeEnabled: Boolean,
    onDarkModeChanged: (Boolean) -> Unit,
    isGpsBlurEnabled: Boolean,
    onOpenSettings: () -> Unit
) {
    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.MainPages) }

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
                        selected = currentScreen == screen,
                        onClick = { currentScreen = screen }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(Modifier.padding(innerPadding).fillMaxSize()) {
            when (currentScreen) {
                AppScreen.MainPages -> MainPageScreen()
                AppScreen.Maps      -> MapsScreen(
                    isGpsBlurEnabled = isGpsBlurEnabled,
                    onOpenChat = { /* TODO: cross-tab nav */ },
                    onOpenProfile = { /* TODO: cross-tab nav */ }
                )
                AppScreen.Chat      -> ChatRootScreen()
                AppScreen.Profile   -> ProfileScreen(
                    isDarkModeEnabled = isDarkModeEnabled,
                    onDarkModeChanged = onDarkModeChanged,
                    onOpenSettings = onOpenSettings
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MainAppShellPreview() {
    IconicTheme {
        MainAppShell(
            isDarkModeEnabled = false,
            onDarkModeChanged = {},
            isGpsBlurEnabled = true,
            onOpenSettings = {}
        )
    }
}