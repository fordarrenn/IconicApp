package org.umn.iconic.screens.authentication

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    // Domain email yang diizinkan untuk registrasi & login
    private val allowedDomains = listOf(
        "@student.umn.ac.id",
        "@gmail.com",
        "@yahoo.com",
        "@yahoo.co.id"
    )

    private fun isValidEmailDomain(email: String): Boolean {
        return allowedDomains.any { domain -> email.endsWith(domain, ignoreCase = true) }
    }

    // 1. Fungsi untuk Mendaftar Akun Baru (Sign Up)
    fun registerUser(
        name: String,
        studentId: String,
        email: String,
        password: String,
        onSuccess: () -> Unit
    ) {
        val cleanName = name.trim()
        val cleanStudentId = studentId.trim()
        val cleanEmail = email.trim()
        val cleanPassword = password.trim()

        // Validasi 1: Kelengkapan input
        if (cleanName.isBlank() || cleanStudentId.isBlank() || cleanEmail.isBlank() || cleanPassword.isBlank()) {
            _errorMessage.value = "Semua kolom harus diisi!"
            return
        }

        // Validasi 2: Cek apakah domain email termasuk (UMN, Gmail, atau Yahoo)
        if (!isValidEmailDomain(cleanEmail)) {
            _errorMessage.value = "Email harus menggunakan domain @student.umn.ac.id, @gmail.com, atau @yahoo.com"
            return // Mencegah pendaftaran jika domain di luar daftar
        }

        // Validasi 3: Keamanan Password Minimum
        if (cleanPassword.length < 6) {
            _errorMessage.value = "Password minimal 6 karakter!"
            return
        }

        viewModelScope.launch {
            auth.createUserWithEmailAndPassword(cleanEmail, cleanPassword)
                .addOnSuccessListener { authResult ->
                    val uid = authResult.user?.uid ?: ""

                    val userProfile = hashMapOf(
                        "uid" to uid,
                        "name" to cleanName,
                        "studentId" to cleanStudentId,
                        "email" to cleanEmail
                    )

                    firestore.collection("users").document(uid)
                        .set(userProfile)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                auth.signOut()
                                _errorMessage.value = null
                                onSuccess()
                            } else {
                                _errorMessage.value = "Gagal menyimpan data ke Firestore: ${task.exception?.localizedMessage}"
                            }
                        }
                }
                .addOnFailureListener { e ->
                    _errorMessage.value = "Gagal mendaftar: ${e.localizedMessage}"
                }
        }
    }

    // 2. Fungsi untuk Masuk (Sign In / Login)
    fun loginUser(
        email: String,
        password: String,
        onSuccess: () -> Unit
    ) {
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
            auth.signInWithEmailAndPassword(cleanEmail, cleanPassword)
                .addOnSuccessListener {
                    _errorMessage.value = null
                    onSuccess()
                }
                .addOnFailureListener { e ->
                    _errorMessage.value = "Gagal login: ${e.localizedMessage}"
                }
        }
    }
}