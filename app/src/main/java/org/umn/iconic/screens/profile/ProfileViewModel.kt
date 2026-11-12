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
import org.umn.iconic.data.AppDatabase
import org.umn.iconic.data.UserProfile
import org.umn.iconic.network.SupabaseNetwork

class ProfileViewModel(context: Context) : ViewModel() {

    private val dao = AppDatabase.getDatabase(context).userProfileDao()

    private val currentUserId: String = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: ""

    var userProfile by mutableStateOf<UserProfile?>(null)
    var isUploadingPhoto by mutableStateOf(false)

    init {
        Log.d("CEK_USER_ID", "ID User saat ini: $currentUserId")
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
                        name = "Login page BYPASSED (jgn upload foto plis)",
                        email = "-",
                        major = "-"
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
                Log.e("SUPABASE_ERROR", "Gagal load profile: ${e.message}")
            }
        }
    }

    fun uploadPhoto(uri: Uri, context: Context) {
        if (currentUserId.isBlank()) {
            Log.e("UPLOAD_DEBUG", "Gagal upload: currentUserId kosong! Silakan login dulu.")
            Toast.makeText(context, "Gagal: Anda belum login (Mode Bypass)", Toast.LENGTH_LONG).show()
            return
        }

        isUploadingPhoto = true
        viewModelScope.launch {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val bytes = inputStream?.readBytes()
                inputStream?.close()

                if (bytes == null) {
                    Log.e("UPLOAD_DEBUG", "Gagal membaca gambar dari URI")
                    Toast.makeText(context, "Gagal membaca gambar", Toast.LENGTH_SHORT).show()
                    isUploadingPhoto = false
                    return@launch
                }

                val fileName = "$currentUserId-${System.currentTimeMillis()}.jpg"
                Log.d("UPLOAD_DEBUG", "Mulai upload ke Supabase: $fileName")

                SupabaseNetwork.client.storage.from("avatars").upload(fileName, bytes, upsert = true)

                val publicUrl = SupabaseNetwork.client.storage.from("avatars").publicUrl(fileName)
                Log.d("UPLOAD_DEBUG", "Upload sukses! URL: $publicUrl")

                saveProfileToDbAndSupabase(photoUrl = publicUrl)

                Toast.makeText(context, "Foto berhasil diunggah!", Toast.LENGTH_SHORT).show()

            } catch (e: Exception) {
                Log.e("UPLOAD_DEBUG", "Gagal Upload: ${e.message}")
                Toast.makeText(context, "Gagal upload: ${e.message}", Toast.LENGTH_LONG).show()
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
                Log.e("SUPABASE_ERROR", "Gagal simpan ke tabel profiles: ${e.message}")
                e.printStackTrace()
            }
        }
    }
}