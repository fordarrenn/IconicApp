package org.umn.iconic.screens.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

class ChatRoomViewModel : ViewModel() {
    var messageInput by mutableStateOf("")
        private set

    fun updateMessageInput(input: String) {
        messageInput = input
    }

    fun sendMessage() {
        if (messageInput.isBlank()) return
        // TODO: Tambahkan logika pengiriman pesan ke database/list pesan di sini
        messageInput = "" // Reset input setelah dikirim
    }
}