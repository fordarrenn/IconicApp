package org.umn.iconic.screens.authentication

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.umn.iconic.network.SupabaseNetwork

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    private val allowedDomains = listOf(
        "@student.umn.ac.id",
        "@gmail.com",
        "@yahoo.com",
        "@yahoo.co.id"
    )

    fun clearError() {
        _errorMessage.value = null
    }

    private fun isValidEmailDomain(email: String): Boolean {
        return allowedDomains.any { domain ->
            email.endsWith(domain, ignoreCase = true)
        }
    }

    fun getCurrentUserId(): String? {
        return SupabaseNetwork.client.auth.currentUserOrNull()?.id
    }

    // FUNGSI BARU: MENYIMPAN SESI LOGIN KE HP
    private fun saveLoginSession(userId: String) {
        val prefs = getApplication<Application>().getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("user_id", userId).apply()
    }

    // FUNGSI BARU: CEK APAKAH SUDAH LOGIN
    fun isUserLoggedIn(): Boolean {
        val prefs = getApplication<Application>().getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        return prefs.getString("user_id", null) != null
    }

    // FUNGSI BARU UNTUK MENYIMPAN TOKEN
    private fun saveDeviceToken() {
        val userId = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: return
        val sessionToken = SupabaseNetwork.client.auth.currentSessionOrNull()?.accessToken ?: return

        viewModelScope.launch {
            try {
                val tokenData = mapOf(
                    "user_id" to userId,
                    "fcm_token" to sessionToken,
                    "device_name" to "Android Device"
                )
                SupabaseNetwork.client.postgrest["device_tokens"].upsert(tokenData)
                Log.d("DEVICE_TOKEN", "Token berhasil disimpan ke database!")
            } catch (e: Exception) {
                Log.e("DEVICE_TOKEN", "Gagal simpan token: ${e.message}")
            }
        }
    }

    // Sign up
    fun registerUser(
        name: String,
        studentId: String,
        email: String,
        password: String,
        onSuccess: () -> Unit
    ) {
        clearError()

        val cleanName = name.trim()
        val cleanStudentId = studentId.trim()
        val cleanEmail = email.trim()
        val cleanPassword = password.trim()

        if (cleanName.isBlank() || cleanStudentId.isBlank() || cleanEmail.isBlank() || cleanPassword.isBlank()) {
            _errorMessage.value = "Semua kolom harus diisi!"
            return
        }

        if (!isValidEmailDomain(cleanEmail)) {
            _errorMessage.value = "Email harus menggunakan domain @student.umn.ac.id, @gmail.com, atau @yahoo.com"
            return
        }

        if (cleanPassword.length < 6) {
            _errorMessage.value = "Password minimal 6 karakter!"
            return
        }

        viewModelScope.launch {
            try {
                clearError()
                SupabaseNetwork.client.auth.signUpWith(Email) {
                    this.email = cleanEmail
                    this.password = cleanPassword
                    this.data = buildJsonObject {
                        put("full_name", cleanName)
                        put("student_id", cleanStudentId)
                    }
                }

                // Simpan token & sesi setelah register
                saveDeviceToken()
                val newUserId = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: ""
                saveLoginSession(newUserId)

                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = "Gagal mendaftar: ${e.localizedMessage ?: "Terjadi kesalahan"}"
            }
        }
    }

    // Login
    fun loginUser(
        email: String,
        password: String,
        onSuccess: () -> Unit
    ) {
        clearError()

        val cleanEmail = email.trim()
        val cleanPassword = password.trim()

        if (cleanEmail.isBlank() || cleanPassword.isBlank()) {
            _errorMessage.value = "Email dan password tidak boleh kosong!"
            return
        }

        if (!isValidEmailDomain(cleanEmail)) {
            _errorMessage.value = "Gunakan email resmi (@student.umn.ac.id, @gmail.com, atau @yahoo.com)"
            return
        }

        viewModelScope.launch {
            try {
                clearError()
                SupabaseNetwork.client.auth.signInWith(Email) {
                    this.email = cleanEmail
                    this.password = cleanPassword
                }

                // Simpan token & sesi setelah login sukses
                saveDeviceToken()
                val currentUserId = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: ""
                saveLoginSession(currentUserId)

                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = "Gagal login: ${e.localizedMessage ?: "Periksa kembali email dan password Anda"}"
            }
        }
    }
}