package org.umn.iconic.screens.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import org.umn.iconic.data.UserProfile

class ChatViewModel : ViewModel() {
    var searchQuery by mutableStateOf("")
        private set

    var selectedCategory by mutableStateOf("All")
        private set

    var searchedUsers by mutableStateOf<List<UserProfile>>(emptyList())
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
            try {
                
            } catch (e: Exception){

            }
        }
    }
}