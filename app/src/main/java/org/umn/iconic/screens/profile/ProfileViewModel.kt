package org.umn.iconic.screens.profile

import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.launch
import org.umn.iconic.data.Message
import org.umn.iconic.data.UserProfile
import org.umn.iconic.network.SupabaseNetwork

class ProfileViewModel(context: Context) : ViewModel() {

    private val appContext = context.applicationContext

    private val currentUserId: String
        get() = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: ""

    var userProfile by mutableStateOf<UserProfile?>(null)
        private set

    // STATE BARU UNTUK MENGHITUNG JUMLAH CHAT
    var totalChats by mutableStateOf(0)
        private set

    var isUploadingPhoto by mutableStateOf(false)
        private set

    var isLoading by mutableStateOf(false)
        private set

    init {
        loadProfile()
        loadChatStats() // Panggil hitungan chat
    }

    fun loadProfile() {
        val userId = currentUserId
        if (userId.isBlank()) return

        viewModelScope.launch {
            isLoading = true
            try {
                val remoteProfile = SupabaseNetwork.client
                    .postgrest["profiles"]
                    .select {
                        filter { eq("id", userId) }
                    }
                    .decodeSingleOrNull<UserProfile>()

                if (remoteProfile != null) {
                    userProfile = remoteProfile
                } else {
                    userProfile = UserProfile(
                        id = userId,
                        name = "Login page BYPASSED",
                        email = "-",
                        major = "-"
                    )
                }
            } catch (e: Exception) {
                Log.e("SUPABASE_ERROR", "Failed to load profile", e)
            } finally {
                isLoading = false
            }
        }
    }

    // FUNGSI BARU: Menghitung total obrolan
    private fun loadChatStats() {
        val userId = currentUserId
        if (userId.isBlank()) return

        viewModelScope.launch {
            try {
                val result = SupabaseNetwork.client.postgrest["messages"].select {
                    filter { like("chat_room_id", "%$userId%") }
                }
                val allMessages = result.decodeList<Message>()
                // Hitung jumlah room unik
                totalChats = allMessages.map { it.chatRoomId }.distinct().size
            } catch (e: Exception) {
                Log.e("PROFILE_STATS", "Gagal load chat stats", e)
            }
        }
    }

    fun uploadPhoto(uri: Uri) {
        val userId = currentUserId
        if (userId.isBlank()) {
            Toast.makeText(appContext, "You are not logged in", Toast.LENGTH_LONG).show()
            return
        }

        if (isUploadingPhoto) return

        viewModelScope.launch {
            isUploadingPhoto = true
            try {
                val bytes = appContext.contentResolver
                    .openInputStream(uri)
                    ?.use { it.readBytes() }

                if (bytes == null) {
                    Toast.makeText(appContext, "Failed to read image", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val fileName = "$userId-${System.currentTimeMillis()}.jpg"

                SupabaseNetwork.client.storage
                    .from("avatars")
                    .upload(fileName, bytes, upsert = true)

                val publicUrl = SupabaseNetwork.client.storage
                    .from("avatars")
                    .publicUrl(fileName)

                saveProfileToDbAndSupabase(publicUrl)

                Toast.makeText(appContext, "Photo uploaded successfully!", Toast.LENGTH_SHORT).show()

            } catch (e: Exception) {
                Log.e("UPLOAD_DEBUG", "Upload failed", e)
                Toast.makeText(appContext, "Upload failed: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                isUploadingPhoto = false
            }
        }
    }

    fun saveProfileToDbAndSupabase(photoUrl: String? = userProfile?.photoUrl) {
        val profile = userProfile?.copy(photoUrl = photoUrl) ?: return

        viewModelScope.launch {
            try {
                SupabaseNetwork.client
                    .postgrest["profiles"]
                    .upsert(profile)

                userProfile = profile

            } catch (e: Exception) {
                Log.e("SUPABASE_PROFILE", "Failed to save profile", e)
            }
        }
    }
}