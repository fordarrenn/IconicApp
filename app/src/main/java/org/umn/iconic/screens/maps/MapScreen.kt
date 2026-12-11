package org.umn.iconic.screens.maps

import android.Manifest
import android.content.pm.PackageManager
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch
import org.umn.iconic.components.*
import org.umn.iconic.data.Message
import org.umn.iconic.data.UserProfile
import org.umn.iconic.network.SupabaseNetwork
import org.umn.iconic.screens.chat.getChatRoomId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapsScreen(
    isGpsBlurEnabled: Boolean,
    onOpenChat: (userName: String, chatRoomId: String) -> Unit = { _, _ -> },
    onOpenProfile: () -> Unit = {},
    viewModel: MapsViewModel = viewModel()
) {
    val context = LocalContext.current
    var isCameraInitialized by remember { mutableStateOf(false) }

    val currentUserId = remember { SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: "" }
    val coroutineScope = rememberCoroutineScope()

    var matchedFriends by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    var selectedFriend by remember { mutableStateOf<UserProfile?>(null) }
    var myPhotoUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        coroutineScope.launch {
            try {
                val myProfile = SupabaseNetwork.client.postgrest["profiles"]
                    .select { filter { eq("id", currentUserId) } }
                    .decodeSingleOrNull<UserProfile>()
                myPhotoUrl = myProfile?.photoUrl
            } catch (e: Exception) { e.printStackTrace() }

            try {
                val chatResult = SupabaseNetwork.client.postgrest["messages"].select {
                    filter {
                        like("chat_room_id", "%$currentUserId%")
                        eq("status", "accepted")
                    }
                }
                val matchedMessages = chatResult.decodeList<Message>()

                val friendIds = matchedMessages.mapNotNull { msg ->
                    msg.chatRoomId.replace(currentUserId, "").replace("_", "").trim()
                }.distinct()

                if (friendIds.isNotEmpty()) {
                    val profileResult = SupabaseNetwork.client.postgrest["profiles"].select {
                        filter { isIn("id", friendIds) }
                    }
                    matchedFriends = profileResult.decodeList<UserProfile>()

                    if (matchedFriends.isNotEmpty()) {
                        selectedFriend = matchedFriends.first()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    val currentPosition = viewModel.realLocation ?: viewModel.umnLocation
    val displayLocation = remember(isGpsBlurEnabled, currentPosition) {
        if (isGpsBlurEnabled) {
            viewModel.getBlurredLocation(currentPosition.latitude, currentPosition.longitude)
        } else {
            currentPosition
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(displayLocation, 16f)
    }

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val locationRequest = remember {
        LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L)
            .setMinUpdateIntervalMillis(1000L)
            .build()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.updateLocationPermissionGranted(granted)
    }

    LaunchedEffect(Unit) {
        val finePermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarsePermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (finePermission == PackageManager.PERMISSION_GRANTED || coarsePermission == PackageManager.PERMISSION_GRANTED) {
            viewModel.updateLocationPermissionGranted(true)
        } else {
            permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    DisposableEffect(viewModel.isLocationPermissionGranted) {
        if (!viewModel.isLocationPermissionGranted) return@DisposableEffect onDispose {}
        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    viewModel.updateRealLocation(LatLng(location.latitude, location.longitude))
                }
            }
        }
        try {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
        } catch (e: SecurityException) { e.printStackTrace() }
        onDispose { fusedLocationClient.removeLocationUpdates(locationCallback) }
    }

    LaunchedEffect(viewModel.realLocation) {
        if (viewModel.realLocation != null && !isCameraInitialized) {
            cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(displayLocation, 16f))
            isCameraInitialized = true
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize()) {
            // Top Bar
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Explore, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Explore Map", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
                    Text("• Campus Radar Active • Online", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                IconButton(onClick = { /* Aksi notifikasi nanti */ }) {
                    Icon(Icons.Default.Notifications, null, tint = MaterialTheme.colorScheme.onBackground)
                }

                Box(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { onOpenProfile() }
                ) {
                    if (myPhotoUrl != null) {
                        AsyncImage(
                            model = myPhotoUrl,
                            contentDescription = "My Profile",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AvatarBadge(size = 34)
                    }
                }
            }

            // GPS Blur Status Pill
            Row(
                Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp))
                    .background(if (isGpsBlurEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Lock, null, tint = if (isGpsBlurEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (isGpsBlurEnabled) "GPS Blur Active • ~100m" else "GPS Blur Inactive (Precise)",
                    fontSize = 10.sp,
                    color = if (isGpsBlurEnabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                Text(if (isGpsBlurEnabled) "Area Terproteksi" else "Lokasi GPS Asli", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(Modifier.height(10.dp))

            // Search Field
            OutlinedTextField(
                value = viewModel.searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                placeholder = { Text("Find a hangout spot, building, or friend...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                shape = RoundedCornerShape(28.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            Spacer(Modifier.height(10.dp))

            // Filters
            val filters = listOf("All Spot (24)", "Cafe & Canteen (9)", "Library (6)")
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { f ->
                    val filterName = f.substringBefore(" (")
                    val selected = viewModel.selectedFilter == filterName
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectFilter(filterName) },
                        label = { Text(f, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Google Map
            Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp))) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    properties = MapProperties(isMyLocationEnabled = viewModel.isLocationPermissionGranted)
                ) {
                    Marker(state = MarkerState(position = viewModel.umnLocation), title = "UMN Gedung C", snippet = "Universitas Multimedia Nusantara")

                    if (isGpsBlurEnabled) {
                        Circle(center = displayLocation, radius = 100.0, fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), strokeColor = MaterialTheme.colorScheme.primary, strokeWidth = 2f)
                    } else {
                        Marker(state = MarkerState(position = displayLocation), title = "You are here (Precise)")
                    }

                    matchedFriends.forEach { user ->
                        if (user.lastLatitude != null && user.lastLongitude != null) {
                            val targetLoc = LatLng(user.lastLatitude!!, user.lastLongitude!!)
                            Marker(
                                state = MarkerState(position = targetLoc),
                                title = user.name ?: "Teman",
                                snippet = "Lokasi Terkini",
                                icon = com.google.android.gms.maps.model.BitmapDescriptorFactory.defaultMarker(com.google.android.gms.maps.model.BitmapDescriptorFactory.HUE_BLUE),
                                onClick = {
                                    selectedFriend = user
                                    false
                                }
                            )
                        }
                    }
                }

                Column(Modifier.align(Alignment.TopEnd).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FloatingActionButton(
                        onClick = { cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(displayLocation, 16f)) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(42.dp)
                    ) { Icon(Icons.Default.MyLocation, contentDescription = "Center GPS", modifier = Modifier.size(20.dp)) }

                    FloatingActionButton(
                        onClick = {},
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    ) { Icon(Icons.Default.Layers, null, modifier = Modifier.size(18.dp)) }
                }

                Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.inverseSurface).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(if (isGpsBlurEnabled) "You're here (Blurred Area)" else "You're here (Precise)", color = MaterialTheme.colorScheme.inverseOnSurface, fontSize = 10.sp)
                }
            }

            // BAGIAN BAWAH (CARD LIST TEMAN)
            Card(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) { Icon(Icons.Default.LocalCafe, null, tint = MaterialTheme.colorScheme.onPrimaryContainer) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Campus Radar", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("${matchedFriends.size} teman terhubung", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TagChip("Online", containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 10)
                    }
                    Spacer(Modifier.height(12.dp))

                    if (matchedFriends.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            items(matchedFriends) { user ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (selectedFriend?.id == user.id)
                                            MaterialTheme.colorScheme.primaryContainer
                                        else
                                            MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                    modifier = Modifier.width(180.dp).clickable { selectedFriend = user }
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (user.photoUrl != null) {
                                                AsyncImage(
                                                    model = user.photoUrl,
                                                    contentDescription = "Profile",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.size(36.dp).clip(CircleShape)
                                                )
                                            } else {
                                                AvatarBadge(size = 36)
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Column {
                                                Text(user.name ?: "Unknown", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                                                Text(user.major ?: "Student", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Button(
                                                onClick = {
                                                    val generatedRoomId = getChatRoomId(currentUserId, user.id)
                                                    onOpenChat(user.name ?: "User", generatedRoomId)
                                                },
                                                modifier = Modifier.weight(1f).height(30.dp),
                                                contentPadding = PaddingValues(0.dp),
                                                shape = RoundedCornerShape(15.dp)
                                            ) {
                                                Text("Chat", fontSize = 10.sp)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    coroutineScope.launch {
                                                        if (user.lastLatitude != null && user.lastLongitude != null) {
                                                            cameraPositionState.animate(
                                                                CameraUpdateFactory.newLatLngZoom(
                                                                    LatLng(user.lastLatitude!!, user.lastLongitude!!), 18f
                                                                )
                                                            )
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.weight(1f).height(30.dp),
                                                contentPadding = PaddingValues(0.dp),
                                                shape = RoundedCornerShape(15.dp)
                                            ) {
                                                Text("Lokasi", fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Text("Belum ada teman yang match. Terima chat dulu di menu Chat!", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
                    }
                }
            }
        }
    }
}