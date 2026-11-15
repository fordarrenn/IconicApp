package org.umn.iconic.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.iconic.components.AvatarBadge
import org.umn.iconic.components.StatusDot
import org.umn.iconic.components.TagChip
import org.umn.iconic.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    userName: String,
    onBackClick: () -> Unit,
    viewModel: ChatRoomViewModel = viewModel()
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background, // Diubah ke dynamic theme
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background), // Diubah ke dynamic theme
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarBadge(size = 36)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("$userName, 21", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground)
                                Spacer(Modifier.width(6.dp))
                                StatusDot(SuccessGreen, 8)
                            }
                            Text("🟢 Online • Kantin C", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                actions = {
                    Button(
                        onClick = {},
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PurplePrimaryLight,
                            contentColor = PurplePrimaryDark
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(Icons.Default.Person, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Profile", fontSize = 11.sp)
                    }
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.Schedule, contentDescription = "Timer", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
            )
        },
        bottomBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface) // Diubah ke dynamic theme
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagChip(
                        "Otw ke sana ya! 🏃",
                        containerColor = PurplePrimaryLight,
                        contentColor = PurplePrimaryDark,
                        fontSize = 11
                    )
                    TagChip(
                        "Boleh titip kue americano? ☕",
                        containerColor = PurplePrimaryLight,
                        contentColor = PurplePrimaryDark,
                        fontSize = 11
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = viewModel.messageInput,
                        onValueChange = { viewModel.updateMessageInput(it) },
                        placeholder = { Text("Tulis pesan santai...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(24.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = { viewModel.sendMessage() },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(PurplePrimary)
                    ) {
                        Icon(
                            Icons.Default.Send,
                            contentDescription = "Send",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = PurplePrimaryLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Lock, null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Walled Garden Verified. Private chat @umn.ac.id",
                        fontSize = 10.sp,
                        color = PurplePrimaryDark
                    )
                }
            }

            TagChip(
                "Today • Flash Hangout Active",
                containerColor = MaterialTheme.colorScheme.onSurface,
                contentColor = MaterialTheme.colorScheme.surface,
                fontSize = 10
            )

            // Pesan Masuk 1
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.Bottom
            ) {
                AvatarBadge(size = 28)
                Spacer(Modifier.width(8.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), // Diubah ke dynamic theme
                    elevation = CardDefaults.cardElevation(1.dp),
                    modifier = Modifier.fillMaxWidth(0.8f)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "📌 Icebreaker $userName",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = PurplePrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Lagi di meja pojok deket colokan Kantin C, mau titip jus atau langsung gabung meja?",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "12:40 WIB",
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }

            // Pesan Keluar (User)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PurplePrimary),
                    modifier = Modifier.fillMaxWidth(0.75f)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "Halo $userName! Boleh gabung ya, aku bawa kopi 2 nih, biar enak",
                            fontSize = 12.sp,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "12:42 WIB • 2min • Seen",
                            fontSize = 9.sp,
                            color = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }

            // Pesan Masuk 2
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.Bottom
            ) {
                AvatarBadge(size = 28)
                Spacer(Modifier.width(8.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), // Diubah ke dynamic theme
                    elevation = CardDefaults.cardElevation(1.dp),
                    modifier = Modifier.fillMaxWidth(0.8f)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "GASSS! Langsung ke sini aja kak, meja aman ada 2 colokan nganggur hehe",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "12:43 WIB",
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}