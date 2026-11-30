package org.umn.iconic.screens.maps

import android.Manifest
import android.content.pm.PackageManager
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch
import org.umn.iconic.components.*
import org.umn.iconic.data.UserProfile
import org.umn.iconic.network.SupabaseNetwork
import org.umn.iconic.screens.chat.getChatRoomId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapsScreen(
    isGpsBlurEnabled: Boolean,
    // THIS MATCHES YOUR NAV FILE:
    onOpenChat: (userName: String, chatRoomId: String) -> Unit = { _, _ -> },
    onOpenProfile: () -> Unit = {},
    viewModel: MapsViewModel = viewModel()
) {
    val context = LocalContext.current
    var isCameraInitialized by remember { mutableStateOf(false) }

    val currentUserId = remember { SupabaseNetwork.client.auth.currentUserOrNull()?.id ?: "" }
    val coroutineScope = rememberCoroutineScope()
    var targetUserProfile by remember { mutableStateOf<UserProfile?>(null) }

    LaunchedEffect(Unit) {
        coroutineScope.launch {
            try {
                val result = SupabaseNetwork.client.postgrest["profiles"]
                    .select {
                        filter { neq("id", currentUserId) }
                        limit(1)
                    }
                targetUserProfile = result.decodeSingleOrNull<UserProfile>()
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
                IconButton(onClick = {}) { Icon(Icons.Default.Notifications, null, tint = MaterialTheme.colorScheme.onBackground) }
                AvatarBadge(size = 32)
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

            // Bottom Card (Online User)
            Card(shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) { Icon(Icons.Default.LocalCafe, null, tint = MaterialTheme.colorScheme.onPrimaryContainer) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Campus Radar", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("Nearby Student", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TagChip("Online", containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 10)
                    }
                    Spacer(Modifier.height(12.dp))

                    if (targetUserProfile != null) {
                        val user = targetUserProfile!!
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AvatarBadge(size = 40)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(user.fullName ?: "Unknown", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                Text(user.major ?: "Student", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            // FIXED: onOpenProfile takes no arguments now
                            OutlinedButton(onClick = { onOpenProfile() }, shape = RoundedCornerShape(20.dp)) {
                                Text("See Profile", fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Let's hang out! 🎮", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TagChip("#Hangout", containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val generatedRoomId = getChatRoomId(currentUserId, user.id)
                                    onOpenChat(user.fullName ?: "User", generatedRoomId)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.Bolt, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Send Icebreaker", fontSize = 12.sp)
                            }
                            // FIXED: onOpenProfile takes no arguments now
                            OutlinedButton(onClick = { onOpenProfile() }, shape = RoundedCornerShape(24.dp)) {
                                Icon(Icons.Default.Person, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Profile", fontSize = 12.sp)
                            }
                        }
                    } else {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                    }
                }
            }
        }
    }
}