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
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.umn.iconic.data.Message
import org.umn.iconic.data.UserProfile
import org.umn.iconic.data.db.AppDatabase
import org.umn.iconic.network.SupabaseNetwork

@Serializable
private data class RemoteProfileRow(
    val id: String,
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("student_id") val studentId: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val major: String? = null,
    val age: Int? = null,
    @SerialName("photo_url") val photoUrl: String? = null
)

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

    private fun RemoteProfileRow.toUserProfile(
        fallbackUserId: String,
        existing: UserProfile?
    ): UserProfile {
        val authEmail = SupabaseNetwork.client.auth.currentUserOrNull()?.email ?: ""
        return UserProfile(
            id = id.ifBlank { fallbackUserId },
            name = fullName?.trim()?.takeIf { it.isNotBlank() } ?: existing?.name ?: "Student",
            studentId = studentId?.trim()?.takeIf { it.isNotBlank() } ?: existing?.studentId,
            phone = phone?.trim()?.takeIf { it.isNotBlank() } ?: existing?.phone,
            email = email?.trim()?.takeIf { it.isNotBlank() } ?: existing?.email ?: authEmail,
            major = major?.trim()?.takeIf { it.isNotBlank() } ?: existing?.major ?: "Major",
            age = age ?: existing?.age,
            photoUrl = photoUrl?.trim()?.takeIf { it.isNotBlank() } ?: existing?.photoUrl,
            lastLatitude = existing?.lastLatitude,
            lastLongitude = existing?.lastLongitude,
            hangoutsJoined = existing?.hangoutsJoined ?: 0,
            flashMatches = existing?.flashMatches ?: 0,
            trustScore = existing?.trustScore ?: 100,
            isOnline = existing?.isOnline ?: false
        )
    }

    fun loadProfile() {
        val userId = effectiveUserId
        if (userId.isBlank()) {
            isLoading = false
            if (userProfile == null) {
                userProfile = UserProfile(
                    id = "",
                    name = "Student",
                    email = "",
                    major = "Major"
                )
            }
            errorMessage = "Session expired. Please log in again."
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

                val remoteRow = SupabaseNetwork.client
                    .postgrest["profiles"]
                    .select(
                        columns = Columns.list(
                            "id",
                            "full_name",
                            "student_id",
                            "phone",
                            "email",
                            "major",
                            "age",
                            "photo_url"
                        )
                    ) {
                        filter { eq("id", userId) }
                    }
                    .decodeSingleOrNull<RemoteProfileRow>()

                if (remoteRow != null) {
                    val mapped = remoteRow.toUserProfile(userId, cached)
                    userProfile = mapped
                    withContext(Dispatchers.IO) {
                        db.userProfileDao().saveProfile(mapped)
                    }
                } else if (userProfile == null) {
                    val fallback = UserProfile(
                        id = userId,
                        name = "Student",
                        email = SupabaseNetwork.client.auth.currentUserOrNull()?.email ?: "",
                        major = "Major"
                    )
                    userProfile = fallback
                    withContext(Dispatchers.IO) {
                        db.userProfileDao().saveProfile(fallback)
                    }
                }
            } catch (e: Exception) {
                Log.e("SUPABASE_ERROR", "Failed to load profile", e)
                if (userProfile == null) {
                    userProfile = UserProfile(
                        id = userId,
                        name = "Student",
                        email = "",
                        major = "Major"
                    )
                }
                errorMessage = "Failed to load profile. Pull down to try again."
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
        val userId = current.id.ifBlank { effectiveUserId }
        val cleanName = name.trim().ifBlank { current.name.ifBlank { "Student" } }
        val updated = current.copy(
            id = userId,
            name = cleanName,
            studentId = studentId?.trim()?.ifBlank { null },
            phone = phone?.trim()?.ifBlank { null },
            email = email.trim(),
            major = major.trim().ifBlank { "Major" },
            age = age
        )

        viewModelScope.launch {
            try {
                errorMessage = null
                val payload = mapOf(
                    "id" to userId,
                    "full_name" to updated.name,
                    "student_id" to updated.studentId,
                    "phone" to updated.phone,
                    "email" to updated.email,
                    "major" to updated.major,
                    "age" to updated.age,
                    "photo_url" to updated.photoUrl
                )
                SupabaseNetwork.client
                    .postgrest["profiles"]
                    .upsert(payload)

                withContext(Dispatchers.IO) {
                    db.userProfileDao().saveProfile(updated)
                }

                userProfile = updated
                showEditDialog = false
                Toast.makeText(appContext, "Profile updated.", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.e("PROFILE_EDIT", "Failed to update profile", e)
                errorMessage = "Failed to save profile. Please try again."
                Toast.makeText(appContext, "Failed to save profile.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun uploadPhoto(uri: Uri) {
        val userId = currentUserId
        if (userId.isBlank()) {
            isUploadingPhoto = false
            Toast.makeText(appContext, "Please log in again.", Toast.LENGTH_SHORT).show()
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
                    Toast.makeText(appContext, "Unable to read image.", Toast.LENGTH_SHORT).show()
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
                    name = "Student",
                    email = "",
                    major = "Major"
                )
                val updated = current.copy(id = userId, photoUrl = publicUrl)

                val payload = mapOf(
                    "id" to userId,
                    "full_name" to updated.name,
                    "student_id" to updated.studentId,
                    "phone" to updated.phone,
                    "email" to updated.email,
                    "major" to updated.major,
                    "age" to updated.age,
                    "photo_url" to publicUrl
                )

                SupabaseNetwork.client
                    .postgrest["profiles"]
                    .upsert(payload)

                withContext(Dispatchers.IO) {
                    db.userProfileDao().saveProfile(updated)
                }

                userProfile = updated
                Toast.makeText(appContext, "Profile photo updated.", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.e("UPLOAD_DEBUG", "Failed to upload photo", e)
                errorMessage = "Failed to upload photo. Please try again."
                Toast.makeText(appContext, "Failed to upload photo.", Toast.LENGTH_SHORT).show()
            } finally {
                isUploadingPhoto = false
            }
        }
    }
}