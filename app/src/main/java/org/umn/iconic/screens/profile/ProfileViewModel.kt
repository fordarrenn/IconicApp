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
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import org.umn.iconic.data.Message
import org.umn.iconic.data.UserProfile
import org.umn.iconic.data.db.AppDatabase
import org.umn.iconic.network.SupabaseNetwork

class ProfileViewModel(
    context: Context,
    val targetUserId: String? = null
) : ViewModel() {

    private val appContext = context.applicationContext
    private val db = AppDatabase.getDatabase(appContext)

    val currentUserId: String
        get() = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: ""

    val effectiveUserId: String
        get() = targetUserId.takeIf { !it.isNullOrBlank() } ?: currentUserId

    val isOwnProfile: Boolean
        get() = targetUserId.isNullOrBlank() || targetUserId == currentUserId

    var userProfile by mutableStateOf<UserProfile?>(null)
        private set

    var totalChats by mutableStateOf(0)
        private set

    var isUploadingPhoto by mutableStateOf(false)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var showEditDialog by mutableStateOf(false)

    init {
        loadProfile()
        loadChatStats()
    }

    fun loadProfile() {
        val userId = effectiveUserId
        if (userId.isBlank()) return

        viewModelScope.launch {
            isLoading = true
            try {
                // 1. Load cached profile from Room database
                val cached = db.userProfileDao().getProfile(userId).firstOrNull()
                if (cached != null) {
                    userProfile = cached
                }

                // 2. Fetch fresh profile from Supabase
                val remoteProfile = SupabaseNetwork.client
                    .postgrest["profiles"]
                    .select {
                        filter { eq("id", userId) }
                    }
                    .decodeSingleOrNull<UserProfile>()

                if (remoteProfile != null) {
                    userProfile = remoteProfile
                    // Save to Room DB
                    db.userProfileDao().saveProfile(remoteProfile)
                } else if (userProfile == null) {
                    val fallback = UserProfile(
                        id = userId,
                        name = "Student User",
                        email = "-",
                        major = "-"
                    )
                    userProfile = fallback
                    db.userProfileDao().saveProfile(fallback)
                }
            } catch (e: Exception) {
                Log.e("SUPABASE_ERROR", "Failed to load profile", e)
            } finally {
                isLoading = false
            }
        }
    }

    private fun loadChatStats() {
        val userId = effectiveUserId
        if (userId.isBlank()) return

        viewModelScope.launch {
            try {
                val result = SupabaseNetwork.client.postgrest["messages"].select {
                    filter { like("chat_room_id", "%$userId%") }
                }
                val allMessages = result.decodeList<Message>()
                totalChats = allMessages.map { it.chatRoomId }.distinct().size
            } catch (e: Exception) {
                Log.e("PROFILE_STATS", "Failed to load chat stats", e)
            }
        }
    }

    fun updateProfileDetails(
        name: String,
        studentId: String?,
        phone: String?,
        email: String,
        major: String,
        age: Int?
    ) {
        val current = userProfile ?: return
        val updated = current.copy(
            name = name.trim(),
            studentId = studentId?.trim(),
            phone = phone?.trim(),
            email = email.trim(),
            major = major.trim(),
            age = age
        )

        viewModelScope.launch {
            try {
                // Save to Supabase
                SupabaseNetwork.client
                    .postgrest["profiles"]
                    .upsert(updated)

                // Save to Room DB
                db.userProfileDao().saveProfile(updated)

                userProfile = updated
                showEditDialog = false
                Toast.makeText(appContext, "Profile updated!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.e("PROFILE_EDIT", "Failed to edit profile", e)
                Toast.makeText(appContext, "Failed to update: ${e.message}", Toast.LENGTH_LONG).show()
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

    private fun saveProfileToDbAndSupabase(photoUrl: String? = userProfile?.photoUrl) {
        val profile = userProfile?.copy(photoUrl = photoUrl) ?: return

        viewModelScope.launch {
            try {
                SupabaseNetwork.client
                    .postgrest["profiles"]
                    .upsert(profile)

                db.userProfileDao().saveProfile(profile)
                userProfile = profile
            } catch (e: Exception) {
                Log.e("SUPABASE_PROFILE", "Failed to save profile", e)
            }
        }
    }
}
