package org.umn.iconic.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import org.umn.iconic.screens.chat.ChatListScreen
import org.umn.iconic.screens.main.MainPageScreen
import org.umn.iconic.screens.maps.MapsScreen
import org.umn.iconic.screens.profile.ProfileScreen

@Composable
fun MainScreenWithBottomBar(
    rootNavController: NavHostController,
    appNavigator: AppNavigator,
    isGpsBlurEnabled: Boolean,
    isDarkModeEnabled: Boolean,
    onDarkModeChanged: (Boolean) -> Unit
) {
    val tabNavController = rememberNavController()

    val tabs = listOf(
        AppScreen.MainPages,
        AppScreen.Maps,
        AppScreen.Chat,
        AppScreen.Profile
    )

    Scaffold(
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by tabNavController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                tabs.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = currentRoute == screen.route,
                        onClick = {
                            if (currentRoute != screen.route) {
                                tabNavController.navigate(screen.route) {
                                    popUpTo(tabNavController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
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
            NavHost(
                navController = tabNavController,
                startDestination = AppScreen.MainPages.route
            ) {
                composable(AppScreen.MainPages.route) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        MainPageScreen(
                            onNavigateToChat = { targetName, roomId ->
                                appNavigator.navigateTo("chat_room/$targetName/$roomId")
                            },
                            onOpenNotifications = {
                                appNavigator.navigateTo(SubScreen.Notifications.route)
                            },
                            onOpenOwnProfile = {
                                tabNavController.navigate(AppScreen.Profile.route) {
                                    popUpTo(tabNavController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenOtherProfile = { userId ->
                                appNavigator.navigateTo(SubScreen.UserProfile.createRoute(userId))
                            }
                        )
                    }
                }
                composable(AppScreen.Maps.route) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        MapsScreen(
                            isGpsBlurEnabled = isGpsBlurEnabled,
                            onOpenChat = { userName, chatRoomId ->
                                appNavigator.navigateTo("chat_room/$userName/$chatRoomId")
                            },
                            onOpenProfile = {
                                // UBAH BAGIAN INI AGAR SAMA DENGAN MAINPAGE
                                tabNavController.navigate(AppScreen.Profile.route) {
                                    popUpTo(tabNavController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
                composable(AppScreen.Chat.route) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        ChatListScreen(
                            onChatClick = { targetUser, chatRoomId ->
                                appNavigator.navigateTo("chat_room/$targetUser/$chatRoomId")
                            },
                            onOpenNotifications = {
                                appNavigator.navigateTo(SubScreen.Notifications.route)
                            }
                        )
                    }
                }
                composable(AppScreen.Profile.route) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        ProfileScreen(
                            isDarkModeEnabled = isDarkModeEnabled,
                            onDarkModeChanged = onDarkModeChanged,
                            onOpenSettings = { appNavigator.navigateTo(SubScreen.Settings.route) }
                        )
                    }
                }
            }
        }
    }
}