package org.umn.iconic.screens.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.umn.iconic.data.Message
import org.umn.iconic.network.SupabaseNetwork
import java.time.Instant
import java.util.UUID

class ChatRoomViewModel(
    private val chatRoomId: String
) : ViewModel() {

    private val supabase = SupabaseNetwork.client

    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var channel: RealtimeChannel? = null

    var currentStatus by mutableStateOf<String?>(null)
        private set

    init {
        fetchInitialMessages()
        listenForIncomingMessages()
    }

    private fun fetchInitialMessages() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = supabase.postgrest["messages"]
                    .select {
                        filter { eq("chat_room_id", chatRoomId) }
                        order("created_at", Order.ASCENDING)
                    }
                val msgs = result.decodeList<Message>()
                _messages.value = msgs
                // Ambil status dari pesan terakhir
                currentStatus = msgs.lastOrNull()?.status ?: "pending"

            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun listenForIncomingMessages() {
        channel = supabase.channel("room_$chatRoomId")

        val changeFlow = channel!!.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = "messages"
            filter("chat_room_id", FilterOperator.EQ, chatRoomId)
        }

        viewModelScope.launch {
            changeFlow.collect { action ->
                val newMessage = action.decodeRecord<Message>()
                _messages.value = _messages.value + newMessage
                if (newMessage.status != null) currentStatus = newMessage.status
            }
        }

        viewModelScope.launch {
            channel!!.subscribe(blockUntilSubscribed = true)
        }
    }

    fun sendMessage(text: String, currentUserId: String) {
        if (text.isBlank()) return

        viewModelScope.launch {
            try {
                val newMessage = Message(
                    id = UUID.randomUUID().toString(),
                    chatRoomId = chatRoomId,
                    senderId = currentUserId,
                    content = text.trim(),
                    createdAt = Instant.now().toString(),
                    status = "accepted"
                )
                supabase.postgrest["messages"].insert(newMessage)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun acceptChat() {
        viewModelScope.launch {
            try {
                // 1. Update database
                supabase.postgrest["messages"].update(
                    { set("status", "accepted") }
                ) {
                    filter { eq("chat_room_id", chatRoomId) }
                }

                // 2. TUNGGU 1 DETIK AGAR DATABASE SELESAI MEMPROSES
                kotlinx.coroutines.delay(1000)

                // 3. Baru hilangkan tombol di layar
                currentStatus = "accepted"
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch {
            channel?.let { supabase.realtime.removeChannel(it) }
        }
    }
}

class ChatRoomViewModelFactory(
    private val chatRoomId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChatRoomViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ChatRoomViewModel(chatRoomId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}