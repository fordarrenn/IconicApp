package org.umn.iconic.screens.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.launch
import org.umn.iconic.data.Message
import org.umn.iconic.data.UserProfile
import org.umn.iconic.network.SupabaseNetwork

data class ChatPreviewUI(
    val roomId: String,
    val targetName: String,
    val lastMessage: String,
    val status: String,
    val photoUrl: String? = null // <-- TAMBAHAN BARU UNTUK FOTO PROFIL
)

class ChatViewModel : ViewModel() {
    var searchQuery by mutableStateOf("")
        private set

    var selectedCategory by mutableStateOf("All")
        private set

    var searchedUsers by mutableStateOf<List<UserProfile>>(emptyList())
        private set

    var isSearching by mutableStateOf(false)
        private set

    var allChats by mutableStateOf<List<ChatPreviewUI>>(emptyList())
        private set

    var activeChats by mutableStateOf<List<ChatPreviewUI>>(emptyList())
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    init {
        loadActiveChats()
    }

    fun updateSearchQuery(query: String) {
        searchQuery = query
        if(query.length > 2){
            searchUserById(query)
        } else {
            searchedUsers = emptyList()
        }
    }

    fun selectCategory(category: String) {
        selectedCategory = category
        loadActiveChats() // Paksa refresh data setiap kali tab diklik
    }

    private fun filterChats() {
        activeChats = when {
            selectedCategory.startsWith("All") -> allChats
            selectedCategory.contains("Online") -> allChats.filter { it.status == "accepted" }
            selectedCategory.contains("Request") -> allChats.filter { it.status == "pending" }
            else -> allChats
        }
    }

    private fun searchUserById(searchQuery: String){
        viewModelScope.launch {
            isSearching = true
            try {
                val result = SupabaseNetwork.client.postgrest["profiles"].select {
                    filter { eq("id", searchQuery) }
                }
                searchedUsers = result.decodeList<UserProfile>()
            } catch (e: Exception){
                e.printStackTrace()
                searchedUsers = emptyList()
            } finally {
                isSearching = false
            }
        }
    }

    fun loadActiveChats() {
        val currentUserId = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: return
        viewModelScope.launch {
            try {
                val result = SupabaseNetwork.client.postgrest["messages"].select {
                    filter { like("chat_room_id", "%$currentUserId%") }
                    order("created_at", Order.DESCENDING)
                }
                val allMessages = result.decodeList<Message>()

                val grouped = allMessages.groupBy { it.chatRoomId }

                val chatList = grouped.mapNotNull { (roomId, msgs) ->
                    val lastMsg = msgs.firstOrNull()
                    val otherUserId = roomId.replace(currentUserId, "").replace("_", "")

                    if (otherUserId.isBlank()) return@mapNotNull null

                    val profileResult = try {
                        SupabaseNetwork.client.postgrest["profiles"].select {
                            filter { eq("id", otherUserId) }
                        }.decodeSingleOrNull<UserProfile>()
                    } catch (e: Exception) {
                        null
                    }

                    ChatPreviewUI(
                        roomId = roomId,
                        targetName = profileResult?.name ?: "User",
                        lastMessage = lastMsg?.content ?: "",
                        status = lastMsg?.status ?: "pending",
                        photoUrl = profileResult?.photoUrl // <-- TAMBAHAN BARU
                    )
                }
                allChats = chatList
                filterChats()
            } catch (e: Exception) {
                e.printStackTrace()
                errorMessage = "Error Load: ${e.message}"
            }
        }
    }
}