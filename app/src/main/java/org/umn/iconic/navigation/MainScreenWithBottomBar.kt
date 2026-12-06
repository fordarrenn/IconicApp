package org.umn.iconic.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import org.umn.iconic.screens.main.MainPageScreen
import org.umn.iconic.screens.maps.MapsScreen
import org.umn.iconic.screens.chat.ChatListScreen
import org.umn.iconic.screens.profile.ProfileScreen

@Composable
fun MainScreenWithBottomBar(
    rootNavController: NavHostController,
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
        Box(Modifier.padding(innerPadding).fillMaxSize()) {
            // NavHost khusus di dalam area tab bawah dengan Surface background dinamis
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
                                // Sesuaikan format rute dengan yang dipakai MapsScreen temanmu
                                rootNavController.navigate("chat_room/$targetName/$roomId")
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
                                // Navigate with BOTH variables
                                rootNavController.navigate("chat_room/$userName/$chatRoomId")
                            },
                            onOpenProfile = {
                                tabNavController.navigate(AppScreen.Profile.route)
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
                                // Navigate with BOTH variables
                                rootNavController.navigate("chat_room/$targetUser/$chatRoomId")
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
                            onOpenSettings = { rootNavController.navigate(SubScreen.Settings.route) }
                        )
                    }
                }
            }
        }
    }
}