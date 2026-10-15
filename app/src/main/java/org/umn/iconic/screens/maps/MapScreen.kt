package org.umn.iconic.screens.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.iconic.components.*
import org.umn.iconic.data.MockData
import org.umn.iconic.ui.theme.*

// Import khusus Google Maps Compose
import com.google.maps.android.compose.*
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.CameraPosition
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapsScreen(
    isGpsBlurEnabled: Boolean, // Terima status GPS Blur dari MainActivity
    onOpenChat: (String) -> Unit = {},
    onOpenProfile: (String) -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All Spot") }

    // Tentukan lokasi asli pengguna (misal: area kampus UMN)
    val realLocation = LatLng(-6.2575, 106.6185)

    // Hitung posisi koordinat (jika blur aktif, geser acak ~100 meter)
    val displayLocation = remember(isGpsBlurEnabled, realLocation) {
        if (isGpsBlurEnabled) {
            getBlurredLocation(realLocation.latitude, realLocation.longitude)
        } else {
            realLocation
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(displayLocation, 16f)
    }

    Column(Modifier.fillMaxSize().background(AppBackground)) {

        // ── Top bar ─────────────────────────────────────────────
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Explore, null, tint = PurplePrimary)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Explore Map", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    "• Campus Radar Active • 18 Friends",
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }
            IconButton(onClick = {}) { Icon(Icons.Default.Notifications, null) }
            AvatarBadge(size = 32)
        }

        // PRIVACY BLUR PILL
        Row(
            Modifier
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(if (isGpsBlurEnabled) PurplePrimaryLight else Color.LightGray.copy(alpha = 0.3f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Lock, null, tint = if (isGpsBlurEnabled) PurplePrimary else Color.Gray, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                if (isGpsBlurEnabled) "GPS Blur Active • ~100m" else "GPS Blur Inactive (Precise)",
                fontSize = 10.sp,
                color = if (isGpsBlurEnabled) PurplePrimaryDark else Color.DarkGray
            )
            Spacer(Modifier.weight(1f))
            Text("Kampus Gedung C", fontSize = 10.sp, color = TextSecondary)
        }

        Spacer(Modifier.height(10.dp))

        // SEARCH
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Find a hangout spot, building, or friend...", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            shape = RoundedCornerShape(28.dp),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(10.dp))

        // FILTERS
        val filters = listOf("All Spot (18)", "Cafe & Canteen (7)", "Library (3)")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filters) { f ->
                val selected = filter == f.substringBefore(" (")
                FilterChip(
                    selected = selected,
                    onClick = { filter = f.substringBefore(" (") },
                    label = { Text(f, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PurplePrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // ── GOOGLE MAPS AREA ─────────────────────────────────────
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(20.dp))
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(isMyLocationEnabled = false)
            ) {
                if (isGpsBlurEnabled) {
                    // 1. Jika GPS Blur AKTIF:
                    // Tampilkan HANYA lingkaran ungu transparan (TANPA PIN SAMA SEKALI)
                    Circle(
                        center = displayLocation,
                        radius = 100.0,
                        fillColor = PurplePrimary.copy(alpha = 0.25f),
                        strokeColor = PurplePrimary,
                        strokeWidth = 2f
                    )
                } else {
                    // 2. Jika GPS Blur MATI:
                    // Tampilkan semua pin dari MockData + Pin Presisi Kamu
                    MockData.mapPins.forEach { pin ->
                        Marker(
                            state = MarkerState(position = pin.position),
                            title = pin.label,
                            snippet = pin.subLabel
                        )
                    }

                    Marker(
                        state = MarkerState(position = displayLocation),
                        title = "You are here (Precise)"
                    )
                }
            }

            // Tombol Kontrol Mengambang (Floating Control)
            Column(
                Modifier.align(Alignment.TopEnd).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FloatingActionButton(
                    onClick = {},
                    containerColor = Color.White,
                    contentColor = PurplePrimary,
                    modifier = Modifier.size(40.dp)
                ) { Icon(Icons.Default.MyLocation, null, modifier = Modifier.size(18.dp)) }

                FloatingActionButton(
                    onClick = {},
                    containerColor = Color.White,
                    contentColor = PurplePrimary,
                    modifier = Modifier.size(40.dp)
                ) { Icon(Icons.Default.Layers, null, modifier = Modifier.size(18.dp)) }
            }

            // Tag status di tengah bawah peta
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1F1B2E))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    if (isGpsBlurEnabled) "You're here (Blurred Area)" else "You're here (Precise)",
                    color = Color.White,
                    fontSize = 10.sp
                )
            }
        }

        // ── CURRENT SPOT / KARTU DETAIL LOKASI DI BAWAH ──────────
        Card(
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(PurplePrimaryLight),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.LocalCafe, null, tint = PurplePrimary) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Kantin C (Area Meja #14)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("350m from you • 4 min walk", fontSize = 11.sp, color = TextSecondary)
                    }
                    TagChip(
                        "42 min left",
                        containerColor = SuccessGreen.copy(alpha = 0.15f),
                        contentColor = SuccessGreen,
                        fontSize = 10
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarBadge(size = 40)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Valery, 21", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Teknik Informatika '24", fontSize = 11.sp, color = TextSecondary)
                    }
                    OutlinedButton(onClick = { onOpenProfile("Valery") }, shape = RoundedCornerShape(20.dp)) {
                        Text("See Profile", fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Looking for someone to play Valorant 🎮", fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagChip("#LFG Competitive", containerColor = PurplePrimaryLight, contentColor = PurplePrimaryDark)
                    TagChip("#LFG", containerColor = PurplePrimaryLight, contentColor = PurplePrimaryDark)
                    TagChip("#MejaColokan", containerColor = PurplePrimaryLight, contentColor = PurplePrimaryDark)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onOpenChat("Valery") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                    ) {
                        Icon(Icons.Default.Bolt, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Send Icebreaker", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { onOpenProfile("Valery") }, shape = RoundedCornerShape(24.dp)) {
                        Icon(Icons.Default.Person, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Profile", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// Fungsi pembantu untuk menggeser koordinat secara acak dalam radius meter tertentu (Default 100m)
private fun getBlurredLocation(lat: Double, lng: Double, radiusMeters: Double = 100.0): LatLng {
    val metersPerDegree = 111000.0
    val u = Random.nextDouble()
    val v = Random.nextDouble()
    val w = (radiusMeters / metersPerDegree) * sqrt(u)
    val t = 2 * Math.PI * v
    val dx = w * cos(t)
    val dy = (w * sin(t)) / cos(Math.toRadians(lat))
    return LatLng(lat + dx, lng + dy)
}