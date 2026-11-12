package org.umn.iconic.screens.main

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import org.umn.iconic.data.FlashCard
import org.umn.iconic.data.MockData

class MainPageViewModel : ViewModel() {

    // State Data & Filter
    val availableFilters = MockData.flashFilters

    var selectedFilter by mutableStateOf(availableFilters.first())
        private set

    var cardsList by mutableStateOf(MockData.flashCards)
        private set

    var currentCardIndex by mutableIntStateOf(0)
        private set

    // State UI Modals & Banner
    var showCreateSheet by mutableStateOf(false)
        private set

    var matchBannerMessage by mutableStateOf<String?>(null)
        private set

    var showIcebreakerSheet by mutableStateOf(false)
        private set

    var selectedIcebreakerCard by mutableStateOf<FlashCard?>(null)
        private set

    // Kartu yang sedang tampil di layar
    val currentCard: FlashCard?
        get() = cardsList.getOrNull(currentCardIndex)

    // --- Logika & Aksi ---

    fun selectFilter(filter: String) {
        selectedFilter = filter
    }

    fun nextCard() {
        if (cardsList.isNotEmpty()) {
            currentCardIndex = (currentCardIndex + 1) % cardsList.size
        }
    }

    fun openCreateSheet() {
        showCreateSheet = true
    }

    fun closeCreateSheet() {
        showCreateSheet = false
    }

    fun createNewFlashMatch(title: String, location: String) {
        if (title.isNotBlank()) {
            val newCard = FlashCard(
                name = "You",
                age = 20,
                badge = "TI '24",
                distance = "~100m",
                location = location,
                title = title,
                slotsRemaining = "1 Slot Left",
                tags = listOf("#FlashMatch", "#UMN")
            )
            cardsList = listOf(newCard) + cardsList
            currentCardIndex = 0
            showCreateSheet = false
        }
    }

    fun openIcebreaker(card: FlashCard) {
        selectedIcebreakerCard = card
        showIcebreakerSheet = true
    }

    fun closeIcebreaker() {
        showIcebreakerSheet = false
    }

    fun sendIcebreaker(templateMessage: String) {
        val targetName = selectedIcebreakerCard?.name ?: return
        matchBannerMessage = "⚡ Icebreaker terkirim ke $targetName"
        showIcebreakerSheet = false
        nextCard()
    }

    fun dismissBanner() {
        matchBannerMessage = null
    }
}