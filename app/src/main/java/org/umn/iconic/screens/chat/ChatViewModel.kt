package org.umn.iconic.screens.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.umn.iconic.data.Message
import org.umn.iconic.network.SupabaseNetwork
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId

@Serializable
data class ChatRoomListRow(
    val id: String,
    @SerialName("user1_id") val user1Id: String? = null,
    @SerialName("user2_id") val user2Id: String? = null,
    @SerialName("last_read_by_user1") val lastReadByUser1: String? = null,
    @SerialName("last_read_by_user2") val lastReadByUser2: String? = null
)

@Serializable
data class ChatProfileResult(
    val id: String,
    @SerialName("full_name") val name: String = "",
    @SerialName("student_id") val studentId: String? = null,
    val major: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null
)

@Serializable
data class NearbyProfileResult(
    val id: String,
    @SerialName("full_name") val name: String = "",
    val major: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("distance_m") val distanceMeters: Double = 0.0
)

@Serializable
data class ChatNotification(
    val id: String,
    val type: String = "",
    val title: String = "Notifikasi",
    val body: String = "",
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("created_at") val createdAt: String = ""
)

data class ChatPreviewUI(
    val roomId: String,
    val targetUserId: String,
    val targetName: String,
    val lastMessage: String,
    val lastMessageAt: String = "",
    val unreadCount: Int = 0,
    val status: String,
    val photoUrl: String? = null
)

class ChatViewModel : ViewModel() {
    private val supabase = SupabaseNetwork.client
    private var messageChannel: RealtimeChannel? = null

    var searchQuery by mutableStateOf("")
        private set
    var selectedCategory by mutableStateOf("All")
        private set
    var allChats by mutableStateOf<List<ChatPreviewUI>>(emptyList())
        private set
    var activeChats by mutableStateOf<List<ChatPreviewUI>>(emptyList())
        private set
    var isLoading by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    var friendQuery by mutableStateOf("")
        private set
    var friendResults by mutableStateOf<List<ChatProfileResult>>(emptyList())
        private set
    var nearbyResults by mutableStateOf<List<NearbyProfileResult>>(emptyList())
        private set
    var isSearchingFriends by mutableStateOf(false)
        private set
    var friendSearchError by mutableStateOf<String?>(null)
        private set

    var notifications by mutableStateOf<List<ChatNotification>>(emptyList())
        private set
    var isLoadingNotifications by mutableStateOf(false)
        private set
    var notificationError by mutableStateOf<String?>(null)

    init {
        loadActiveChats()
        listenForNewMessages()
    }

    fun updateSearchQuery(query: String) {
        searchQuery = query
        filterChats()
        updateFriendQuery(query)
    }

    fun selectCategory(category: String) {
        selectedCategory = category
        filterChats()
    }

    private fun parseInstantSafe(raw: String?): Instant {
        if (raw.isNullOrBlank()) return Instant.EPOCH
        val normalized = raw.trim().replace(" ", "T")
        return try {
            Instant.parse(normalized)
        } catch (_: Exception) {
            try {
                OffsetDateTime.parse(normalized).toInstant()
            } catch (_: Exception) {
                try {
                    LocalDateTime.parse(normalized)
                        .atZone(ZoneId.systemDefault())
                        .toInstant()
                } catch (_: Exception) {
                    Instant.EPOCH
                }
            }
        }
    }

    private fun sortAndFilterChats(source: List<ChatPreviewUI>) {
        val sorted = source.sortedByDescending { parseInstantSafe(it.lastMessageAt) }.toList()
        allChats = sorted

        val byCategory = when (selectedCategory) {
            "⚡ Flash Match/Online", "Online" -> sorted.filter { it.status.equals("accepted", true) }
            "Request" -> sorted.filter { it.status.equals("pending", true) }
            else -> sorted
        }
        activeChats = if (searchQuery.isBlank()) {
            byCategory.toList()
        } else {
            byCategory.filter {
                it.targetName.contains(searchQuery.trim(), ignoreCase = true) ||
                        it.lastMessage.contains(searchQuery.trim(), ignoreCase = true)
            }.toList()
        }
    }

    private fun filterChats() {
        sortAndFilterChats(allChats)
    }

    fun loadActiveChats() {
        val currentUserId = supabase.auth.currentUserOrNull()?.id ?: run {
            errorMessage = "Session expired!"
            return
        }
        viewModelScope.launch {
            isLoading = allChats.isEmpty()
            errorMessage = null
            try {
                val roomsAsUser1 = supabase.postgrest["chat_rooms"].select {
                    filter { eq("user1_id", currentUserId) }
                }.decodeList<ChatRoomListRow>()
                val roomsAsUser2 = supabase.postgrest["chat_rooms"].select {
                    filter { eq("user2_id", currentUserId) }
                }.decodeList<ChatRoomListRow>()
                val rooms = (roomsAsUser1 + roomsAsUser2).distinctBy { it.id }

                val previews = mutableListOf<ChatPreviewUI>()
                for (room in rooms) {
                    val otherUserId = when (currentUserId) {
                        room.user1Id -> room.user2Id
                        room.user2Id -> room.user1Id
                        else -> null
                    } ?: continue

                    val roomMessages = try {
                        supabase.postgrest["messages"].select {
                            filter { eq("chat_room_id", room.id) }
                            order("created_at", Order.DESCENDING)
                        }.decodeList<Message>()
                    } catch (_: Exception) {
                        emptyList()
                    }

                    val lastMessage = roomMessages.firstOrNull()
                    val myLastReadRaw = if (room.user1Id == currentUserId) {
                        room.lastReadByUser1
                    } else {
                        room.lastReadByUser2
                    }
                    val myLastReadInstant = parseInstantSafe(myLastReadRaw)

                    val unreadCount = roomMessages.count { msg ->
                        msg.senderId != currentUserId &&
                                parseInstantSafe(msg.createdAt).isAfter(myLastReadInstant)
                    }

                    val profile = try {
                        supabase.postgrest["profiles"].select(
                            columns = Columns.list("id", "full_name", "student_id", "major", "photo_url")
                        ) { filter { eq("id", otherUserId) } }
                            .decodeSingleOrNull<ChatProfileResult>()
                    } catch (_: Exception) {
                        null
                    }

                    previews += ChatPreviewUI(
                        roomId = room.id,
                        targetUserId = otherUserId,
                        targetName = profile?.name?.takeIf { it.isNotBlank() } ?: "User",
                        lastMessage = lastMessage?.content ?: "No message yet!",
                        lastMessageAt = lastMessage?.createdAt ?: "",
                        unreadCount = unreadCount,
                        status = lastMessage?.status ?: "accepted",
                        photoUrl = profile?.photoUrl
                    )
                }
                sortAndFilterChats(previews)
            } catch (e: Exception) {
                errorMessage = "Failed to load chat: ${e.message ?: "Check your connection and try again!"}"
            } finally {
                isLoading = false
            }
        }
    }

    private fun listenForNewMessages() {
        val currentUserId = supabase.auth.currentUserOrNull()?.id ?: return
        val channel = supabase.channel("chat_list_messages_$currentUserId")
        messageChannel = channel

        val inserts = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = "messages"
        }

        viewModelScope.launch {
            inserts.collect { action ->
                val incoming = action.decodeRecord<Message>()
                val effectiveTimestamp = incoming.createdAt.ifBlank { Instant.now().toString() }
                val existingIndex = allChats.indexOfFirst { it.roomId == incoming.chatRoomId }

                if (existingIndex >= 0) {
                    val existing = allChats[existingIndex]
                    val nextUnread = if (incoming.senderId != currentUserId) {
                        existing.unreadCount + 1
                    } else {
                        existing.unreadCount
                    }
                    val updatedItem = existing.copy(
                        lastMessage = incoming.content,
                        lastMessageAt = effectiveTimestamp,
                        unreadCount = nextUnread,
                        status = incoming.status ?: existing.status
                    )
                    val updatedList = allChats.toMutableList().apply {
                        this[existingIndex] = updatedItem
                    }
                    sortAndFilterChats(updatedList)
                } else if (incoming.chatRoomId.contains(currentUserId)) {
                    loadActiveChats()
                }
            }
        }

        viewModelScope.launch {
            try {
                channel.subscribe(blockUntilSubscribed = true)
            } catch (_: Exception) { }
        }
    }

    fun updateFriendQuery(query: String) {
        friendQuery = query
        friendSearchError = null
        if (query.isBlank()) friendResults = emptyList() else searchFriends(query)
    }

    // FUNGSI BARU: MENCARI TEMAN YANG PERNAH CHAT
    private fun searchFriends(query: String) {
        val currentUserId = supabase.auth.currentUserOrNull()?.id ?: return
        viewModelScope.launch {
            isSearchingFriends = true
            try {
                // 1. Ambil semua room chat yang melibatkan user ini
                val roomsAsUser1 = supabase.postgrest["chat_rooms"].select {
                    filter { eq("user1_id", currentUserId) }
                }.decodeList<ChatRoomListRow>()
                val roomsAsUser2 = supabase.postgrest["chat_rooms"].select {
                    filter { eq("user2_id", currentUserId) }
                }.decodeList<ChatRoomListRow>()
                val rooms = (roomsAsUser1 + roomsAsUser2).distinctBy { it.id }

                // 2. Ambil ID teman dari room tersebut
                val friendIds = rooms.mapNotNull { room ->
                    when (currentUserId) {
                        room.user1Id -> room.user2Id
                        room.user2Id -> room.user1Id
                        else -> null
                    }
                }.distinct()

                if (friendIds.isEmpty()) {
                    friendResults = emptyList()
                    return@launch
                }

                // 3. Cari profil teman yang namanya cocok
                val pattern = "%${query.trim()}%"
                val byName = supabase.postgrest["profiles"].select(
                    columns = Columns.list("id", "full_name", "student_id", "major", "photo_url")
                ) {
                    filter {
                        isIn("id", friendIds)
                        ilike("full_name", pattern)
                    }
                }.decodeList<ChatProfileResult>()

                val byStudentId = supabase.postgrest["profiles"].select(
                    columns = Columns.list("id", "full_name", "student_id", "major", "photo_url")
                ) {
                    filter {
                        isIn("id", friendIds)
                        ilike("student_id", pattern)
                    }
                }.decodeList<ChatProfileResult>()

                friendResults = (byName + byStudentId).distinctBy { it.id }
                    .filterNot { it.id == currentUserId }

            } catch (e: Exception) {
                friendSearchError = "Search failed: ${e.message ?: "Check your connection please!"}"
                friendResults = emptyList()
            } finally {
                isSearchingFriends = false
            }
        }
    }

    fun loadNearbyProfiles(radiusMeters: Int = 5000) {
        viewModelScope.launch {
            isSearchingFriends = true
            friendSearchError = null
            try {
                nearbyResults = supabase.postgrest.rpc(
                    function = "find_nearby_profiles",
                    parameters = buildJsonObject { put("p_radius_m", radiusMeters) }
                ).decodeList<NearbyProfileResult>()
            } catch (e: Exception) {
                friendSearchError = "Nearby profiles wont load: ${e.message ?: "Please come back later!"}"
                nearbyResults = emptyList()
            } finally {
                isSearchingFriends = false
            }
        }
    }

    fun loadNotifications() {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        viewModelScope.launch {
            isLoadingNotifications = true
            notificationError = null
            try {
                notifications = supabase.postgrest["notifications"].select {
                    filter {
                        eq("recipient_id", userId)
                        eq("is_deleted", false)
                    }
                    order("created_at", Order.DESCENDING)
                }.decodeList<ChatNotification>()
            } catch (e: Exception) {
                notificationError = "Failed to load notification: ${e.message}"
            } finally {
                isLoadingNotifications = false
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            try {
                supabase.postgrest["notifications"].update(
                    { set("is_read", true) }
                ) { filter { eq("id", notificationId) } }
                notifications = notifications.map {
                    if (it.id == notificationId) it.copy(isRead = true) else it
                }
            } catch (e: Exception) {
                notificationError = "Failed to mark notification: ${e.message}"
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        messageChannel?.let { channel ->
            viewModelScope.launch { supabase.realtime.removeChannel(channel) }
        }
    }
}