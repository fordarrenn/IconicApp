package org.umn.iconic.screens.chat
// migrate to online per 30 Nov
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.iconic.components.AvatarBadge
import org.umn.iconic.components.StatusDot
import org.umn.iconic.components.TagChip
import org.umn.iconic.data.AppDatabase
import org.umn.iconic.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    userName: String,
    onBackClick: () -> Unit,
    chatRoomId: String,
    currentUserId: String
) {
    // val context = LocalContext.current
    val density = LocalDensity.current
    // val messageDao = remember { AppDatabase.getDatabase(context).messageDao() }
    val viewModel: ChatRoomViewModel = viewModel(
        factory = ChatRoomViewModelFactory(
            chatRoomId = chatRoomId
        )
    )
    val listState = rememberLazyListState()
    val imeBottom = WindowInsets.ime.getBottom(density)

    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState() // Added for loading state
    var messageInput by remember { mutableStateOf("") }

    LaunchedEffect(imeBottom, messages.size) {
        if (messages.isNotEmpty() && imeBottom > 0) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarBadge(size = 36)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "$userName, 21",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(Modifier.width(6.dp))
                                StatusDot(SuccessGreen, 8)
                            }
                            Text(
                                "🟢 Online • Kantin C",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = "Timer",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            )
        },
        bottomBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .navigationBarsPadding()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.clickable { messageInput = "Otw ke sana ya! 🏃" }) {
                        TagChip(
                            "Otw ke sana ya! 🏃",
                            containerColor = PurplePrimaryLight,
                            contentColor = PurplePrimaryDark,
                            fontSize = 11
                        )
                    }
                    Box(modifier = Modifier.clickable { messageInput = "Boleh titip kue americano? ☕" }) {
                        TagChip(
                            "Boleh titip kue americano? ☕",
                            containerColor = PurplePrimaryLight,
                            contentColor = PurplePrimaryDark,
                            fontSize = 11
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        placeholder = {
                            Text(
                                "Tulis pesan santai...",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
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
                        onClick = {
                            if (messageInput.isNotBlank()) {
                                viewModel.sendMessage(
                                    text = messageInput,
                                    currentUserId = currentUserId
                                )
                                messageInput = ""
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(PurplePrimary)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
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
            }

            item {
                TagChip(
                    "Today • Flash Hangout Active",
                    containerColor = MaterialTheme.colorScheme.onSurface,
                    contentColor = MaterialTheme.colorScheme.surface,
                    fontSize = 10
                )
            }

            items(messages, key = { it.id ?: "${it.chatRoomId}_${it.content}_${it.createdAt.orEmpty()}" }) { msg ->
                val isFromMe = msg.senderId == currentUserId
                if (isFromMe) {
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
                                    text = msg.content,
                                    fontSize = 12.sp,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = msg.createdAt.orEmpty(),
                                    fontSize = 9.sp,
                                    color = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.align(Alignment.End)
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        AvatarBadge(size = 28)
                        Spacer(Modifier.width(8.dp))
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(1.dp),
                            modifier = Modifier.fillMaxWidth(0.8f)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    text = msg.content,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = msg.createdAt.orEmpty(),
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.End)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

fun getChatRoomId(firstUser: String, secondUser: String): String {
    return if(firstUser < secondUser){
        "${firstUser}_${secondUser}"
    } else {
        "${secondUser}_${firstUser}"
    }
}