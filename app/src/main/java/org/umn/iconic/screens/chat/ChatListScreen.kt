package org.umn.iconic.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import io.github.jan.supabase.gotrue.auth
import org.umn.iconic.components.*
import org.umn.iconic.data.MockData
import org.umn.iconic.network.SupabaseNetwork
import org.umn.iconic.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    onChatClick: (targetUser: String, chatRoomId: String) -> Unit,
    viewModel: ChatViewModel = viewModel()
) {
    val currentUserId = remember {
        SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: ""
    }

    if(currentUserId.isEmpty()){
        Text("Error: User not logged in")
        return
    }

    // Refresh daftar chat setiap kali layar ini dibuka
    LaunchedEffect(Unit) {
        viewModel.loadActiveChats()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconicLogo()
                        Spacer(Modifier.width(8.dp))
                        TagChip("3 New", containerColor = WarningAmber.copy(alpha = 0.15f), contentColor = WarningAmber, fontSize = 10)
                    }
                },
                actions = {
                    IconButton(onClick = {}) { Icon(Icons.Default.Notifications, null, tint = MaterialTheme.colorScheme.onBackground) }
                    IconButton(onClick = {}) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(PurplePrimary), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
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
            OutlinedTextField(
                value = viewModel.searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                placeholder = { Text("Cari nama mahasiswa atau topik hangout...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                shape = RoundedCornerShape(24.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            if (viewModel.errorMessage != null) {
                Card(colors = CardDefaults.cardColors(containerColor = Color.Red), modifier = Modifier.fillMaxWidth()) {
                    Text(text = viewModel.errorMessage!!, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                }
            }

            val totalChats = viewModel.allChats.size
            val onlineChats = viewModel.allChats.count { it.status == "accepted" }
            val requestChats = viewModel.allChats.count { it.status == "pending" }

            val cats = listOf(
                "All ($totalChats)",
                "⚡ Flash Match/Online ($onlineChats)",
                "Request ($requestChats)"
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cats) { c ->
                    val categoryName = c.substringBefore(" (")
                    val sel = viewModel.selectedCategory == categoryName
                    FilterChip(
                        selected = sel,
                        onClick = { viewModel.selectCategory(categoryName) },
                        label = { Text(c, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PurplePrimary,
                            selectedLabelColor = Color.White,
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }

            SectionHeader("ACTIVE CHAT", "Mark as read", {})

            if(viewModel.searchedUsers.isNotEmpty()){
                Text("Search Results", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                viewModel.searchedUsers.forEach { user ->
                    ActiveChatItem(
                        name = user.name ?: "Unknown User",
                        time = "",
                        badge = user.major ?: "",
                        tag = "ID: ${user.id.take(5)}...",
                        message = "Tap to start chatting",
                        onClick = {
                            val generatedRoomId = getChatRoomId(currentUserId, user.id)
                            onChatClick(user.id, generatedRoomId)
                        }
                    )
                }
            } else {
                if (viewModel.activeChats.isEmpty()) {
                    Text("Belum ada obrolan di kategori ini.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                } else {
                    viewModel.activeChats.forEach { c ->
                        ActiveChatItem(
                            name = c.targetName,
                            time = "Baru saja",
                            badge = c.targetName.take(3).uppercase(), // <-- UBAH INI (Kotak abu-abu hilang)
                            tag = if (c.status == "pending") "⏳ Menunggu Persetujuan" else "",
                            message = c.lastMessage,
                            onClick = { onChatClick(c.targetName, c.roomId) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}