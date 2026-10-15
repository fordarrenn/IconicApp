package org.umn.iconic.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.iconic.components.SectionHeader
import org.umn.iconic.components.StatusDot
import org.umn.iconic.components.TagChip
import org.umn.iconic.ui.theme.AppBackground
import org.umn.iconic.ui.theme.AppSurface
import org.umn.iconic.ui.theme.ErrorRed
import org.umn.iconic.ui.theme.PurplePrimary
import org.umn.iconic.ui.theme.PurplePrimaryDark
import org.umn.iconic.ui.theme.PurplePrimaryLight
import org.umn.iconic.ui.theme.SuccessGreen
import org.umn.iconic.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    isDarkModeEnabled: Boolean,
    onDarkModeChanged: (Boolean) -> Unit,
    isGpsBlurEnabled: Boolean,                 // 👈 Parameter baru untuk status GPS Blur
    onGpsBlurChanged: (Boolean) -> Unit,       // 👈 Callback saat tombol GPS Blur digeser
    onBack: () -> Unit
) {
    // Variable gpsBlur lokal dihapus agar menggunakan isGpsBlurEnabled dari luar
    var ghostMode by remember { mutableStateOf(false) }
    var verifiedOnly by remember { mutableStateOf(true) }
    var flashAlerts by remember { mutableStateOf(true) }
    var countdownReminder by remember { mutableStateOf(true) }

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppBackground),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Text("Settings & Privacy", fontWeight = FontWeight.Bold)
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Walled-garden status banner
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = PurplePrimaryLight)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusDot(SuccessGreen, 10)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "WALLED GARDEN ACTIVE",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = PurplePrimaryDark
                    )
                    Spacer(Modifier.weight(1f))
                    Text("umn.ac.id", fontSize = 11.sp, color = TextSecondary)
                }
            }

            SectionHeader("Appearance & Theme")
            ToggleRow(
                icon = Icons.Default.DarkMode,
                title = "Dark Mode",
                subtitle = "Toggle dark theme for night study sessions on campus.",
                checked = isDarkModeEnabled,
                onCheckedChange = onDarkModeChanged
            )

            SectionHeader("Privacy & Campus Radar")
            ToggleRow(
                icon = Icons.Default.MyLocation,
                title = "GPS Blur Mode",
                subtitle = "Adds a randomized ~100m radius blur to your location.",
                badge = "Recommended",
                checked = isGpsBlurEnabled,            // 👈 Menggunakan state dari luar
                onCheckedChange = onGpsBlurChanged     // 👈 Mengirim perubahan ke luar
            )
            ToggleRow(
                icon = Icons.Default.VisibilityOff,
                title = "Ghost Mode",
                subtitle = "Instantly hide your pin from the campus radar map.",
                checked = ghostMode,
                onCheckedChange = { ghostMode = it }
            )
            ToggleRow(
                icon = Icons.Default.Verified,
                title = "Verified Students Only Filter",
                subtitle = "Only receive hangout signals from verified accounts.",
                checked = verifiedOnly,
                onCheckedChange = { verifiedOnly = it }
            )

            SectionHeader("Flash Activity & Notifications")
            ToggleRow(
                icon = Icons.Default.Bolt,
                title = "Nearby Flash Match Alerts",
                subtitle = "Gentle buzz when department peers create a quick study match.",
                checked = flashAlerts,
                onCheckedChange = { flashAlerts = it }
            )
            ToggleRow(
                icon = Icons.Default.Timer,
                title = "Hangout Countdown Reminder",
                subtitle = "Send subtle chime 15 minutes before hangout expiry.",
                checked = countdownReminder,
                onCheckedChange = { countdownReminder = it }
            )

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = { /* TODO: sign out */ },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ErrorRed.copy(alpha = 0.12f),
                    contentColor = ErrorRed
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Log Out of Campus Account", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = PurplePrimary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    if (badge != null) {
                        Spacer(Modifier.width(6.dp))
                        TagChip(
                            badge,
                            containerColor = SuccessGreen.copy(alpha = 0.15f),
                            contentColor = SuccessGreen,
                            fontSize = 9
                        )
                    }
                }
                Text(subtitle, fontSize = 11.sp, color = TextSecondary)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}