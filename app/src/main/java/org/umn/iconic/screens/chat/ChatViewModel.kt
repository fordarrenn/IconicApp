package org.umn.iconic.screens.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch
import org.umn.iconic.data.UserProfile
import org.umn.iconic.network.SupabaseNetwork

class ChatViewModel : ViewModel() {
    var searchQuery by mutableStateOf("")
        private set

    var selectedCategory by mutableStateOf("All")
        private set

    var searchedUsers by mutableStateOf<List<UserProfile>>(emptyList())
        private set

    var isSearching by mutableStateOf(false)
        private set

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
    }

    // ID
    private fun searchUserById(searchQuery: String){
        viewModelScope.launch {
            isSearching = true
            try {
                val result = SupabaseNetwork.client.postgrest["profiles"].select {
                    filter {
                        eq("id", searchQuery)
                    }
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
}