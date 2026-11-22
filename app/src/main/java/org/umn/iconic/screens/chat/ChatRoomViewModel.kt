package org.umn.iconic.screens.chat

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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.umn.iconic.data.Message
import org.umn.iconic.data.MessageDao
import org.umn.iconic.data.toEntity
import org.umn.iconic.data.toMessage
import org.umn.iconic.network.SupabaseNetwork
import java.time.Instant
import java.util.UUID

class ChatRoomViewModel(
    private val chatRoomId: String,
    private val messageDao: MessageDao
) : ViewModel() {

    private val supabase = SupabaseNetwork.client

    val messages: StateFlow<List<Message>> = messageDao
        .getMessagesByRoom(chatRoomId)
        .map { entities -> entities.map { it.toMessage() } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var channel: RealtimeChannel? = null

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
                        order("created_at", Order.ASCENDING)
                    }
                val fetchedMessages = result.decodeList<Message>()
                messageDao.insertMessages(fetchedMessages.map { it.toEntity() })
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
                messageDao.insertMessage(newMessage.toEntity())
            }
        }

        viewModelScope.launch {
            channel!!.subscribe(blockUntilSubscribed = true)
        }
    }

    fun sendMessage(text: String, currentUserId: String) {
        if (text.isBlank()) return

        viewModelScope.launch {
            val newMessage = Message(
                id = UUID.randomUUID().toString(),
                chatRoomId = chatRoomId,
                senderId = currentUserId,
                content = text.trim(),
                createdAt = Instant.now().toString()
            )
            messageDao.insertMessage(newMessage.toEntity())
            try {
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

class ChatRoomViewModelFactory(
    private val chatRoomId: String,
    private val messageDao: MessageDao
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChatRoomViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ChatRoomViewModel(chatRoomId, messageDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}