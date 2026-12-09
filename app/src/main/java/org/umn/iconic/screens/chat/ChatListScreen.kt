package org.umn.iconic.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.umn.iconic.components.*
import org.umn.iconic.network.SupabaseNetwork
import org.umn.iconic.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    onChatClick: (targetUser: String, chatRoomId: String) -> Unit,
    onOpenNotifications: () -> Unit = {},
    viewModel: ChatViewModel = viewModel()
) {
    val currentUserId = remember {
        SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: ""
    }

    if (currentUserId.isEmpty()) {
        Text("Error: User not logged in")
        return
    }

    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        viewModel.loadActiveChats()
    }

    val topRoomKey = viewModel.activeChats.firstOrNull()?.let { "${it.roomId}_${it.lastMessageAt}" }
    LaunchedEffect(topRoomKey) {
        if (viewModel.activeChats.isNotEmpty() && viewModel.friendResults.isEmpty()) {
            listState.animateScrollToItem(0)
        }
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
                        val totalUnread = viewModel.allChats.sumOf { it.unreadCount }
                        if (totalUnread > 0) {
                            TagChip(
                                "$totalUnread New",
                                containerColor = WarningAmber.copy(alpha = 0.15f),
                                contentColor = WarningAmber,
                                fontSize = 10
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onOpenNotifications) {
                        Icon(Icons.Default.Notifications, null, tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                isRefreshing = true
                viewModel.loadActiveChats()
                coroutineScope.launch {
                    delay(1500)
                    isRefreshing = false
                }
            },
            modifier = Modifier.padding(padding).fillMaxSize()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = viewModel.searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        placeholder = {
                            Text(
                                "Cari nama mahasiswa atau topik hangout...",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                        shape = RoundedCornerShape(24.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }

                if (viewModel.errorMessage != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = viewModel.errorMessage!!,
                                color = MaterialTheme.colorScheme.onError,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                item {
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
                }

                item {
                    SectionHeader("ACTIVE CHAT", "Mark as read", {})
                }

                if (viewModel.friendResults.isNotEmpty()) {
                    item {
                        Text("Search Results", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                    }
                    items(viewModel.friendResults, key = { it.id }) { user ->
                        ActiveChatItem(
                            name = user.name.ifBlank { "Unknown User" },
                            time = "",
                            badge = user.major ?: "",
                            tag = "ID: ${user.id.take(5)}...",
                            message = "Tap to start chatting",
                            photoUrl = user.photoUrl,
                            onClick = {
                                val generatedRoomId = getChatRoomId(currentUserId, user.id)
                                onChatClick(user.id, generatedRoomId)
                            }
                        )
                    }
                } else {
                    if (viewModel.activeChats.isEmpty()) {
                        item {
                            Text(
                                "Belum ada obrolan di kategori ini.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    } else {
                        items(viewModel.activeChats, key = { it.roomId }) { c ->
                            ActiveChatItem(
                                name = c.targetName,
                                time = formatChatTime(c.lastMessageAt),
                                badge = c.targetName.take(3).uppercase(),
                                tag = if (c.status == "pending") "⏳ Menunggu Persetujuan" else "",
                                message = c.lastMessage,
                                unreadCount = c.unreadCount,
                                photoUrl = c.photoUrl,
                                onClick = { onChatClick(c.targetName, c.roomId) }
                            )
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun ActiveChatItem(
    name: String,
    time: String,
    badge: String,
    tag: String,
    message: String,
    unreadCount: Int = 0,
    photoUrl: String? = null,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (photoUrl != null) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "Profile",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(40.dp).clip(CircleShape)
                )
            } else {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(PurplePrimaryLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, null, tint = PurplePrimary)
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (badge.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        TagChip(
                            badge,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 8
                        )
                    }
                }
                Text(
                    message,
                    fontSize = 11.sp,
                    fontWeight = if (unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (unreadCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                if (tag.isNotBlank()) {
                    Text(tag, fontSize = 9.sp, color = WarningAmber, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (time.isNotBlank()) {
                    Text(
                        time,
                        fontSize = 10.sp,
                        fontWeight = if (unreadCount > 0) FontWeight.Bold else FontWeight.Normal,
                        color = if (unreadCount > 0) PurplePrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(PurplePrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}