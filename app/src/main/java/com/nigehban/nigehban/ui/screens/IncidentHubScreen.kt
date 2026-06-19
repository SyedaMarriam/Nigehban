package com.nigehban.nigehban.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.media.MediaRecorder
import android.media.MediaPlayer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.*
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nigehban.nigehban.network.*
import com.nigehban.nigehban.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncidentHubScreen(onBack: () -> Unit) {
    var category by remember { mutableStateOf("harassment") }
    var description by remember { mutableStateOf("") }
    var isAnonymous by remember { mutableStateOf(false) }

    // Screen navigation state
    var showForm by remember { mutableStateOf(false) }
    var incidentsList by remember { mutableStateOf<List<IncidentData>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    // Real Voice Recording states
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var recordedAudioPath by remember { mutableStateOf<String?>(null) }

    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }

    // Detail dialog states
    var selectedIncident by remember { mutableStateOf<IncidentData?>(null) }
    var showDetailsDialog by remember { mutableStateOf(false) }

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

    val locPermissionLauncher = rememberLauncherForActivityResult(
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
            locPermissionLauncher.launch(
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

    val micPermissionGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Toast.makeText(context, "Microphone permission granted. Tap again to record.", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Microphone permission is required to record voice dispatch pings.", Toast.LENGTH_LONG).show()
        }
    }

    fun loadAllIncidents() {
        isLoading = true
        scope.launch(Dispatchers.IO) {
            try {
                // Fetch all reports using Retrofit
                val call = NetworkService.api?.getMyIncidents(1, 50)?.execute()
                withContext(Dispatchers.Main) {
                    isLoading = false
                    if (call != null && call.isSuccessful) {
                        incidentsList = call.body()?.incidents ?: emptyList()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isLoading = false
                    incidentsList = emptyList()
                    Toast.makeText(context, "Error loading complaints from server.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        loadAllIncidents()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (showForm) "File Safety Report" else Loc.getString(LocKey.INCIDENT_HUB_TITLE), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (showForm) {
                                showForm = false
                            } else {
                                onBack()
                            }
                        }
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = PrimaryColor)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = BackgroundColor)
            )
        },
        containerColor = BackgroundColor
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!showForm) {
                // --- INCIDENT LIST VIEW ---
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Button(
                            onClick = { showForm = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.AddAlert, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("File New Report", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }

                    item {
                        Text(
                            "Reported Incidents Log",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = OnBackground
                        )
                    }

                    if (isLoading) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = PrimaryColor)
                            }
                        }
                    } else if (incidentsList.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                                border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(40.dp), tint = OnSurfaceVariant)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No Incidents Reported", fontWeight = FontWeight.Bold)
                                    Text("Report safety threats or public harassment incidents directly to dispatched security units.", color = OnSurfaceVariant, fontSize = 11.sp, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    } else {
                        items(incidentsList) { incident ->
                            val statusColor = when (incident.status) {
                                "resolved" -> SafeGreen
                                "in-progress" -> PrimaryColor
                                "dismissed" -> Color.Gray
                                else -> SecondaryColor // pending
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIncident = incident
                                        showDetailsDialog = true
                                    },
                                colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                                border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(incident.category.uppercase(), fontWeight = FontWeight.Black, fontSize = 12.sp, color = PrimaryColor, letterSpacing = 1.sp)
                                        Badge(containerColor = statusColor.copy(alpha = 0.15f), contentColor = statusColor) {
                                            Text(incident.status.uppercase(), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(incident.description, maxLines = 2, color = OnSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Reported at: ${incident.timestamp?.take(16)?.replace("T", " ") ?: "Just now"}",
                                        fontSize = 10.sp,
                                        color = OnSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(48.dp)) }
                }
            } else {
                // --- FILE NEW INCIDENT FORM VIEW ---
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Top,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(8.dp))

                    // Category Chips selector
                    Text("Select Incident Category", modifier = Modifier.fillMaxWidth(), fontWeight = FontWeight.Bold, color = OnSurface, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("harassment", "stalking", "theft").forEach { cat ->
                            val isSel = category == cat
                            SuggestionChip(
                                onClick = { category = cat },
                                label = { Text(cat.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = if (isSel) PrimaryColor.copy(alpha = 0.15f) else Color.Transparent,
                                    labelColor = if (isSel) PrimaryColor else OnSurfaceVariant
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (isSel) PrimaryColor else OutlineVariant)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Description text input
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Details & Description") },
                        placeholder = { Text("Provide details, location context, visual description, vehicle details...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        shape = RoundedCornerShape(12.dp),
                        maxLines = 6
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Real Voice Recorder interface card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Voice Dispatch Message", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = OnSurface)
                            Spacer(modifier = Modifier.height(8.dp))

                            if (recordedAudioPath == null) {
                                // Record button
                                IconButton(
                                    onClick = {
                                        if (!micPermissionGranted) {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            return@IconButton
                                        }
                                        if (isRecording) {
                                            // Stop
                                            try {
                                                mediaRecorder?.stop()
                                                mediaRecorder?.release()
                                            } catch (e: Exception) { e.printStackTrace() }
                                            mediaRecorder = null
                                            isRecording = false
                                            Toast.makeText(context, "Voice clip recorded.", Toast.LENGTH_SHORT).show()
                                        } else {
                                            // Start
                                            val audioFile = File(context.cacheDir, "incident_audio_${System.currentTimeMillis()}.mp4")
                                            try {
                                                val rec = MediaRecorder().apply {
                                                    setAudioSource(MediaRecorder.AudioSource.MIC)
                                                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                                                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                                                    setOutputFile(audioFile.absolutePath)
                                                    prepare()
                                                    start()
                                                }
                                                mediaRecorder = rec
                                                isRecording = true
                                                recordedAudioPath = audioFile.absolutePath
                                            } catch (e: Exception) {
                                                Toast.makeText(context, "Voice check permission: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(if (isRecording) DangerRed.copy(alpha = 0.15f) else PrimaryColor.copy(alpha = 0.1f))
                                        .border(2.dp, if (isRecording) DangerRed else PrimaryColor, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                        contentDescription = null,
                                        tint = if (isRecording) DangerRed else PrimaryColor,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (isRecording) "RECORDING NOW..." else "Tap to record voice message",
                                    fontSize = 11.sp,
                                    color = if (isRecording) DangerRed else OnSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                // Recorded playback card
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                if (isPlaying) {
                                                    try {
                                                        mediaPlayer?.stop()
                                                        mediaPlayer?.release()
                                                    } catch (e: Exception) { e.printStackTrace() }
                                                    mediaPlayer = null
                                                    isPlaying = false
                                                } else {
                                                    val player = MediaPlayer().apply {
                                                        setDataSource(recordedAudioPath)
                                                        prepare()
                                                        start()
                                                        setOnCompletionListener {
                                                            isPlaying = false
                                                            release()
                                                        }
                                                    }
                                                    mediaPlayer = player
                                                    isPlaying = true
                                                }
                                            },
                                            modifier = Modifier.size(40.dp).background(SafeGreen.copy(alpha = 0.1f), CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                tint = SafeGreen
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text("Recorded safety clip.mp4", fontSize = 12.sp, color = OnSurface, fontWeight = FontWeight.Bold)
                                    }

                                    IconButton(
                                        onClick = {
                                            try {
                                                mediaPlayer?.stop()
                                                mediaPlayer?.release()
                                            } catch (e: Exception) {}
                                            mediaPlayer = null
                                            isPlaying = false
                                            // Delete file
                                            recordedAudioPath?.let { File(it).delete() }
                                            recordedAudioPath = null
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DangerRed)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Anonymous Switch Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Anonymous Submission", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Your name, CNIC, and registered details will be hidden from reports.", fontSize = 11.sp, color = OnSurfaceVariant)
                        }
                        Switch(
                            checked = isAnonymous,
                            onCheckedChange = { isAnonymous = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = PrimaryColor)
                        )
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Submit button
                    Button(
                        onClick = {
                            if (description.isBlank()) {
                                Toast.makeText(context, "Please describe the incident.", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            isSubmitting = true

                            scope.launch(Dispatchers.IO) {
                                try {
                                    val catBody = category.toRequestBody("text/plain".toMediaTypeOrNull())
                                    val descBody = description.toRequestBody("text/plain".toMediaTypeOrNull())
                                    val lngBody = longitude.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                                    val latBody = latitude.toString().toRequestBody("text/plain".toMediaTypeOrNull())

                                    val parts = mutableListOf<MultipartBody.Part>()
                                    recordedAudioPath?.let { path ->
                                        val file = File(path)
                                        val reqFile = RequestBody.create("audio/*".toMediaTypeOrNull(), file)
                                        val part = MultipartBody.Part.createFormData("media", file.name, reqFile)
                                        parts.add(part)
                                    }

                                    val call = NetworkService.api?.reportIncident(catBody, descBody, lngBody, latBody, parts)?.execute()
                                    withContext(Dispatchers.Main) {
                                        isSubmitting = false
                                        if (call != null && call.isSuccessful) {
                                            Toast.makeText(context, "Incident reported successfully.", Toast.LENGTH_SHORT).show()
                                            showForm = false
                                            category = "harassment"
                                            description = ""
                                            recordedAudioPath = null
                                            loadAllIncidents()
                                        } else {
                                            Toast.makeText(context, "Report failed.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                } catch (e: Exception) {
                                    withContext(Dispatchers.Main) {
                                        isSubmitting = false
                                        Toast.makeText(context, "Failed to submit: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(bottom = 32.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isSubmitting && !isRecording
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Text("Submit Secure Incident Report", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }

        // Details Alert Dialog displaying incident status and the Active Verification Tracker
        if (showDetailsDialog && selectedIncident != null) {
            val incident = selectedIncident!!
            val stepIndex = when (incident.status) {
                "pending" -> 0
                "in-progress" -> 1
                "resolved" -> 3
                else -> 0 // dismissed or default
            }

            AlertDialog(
                onDismissRequest = { showDetailsDialog = false },
                title = { Text("Report #${incident.id.takeLast(6).uppercase()}", fontWeight = FontWeight.Black) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column {
                            Text("Category", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = OnSurfaceVariant)
                            Text(incident.category.uppercase(), fontWeight = FontWeight.Bold, color = PrimaryColor)
                        }

                        Column {
                            Text("Description", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = OnSurfaceVariant)
                            Text(incident.description, fontSize = 13.sp, lineHeight = 18.sp)
                        }

                        // --- ACTIVE VERIFICATION TRACKER PIPELINE ---
                        Column {
                            Text("Active Dispatcher Pipeline", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = OnSurfaceVariant)
                            Spacer(modifier = Modifier.height(12.dp))

                            val pipelineSteps = listOf("Submitted", "Under Review", "Units Dispatched", "Resolved")
                            pipelineSteps.forEachIndexed { index, stepName ->
                                val isComplete = index <= stepIndex
                                val color = if (isComplete) SafeGreen else OutlineVariant
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = stepName,
                                        fontWeight = if (index == stepIndex) FontWeight.Bold else FontWeight.Normal,
                                        color = if (index == stepIndex) OnSurface else OnSurfaceVariant,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }

                        incident.teamReply?.let {
                            if (it.isNotBlank()) {
                                Column {
                                    Text("Command Center Reply", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = OnSurfaceVariant)
                                    Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SafeGreen)
                                }
                            }
                        }

                        incident.action?.let {
                            if (it.isNotBlank()) {
                                Column {
                                    Text("Rescue Unit Dispatch Details", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = OnSurfaceVariant)
                                    Text(it, fontSize = 13.sp, color = OnSurface)
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showDetailsDialog = false }) {
                        Text("Close Details")
                    }
                }
            )
        }
    }
}
