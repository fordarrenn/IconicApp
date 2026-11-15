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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.maps.android.compose.*
import org.umn.iconic.components.*
import org.umn.iconic.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapsScreen(
    isGpsBlurEnabled: Boolean,
    onOpenChat: (String) -> Unit = {},
    onOpenProfile: (String) -> Unit = {},
    viewModel: MapsViewModel = viewModel()
) {
    val context = LocalContext.current
    var isCameraInitialized by remember { mutableStateOf(false) }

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
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(viewModel.isLocationPermissionGranted) {
        if (!viewModel.isLocationPermissionGranted) return@DisposableEffect onDispose {}

        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    viewModel.updateRealLocation(com.google.android.gms.maps.model.LatLng(location.latitude, location.longitude))
                }
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
        } catch (e: SecurityException) {
            e.printStackTrace()
        }

        onDispose {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }

    LaunchedEffect(viewModel.realLocation) {
        if (viewModel.realLocation != null && !isCameraInitialized) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(displayLocation, 16f)
            )
            isCameraInitialized = true
        }
    }

    // Dibungkus Surface agar otomatis mengikuti tema Dark Mode / Light Mode
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(Modifier.fillMaxSize()) {

            // Top Bar
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Explore, null, tint = PurplePrimary)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Explore Map", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
                    Text("• Campus Radar Active • 18 Friends", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = {}) { Icon(Icons.Default.Notifications, null, tint = MaterialTheme.colorScheme.onBackground) }
                AvatarBadge(size = 32)
            }

            // GPS Blur Status Pill
            Row(
                Modifier
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isGpsBlurEnabled) PurplePrimaryLight else Color.LightGray.copy(alpha = 0.3f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Lock, null, tint = if (isGpsBlurEnabled) PurplePrimary else Color.Gray, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (isGpsBlurEnabled) "GPS Blur Active • ~100m" else "GPS Blur Inactive (Precise)",
                    fontSize = 10.sp,
                    color = if (isGpsBlurEnabled) PurplePrimaryDark else Color.DarkGray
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
            val filters = listOf("All Spot (18)", "Cafe & Canteen (7)", "Library (3)")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { f ->
                    val filterName = f.substringBefore(" (")
                    val selected = viewModel.selectedFilter == filterName
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectFilter(filterName) },
                        label = { Text(f, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PurplePrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Google Map Container
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    properties = MapProperties(isMyLocationEnabled = viewModel.isLocationPermissionGranted)
                ) {
                    Marker(
                        state = MarkerState(position = viewModel.umnLocation),
                        title = "UMN Gedung C",
                        snippet = "Universitas Multimedia Nusantara"
                    )

                    if (isGpsBlurEnabled) {
                        Circle(
                            center = displayLocation,
                            radius = 100.0,
                            fillColor = PurplePrimary.copy(alpha = 0.25f),
                            strokeColor = PurplePrimary,
                            strokeWidth = 2f
                        )
                    } else {
                        Marker(
                            state = MarkerState(position = displayLocation),
                            title = "You are here (Precise)"
                        )
                    }
                }

                // Map FAB Controls
                Column(
                    Modifier.align(Alignment.TopEnd).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FloatingActionButton(
                        onClick = {
                            cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(displayLocation, 16f))
                        },
                        containerColor = PurplePrimary,
                        contentColor = Color.White,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = "Center GPS", modifier = Modifier.size(20.dp))
                    }

                    FloatingActionButton(
                        onClick = {},
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = PurplePrimary,
                        modifier = Modifier.size(40.dp)
                    ) { Icon(Icons.Default.Layers, null, modifier = Modifier.size(18.dp)) }
                }

                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF1F1B2E))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        if (isGpsBlurEnabled) "You're here (Blurred Area)" else "You're here (Precise)",
                        color = Color.White,
                        fontSize = 10.sp
                    )
                }
            }

            // Bottom Hangout Detail Card
            Card(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(PurplePrimaryLight),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Default.LocalCafe, null, tint = PurplePrimary) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Kantin C (Area Meja #14)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("350m from you • 4 min walk", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TagChip(
                            "42 min left",
                            containerColor = SuccessGreen.copy(alpha = 0.15f),
                            contentColor = SuccessGreen,
                            fontSize = 10
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarBadge(size = 40)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Valery, 21", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("Teknik Informatika '24", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = { onOpenProfile("Valery") }, shape = RoundedCornerShape(20.dp)) {
                            Text("See Profile", fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Looking for someone to play Valorant 🎮", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TagChip("#LFG Competitive", containerColor = PurplePrimaryLight, contentColor = PurplePrimaryDark)
                        TagChip("#LFG", containerColor = PurplePrimaryLight, contentColor = PurplePrimaryDark)
                        TagChip("#MejaColokan", containerColor = PurplePrimaryLight, contentColor = PurplePrimaryDark)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onOpenChat("Valery") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                        ) {
                            Icon(Icons.Default.Bolt, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Send Icebreaker", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { onOpenProfile("Valery") }, shape = RoundedCornerShape(24.dp)) {
                            Icon(Icons.Default.Person, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Profile", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}