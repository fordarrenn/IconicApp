package org.umn.iconic.screens.main

import androidx.compose.animation.*
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.umn.iconic.components.*
import org.umn.iconic.data.FlashCard
import org.umn.iconic.data.MockData
import org.umn.iconic.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainPageScreen() {
    var filter by remember { mutableStateOf(MockData.flashFilters.first()) }
    var cardsList by remember { mutableStateOf(MockData.flashCards) }

    var currentCardIndex by remember { mutableStateOf(0) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var matchBannerMessage by remember { mutableStateOf<String?>(null) }

    // 💡 State baru untuk mengontrol Bottom Sheet Icebreaker
    var showIcebreakerSheet by remember { mutableStateOf(false) }
    var selectedIcebreakerCard by remember { mutableStateOf<FlashCard?>(null) }

    val currentCard = cardsList.getOrNull(currentCardIndex)
    val scrollState = rememberScrollState()

    // Banner hilang otomatis setelah 3 detik
    LaunchedEffect(matchBannerMessage) {
        if (matchBannerMessage != null) {
            delay(3000)
            matchBannerMessage = null
        }
    }

    fun nextCard() {
        if (cardsList.isNotEmpty()) {
            currentCardIndex = (currentCardIndex + 1) % cardsList.size
        }
    }

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppBackground),
                title = { IconicLogo() },
                actions = {
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.Bolt, null, tint = PurplePrimary)
                    }
                    Box(
                        Modifier
                            .padding(end = 12.dp)
                            .size(34.dp)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        AvatarBadge(size = 34)
                    }
                }
            )
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrivacyBlurPill()

                // Filter Radius / Kategori
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MockData.flashFilters) { f ->
                        val selected = filter == f
                        FilterChip(
                            selected = selected,
                            onClick = { filter = f },
                            label = { Text(f, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PurplePrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                // Header Section Flash Match
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(SuccessGreen, 10)
                        Spacer(Modifier.width(6.dp))
                        Text("Flash Match", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    TagChip("${cardsList.size + 10} Online", containerColor = SuccessGreen.copy(alpha = 0.15f), contentColor = SuccessGreen)
                }

                LookingForSomeoneCard(onCreateClick = { showCreateSheet = true })

                WalledGardenInfoCard()

                // Tampilan Kartu Profil
                if (currentCard != null) {
                    FlashCardPreview(currentCard)

                    FlashActionRow(
                        onSkip = { nextCard() },
                        onMatch = {
                            // 💡 Saat tombol Flash Icebreaker ditekan, buka Bottom Sheet Icebreaker
                            selectedIcebreakerCard = currentCard
                            showIcebreakerSheet = true
                        }
                    )
                } else {
                    Box(
                        Modifier.fillMaxWidth().height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No more Flash Cards in your area!", color = TextSecondary, fontSize = 13.sp)
                    }
                }

                Spacer(Modifier.height(24.dp))
            }

            // Banner Notifikasi Flash Match di Atas
            AnimatedVisibility(
                visible = matchBannerMessage != null,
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bolt, null, tint = WarningAmber, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = matchBannerMessage ?: "",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        TextButton(onClick = { matchBannerMessage = null }) {
                            Text("Chat", color = WarningAmber, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        CreateFlashMatchModal(
            onDismiss = { showCreateSheet = false },
            onCreate = { newCard ->
                cardsList = listOf(newCard) + cardsList
                currentCardIndex = 0
                showCreateSheet = false
            }
        )
    }

    // 💡 Menampilkan Bottom Sheet Icebreaker saat dipanggil
    if (showIcebreakerSheet && selectedIcebreakerCard != null) {
        IcebreakerBottomSheet(
            card = selectedIcebreakerCard!!,
            onDismiss = { showIcebreakerSheet = false },
            onSelectTemplate = { message ->
                matchBannerMessage = "⚡ Icebreaker terkirim ke ${selectedIcebreakerCard!!.name}"
                showIcebreakerSheet = false
                nextCard()
            }
        )
    }
}

// ── Sub-composables ───────────────────────────────────────────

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
        colors = CardDefaults.cardColors(containerColor = AppSurface),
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
            Text("Looking for someone to chat?", fontSize = 11.sp, modifier = Modifier.weight(1f))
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
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(10.dp)) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(SuccessGreen.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.Lock, null, tint = SuccessGreen, modifier = Modifier.size(16.dp)) }
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Walled Garden Exclusive", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(
                    "Only verified @umn.ac.id students can view and respond to this hangout card.",
                    fontSize = 10.sp, color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun FlashCardPreview(card: FlashCard) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PurplePrimaryDark),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(Color(0xFF2A2540)),
                contentAlignment = Alignment.Center
            ) {
                if (card.imageRes != null) {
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

            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${card.name}, ${card.age}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.width(6.dp))
                    TagChip(card.badge, containerColor = Color.White.copy(alpha = 0.15f), contentColor = Color.White, fontSize = 9)
                    Spacer(Modifier.weight(1f))
                    TagChip(card.slotsRemaining, containerColor = SuccessGreen, contentColor = Color.White, fontSize = 9)
                }
                Spacer(Modifier.height(2.dp))
                Text("📍 ${card.distance} from you • ${card.location}", color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp)
                Spacer(Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f))
                ) {
                    Column(Modifier.padding(8.dp)) {
                        Text("⚡ FLASH HANGOUT", color = WarningAmber, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        Text(card.title, color = Color.White, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    card.tags.forEach { t ->
                        TagChip(t, containerColor = Color.White.copy(alpha = 0.15f), contentColor = Color.White, fontSize = 9)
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

// 💡 Komponen Bottom Sheet untuk Pilihan Templat Icebreaker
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
        containerColor = AppSurface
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
                    color = Color.White
                )
            }

            Text(
                text = "Pilih templat konfirmasi rencana untuk mencairkan suasana dengan ${card.name}:",
                fontSize = 12.sp,
                color = TextSecondary
            )

            val templates = listOf(
                "Aku lagi di perpus lt. 2, mau gabung?",
                "Aku mau pesan kopi, ada yang mau titip?",
                "Halo! Lagi di area ${card.location}, mau gabung?",
                "Hai! Yuk ngobrol & diskusi bareng sebentar."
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateFlashMatchModal(
    onDismiss: () -> Unit,
    onCreate: (FlashCard) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("Kantin C") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Flash Match", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Post a quick activity for nearby UMN students.", fontSize = 12.sp, color = TextSecondary)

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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onCreate(
                            FlashCard(
                                name = "You",
                                age = 20,
                                badge = "TI '24",
                                distance = "~100m",
                                location = location,
                                title = title,
                                slotsRemaining = "1 Slot Left",
                                tags = listOf("#FlashMatch", "#UMN")
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
            ) { Text("Post") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}