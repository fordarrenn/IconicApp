package org.umn.iconic.screens.chat

import androidx.compose.runtime.Composable
import org.umn.iconic.navigation.AppNavGraph

@Composable
fun ChatRootScreen(
    onOpenChat: (String) -> Unit = {},
    onBack: () -> Unit = {}
) {

    AppNavGraph()
}