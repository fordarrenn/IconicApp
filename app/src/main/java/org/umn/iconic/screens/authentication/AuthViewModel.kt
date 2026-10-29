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

    // 1. Fungsi untuk Mendaftar Akun Baru (Sign Up)
    fun registerUser(
        name: String,
        studentId: String,
        email: String,
        password: String,
        onSuccess: () -> Unit
    ) {
        if (name.isBlank() || studentId.isBlank() || email.isBlank() || password.isBlank()) {
            _errorMessage.value = "Semua kolom harus diisi!"
            return
        }

        viewModelScope.launch {
            auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener { authResult ->
                    val uid = authResult.user?.uid ?: ""

                    val userProfile = hashMapOf(
                        "uid" to uid,
                        "name" to name,
                        "studentId" to studentId,
                        "email" to email
                    )

                    firestore.collection("users").document(uid)
                        .set(userProfile)
                        .addOnCompleteListener {
                            // Keluarkan sesi otomatis agar pengguna tidak tertahan dalam kondisi ter-login,
                            // lalu panggil onSuccess() untuk pemicu pindah layar di MainActivity.
                            auth.signOut()
                            _errorMessage.value = null
                            onSuccess()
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
        if (email.isBlank() || password.isBlank()) {
            _errorMessage.value = "Email dan password tidak boleh kosong!"
            return
        }

        viewModelScope.launch {
            auth.signInWithEmailAndPassword(email, password)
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