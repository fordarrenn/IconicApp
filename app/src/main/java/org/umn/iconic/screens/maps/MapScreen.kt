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
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import org.umn.iconic.components.*
import org.umn.iconic.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapsScreen(
    isGpsBlurEnabled: Boolean,
    onOpenChat: (String) -> Unit = {},
    onOpenProfile: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All Spot") }

    // Lokasi default UMN Gedung C
    val umnLocation = LatLng(-6.2575, 106.6185)

    // Lokasi GPS asli dari HP
    var realLocation by remember { mutableStateOf<LatLng?>(null) }
    var isLocationPermissionGranted by remember { mutableStateOf(false) }
    var isCameraInitialized by remember { mutableStateOf(false) }

    // Posisi aktif yang dipakai
    val currentPosition = realLocation ?: umnLocation

    val displayLocation = remember(isGpsBlurEnabled, currentPosition) {
        if (isGpsBlurEnabled) {
            getBlurredLocation(currentPosition.latitude, currentPosition.longitude)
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
        isLocationPermissionGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    LaunchedEffect(Unit) {
        val finePermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarsePermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)

        if (finePermission == PackageManager.PERMISSION_GRANTED || coarsePermission == PackageManager.PERMISSION_GRANTED) {
            isLocationPermissionGranted = true
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(isLocationPermissionGranted) {
        if (!isLocationPermissionGranted) return@DisposableEffect onDispose {}

        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    realLocation = LatLng(location.latitude, location.longitude)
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

    // Geser kamera otomatis pas dapet lokasi asli HP pertama kali
    LaunchedEffect(realLocation) {
        if (realLocation != null && !isCameraInitialized) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(displayLocation, 16f)
            )
            isCameraInitialized = true
        }
    }

    Column(Modifier.fillMaxSize().background(AppBackground)) {

        // Top Header
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Explore, null, tint = PurplePrimary)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Explore Map", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("• Campus Radar Active • 18 Friends", fontSize = 10.sp, color = TextSecondary)
            }
            IconButton(onClick = {}) { Icon(Icons.Default.Notifications, null) }
            AvatarBadge(size = 32)
        }

        // GPS Blur Badge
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
            Text(if (isGpsBlurEnabled) "Area Terproteksi" else "Lokasi GPS Asli", fontSize = 10.sp, color = TextSecondary)
        }

        Spacer(Modifier.height(10.dp))

        // Search Bar
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Find a hangout spot, building, or friend...", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            shape = RoundedCornerShape(28.dp),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(10.dp))

        // Filter Chips
        val filters = listOf("All Spot (18)", "Cafe & Canteen (7)", "Library (3)")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filters) { f ->
                val selected = filter == f.substringBefore(" (")
                FilterChip(
                    selected = selected,
                    onClick = { filter = f.substringBefore(" (") },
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
                properties = MapProperties(isMyLocationEnabled = isLocationPermissionGranted)
            ) {
                // 1. Titik tunggal penanda kampus UMN (supaya tidak dobel)
                Marker(
                    state = MarkerState(position = umnLocation),
                    title = "UMN Gedung C",
                    snippet = "Universitas Multimedia Nusantara"
                )

                // 2. Titik lokasi kamu (bisa berupa lingkaran blur atau marker precise)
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

            // Floating Controls (Tombol GPS / MyLocation yang jelas)
            Column(
                Modifier.align(Alignment.TopEnd).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Tombol GPS untuk kembali ke posisi user secara instan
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
                    containerColor = Color.White,
                    contentColor = PurplePrimary,
                    modifier = Modifier.size(40.dp)
                ) { Icon(Icons.Default.Layers, null, modifier = Modifier.size(18.dp)) }
            }

            // Bottom Status Overlay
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

        // Bottom User Detail Card
        Card(
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface),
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
                        Text("Kantin C (Area Meja #14)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("350m from you • 4 min walk", fontSize = 11.sp, color = TextSecondary)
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
                        Text("Valery, 21", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Teknik Informatika '24", fontSize = 11.sp, color = TextSecondary)
                    }
                    OutlinedButton(onClick = { onOpenProfile("Valery") }, shape = RoundedCornerShape(20.dp)) {
                        Text("See Profile", fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Looking for someone to play Valorant 🎮", fontSize = 12.sp)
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

// Fungsi Helper untuk GPS Blur
private fun getBlurredLocation(lat: Double, lng: Double, radiusMeters: Double = 100.0): LatLng {
    val metersPerDegree = 111000.0
    val u = Random.nextDouble()
    val v = Random.nextDouble()
    val w = (radiusMeters / metersPerDegree) * sqrt(u)
    val t = 2 * Math.PI * v

    val dx = w * cos(t)
    val dy = (w * sin(t)) / cos(Math.toRadians(lat))
    return LatLng(lat + dx, lng + dy)
}