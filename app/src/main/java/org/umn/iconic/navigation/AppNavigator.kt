package org.umn.iconic.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

// Navigator ini disimpan untuk referensi screen/fitur lain jika dibutuhkan
class AppNavigator(initial: Any) {
    var current by mutableStateOf(initial)
        private set

    fun navigate(to: Any) {
        current = to
    }

    fun back() {
        // kembali ke screen sebelumnya
    }
}

@Composable
fun rememberNavigator(initial: Any): AppNavigator =
    remember { AppNavigator(initial) }