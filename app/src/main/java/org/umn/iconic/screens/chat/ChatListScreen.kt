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
import org.umn.iconic.components.*
import org.umn.iconic.data.MockData
import org.umn.iconic.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    onChatClick: (String) -> Unit,
    viewModel: ChatViewModel = viewModel()
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background, // Diubah ke dynamic theme
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background), // Diubah ke dynamic theme
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconicLogo()
                        Spacer(Modifier.width(8.dp))
                        TagChip(
                            "3 New",
                            containerColor = WarningAmber.copy(alpha = 0.15f),
                            contentColor = WarningAmber,
                            fontSize = 10
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.Notifications, null, tint = MaterialTheme.colorScheme.onBackground)
                    }
                    IconButton(onClick = {}) {
                        Box(
                            Modifier.size(32.dp).clip(CircleShape).background(PurplePrimary),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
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

            // Categories
            val cats = listOf("All (4)", "⚡ Flash Match/Online (2)", "Request (1)")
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

            // Flash Match card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), // Diubah ke dynamic theme
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("⚡ FLASH MATCH", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = WarningAmber)
                        Text("5 Connected", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Siap to-do-list match kecil/mahasiswa", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        items(MockData.flashMatches) { m ->
                            FlashMatchItem(m.name, m.distance) { onChatClick(m.name) }
                        }
                    }
                }
            }

            SectionHeader("ACTIVE CHAT", "Mark as read", {})

            MockData.chats.forEach { c ->
                ActiveChatItem(
                    name = c.name,
                    time = c.time,
                    badge = c.badge,
                    tag = c.tag,
                    message = c.message,
                    onClick = { onChatClick(c.name) }
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}