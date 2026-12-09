package org.umn.iconic.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import io.github.jan.supabase.gotrue.auth
import org.umn.iconic.components.TagChip
import org.umn.iconic.network.SupabaseNetwork
import org.umn.iconic.screens.chat.getChatRoomId
import org.umn.iconic.ui.theme.PurplePrimary
import org.umn.iconic.ui.theme.PurplePrimaryLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtherUserProfileScreen(
    targetUserId: String,
    onBack: () -> Unit = {},
    onOpenChat: (targetName: String, chatRoomId: String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val currentUserId = SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: ""

    val viewModel: ProfileViewModel = viewModel(
        key = "other_$targetUserId",
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return ProfileViewModel(context.applicationContext, targetUserId) as T
            }
        }
    )

    val profile = viewModel.userProfile
    val displayName = profile?.name?.trim()?.takeIf { it.isNotBlank() }
        ?: if (viewModel.isLoading) "Loading profile..." else "Student"
    val photoModel = profile?.photoUrl?.trim()?.takeIf { it.isNotBlank() && it.startsWith("http") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                title = {
                    Text(
                        text = "Student Profile",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (viewModel.errorMessage != null) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = viewModel.errorMessage!!,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(1.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(PurplePrimaryLight),
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoModel != null) {
                            AsyncImage(
                                model = photoModel,
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = displayName,
                                tint = PurplePrimary,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    Text(
                        text = displayName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (!profile?.studentId.isNullOrBlank()) {
                        Text(
                            text = "NIM: ${profile?.studentId}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = profile?.major?.takeIf { it.isNotBlank() } ?: "Major",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TagChip(
                            "Verified",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        TagChip(
                            "Student",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    if (targetUserId.isNotBlank() && targetUserId != currentUserId) {
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                val roomId = if (currentUserId.isNotBlank()) {
                                    getChatRoomId(currentUserId, targetUserId)
                                } else {
                                    targetUserId
                                }
                                onOpenChat(displayName, roomId)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                        ) {
                            Icon(Icons.Default.MailOutline, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("Send Message", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}