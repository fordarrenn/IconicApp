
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

            var isLoggedIn by remember {
                mutableStateOf(false)
            }

            var currentAuthScreen by remember {
                mutableStateOf<AuthScreen>(AuthScreen.Login)
            }

            // Preserve the email entered during registration.
            var loginPrefillEmail by remember {
                mutableStateOf("")
            }

            var isDarkModeEnabled by remember {
                mutableStateOf(false)
            }

            var isGpsBlurEnabled by remember {
                mutableStateOf(true)
            }

            var showSettings by remember {
                mutableStateOf(false)
            }

            IconicTheme(darkTheme = isDarkModeEnabled) {

                if (!isLoggedIn) {

                    when (currentAuthScreen) {

                        AuthScreen.Login -> LoginScreen(

                            initialEmail = loginPrefillEmail,

                            onLoginSuccess = {
                                isLoggedIn = true
                            },

                            onNavigateToSignup = {
                                currentAuthScreen = AuthScreen.SignUp
                            }
                        )

                        AuthScreen.SignUp -> SignupScreen(

                            onSignupSuccess = { registeredEmail ->

                                loginPrefillEmail = registeredEmail

                                currentAuthScreen = AuthScreen.Login
                            },

                            onNavigateToLogin = {
                                currentAuthScreen = AuthScreen.Login
                            }
                        )
                    }

                } else {

                    if (showSettings) {

                        SettingsScreen(
                            isDarkModeEnabled = isDarkModeEnabled,

                            onDarkModeChanged = {
                                isDarkModeEnabled = it
                            },

                            isGpsBlurEnabled = isGpsBlurEnabled,

                            onGpsBlurChanged = {
                                isGpsBlurEnabled = it
                            },

                            onBack = {
                                showSettings = false
                            }
                        )

                    } else {

                        MainAppShell(
                            isDarkModeEnabled = isDarkModeEnabled,

                            onDarkModeChanged = {
                                isDarkModeEnabled = it
                            },

                            isGpsBlurEnabled = isGpsBlurEnabled,

                            onOpenSettings = {
                                showSettings = true
                            }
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

    var currentScreen by remember {
        mutableStateOf<AppScreen>(AppScreen.MainPages)
    }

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
                        icon = {
                            Icon(
                                screen.icon,
                                contentDescription = screen.title
                            )
                        },

                        label = {
                            Text(screen.title)
                        },

                        selected = currentScreen == screen,

                        onClick = {
                            currentScreen = screen
                        }
                    )
                }
            }
        }

    ) { innerPadding ->

        Box(
            Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {

            when (currentScreen) {

                AppScreen.MainPages -> MainPageScreen()

                AppScreen.Maps -> MapsScreen(
                    isGpsBlurEnabled = isGpsBlurEnabled,

                    onOpenChat = {
                        // TODO: cross-tab navigation
                    },

                    onOpenProfile = {
                        // TODO: cross-tab navigation
                    }
                )

                AppScreen.Chat -> ChatRootScreen()

                AppScreen.Profile -> ProfileScreen(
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
