package org.umn.iconic.screens.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.iconic.components.AvatarBadge
import org.umn.iconic.components.TagChip
import org.umn.iconic.data.MockData
import org.umn.iconic.ui.theme.*

@Composable
fun ProfileScreen(
    isDarkModeEnabled: Boolean,
    onDarkModeChanged: (Boolean) -> Unit,
    onOpenSettings: () -> Unit
) {
    val profile = MockData.profile
    val stats = MockData.profileStats

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            // colors = CardDefaults.cardColors(containerColor = AppSurface),
            elevation = CardDefaults.cardElevation(1.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarBadge(size = 56)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${profile.name}, ${profile.age}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(profile.major, fontSize = 12.sp, color = TextSecondary)
                        Text(profile.email, fontSize = 12.sp, color = TextSecondary)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    profile.badges.forEach { b ->
                        TagChip(b, containerColor = PurplePrimaryLight, contentColor = PurplePrimaryDark)
                    }
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {},
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                ) { Text("Edit Profile") }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(stats.hangoutsJoined.toString(), "Hangouts Joined", Modifier.weight(1f))
            StatCard(stats.flashMatches.toString(),   "Flash Matches",   Modifier.weight(1f))
            StatCard("${stats.trustScore}%",          "Trust Score",     Modifier.weight(1f))
        }

        MenuRow(Icons.Default.Badge,        "Student Verification Status")
        MenuRow(Icons.Default.Security,     "Privacy & Safety Center")
        MenuRow(Icons.Default.Block,        "Blocked Users")
        MenuRow(Icons.Default.HelpOutline,  "Help & Support")

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(12.dp),
        // colors = CardDefaults.cardColors(containerColor = AppSurface),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = modifier
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = PurplePrimary)
            Text(label, fontSize = 10.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, label: String) {
    Card(
        shape = RoundedCornerShape(12.dp),
        // colors = CardDefaults.cardColors(containerColor = AppSurface),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = PurplePrimary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(label, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Icon(Icons.Default.ChevronRight, null, tint = TextSecondary)
        }
    }
}