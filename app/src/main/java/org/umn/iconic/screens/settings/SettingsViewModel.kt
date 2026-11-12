package org.umn.iconic.screens.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.launch
import org.umn.iconic.network.SupabaseNetwork

class SettingsViewModel : ViewModel() {

    // State Pengaturan Lokal Layar
    var ghostMode by mutableStateOf(false)
        private set

    var verifiedOnly by mutableStateOf(true)
        private set

    var flashAlerts by mutableStateOf(true)
        private set

    var countdownReminder by mutableStateOf(true)
        private set

    // --- Kumpulan Aksi (Diubah dari set... ke update... agar tidak bentrok) ---

    fun updateGhostMode(enabled: Boolean) {
        ghostMode = enabled
    }

    fun updateVerifiedOnly(enabled: Boolean) {
        verifiedOnly = enabled
    }

    fun updateFlashAlerts(enabled: Boolean) {
        flashAlerts = enabled
    }

    fun updateCountdownReminder(enabled: Boolean) {
        countdownReminder = enabled
    }

    // Fungsi Log Out dari Supabase
    fun logout(onLogoutSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                SupabaseNetwork.client.auth.signOut()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                // Tetap arahkan kembali ke halaman Login
                onLogoutSuccess()
            }
        }
    }
}