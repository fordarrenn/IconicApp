package org.umn.iconic.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

// TEST NAVIGATOR ONLY WILL BE REPLACED
class AppNavigator(initial: Any) {
    var current by mutableStateOf(initial)
        private set

    fun navigate(to: Any) { current = to }
    fun back() { current = AppScreen.MainPages }
}

@Composable
fun rememberNavigator(initial: Any): AppNavigator =
    remember { AppNavigator(initial) }