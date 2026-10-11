package org.umn.iconic.screens.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.iconic.components.*
import org.umn.iconic.data.MockData
import org.umn.iconic.ui.theme.*

/**
 * MapsScreen — a MOCK layout. Replace the Box below with GoogleMap (maps-compose)
 * or Mapbox later. Pins come from MockData.mapPins and use normalized x/y.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapsScreen(
    onOpenChat: (String) -> Unit = {},
    onOpenProfile: (String) -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All Spot") }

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

        // PRIVACY BLUR
        Row(
            Modifier
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(PurplePrimaryLight)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Lock, null, tint = PurplePrimary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text("GPS Blur Active • ~100m", fontSize = 10.sp, color = PurplePrimaryDark)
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
        val filters = listOf("All Spot (18)", "Cafe & Canteen (7)", "Library (3)") // filter will be dynamic later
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

        // MOCK UP
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFFE9F5EC))
        ) {
            // Grid lines to mimic a map
            Column(Modifier.fillMaxSize()) {
                repeat(10) {
                    Divider(color = Color.White.copy(alpha = 0.6f), thickness = 1.dp)
                    Spacer(Modifier.weight(1f))
                }
            }

            // Pins
            MockData.mapPins.forEach { pin ->
                MapPinMarker(pin.label, pin.subLabel, pin.x, pin.y)
            }

            // Floating controls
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

            // You-are-here tag
            Box(
                Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1F1B2E))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("You're here (Depan Lab TI)", color = Color.White, fontSize = 10.sp)
            }
        }

        // CURRENT SPOT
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
                        Text("350m from you • 4 mint walk", fontSize = 11.sp, color = TextSecondary)
                    }
                    TagChip(
                        "42 mint left",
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

@Composable
private fun BoxScope.MapPinMarker(label: String, sub: String, x: Float, y: Float) {
    // Placeholder pin using a padded box that positions based on normalized coords.
    // In real GoogleMap you'd use a Marker() composable.
    Box(
        Modifier
            .align(Alignment.TopStart)
            .fillMaxSize()
    ) {
        // Simple offset — replace with actual Map marker later
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight()
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = PurplePrimary.copy(alpha = 0.9f)),
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .align(Alignment.Center)
            ) {
                Column(Modifier.padding(10.dp)) {
                    Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text(sub, color = Color.White.copy(alpha = 0.85f), fontSize = 9.sp)
                }
            }
        }
    }
}