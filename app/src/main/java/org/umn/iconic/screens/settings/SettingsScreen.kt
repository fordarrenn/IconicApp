package org.umn.iconic.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DarkMode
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.iconic.components.SectionHeader
import org.umn.iconic.components.StatusDot
import org.umn.iconic.components.TagChip
import org.umn.iconic.ui.theme.ErrorRed
import org.umn.iconic.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    isDarkModeEnabled: Boolean,
    onDarkModeChanged: (Boolean) -> Unit,
    isGpsBlurEnabled: Boolean,
    onGpsBlurChanged: (Boolean) -> Unit,
    onBack: () -> Unit,
    onLogout: () -> Unit = {},
    viewModel: SettingsViewModel = viewModel()
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background, // Dynamic Background
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                title = {
                    Text(
                        "Settings & Privacy",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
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

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface) // Dynamic Card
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
                        color = MaterialTheme.colorScheme.primary // Dynamic Text Color
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "umn.ac.id",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant // Dynamic Secondary Text
                    )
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
                checked = isGpsBlurEnabled,
                onCheckedChange = onGpsBlurChanged
            )
            ToggleRow(
                icon = Icons.Default.VisibilityOff,
                title = "Ghost Mode",
                subtitle = "Instantly hide your pin from the campus radar map.",
                checked = viewModel.ghostMode,
                onCheckedChange = { viewModel.updateGhostMode(it) }
            )
            ToggleRow(
                icon = Icons.Default.Verified,
                title = "Verified Students Only Filter",
                subtitle = "Only receive hangout signals from verified accounts.",
                checked = viewModel.verifiedOnly,
                onCheckedChange = { viewModel.updateVerifiedOnly(it) }
            )

            SectionHeader("Flash Activity & Notifications")
            ToggleRow(
                icon = Icons.Default.Bolt,
                title = "Nearby Flash Match Alerts",
                subtitle = "Gentle buzz when department peers create a quick study match.",
                checked = viewModel.flashAlerts,
                onCheckedChange = { viewModel.updateFlashAlerts(it) }
            )
            ToggleRow(
                icon = Icons.Default.Timer,
                title = "Hangout Countdown Reminder",
                subtitle = "Send subtle chime 15 minutes before hangout expiry.",
                checked = viewModel.countdownReminder,
                onCheckedChange = { viewModel.updateCountdownReminder(it) }
            )

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = { viewModel.logout(onLogoutSuccess = onLogout) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer, // Dynamic Error background
                    contentColor = MaterialTheme.colorScheme.onErrorContainer // Dynamic Error text
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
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
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface) // Dynamic Card
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary // Dynamic Icon
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface // Dynamic Text
                    )
                    if (badge != null) {
                        Spacer(Modifier.width(6.dp))
                        TagChip(
                            badge,
                            containerColor = MaterialTheme.colorScheme.primaryContainer, // Dynamic Tag
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 9
                        )
                    }
                }
                Text(
                    subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant // Dynamic Subtitle
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    }
}