package org.umn.iconic.screens.main

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.gotrue.SessionStatus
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
    @SerialName("max_slots") val maxSlots: Int = 1,
    @SerialName("current_slots") val currentSlots: Int = 0,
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

    var isLoading by mutableStateOf(false)
        private set

    var currentUserPhotoUrl by mutableStateOf<String?>(null)
        private set

    var showCreateSheet by mutableStateOf(false)
        private set
    var editingCard by mutableStateOf<FlashCard?>(null)
        private set
    var cardPendingDelete by mutableStateOf<FlashCard?>(null)
        private set
    var matchBannerMessage by mutableStateOf<String?>(null)
        private set
    var showIcebreakerSheet by mutableStateOf(false)
        private set
    var selectedIcebreakerCard by mutableStateOf<FlashCard?>(null)
        private set
    var navigateToChat by mutableStateOf<Pair<String, String>?>(null)
        private set

    val currentUserId: String
        get() = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: ""

    val currentCard: FlashCard?
        get() = cardsList.getOrNull(currentCardIndex)

    init {
        loadCurrentUserPhoto()
        loadFlashCards(showErrorBanner = false)
        observeAuthSession()
    }

    private fun observeAuthSession() {
        viewModelScope.launch {
            SupabaseNetwork.client.auth.sessionStatus.collect { status ->
                if (status is SessionStatus.Authenticated) {
                    loadCurrentUserPhoto()
                    loadFlashCards(showErrorBanner = false)
                }
            }
        }
    }

    fun selectFilter(filter: String) { selectedFilter = filter }

    fun nextCard() {
        if (cardsList.isNotEmpty()) {
            currentCardIndex = (currentCardIndex + 1) % cardsList.size
        }
    }

    fun openCreateSheet() { showCreateSheet = true }
    fun closeCreateSheet() { showCreateSheet = false }

    fun openEditSheet(card: FlashCard) {
        if (card.userId == currentUserId) {
            editingCard = card
        }
    }

    fun closeEditSheet() { editingCard = null }

    fun requestDeleteCard(card: FlashCard) {
        if (card.userId == currentUserId) {
            cardPendingDelete = card
        }
    }

    fun cancelDeleteCard() { cardPendingDelete = null }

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

    fun createNewFlashMatch(
        context: Context,
        title: String,
        location: String,
        maxSlots: Int,
        imageUri: Uri?
    ) {
        if (title.isBlank()) {
            matchBannerMessage = "Title cannot be empty."
            return
        }
        val validSlots = maxSlots.coerceIn(1, 10)

        viewModelScope.launch {
            try {
                val uid = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: return@launch
                var imageUrl: String? = null

                if (imageUri != null) {
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(imageUri)?.readBytes()
                    }
                    if (bytes != null) {
                        val fileName = "${UUID.randomUUID()}.jpg"
                        val uploadPath = "$uid/$fileName"
                        SupabaseNetwork.client.storage.from("flash_cards").upload(uploadPath, bytes)
                        imageUrl = SupabaseNetwork.client.storage.from("flash_cards").publicUrl(uploadPath)
                    }
                }

                val newCardDB = FlashCardDB(
                    id = UUID.randomUUID().toString(),
                    userId = uid,
                    title = title.trim(),
                    location = location.trim().ifBlank { "UMN Campus" },
                    imageUrl = imageUrl,
                    maxSlots = validSlots,
                    currentSlots = 0
                )
                SupabaseNetwork.client.postgrest["flash_cards"].insert(newCardDB)

                showCreateSheet = false
                matchBannerMessage = "Flash Match posted ($validSlots slot)!"
                loadFlashCards(showErrorBanner = false)
            } catch (e: Exception) {
                e.printStackTrace()
                matchBannerMessage = "Failed to post Flash Match. Please try again."
            }
        }
    }

    fun updateFlashMatch(
        card: FlashCard,
        newTitle: String,
        newLocation: String,
        newMaxSlots: Int
    ) {
        val uid = currentUserId
        if (uid.isBlank() || card.userId != uid || card.id.isBlank()) return
        if (newTitle.isBlank()) {
            matchBannerMessage = "Title cannot be empty."
            return
        }
        val validSlots = newMaxSlots.coerceIn(1, 10)

        viewModelScope.launch {
            try {
                SupabaseNetwork.client.postgrest["flash_cards"].update(
                    {
                        set("title", newTitle.trim())
                        set("location", newLocation.trim().ifBlank { "UMN Campus" })
                        set("max_slots", validSlots)
                    }
                ) {
                    filter {
                        eq("id", card.id)
                        eq("user_id", uid)
                    }
                }

                editingCard = null
                matchBannerMessage = "Flash Match updated!"
                loadFlashCards(showErrorBanner = false)
            } catch (e: Exception) {
                e.printStackTrace()
                matchBannerMessage = "Failed to update Flash Match."
            }
        }
    }

    fun confirmDeleteFlashMatch() {
        val card = cardPendingDelete ?: return
        val uid = currentUserId
        if (uid.isBlank() || card.userId != uid || card.id.isBlank()) {
            cardPendingDelete = null
            return
        }

        viewModelScope.launch {
            try {
                SupabaseNetwork.client.postgrest["flash_cards"].delete {
                    filter {
                        eq("id", card.id)
                        eq("user_id", uid)
                    }
                }
                cardPendingDelete = null
                matchBannerMessage = "Flash Match deleted from database."
                loadFlashCards(showErrorBanner = false)
            } catch (e: Exception) {
                e.printStackTrace()
                cardPendingDelete = null
                matchBannerMessage = "Failed to delete Flash Match."
            }
        }
    }

    fun loadFlashCards(showErrorBanner: Boolean = false) {
        loadCurrentUserPhoto()
        viewModelScope.launch {
            if (cardsList.isEmpty()) {
                isLoading = true
            }
            try {
                val result = SupabaseNetwork.client.postgrest["flash_cards"].select(
                    columns = Columns.raw("*, profiles(full_name, major)")
                ) {
                    order("created_at", Order.DESCENDING)
                }

                val joinedCards = result.decodeList<FlashCardWithProfile>()
                val availableCards = joinedCards.filter { it.currentSlots < it.maxSlots }

                cardsList = availableCards.map { dbCard ->
                    val namaAsli = dbCard.profiles?.fullName ?: "Student"
                    val sisaSlot = (dbCard.maxSlots - dbCard.currentSlots).coerceAtLeast(0)

                    FlashCard(
                        id = dbCard.id,
                        userId = dbCard.userId,
                        name = namaAsli,
                        age = 20,
                        badge = dbCard.profiles?.major ?: "UMN Student",
                        distance = "Nearby",
                        location = dbCard.location,
                        title = dbCard.title,
                        slotsRemaining = "$sisaSlot/${dbCard.maxSlots} Slot",
                        maxSlots = dbCard.maxSlots,
                        currentSlots = dbCard.currentSlots,
                        tags = listOf("#FlashMatch"),
                        imageUrl = dbCard.imageUrl
                    )
                }

                if (cardsList.isEmpty()) {
                    currentCardIndex = 0
                } else if (currentCardIndex >= cardsList.size) {
                    currentCardIndex = 0
                }
            } catch (e: Exception) {
                e.printStackTrace()
                if (showErrorBanner) {
                    matchBannerMessage = "Failed to load Flash Cards. Please try again."
                }
            } finally {
                isLoading = false
            }
        }
    }

    fun openIcebreaker(card: FlashCard) {
        if (card.userId == currentUserId) {
            matchBannerMessage = "You can't send an icebreaker to your own card!"
            return
        }
        selectedIcebreakerCard = card
        showIcebreakerSheet = true
    }

    fun closeIcebreaker() { showIcebreakerSheet = false }

    fun sendIcebreaker(templateMessage: String) {
        val card = selectedIcebreakerCard ?: return
        val uid = currentUserId

        if (uid.isBlank() || card.userId.isBlank()) {
            matchBannerMessage = "Invalid recipient."
            return
        }
        if (card.userId == uid) {
            showIcebreakerSheet = false
            matchBannerMessage = "You can't send an icebreaker to your own card!"
            return
        }

        viewModelScope.launch {
            try {
                val roomId = getChatRoomId(uid, card.userId)
                val existingRoom = SupabaseNetwork.client.postgrest["chat_rooms"]
                    .select { filter { eq("id", roomId) } }
                    .decodeSingleOrNull<ChatRoomData>()

                if (existingRoom == null) {
                    val (user1, user2) = if (uid < card.userId) {
                        uid to card.userId
                    } else {
                        card.userId to uid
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
                    senderId = uid,
                    content = templateMessage,
                    createdAt = Instant.now().toString(),
                    status = "pending"
                )

                SupabaseNetwork.client.postgrest["messages"].insert(newMessage)

                if (card.id.isNotBlank()) {
                    val updatedSlots = (card.currentSlots + 1).coerceAtMost(card.maxSlots)
                    SupabaseNetwork.client.postgrest["flash_cards"].update(
                        { set("current_slots", updatedSlots) }
                    ) {
                        filter { eq("id", card.id) }
                    }
                }

                showIcebreakerSheet = false
                loadFlashCards(showErrorBanner = false)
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
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("max_slots") val maxSlots: Int = 1,
    @SerialName("current_slots") val currentSlots: Int = 0
)