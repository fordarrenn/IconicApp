package org.umn.iconic.screens.chat

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable

@Composable
fun ChatRootScreen(
    onOpenChat: (String) -> Unit = {},
    onBack: () -> Unit = {}
) {
    var activeUser by rememberSaveable { mutableStateOf<String?>(null) }

    if (activeUser == null) {
        ChatListScreen(onChatClick = { activeUser = it })
    } else {
        ChatRoomScreen(
            userName = activeUser!!,
            onBackClick = { activeUser = null }
        )
    }
}