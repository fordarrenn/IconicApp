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
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.umn.iconic.data.Message
import org.umn.iconic.network.SupabaseNetwork

@Serializable
data class ChatRoomListRow(
    val id: String,
    @SerialName("user1_id") val user1Id: String? = null,
    @SerialName("user2_id") val user2Id: String? = null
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
    val status: String,
    val photoUrl: String? = null
)

class ChatViewModel : ViewModel() {
    private val supabase = SupabaseNetwork.client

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

    init { loadActiveChats() }

    // Search bar utama hanya memfilter chat yang sudah ada di daftar.
    fun updateSearchQuery(query: String) {
        searchQuery = query
        filterChats()
        updateFriendQuery(query)
    }

    fun selectCategory(category: String) {
        selectedCategory = category
        filterChats()
    }

    private fun filterChats() {
        val byCategory = when (selectedCategory) {
            "Online" -> allChats.filter { it.status.equals("accepted", true) }
            "Request" -> allChats.filter { it.status.equals("pending", true) }
            else -> allChats
        }
        activeChats = if (searchQuery.isBlank()) byCategory else byCategory.filter {
            it.targetName.contains(searchQuery.trim(), ignoreCase = true)
        }
    }

    fun loadActiveChats() {
        val currentUserId = supabase.auth.currentUserOrNull()?.id ?: run {
            errorMessage = "Session expired!"
            return
        }
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                // ROOM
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

                    val lastMessage = try {
                        supabase.postgrest["messages"].select {
                            filter { eq("chat_room_id", room.id) }
                            order("created_at", Order.DESCENDING)
                        }.decodeList<Message>().firstOrNull()
                    } catch (_: Exception) { null }

                    val profile = try {
                        supabase.postgrest["profiles"].select(
                            columns = Columns.list("id", "full_name", "student_id", "major", "photo_url")
                        ) { filter { eq("id", otherUserId) } }
                            .decodeSingleOrNull<ChatProfileResult>()
                    } catch (_: Exception) { null }

                    previews += ChatPreviewUI(
                        roomId = room.id,
                        targetUserId = otherUserId,
                        targetName = profile?.name?.takeIf { it.isNotBlank() } ?: "User",
                        lastMessage = lastMessage?.content ?: "No message yet!",
                        status = lastMessage?.status ?: "accepted",
                        photoUrl = profile?.photoUrl
                    )
                }
                allChats = previews.sortedByDescending { it.roomId }
                filterChats()
            } catch (e: Exception) {
                errorMessage = "Failed to load chat: ${e.message ?: "Check your connection and try again!"}"
            } finally {
                isLoading = false
            }
        }
    }

    fun updateFriendQuery(query: String) {
        friendQuery = query
        friendSearchError = null
        if (query.isBlank()) friendResults = emptyList() else searchFriends(query)
    }

    private fun searchFriends(query: String) {
        val currentUserId = supabase.auth.currentUserOrNull()?.id ?: return
        viewModelScope.launch {
            isSearchingFriends = true
            try {
                val pattern = "%${query.trim()}%"
                val byName = supabase.postgrest["profiles"].select(
                    columns = Columns.list("id", "full_name", "student_id", "major", "photo_url")
                ) { filter { ilike("full_name", pattern) } }.decodeList<ChatProfileResult>()
                val byStudentId = supabase.postgrest["profiles"].select(
                    columns = Columns.list("id", "full_name", "student_id", "major", "photo_url")
                ) { filter { ilike("student_id", pattern) } }.decodeList<ChatProfileResult>()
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
}
