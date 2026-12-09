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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var showEditDialog by mutableStateOf(false)

    init {
        loadProfile()
        loadChatStats()
    }

    fun loadProfile() {
        val userId = effectiveUserId
        if (userId.isBlank()) {
            isLoading = false
            if (userProfile == null) {
                userProfile = UserProfile(
                    id = "",
                    name = "User",
                    email = "-",
                    major = "-"
                )
            }
            errorMessage = "Session is over, please login!"
            return
        }

        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val cached = withContext(Dispatchers.IO) {
                    db.userProfileDao().getProfile(userId).firstOrNull()
                }
                if (cached != null) {
                    userProfile = cached
                }

                val remoteProfile = SupabaseNetwork.client
                    .postgrest["profiles"]
                    .select {
                        filter { eq("id", userId) }
                    }
                    .decodeSingleOrNull<UserProfile>()

                if (remoteProfile != null) {
                    userProfile = remoteProfile
                    withContext(Dispatchers.IO) {
                        db.userProfileDao().saveProfile(remoteProfile)
                    }
                } else if (userProfile == null) {
                    val fallback = UserProfile(
                        id = userId,
                        name = "User",
                        email = "-",
                        major = "-"
                    )
                    userProfile = fallback
                    withContext(Dispatchers.IO) {
                        db.userProfileDao().saveProfile(fallback)
                    }
                }
            } catch (e: Exception) {
                Log.e("SUPABASE_ERROR", "Failed to load profile!", e)
                if (userProfile == null) {
                    userProfile = UserProfile(
                        id = userId,
                        name = "User",
                        email = "-",
                        major = "-"
                    )
                }
                errorMessage = "Failed to load, please try again!"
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
                Log.e("PROFILE_STATS", "Failed to load stats!", e)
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
        val cleanName = name.trim().ifBlank { current.name.ifBlank { "User" } }
        val updated = current.copy(
            id = current.id.ifBlank { effectiveUserId },
            name = cleanName,
            studentId = studentId?.trim()?.ifBlank { null },
            phone = phone?.trim()?.ifBlank { null },
            email = email.trim(),
            major = major.trim(),
            age = age
        )

        viewModelScope.launch {
            try {
                errorMessage = null
                SupabaseNetwork.client
                    .postgrest["profiles"]
                    .upsert(updated)

                withContext(Dispatchers.IO) {
                    db.userProfileDao().saveProfile(updated)
                }

                userProfile = updated
                showEditDialog = false
                Toast.makeText(
                    appContext,
                    "Profile has been saved",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                Log.e("PROFILE_EDIT", "Failed to save profile!", e)
                errorMessage = "Failed to save profile!"
                Toast.makeText(
                    appContext,
                    "Failed to save profile, try again!",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun uploadPhoto(uri: Uri) {
        val userId = currentUserId
        if (userId.isBlank()) {
            isUploadingPhoto = false
            Toast.makeText(appContext, "Session is over, please login!", Toast.LENGTH_SHORT).show()
            return
        }

        if (isUploadingPhoto) return

        viewModelScope.launch {
            isUploadingPhoto = true
            errorMessage = null
            try {
                val bytes = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }

                if (bytes == null || bytes.isEmpty()) {
                    Toast.makeText(appContext, "Image couldn't load!", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val fileName = "$userId-${System.currentTimeMillis()}.jpg"

                SupabaseNetwork.client.storage
                    .from("avatars")
                    .upload(fileName, bytes, upsert = true)

                val publicUrl = SupabaseNetwork.client.storage
                    .from("avatars")
                    .publicUrl(fileName)

                val current = userProfile ?: UserProfile(
                    id = userId,
                    name = "User",
                    email = "-",
                    major = "-"
                )
                val updated = current.copy(id = userId, photoUrl = publicUrl)

                SupabaseNetwork.client
                    .postgrest["profiles"]
                    .upsert(updated)

                withContext(Dispatchers.IO) {
                    db.userProfileDao().saveProfile(updated)
                }

                userProfile = updated
                Toast.makeText(appContext, "Profile picture has been updated!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.e("UPLOAD_DEBUG", "Failed to upload profile picture!", e)
                errorMessage = "Failed to upload profile picture!"
                Toast.makeText(appContext, "Failed to upload profile picture, try again later!", Toast.LENGTH_SHORT).show()
            } finally {
                isUploadingPhoto = false
            }
        }
    }
}