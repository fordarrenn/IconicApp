package org.umn.iconic.screens.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import org.umn.iconic.components.TagChip
import org.umn.iconic.ui.theme.*

@Composable
fun ProfileScreen(
    isDarkModeEnabled: Boolean,
    onDarkModeChanged: (Boolean) -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current

    val viewModel: ProfileViewModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return ProfileViewModel(context.applicationContext) as T
            }
        }
    )

    val profile = viewModel.userProfile

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.uploadPhoto(it, context) }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(1.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {

                    Box(contentAlignment = Alignment.BottomEnd) {
                        if (viewModel.isUploadingPhoto) {
                            CircularProgressIndicator(modifier = Modifier.size(56.dp).padding(4.dp))
                        } else {
                            AsyncImage(
                                model = profile?.photoUrl?.takeIf { it.isNotBlank() } ?: "https://via.placeholder.com/150",
                                contentDescription = "Profile Picture",
                                contentScale = ContentScale.Crop,
                                placeholder = painterResource(id = android.R.drawable.ic_menu_camera),
                                error = painterResource(id = android.R.drawable.ic_menu_report_image),
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .clickable { launcher.launch("image/*") }
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = PurplePrimary,
                            modifier = Modifier.size(16.dp).background(Color.White, CircleShape)
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(Modifier.weight(1f)) {
                        val displayName = if (profile?.age != null) {
                            "${profile.name}, ${profile.age}"
                        } else {
                            profile?.name ?: "Loading..."
                        }

                        Text(displayName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(profile?.major ?: "Jurusan", fontSize = 12.sp, color = TextSecondary)
                        Text(profile?.email ?: "Email", fontSize = 12.sp, color = TextSecondary)
                    }

                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagChip("Verified", containerColor = PurplePrimaryLight, contentColor = PurplePrimaryDark)
                    TagChip("Student", containerColor = PurplePrimaryLight, contentColor = PurplePrimaryDark)
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = { },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                ) { Text("Edit Profile") }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("12", "Hangouts Joined", Modifier.weight(1f))
            StatCard("28", "Flash Matches",   Modifier.weight(1f))
            StatCard("98%","Trust Score",     Modifier.weight(1f))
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