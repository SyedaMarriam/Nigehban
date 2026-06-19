package com.nigehban.nigehban.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.nigehban.nigehban.network.NetworkService
import com.nigehban.nigehban.network.SosStartRequest
import com.nigehban.nigehban.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(onNavigate: (String) -> Unit, onStartFakeCall: () -> Unit, onLogout: () -> Unit) {
    var isSosActive by remember { mutableStateOf(false) }
    var activeComplaintsCount by remember { mutableStateOf("02") }
    var isHolding by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableStateOf(0f) }
    var showResolveDialog by remember { mutableStateOf(false) }

    var showProfileEditDialog by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf(NetworkService.userName ?: "") }
    var editAddress by remember { mutableStateOf(NetworkService.userAddress ?: "") }
    var isUpdatingProfile by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var latitude by remember { mutableStateOf(33.6844) }
    var longitude by remember { mutableStateOf(73.0479) }

    fun fetchCurrentLocation() {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val hasGps = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val hasNetwork = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

        val listener = object : LocationListener {
            override fun onLocationChanged(loc: Location) {
                latitude = loc.latitude
                longitude = loc.longitude
                locationManager.removeUpdates(this)
            }
            override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        try {
            if (hasGps) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f, listener)
                val lastLoc = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                if (lastLoc != null) {
                    latitude = lastLoc.latitude
                    longitude = lastLoc.longitude
                }
            } else if (hasNetwork) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0L, 0f, listener)
                val lastLoc = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                if (lastLoc != null) {
                    latitude = lastLoc.latitude
                    longitude = lastLoc.longitude
                }
            }
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            fetchCurrentLocation()
        }
    }

    fun checkAndRequestLocationPermission() {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            fetchCurrentLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        checkAndRequestLocationPermission()
    }

    // Fetch details & complaints dynamically on launch
    LaunchedEffect(Unit) {
        scope.launch(Dispatchers.IO) {
            try {
                val profileResponse = NetworkService.api?.getProfile()?.execute()
                if (profileResponse != null && profileResponse.isSuccessful) {
                    val profileData = profileResponse.body()?.data
                    if (profileData != null) {
                        NetworkService.updateCachedProfile(profileData.name ?: "", profileData.address ?: "")
                        withContext(Dispatchers.Main) {
                            editName = profileData.name ?: ""
                            editAddress = profileData.address ?: ""
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            try {
                val response = NetworkService.api?.getMyIncidents(1, 10)?.execute()
                if (response != null && response.isSuccessful) {
                    val count = response.body()?.incidents?.count {
                        it.status == "pending" || it.status == "in-progress"
                    } ?: 2
                    withContext(Dispatchers.Main) {
                        activeComplaintsCount = String.format("%02d", count)
                    }
                }
            } catch (e: Exception) {
                // Keep default mock
            }
        }
    }

    // Handle holding progression
    LaunchedEffect(isHolding) {
        if (isHolding) {
            val totalSteps = 30
            val delayMs = 100L
            for (i in 1..totalSteps) {
                if (!isHolding) break
                delay(delayMs)
                holdProgress = i.toFloat() / totalSteps
            }
            if (isHolding && holdProgress >= 1f) {
                // Trigger SOS
                isSosActive = true
                isHolding = false
                holdProgress = 0f

                // Call backend APIs via Coroutine
                scope.launch(Dispatchers.IO) {
                    try {
                        // 1. REST Backup start
                        NetworkService.api?.startSos(SosStartRequest(longitude, latitude))?.execute()

                        // 2. WebSocket trigger
                        val socket = NetworkService.socket
                        if (socket != null && socket.connected()) {
                            val payload = JSONObject().apply {
                                val jsonArr = org.json.JSONArray().apply {
                                    put(longitude)
                                    put(latitude)
                                }
                                put("coordinates", jsonArr)
                            }
                            socket.emit("trigger_sos", payload)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        } else {
            holdProgress = 0f
        }
    }

    // Pulse animation for the active SOS mode border
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val borderPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = Loc.getString(LocKey.APP_NAME),
                        color = PrimaryColor,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp
                    )
                },
                navigationIcon = {
                    Box(
                        modifier = Modifier
                            .padding(start = 16.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(PrimaryColor.copy(alpha = 0.1f))
                            .clickable {
                                editName = NetworkService.userName ?: ""
                                editAddress = NetworkService.userAddress ?: ""
                                showProfileEditDialog = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = "Profile", tint = PrimaryColor, modifier = Modifier.size(20.dp))
                    }
                },
                actions = {
                    IconButton(onClick = { }) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = PrimaryColor)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = BackgroundColor)
            )
        },
        containerColor = BackgroundColor
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .then(
                    if (isSosActive) {
                        Modifier.border(4.dp, DangerRed.copy(alpha = borderPulseAlpha), RoundedCornerShape(0.dp))
                    } else Modifier
                )
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Status KPI Summary Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // KPI 1: Active Complaints
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(84.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.Center) {
                                Text(Loc.getString(LocKey.ACTIVE_COMPLAINTS), fontSize = 11.sp, color = OnSurfaceVariant, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(activeComplaintsCount, fontSize = 22.sp, color = SafeGreen, fontWeight = FontWeight.Black)
                            }
                            Icon(Icons.Default.TaskAlt, contentDescription = null, tint = SafeGreen, modifier = Modifier.size(24.dp))
                        }
                    }

                    // KPI 2: Safety Status
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(84.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.Center) {
                                Text(Loc.getString(LocKey.SAFETY_STATUS), fontSize = 11.sp, color = OnSurfaceVariant, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isSosActive) Loc.getString(LocKey.SOS_ACTIVE) else Loc.getString(LocKey.SECURE),
                                    fontSize = 18.sp,
                                    color = if (isSosActive) DangerRed else PrimaryColor,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Icon(
                                imageVector = if (isSosActive) Icons.Default.Emergency else Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = if (isSosActive) DangerRed else PrimaryColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // SOS Holding Center Screen
                Box(
                    modifier = Modifier.size(240.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Pulsating ring effect
                    val scale by infiniteTransition.animateFloat(
                        initialValue = 0.95f,
                        targetValue = 1.15f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1400, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "ringScale"
                    )
                    val alpha by infiniteTransition.animateFloat(
                        initialValue = 0.7f,
                        targetValue = 0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1400, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "ringAlpha"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(
                                if (isSosActive) DangerRed.copy(alpha = alpha) else PrimaryColor.copy(alpha = alpha * 0.15f)
                            )
                            .padding(24.dp)
                    )

                    // Holding progress circular bar
                    CircularProgressIndicator(
                        progress = { holdProgress },
                        modifier = Modifier.fillMaxSize(),
                        color = DangerRed,
                        strokeWidth = 6.dp,
                        trackColor = Color.Transparent
                    )

                    // Core Button
                    Box(
                        modifier = Modifier
                            .size(176.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = if (isSosActive) {
                                        listOf(Color(0xFFEF4444), Color(0xFFBA1A1A))
                                    } else {
                                        listOf(Color(0xFFEF4444), Color(0xFFD62828))
                                    }
                                )
                            )
                            .pointerInput(isSosActive) {
                                if (isSosActive) {
                                    detectTapGestures(
                                        onTap = {
                                            showResolveDialog = true
                                        }
                                    )
                                } else {
                                    detectTapGestures(
                                        onPress = {
                                            isHolding = true
                                            tryAwaitRelease()
                                            isHolding = false
                                        }
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isSosActive) Icons.Default.CheckCircle else Icons.Default.EmergencyShare,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isSosActive) "RESOLVE" else Loc.getString(LocKey.SOS_BUTTON),
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 22.sp,
                                letterSpacing = 1.sp
                            )
                        }
                    }

                    // Floating Fake Call Button absolute positioned relative to center
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 8.dp, y = 8.dp)
                    ) {
                        FloatingActionButton(
                            onClick = onStartFakeCall,
                            containerColor = SurfaceContainerHigh,
                            contentColor = PrimaryColor,
                            shape = CircleShape,
                            modifier = Modifier.size(54.dp),
                            elevation = FloatingActionButtonDefaults.elevation(4.dp)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = "Simulate Fake Call")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = if (isSosActive) "SOS Active. Dispatchers and emergency contacts are checking your status." else Loc.getString(LocKey.SOS_DESC),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )

                Spacer(modifier = Modifier.height(32.dp))

                // Bento Navigation Grid
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Feature Card 1: Large Resource & Law Center
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clickable { onNavigate("resource") },
                        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(96.dp)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(PrimaryColor, PrimaryVariant)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Gavel, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(Loc.getString(LocKey.RESOURCE_CENTER_TITLE), fontWeight = FontWeight.Bold, color = PrimaryColor, fontSize = 16.sp)
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = OnSurfaceVariant)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(Loc.getString(LocKey.RESOURCE_CENTER_DESC), color = OnSurfaceVariant, fontSize = 12.sp)
                            }
                        }
                    }

                    // Feature Card 2 & 3: Columns
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Family Hub
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .height(124.dp)
                                .clickable { onNavigate("family") },
                            colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(SurfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.FamilyRestroom, contentDescription = null, tint = PrimaryColor, modifier = Modifier.size(20.dp))
                                }
                                Column {
                                    Text(Loc.getString(LocKey.FAMILY_HUB_TITLE), fontWeight = FontWeight.Bold, color = OnSurface, fontSize = 14.sp)
                                    Text(Loc.getString(LocKey.FAMILY_HUB_DESC), color = OnSurfaceVariant, fontSize = 11.sp, lineHeight = 14.sp)
                                }
                            }
                        }

                        // Incident Hub
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .height(124.dp)
                                .clickable { onNavigate("incident") },
                            colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(SurfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Report, contentDescription = null, tint = PrimaryColor, modifier = Modifier.size(20.dp))
                                }
                                Column {
                                    Text(Loc.getString(LocKey.INCIDENT_HUB_TITLE), fontWeight = FontWeight.Bold, color = OnSurface, fontSize = 14.sp)
                                    Text(Loc.getString(LocKey.INCIDENT_HUB_DESC), color = OnSurfaceVariant, fontSize = 11.sp, lineHeight = 14.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Bottom Shared Alert Prompt Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PrimaryColor.copy(alpha = 0.08f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = PrimaryColor, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = Loc.getString(LocKey.LOCATION_SHARED),
                            color = PrimaryColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // SOS Resolution confirmation dialog
        if (showResolveDialog) {
            AlertDialog(
                onDismissRequest = { showResolveDialog = false },
                title = { Text(Loc.getString(LocKey.ARE_YOU_SAFE)) },
                text = { Text("Confirming your safety will close the active SOS tracking session and notify dispatch operators that help is no longer needed.") },
                confirmButton = {
                    Button(
                        onClick = {
                            isSosActive = false
                            showResolveDialog = false
                            // Call APIs
                            scope.launch(Dispatchers.IO) {
                                try {
                                    NetworkService.api?.closeSos()?.execute()
                                    val socket = NetworkService.socket
                                    if (socket != null && socket.connected()) {
                                        socket.emit("resolve_sos")
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                    ) {
                        Text(Loc.getString(LocKey.YES_SAFE))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResolveDialog = false }) {
                        Text(Loc.getString(LocKey.STILL_NEED_HELP))
                    }
                }
            )
        }

        // Profile Editing dialog
        if (showProfileEditDialog) {
            AlertDialog(
                onDismissRequest = { if (!isUpdatingProfile) showProfileEditDialog = false },
                title = { Text("Edit Profile Details", fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Name") },
                            placeholder = { Text("Enter your full name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryColor,
                                focusedLabelColor = PrimaryColor
                            ),
                            enabled = !isUpdatingProfile
                        )

                        OutlinedTextField(
                            value = editAddress,
                            onValueChange = { editAddress = it },
                            label = { Text("Address") },
                            placeholder = { Text("Enter your address") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryColor,
                                focusedLabelColor = PrimaryColor
                            ),
                            enabled = !isUpdatingProfile
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            isUpdatingProfile = true
                            scope.launch(Dispatchers.IO) {
                                try {
                                    val request = com.nigehban.nigehban.network.UpdateProfileRequest(
                                        name = editName.trim(),
                                        address = editAddress.trim()
                                    )
                                    val call = NetworkService.api?.updateProfile(request)?.execute()
                                    if (call != null && call.isSuccessful) {
                                        NetworkService.updateCachedProfile(editName.trim(), editAddress.trim())
                                        withContext(Dispatchers.Main) {
                                            isUpdatingProfile = false
                                            showProfileEditDialog = false
                                            Toast.makeText(context, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        withContext(Dispatchers.Main) {
                                            isUpdatingProfile = false
                                            Toast.makeText(context, "Failed to update profile. Server error.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                } catch (e: Exception) {
                                    withContext(Dispatchers.Main) {
                                        isUpdatingProfile = false
                                        Toast.makeText(context, "Network error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                        enabled = !isUpdatingProfile && editName.isNotBlank()
                    ) {
                        if (isUpdatingProfile) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Save")
                        }
                    }
                },
                dismissButton = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                isUpdatingProfile = true
                                scope.launch(Dispatchers.IO) {
                                    try {
                                        val refresh = NetworkService.refreshToken
                                        if (refresh != null) {
                                            NetworkService.api?.logout(com.nigehban.nigehban.network.LogoutRequest(refresh))?.execute()
                                        }
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                    withContext(Dispatchers.Main) {
                                        isUpdatingProfile = false
                                        showProfileEditDialog = false
                                        onLogout()
                                    }
                                }
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = DangerRed),
                            enabled = !isUpdatingProfile
                        ) {
                            Text("Logout")
                        }

                        TextButton(
                            onClick = { showProfileEditDialog = false },
                            enabled = !isUpdatingProfile
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            )
        }
    }
}
