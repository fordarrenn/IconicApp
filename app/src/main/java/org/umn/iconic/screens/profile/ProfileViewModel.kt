package org.umn.iconic.screens.profile

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import io.github.jan.supabase.storage.upload
import kotlinx.coroutines.launch
import org.umn.iconic.data.AppDatabase
import org.umn.iconic.data.UserProfile
import org.umn.iconic.network.SupabaseNetwork
import java.io.File
import java.io.FileOutputStream

class ProfileViewModel(context: Context) : ViewModel() {

    private val dao = AppDatabase.getDatabase(context).userProfileDao()

    private val currentUserId = "66b34917-e040-482b-9120-061a5962b3c8"

    var userProfile by mutableStateOf<UserProfile?>(null)
    var isUploadingPhoto by mutableStateOf(false)

    init {
        loadProfile()
    }

    private fun loadProfile() {
        viewModelScope.launch {
            dao.getProfile(currentUserId).collect { localData ->
                if (localData != null) {
                    userProfile = localData
                } else {
                    userProfile = UserProfile(
                        id = currentUserId,
                        name = "Jocellyn",
                        email = "jocellyn@umn.ac.id",
                        major = "Informatics"
                    )
                }
            }
        }

        viewModelScope.launch {
            try {
                val remoteProfile = SupabaseNetwork.client.postgrest["profiles"]
                    .select { filter { eq("id", currentUserId) } }
                    .decodeSingleOrNull<UserProfile>()

                remoteProfile?.let {
                    dao.saveProfile(it)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun uploadPhoto(uri: Uri, context: Context) {
        isUploadingPhoto = true
        viewModelScope.launch {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val tempFile = File.createTempFile("profile", ".jpg", context.cacheDir)
                val outputStream = FileOutputStream(tempFile)
                inputStream?.copyTo(outputStream)
                inputStream?.close()
                outputStream.close()

                val fileName = "$currentUserId.jpg"

                SupabaseNetwork.client.storage.from("avatars").upload(fileName, tempFile, upsert = true)

                val publicUrl = SupabaseNetwork.client.storage.from("avatars").publicUrl(fileName)

                saveProfileToDbAndSupabase(photoUrl = publicUrl)

            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isUploadingPhoto = false
            }
        }
    }

    fun saveProfileToDbAndSupabase(photoUrl: String? = userProfile?.photoUrl) {
        val updatedProfile = userProfile?.copy(photoUrl = photoUrl) ?: return

        viewModelScope.launch {
            dao.saveProfile(updatedProfile)

            try {
                SupabaseNetwork.client.postgrest["profiles"].upsert(updatedProfile)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}