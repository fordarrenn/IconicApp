package org.umn.iconic.screens.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.umn.iconic.data.Message
import org.umn.iconic.network.SupabaseNetwork
import java.time.Instant
import java.util.UUID

class ChatRoomViewModel(private val chatRoomId: String) : ViewModel() {

    private val supabase = SupabaseNetwork.client

    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var channel: io.github.jan.supabase.realtime.RealtimeChannel? = null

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
                        filter {
                            eq("chat_room_id", chatRoomId)
                        }
                        order("created_at", io.github.jan.supabase.postgrest.query.Order.ASCENDING)
                    }
                val fetchedMessages = result.decodeList<Message>()
                _messages.value = fetchedMessages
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

        changeFlow
            .onEach { action ->
                val newMessage = action.decodeRecord<Message>()
                // Prevent duplicates if the sender already manually added it, though usually you just rely on realtime
                _messages.update { current -> current + newMessage }
            }
            .launchIn(viewModelScope) // MUST use launchIn, not collect

        // Subscribe AFTER launching the flow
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
                    content = text,
                    createdAt = Instant.now().toString()
                )
                supabase.postgrest["messages"].insert(newMessage)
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

// Factory to pass the chatRoomId to the ViewModel
class ChatRoomViewModelFactory(private val chatRoomId: String) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChatRoomViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ChatRoomViewModel(chatRoomId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}