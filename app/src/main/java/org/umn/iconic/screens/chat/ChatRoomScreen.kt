package org.umn.iconic.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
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
import org.umn.iconic.components.AvatarBadge
import org.umn.iconic.components.StatusDot
import org.umn.iconic.components.TagChip
import org.umn.iconic.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    userName: String,
    onBackClick: () -> Unit,
    chatRoomId: String,
    currentUserId: String,
    onOpenUserProfile: (String) -> Unit = {}
) {
    val viewModel: ChatRoomViewModel = viewModel(
        factory = ChatRoomViewModelFactory(chatRoomId = chatRoomId)
    )
    val listState = rememberLazyListState()

    val messages by viewModel.messages.collectAsState()
    var messageInput by remember { mutableStateOf("") }

    val isIPengirim = messages.firstOrNull()?.senderId == currentUserId
    val targetProfileId = viewModel.otherUserId?.takeIf { it.isNotBlank() }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = if (targetProfileId != null) {
                            Modifier.clickable { onOpenUserProfile(targetProfileId) }
                        } else {
                            Modifier
                        }
                    ) {
                        if (viewModel.otherUserProfile?.photoUrl != null) {
                            AsyncImage(
                                model = viewModel.otherUserProfile?.photoUrl,
                                contentDescription = "Profile",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(36.dp).clip(CircleShape)
                            )
                        } else {
                            AvatarBadge(size = 36)
                        }

                        Spacer(Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = userName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground)
                                Spacer(Modifier.width(6.dp))
                                StatusDot(SuccessGreen, 8)
                            }
                            // Text("🟢 Online • Kantin C", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            if (targetProfileId != null) {
                                onOpenUserProfile(targetProfileId)
                            }
                        },
                        enabled = targetProfileId != null,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PurplePrimaryLight, contentColor = PurplePrimaryDark),
                        contentPadding = PaddingValues(horizontal = 10.dp), modifier = Modifier.height(32.dp)
                    ) {
                        Icon(Icons.Default.Person, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Profile", fontSize = 11.sp)
                    }
                    IconButton(onClick = {}) { Icon(Icons.Default.Schedule, contentDescription = "Timer", tint = MaterialTheme.colorScheme.onBackground) }
                }
            )
        },
        bottomBar = {
            if (viewModel.currentStatus == "pending") {
                Column(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).navigationBarsPadding().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isIPengirim) {
                        Text("Waiting approval from $userName...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text("This chat is still a request", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.acceptChat() },
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(25.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Accept Chat", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).navigationBarsPadding().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.clickable { messageInput = "Otw ke sana ya! 🏃" }) {
                            TagChip("Otw ke sana ya! 🏃", containerColor = PurplePrimaryLight, contentColor = PurplePrimaryDark, fontSize = 11)
                        }
                        Box(modifier = Modifier.clickable { messageInput = "Boleh titip kue americano? ☕" }) {
                            TagChip("Boleh titip kue americano? ☕", containerColor = PurplePrimaryLight, contentColor = PurplePrimaryDark, fontSize = 11)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = messageInput, onValueChange = { messageInput = it },
                            placeholder = { Text("Tulis pesan santai...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                            modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(24.dp), singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = MaterialTheme.colorScheme.background, unfocusedContainerColor = MaterialTheme.colorScheme.background)
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (messageInput.isNotBlank()) {
                                    viewModel.sendMessage(text = messageInput, currentUserId = currentUserId)
                                    messageInput = ""
                                }
                            },
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(PurplePrimary)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = PurplePrimaryLight), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.Lock, null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Walled Garden Verified. Private chat @umn.ac.id", fontSize = 10.sp, color = PurplePrimaryDark)
                    }
                }
            }

            item {
                TagChip("Today • Flash Hangout Active", containerColor = MaterialTheme.colorScheme.onSurface, contentColor = MaterialTheme.colorScheme.surface, fontSize = 10)
            }

            itemsIndexed(messages) { index, msg ->
                val isFromMe = msg.senderId == currentUserId

                val currentDate = formatChatDate(msg.createdAt)
                val previousDate = if (index > 0) formatChatDate(messages[index - 1].createdAt) else ""
                val showDateHeader = currentDate != previousDate

                Column {
                    if (showDateHeader) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TagChip(
                                currentDate,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10
                            )
                        }
                    }

                    if (isFromMe) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = PurplePrimary), modifier = Modifier.fillMaxWidth(0.75f)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(text = msg.content, fontSize = 12.sp, color = Color.White)
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.align(Alignment.End),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = msg.createdAt.substringAfter("T").take(5),
                                            fontSize = 9.sp,
                                            color = Color.White.copy(alpha = 0.75f)
                                        )
                                        Spacer(Modifier.width(4.dp))

                                        val isRead = viewModel.lastReadByOtherUser != null &&
                                                msg.createdAt < viewModel.lastReadByOtherUser!!

                                        Icon(
                                            imageVector = Icons.Default.DoneAll,
                                            contentDescription = if (isRead) "Read" else "Unread",
                                            tint = if (isRead) Color.Cyan else Color.LightGray,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start, verticalAlignment = Alignment.Bottom) {
                            if (viewModel.otherUserProfile?.photoUrl != null) {
                                AsyncImage(
                                    model = viewModel.otherUserProfile?.photoUrl,
                                    contentDescription = "Profile",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(28.dp).clip(CircleShape)
                                )
                            } else {
                                AvatarBadge(size = 28)
                            }

                            Spacer(Modifier.width(8.dp))
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(1.dp), modifier = Modifier.fillMaxWidth(0.8f)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(text = msg.content, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = msg.createdAt.substringAfter("T").take(5),
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.align(Alignment.End)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

fun formatChatDate(dateString: String): String {
    return try {
        val cleanDate = dateString.substringBefore("T")
        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val date = inputFormat.parse(cleanDate) ?: return "Moments ago"

        val today = Date()
        val isToday = inputFormat.format(date) == inputFormat.format(today)

        return if (isToday) {
            "Today"
        } else {
            val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            outputFormat.format(date)
        }
    } catch (e: Exception) {
        "Moments ago"
    }
}

fun getChatRoomId(firstUser: String, secondUser: String): String {
    return if (firstUser < secondUser) {
        "${firstUser}_${secondUser}"
    } else {
        "${secondUser}_${firstUser}"
    }
}