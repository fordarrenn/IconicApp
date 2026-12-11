package org.umn.iconic.screens.main

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.umn.iconic.components.*
import org.umn.iconic.data.FlashCard
import org.umn.iconic.ui.theme.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainPageScreen(
    viewModel: MainPageViewModel = viewModel(),
    onNavigateToChat: (String, String) -> Unit = { _, _ -> },
    onOpenNotifications: () -> Unit = {},
    onOpenOwnProfile: () -> Unit = {},
    onOpenOtherProfile: ((String) -> Unit)? = null
) {
    val scrollState = rememberScrollState()

    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.loadCurrentUserPhoto()
        viewModel.loadFlashCards(showErrorBanner = false)
    }

    LaunchedEffect(viewModel.navigateToChat) {
        viewModel.navigateToChat?.let { (targetName, roomId) ->
            onNavigateToChat(targetName, roomId)
            viewModel.resetNavigation()
        }
    }

    LaunchedEffect(viewModel.matchBannerMessage) {
        if (viewModel.matchBannerMessage != null) {
            delay(3000)
            viewModel.dismissBanner()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = { IconicLogo() },
                actions = {
                    IconButton(onClick = onOpenNotifications) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Box(
                        Modifier
                            .padding(end = 12.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(PurplePrimaryLight)
                            .clickable { onOpenOwnProfile() },
                        contentAlignment = Alignment.Center
                    ) {
                        val ownPhoto = viewModel.currentUserPhotoUrl
                        if (!ownPhoto.isNullOrBlank()) {
                            AsyncImage(
                                model = ownPhoto,
                                contentDescription = "My Profile",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "My Profile",
                                tint = PurplePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                isRefreshing = true
                viewModel.loadFlashCards(showErrorBanner = true)
                coroutineScope.launch {
                    delay(1500)
                    isRefreshing = false
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Box(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PrivacyBlurPill()

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(viewModel.availableFilters) { f ->
                            val selected = viewModel.selectedFilter == f
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectFilter(f) },
                                label = { Text(f, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PurplePrimary,
                                    selectedLabelColor = Color.White,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusDot(SuccessGreen, 10)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Flash Match",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        TagChip(
                            "${viewModel.cardsList.size + 10} Online",
                            containerColor = SuccessGreen.copy(alpha = 0.15f),
                            contentColor = SuccessGreen
                        )
                    }

                    LookingForSomeoneCard(onCreateClick = { viewModel.openCreateSheet() })
                    WalledGardenInfoCard()

                    if (viewModel.isLoading) {
                        Box(
                            Modifier.fillMaxWidth().height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = PurplePrimary)
                        }
                    } else {
                        val activeCard = viewModel.currentCard
                        if (activeCard != null) {
                            val isOwnCard = activeCard.userId == viewModel.currentUserId && viewModel.currentUserId.isNotBlank()

                            FlashCardPreview(
                                card = activeCard,
                                isOwnCard = isOwnCard,
                                onViewProfile = if (!isOwnCard && onOpenOtherProfile != null && activeCard.userId.isNotBlank()) {
                                    { onOpenOtherProfile(activeCard.userId) }
                                } else {
                                    null
                                }
                            )

                            if (isOwnCard) {
                                OwnFlashActionRow(
                                    onNext = { viewModel.nextCard() },
                                    onEdit = { viewModel.openEditSheet(activeCard) },
                                    onDelete = { viewModel.requestDeleteCard(activeCard) }
                                )
                            } else {
                                FlashActionRow(
                                    onSkip = { viewModel.nextCard() },
                                    onMatch = { viewModel.openIcebreaker(activeCard) }
                                )
                            }
                        } else {
                            Box(
                                Modifier.fillMaxWidth().height(160.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "No more Flash Cards in your area!",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                }

                AnimatedVisibility(
                    visible = viewModel.matchBannerMessage != null,
                    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PurplePrimary),
                        elevation = CardDefaults.cardElevation(6.dp)
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Bolt, null, tint = WarningAmber, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = viewModel.matchBannerMessage ?: "",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            TextButton(onClick = { viewModel.dismissBanner() }) {
                                Text("Dismiss", color = WarningAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (viewModel.showCreateSheet) {
        val context = LocalContext.current
        CreateFlashMatchModal(
            onDismiss = { viewModel.closeCreateSheet() },
            onCreate = { title, location, maxSlots, imageUri ->
                viewModel.createNewFlashMatch(context, title, location, maxSlots, imageUri)
            }
        )
    }

    val cardToEdit = viewModel.editingCard
    if (cardToEdit != null) {
        EditFlashMatchModal(
            card = cardToEdit,
            onDismiss = { viewModel.closeEditSheet() },
            onSave = { newTitle, newLocation, newMaxSlots ->
                viewModel.updateFlashMatch(cardToEdit, newTitle, newLocation, newMaxSlots)
            }
        )
    }

    val cardToDelete = viewModel.cardPendingDelete
    if (cardToDelete != null) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelDeleteCard() },
            title = { Text("Delete Flash Match?", fontWeight = FontWeight.Bold) },
            text = { Text("This card (\"${cardToDelete.title}\") will be permanently removed from the database.") },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmDeleteFlashMatch() },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelDeleteCard() }) { Text("Cancel") }
            }
        )
    }

    val selectedCard = viewModel.selectedIcebreakerCard
    if (viewModel.showIcebreakerSheet && selectedCard != null) {
        IcebreakerBottomSheet(
            card = selectedCard,
            onDismiss = { viewModel.closeIcebreaker() },
            onSelectTemplate = { message -> viewModel.sendIcebreaker(message) }
        )
    }
}

@Composable
private fun PrivacyBlurPill() {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PurplePrimaryLight)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Lock, null, tint = PurplePrimary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text("Privacy Blur: GPS point is hidden", fontSize = 10.sp, color = PurplePrimaryDark, modifier = Modifier.weight(1f))
            TagChip("Safe", containerColor = SuccessGreen.copy(alpha = 0.15f), contentColor = SuccessGreen, fontSize = 9)
        }
    }
}

@Composable
private fun LookingForSomeoneCard(onCreateClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(PurplePrimaryLight),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.Add, null, tint = PurplePrimary, modifier = Modifier.size(16.dp)) }
            Spacer(Modifier.width(10.dp))
            Text(
                "Looking for someone to chat?",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onCreateClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
            ) { Text("Create", fontSize = 11.sp) }
        }
    }
}

@Composable
private fun WalledGardenInfoCard() {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(10.dp)) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(SuccessGreen.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.Lock, null, tint = SuccessGreen, modifier = Modifier.size(16.dp)) }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    "Walled Garden Exclusive",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Only verified @umn.ac.id students can view and respond to this hangout card.",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FlashCardPreview(
    card: FlashCard,
    isOwnCard: Boolean = false,
    onViewProfile: (() -> Unit)? = null
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = PurplePrimaryDark),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(Color(0xFF2A2540)),
                contentAlignment = Alignment.Center
            ) {
                if (card.imageUrl != null) {
                    AsyncImage(
                        model = card.imageUrl,
                        contentDescription = card.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (card.imageRes != null) {
                    Image(
                        painter = painterResource(id = card.imageRes),
                        contentDescription = card.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AvatarBadge(size = 80)
                }
            }

            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isOwnCard) "${card.name} (You)" else "${card.name}, ${card.age}",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        modifier = if (onViewProfile != null) {
                            Modifier.clickable { onViewProfile() }
                        } else {
                            Modifier
                        }
                    )
                    Spacer(Modifier.width(8.dp))
                    TagChip(card.badge, containerColor = Color.White.copy(alpha = 0.2f), contentColor = Color.White, fontSize = 10)
                    Spacer(Modifier.weight(1f))

                    if (onViewProfile != null) {
                        Text(
                            text = "View Profile",
                            color = WarningAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { onViewProfile() }
                                .padding(end = 8.dp)
                        )
                    }
                    TagChip(card.slotsRemaining, containerColor = SuccessGreen, contentColor = Color.White, fontSize = 10)
                }
                Spacer(Modifier.height(8.dp))
                Text("📍 ${card.distance} from you • ${card.location}", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                Spacer(Modifier.height(16.dp))

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.1f))
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("⚡ FLASH HANGOUT", color = WarningAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(card.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    card.tags.forEach { t ->
                        TagChip(t, containerColor = Color.White.copy(alpha = 0.15f), contentColor = Color.White, fontSize = 10)
                    }
                }
            }
        }
    }
}

@Composable
private fun FlashActionRow(
    onSkip: () -> Unit,
    onMatch: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onSkip,
            modifier = Modifier.size(44.dp).clip(CircleShape).background(ErrorRed)
        ) {
            Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }

        Button(
            onClick = onMatch,
            modifier = Modifier.weight(1f).height(44.dp),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
        ) {
            Icon(Icons.Default.Bolt, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Flash Icebreaker", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }

        IconButton(
            onClick = onMatch,
            modifier = Modifier.size(44.dp).clip(CircleShape).background(SuccessGreen)
        ) {
            Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun OwnFlashActionRow(
    onNext: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onNext,
            modifier = Modifier.height(44.dp),
            shape = RoundedCornerShape(22.dp)
        ) {
            Text("Next", fontSize = 12.sp)
        }

        Button(
            onClick = onEdit,
            modifier = Modifier.weight(1f).height(44.dp),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
        ) {
            Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Edit Card", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(44.dp).clip(CircleShape).background(ErrorRed)
        ) {
            Icon(Icons.Default.Delete, contentDescription = "Delete Card", tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IcebreakerBottomSheet(
    card: FlashCard,
    onDismiss: () -> Unit,
    onSelectTemplate: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Bolt, null, tint = WarningAmber, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Feature: Icebreaker",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = "Choose an icebreaker template to start chatting with ${card.name}:",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val templates = listOf(
                "I'm at the library 2nd floor, want to join?",
                "I'm getting coffee, want anything?",
                "Hey! I'm around ${card.location}, wanna hang out?",
                "Hi! Let's chat and study/discuss for a bit."
            )

            templates.forEach { template ->
                Card(
                    onClick = { onSelectTemplate(template) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PurplePrimaryDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"$template\"",
                        color = Color.White,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SlotSelectorSection(
    slots: Int,
    minSlots: Int = 1,
    onSlotsChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Max People / Slots (1–10)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (slots > minSlots) onSlotsChange(slots - 1) },
                    enabled = slots > minSlots,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease slot", modifier = Modifier.size(16.dp))
                }
                Text(
                    text = "$slots",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                IconButton(
                    onClick = { if (slots < 10) onSlotsChange(slots + 1) },
                    enabled = slots < 10,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase slot", modifier = Modifier.size(16.dp))
                }
            }
        }
        Slider(
            value = slots.toFloat(),
            onValueChange = { onSlotsChange(it.roundToInt().coerceIn(minSlots, 10)) },
            valueRange = minSlots.toFloat()..10f,
            steps = (10 - minSlots - 1).coerceAtLeast(0)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateFlashMatchModal(
    onDismiss: () -> Unit,
    onCreate: (String, String, Int, Uri?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("Kantin C") }
    var maxSlots by remember { mutableIntStateOf(1) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedImageUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Flash Match", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Post a quick activity for nearby UMN students.", fontSize = 12.sp)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("What do you want to do?") },
                    placeholder = { Text("e.g. Looking for coffee partner") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location Spot") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                SlotSelectorSection(
                    slots = maxSlots,
                    minSlots = 1,
                    onSlotsChange = { maxSlots = it }
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                        .clickable { galleryLauncher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    if (selectedImageUri != null) {
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = "Selected Image",
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.onSurface)
                            Text("Tap to add photo (Gallery)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, location, maxSlots, selectedImageUri) },
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
            ) { Text("Post") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditFlashMatchModal(
    card: FlashCard,
    onDismiss: () -> Unit,
    onSave: (String, String, Int) -> Unit
) {
    var title by remember { mutableStateOf(card.title) }
    var location by remember { mutableStateOf(card.location) }
    val minAllowed = (card.currentSlots + 1).coerceIn(1, 10)
    var maxSlots by remember { mutableIntStateOf(card.maxSlots.coerceIn(minAllowed, 10)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Flash Match", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("What do you want to do?") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location Spot") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                SlotSelectorSection(
                    slots = maxSlots,
                    minSlots = minAllowed,
                    onSlotsChange = { maxSlots = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, location, maxSlots) },
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}