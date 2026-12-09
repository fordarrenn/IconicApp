package org.umn.iconic.screens.chat

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.gotrue.auth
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
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.umn.iconic.data.Message
import org.umn.iconic.network.SupabaseNetwork
import java.time.Instant
import java.util.UUID

// MODEL BARU UNTUK CHAT ROOMS
@Serializable
data class ChatRoomData(
    val id: String,
    @SerialName("user1_id") val user1Id: String? = null,
    @SerialName("user2_id") val user2Id: String? = null,
    @SerialName("last_read_by_user1") val lastReadByUser1: String? = null,
    @SerialName("last_read_by_user2") val lastReadByUser2: String? = null
)

// MODEL BARU UNTUK PROFIL LAWAN CHAT
@Serializable
data class OtherUserProfile(
    val id: String,
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null
)

class ChatRoomViewModel(
    private val chatRoomId: String
) : ViewModel() {

    private val supabase = SupabaseNetwork.client

    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages.asStateFlow()

    private var channel: RealtimeChannel? = null

    var currentStatus by mutableStateOf<String?>(null)
        private set

    var lastReadByOtherUser by mutableStateOf<String?>(null)
        private set

    var otherUserProfile by mutableStateOf<OtherUserProfile?>(null)
        private set

    init {
        fetchInitialMessages()
        listenForIncomingMessages()
        markAsRead()
        fetchChatRoomData()
        fetchOtherUserProfile()

        // TRIK POLLING (JARING PENGAMAN)
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(2000)
                try {
                    val result = supabase.postgrest["messages"]
                        .select {
                            filter { eq("chat_room_id", chatRoomId) }
                            order("created_at", Order.ASCENDING)
                        }
                    val msgs = result.decodeList<Message>()

                    if (msgs.size > _messages.value.size) {
                        _messages.value = msgs
                        currentStatus = msgs.lastOrNull()?.status ?: "pending"
                    }
                    fetchChatRoomData()
                } catch (e: Exception) { }
            }
        }
    }

    private fun fetchOtherUserProfile() {
        val currentUserId = supabase.auth.currentUserOrNull()?.id ?: return
        val otherUserId = chatRoomId.replace(currentUserId, "").replace("_", "").trim()

        if (otherUserId.isBlank()) return

        viewModelScope.launch {
            try {
                val profile = supabase.postgrest["profiles"]
                    .select { filter { eq("id", otherUserId) } }
                    .decodeSingleOrNull<OtherUserProfile>()
                otherUserProfile = profile
            } catch (e: Exception) {
                Log.e("PROFILE_FETCH", "Gagal ambil profil", e)
            }
        }
    }

    private fun fetchChatRoomData() {
        viewModelScope.launch {
            try {
                val roomData = supabase.postgrest["chat_rooms"]
                    .select { filter { eq("id", chatRoomId) } }
                    .decodeSingleOrNull<ChatRoomData>()

                if (roomData != null) {
                    val currentUserId = supabase.auth.currentUserOrNull()?.id
                    lastReadByOtherUser = if (roomData.user1Id == currentUserId) {
                        roomData.lastReadByUser2
                    } else {
                        roomData.lastReadByUser1
                    }
                }
            } catch (e: Exception) {
                Log.e("READ_MARK", "Gagal ambil data room", e)
            }
        }
    }

    private fun markAsRead() {
        val currentUserId = supabase.auth.currentUserOrNull()?.id ?: return
        viewModelScope.launch {
            try {
                val now = Instant.now().toString()
                val existingRoom = supabase.postgrest["chat_rooms"]
                    .select { filter { eq("id", chatRoomId) } }
                    .decodeSingleOrNull<ChatRoomData>()

                if (existingRoom == null) {
                    val parts = chatRoomId.split("_")
                    val user1 = parts.getOrNull(0) ?: ""
                    val user2 = parts.getOrNull(1) ?: ""

                    val newRoom = mapOf(
                        "id" to chatRoomId,
                        "user1_id" to user1,
                        "user2_id" to user2,
                        "last_read_by_user1" to now
                    )
                    supabase.postgrest["chat_rooms"].insert(newRoom)
                } else {
                    if (existingRoom.user1Id == currentUserId) {
                        supabase.postgrest["chat_rooms"].update(
                            { set("last_read_by_user1", now) }
                        ) { filter { eq("id", chatRoomId) } }
                    } else {
                        supabase.postgrest["chat_rooms"].update(
                            { set("last_read_by_user2", now) }
                        ) { filter { eq("id", chatRoomId) } }
                    }
                }
            } catch (e: Exception) {
                Log.e("READ_MARK", "Gagal mark as read", e)
            }
        }
    }

    private fun fetchInitialMessages() {
        viewModelScope.launch {
            try {
                val result = supabase.postgrest["messages"]
                    .select {
                        filter { eq("chat_room_id", chatRoomId) }
                        order("created_at", Order.ASCENDING)
                    }
                val msgs = result.decodeList<Message>()
                _messages.value = msgs
                currentStatus = msgs.lastOrNull()?.status ?: "pending"
            } catch (e: Exception) {
                Log.e("REALTIME_DEBUG", "Gagal ambil pesan awal", e)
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
                if (!_messages.value.any { it.id == newMessage.id }) {
                    _messages.value = _messages.value + newMessage
                }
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
                Log.e("REALTIME_DEBUG", "Gagal kirim pesan", e)
            }
        }
    }

    fun acceptChat() {
        viewModelScope.launch {
            try {
                supabase.postgrest["messages"].update(
                    { set("status", "accepted") }
                ) {
                    filter { eq("chat_room_id", chatRoomId) }
                }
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