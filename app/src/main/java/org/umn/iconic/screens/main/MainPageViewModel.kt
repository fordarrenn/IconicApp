package org.umn.iconic.screens.main

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.umn.iconic.data.FlashCard
import org.umn.iconic.data.Message
import org.umn.iconic.data.MockData
import org.umn.iconic.network.SupabaseNetwork
import org.umn.iconic.screens.chat.ChatRoomData
import org.umn.iconic.screens.chat.getChatRoomId
import java.time.Instant
import java.util.UUID

@Serializable
data class FlashCardWithProfile(
    val id: String,
    @SerialName("user_id") val userId: String,
    val title: String,
    val location: String,
    @SerialName("image_url") val imageUrl: String? = null,
    val profiles: ProfileData? = null
)

@Serializable
data class ProfileData(
    @SerialName("full_name") val fullName: String? = null,
    val major: String? = null
)

@Serializable
private data class CurrentUserPhotoRow(
    @SerialName("photo_url") val photoUrl: String? = null
)

class MainPageViewModel : ViewModel() {

    val availableFilters = MockData.flashFilters
    var selectedFilter by mutableStateOf(availableFilters.first())
        private set

    var cardsList by mutableStateOf<List<FlashCard>>(emptyList())
        private set

    var currentCardIndex by mutableIntStateOf(0)
        private set

    var currentUserPhotoUrl by mutableStateOf<String?>(null)
        private set

    var showCreateSheet by mutableStateOf(false)
        private set
    var matchBannerMessage by mutableStateOf<String?>(null)
        private set
    var showIcebreakerSheet by mutableStateOf(false)
        private set
    var selectedIcebreakerCard by mutableStateOf<FlashCard?>(null)
        private set
    var navigateToChat by mutableStateOf<Pair<String, String>?>(null)
        private set

    val currentCard: FlashCard?
        get() = cardsList.getOrNull(currentCardIndex)

    init {
        loadCurrentUserPhoto()
        loadFlashCards()
    }

    fun selectFilter(filter: String) { selectedFilter = filter }

    fun nextCard() {
        if (cardsList.isNotEmpty()) {
            currentCardIndex = (currentCardIndex + 1) % cardsList.size
        }
    }

    fun openCreateSheet() { showCreateSheet = true }
    fun closeCreateSheet() { showCreateSheet = false }

    fun loadCurrentUserPhoto() {
        val userId = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: return
        viewModelScope.launch {
            try {
                val row = SupabaseNetwork.client.postgrest["profiles"]
                    .select(columns = Columns.list("photo_url")) {
                        filter { eq("id", userId) }
                    }
                    .decodeSingleOrNull<CurrentUserPhotoRow>()
                currentUserPhotoUrl = row?.photoUrl?.trim()?.takeIf { it.isNotBlank() && it.startsWith("http") }
            } catch (_: Exception) {
                // Keep existing photo if fetch fails
            }
        }
    }

    fun createNewFlashMatch(context: Context, title: String, location: String, imageUri: Uri?) {
        if (title.isNotBlank()) {
            viewModelScope.launch {
                try {
                    val currentUserId = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: return@launch
                    var imageUrl: String? = null

                    if (imageUri != null) {
                        val bytes = withContext(Dispatchers.IO) {
                            context.contentResolver.openInputStream(imageUri)?.readBytes()
                        }
                        if (bytes != null) {
                            val fileName = "${UUID.randomUUID()}.jpg"
                            val uploadPath = "$currentUserId/$fileName"
                            SupabaseNetwork.client.storage.from("flash_cards").upload(uploadPath, bytes)
                            imageUrl = SupabaseNetwork.client.storage.from("flash_cards").publicUrl(uploadPath)
                        }
                    }

                    val newCardDB = FlashCardDB(
                        id = UUID.randomUUID().toString(),
                        userId = currentUserId,
                        title = title,
                        location = location,
                        imageUrl = imageUrl
                    )
                    SupabaseNetwork.client.postgrest["flash_cards"].insert(newCardDB)

                    showCreateSheet = false
                    loadFlashCards()
                } catch (e: Exception) {
                    e.printStackTrace()
                    matchBannerMessage = "Failed to post Flash Match. Please try again."
                }
            }
        }
    }

    fun loadFlashCards() {
        loadCurrentUserPhoto()
        viewModelScope.launch {
            try {
                val result = SupabaseNetwork.client.postgrest["flash_cards"].select(
                    columns = Columns.raw("*, profiles(full_name, major)")
                ) {
                    order("created_at", Order.DESCENDING)
                }

                val joinedCards = result.decodeList<FlashCardWithProfile>()

                cardsList = joinedCards.map { dbCard ->
                    val namaAsli = dbCard.profiles?.fullName ?: "Student"

                    FlashCard(
                        userId = dbCard.userId,
                        name = namaAsli,
                        age = 20,
                        badge = dbCard.profiles?.major ?: "UMN Student",
                        distance = "Nearby",
                        location = dbCard.location,
                        title = dbCard.title,
                        slotsRemaining = "1 Slot",
                        tags = listOf("#FlashMatch"),
                        imageUrl = dbCard.imageUrl
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
                matchBannerMessage = "Failed to load Flash Cards. Please try again."
            }
        }
    }

    fun openIcebreaker(card: FlashCard) {
        selectedIcebreakerCard = card
        showIcebreakerSheet = true
    }

    fun closeIcebreaker() { showIcebreakerSheet = false }

    fun sendIcebreaker(templateMessage: String) {
        val card = selectedIcebreakerCard ?: return
        val currentUserId = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: return

        if (card.userId.isBlank()) {
            matchBannerMessage = "Invalid recipient."
            return
        }

        viewModelScope.launch {
            try {
                val roomId = getChatRoomId(currentUserId, card.userId)
                val existingRoom = SupabaseNetwork.client.postgrest["chat_rooms"]
                    .select { filter { eq("id", roomId) } }
                    .decodeSingleOrNull<ChatRoomData>()

                if (existingRoom == null) {
                    val (user1, user2) = if (currentUserId < card.userId) {
                        currentUserId to card.userId
                    } else {
                        card.userId to currentUserId
                    }
                    val newRoom = mapOf(
                        "id" to roomId,
                        "user1_id" to user1,
                        "user2_id" to user2
                    )
                    SupabaseNetwork.client.postgrest["chat_rooms"].insert(newRoom)
                }

                val newMessage = Message(
                    id = UUID.randomUUID().toString(),
                    chatRoomId = roomId,
                    senderId = currentUserId,
                    content = templateMessage,
                    createdAt = Instant.now().toString(),
                    status = "pending"
                )

                SupabaseNetwork.client.postgrest["messages"].insert(newMessage)

                showIcebreakerSheet = false
                navigateToChat = Pair(card.name, roomId)
            } catch (e: Exception) {
                e.printStackTrace()
                matchBannerMessage = "Failed to send Ice Breaker! Try again!"
            }
        }
    }

    fun resetNavigation() { navigateToChat = null }
    fun dismissBanner() { matchBannerMessage = null }
}

@Serializable
data class FlashCardDB(
    val id: String,
    @SerialName("user_id") val userId: String,
    val title: String,
    val location: String,
    @SerialName("image_url") val imageUrl: String? = null
)