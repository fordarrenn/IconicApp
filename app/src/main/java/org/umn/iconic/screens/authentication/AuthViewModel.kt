
package org.umn.iconic.screens.authentication

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope

import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

import org.umn.iconic.network.SupabaseNetwork

class AuthViewModel(application: Application) :
    AndroidViewModel(application) {

    private val _errorMessage =
        MutableStateFlow<String?>(null)

    val errorMessage: StateFlow<String?> = _errorMessage

    private val allowedDomains = listOf(
        "@student.umn.ac.id",
        "@gmail.com",
        "@yahoo.com",
        "@yahoo.co.id"
    )

    // Clear old authentication errors.
    fun clearError() {
        _errorMessage.value = null
    }

    private fun isValidEmailDomain(email: String): Boolean {
        return allowedDomains.any { domain ->
            email.endsWith(domain, ignoreCase = true)
        }
    }

    // =========================
    // SIGN UP
    // =========================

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

        if (
            cleanName.isBlank() ||
            cleanStudentId.isBlank() ||
            cleanEmail.isBlank() ||
            cleanPassword.isBlank()
        ) {
            _errorMessage.value =
                "Semua kolom harus diisi!"
            return
        }

        if (!isValidEmailDomain(cleanEmail)) {
            _errorMessage.value =
                "Email harus menggunakan domain @student.umn.ac.id, @gmail.com, atau @yahoo.com"
            return
        }

        if (cleanPassword.length < 6) {
            _errorMessage.value =
                "Password minimal 6 karakter!"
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

                // Registration succeeded.
                onSuccess()

            } catch (e: Exception) {

                _errorMessage.value =
                    "Gagal mendaftar: ${
                        e.localizedMessage
                            ?: "Terjadi kesalahan"
                    }"
            }
        }
    }

    // =========================
    // LOGIN
    // =========================

    fun loginUser(
        email: String,
        password: String,
        onSuccess: () -> Unit
    ) {

        clearError()

        val cleanEmail = email.trim()
        val cleanPassword = password.trim()

        if (
            cleanEmail.isBlank() ||
            cleanPassword.isBlank()
        ) {
            _errorMessage.value =
                "Email dan password tidak boleh kosong!"
            return
        }

        if (!isValidEmailDomain(cleanEmail)) {
            _errorMessage.value =
                "Gunakan email resmi (@student.umn.ac.id, @gmail.com, atau @yahoo.com)"
            return
        }

        viewModelScope.launch {

            try {

                clearError()

                SupabaseNetwork.client.auth.signInWith(Email) {

                    this.email = cleanEmail
                    this.password = cleanPassword
                }

                // Login succeeded.
                onSuccess()

            } catch (e: Exception) {

                _errorMessage.value =
                    "Gagal login: ${
                        e.localizedMessage
                            ?: "Periksa kembali email dan password Anda"
                    }"
            }
        }
    }
}
