package org.umn.iconic.screens.main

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
import org.umn.iconic.components.*
import org.umn.iconic.data.MockData
import org.umn.iconic.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainPageScreen() {
    var filter by remember { mutableStateOf(MockData.flashFilters.first()) }
    val card = MockData.flashCard

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppBackground),
                title = { IconicLogo() },
                actions = {
                    IconButton(onClick = {}) { Icon(Icons.Default.Bolt, null) }
                    Box(
                        Modifier.padding(end = 12.dp).size(34.dp).clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) { AvatarBadge(size = 34) }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PrivacyBlurPill()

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
                TagChip("14 Online", containerColor = SuccessGreen.copy(alpha = 0.15f), contentColor = SuccessGreen)
            }

            LookingForSomeoneCard()
            WalledGardenInfoCard()
            FlashCardPreview(card)
            FlashActionRow()

            Spacer(Modifier.height(24.dp))
        }
    }
}

// ── Sub-composables (all private to this screen) ───────────

@Composable
private fun PrivacyBlurPill() {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PurplePrimaryLight)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Lock, null, tint = PurplePrimary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text("Privacy Blur: GPS point is hidden", fontSize = 11.sp, color = PurplePrimaryDark, modifier = Modifier.weight(1f))
            TagChip("Safe", containerColor = SuccessGreen.copy(alpha = 0.15f), contentColor = SuccessGreen, fontSize = 9)
        }
    }
}

@Composable
private fun LookingForSomeoneCard() {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(PurplePrimaryLight),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.Add, null, tint = PurplePrimary, modifier = Modifier.size(18.dp)) }
            Spacer(Modifier.width(10.dp))
            Text("Looking for someone to chat?", fontSize = 12.sp, modifier = Modifier.weight(1f))
            Button(
                onClick = {},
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
        Row(Modifier.fillMaxWidth().padding(14.dp)) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(SuccessGreen.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.Lock, null, tint = SuccessGreen, modifier = Modifier.size(18.dp)) }
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Walled Garden Exclusive", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    "Only verified @umn.ac.id students can view and respond to this hangout card.",
                    fontSize = 11.sp, color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun FlashCardPreview(card: org.umn.iconic.data.FlashCard) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PurplePrimaryDark),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column {
            Box(
                Modifier.fillMaxWidth().height(280.dp).background(Color(0xFF2A2540)),
                contentAlignment = Alignment.Center
            ) { AvatarBadge(size = 120) }

            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${card.name}, ${card.age}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Spacer(Modifier.width(8.dp))
                    TagChip(card.badge, containerColor = Color.White.copy(alpha = 0.15f), contentColor = Color.White)
                    Spacer(Modifier.weight(1f))
                    TagChip(card.slotsRemaining, containerColor = SuccessGreen, contentColor = Color.White)
                }
                Spacer(Modifier.height(4.dp))
                Text("📍 ${card.distance} from you • ${card.location}", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f))
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("⚡ FLASH HANGOUT", color = WarningAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(card.title, color = Color.White, fontSize = 14.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    card.tags.forEach { t ->
                        TagChip(t, containerColor = Color.White.copy(alpha = 0.15f), contentColor = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun FlashActionRow() {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = {}, modifier = Modifier.size(48.dp).clip(CircleShape).background(ErrorRed)) {
            Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = {}, modifier = Modifier.size(48.dp).clip(CircleShape).background(AppSurface)) {
            Icon(Icons.Default.Person, null, tint = TextSecondary)
        }
        Button(
            onClick = {},
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
        ) {
            Icon(Icons.Default.Bolt, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Flash Icebreaker", fontWeight = FontWeight.Bold)
        }
        IconButton(onClick = {}, modifier = Modifier.size(48.dp).clip(CircleShape).background(SuccessGreen)) {
            Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}