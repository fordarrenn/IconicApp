package org.umn.iconic.screens.maps

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch
import org.umn.iconic.network.SupabaseNetwork
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class MapsViewModel : ViewModel() {

    var searchQuery by mutableStateOf("")
        private set

    var selectedFilter by mutableStateOf("All Spot")
        private set

    val umnLocation = LatLng(-6.2575, 106.6185)

    var realLocation by mutableStateOf<LatLng?>(null)
        private set

    var isLocationPermissionGranted by mutableStateOf(false)
        private set

    // FUNGSI INI YANG MENYIMPAN LOKASI KE SUPABASE
    fun updateRealLocation(latLng: LatLng) {
        realLocation = latLng

        viewModelScope.launch {
            try {
                val currentUserId = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: return@launch
                // Simpan koordinat latitude & longitude ke tabel profiles
                SupabaseNetwork.client.postgrest["profiles"].update(
                    {
                        set("last_latitude", latLng.latitude)
                        set("last_longitude", latLng.longitude)
                    }
                ) {
                    filter { eq("id", currentUserId) }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery = query
    }

    fun selectFilter(filter: String) {
        selectedFilter = filter
    }

    fun updateLocationPermissionGranted(granted: Boolean) {
        isLocationPermissionGranted = granted
    }

    fun getBlurredLocation(lat: Double, lng: Double, radiusMeters: Double = 100.0): LatLng {
        val metersPerDegree = 111000.0
        val u = Random.nextDouble()
        val v = Random.nextDouble()
        val w = (radiusMeters / metersPerDegree) * sqrt(u)
        val t = 2 * Math.PI * v

        val dx = w * cos(t)
        val dy = (w * sin(t)) / cos(Math.toRadians(lat))
        return LatLng(lat + dx, lng + dy)
    }
}