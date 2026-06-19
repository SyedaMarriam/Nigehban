package com.nigehban.nigehban.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.media.MediaPlayer
import android.net.Uri
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nigehban.nigehban.network.NetworkService
import com.nigehban.nigehban.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

data class ChatMessage(
    val content: String,
    val isUser: Boolean,
    val isAi: Boolean = false,
    val isHuman: Boolean = false,
    val isVoice: Boolean = false,
    val voicePath: String? = null,
    val time: String = "10:43 AM"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen() {
    var textInput by remember { mutableStateOf("") }
    var isHumanMode by remember { mutableStateOf(false) }

    val messages = remember {
        mutableStateListOf(
            ChatMessage("Hello! I am your Negahban AI Agent. I'm monitoring your current location and status. How can I assist you today?", isUser = false, isAi = true, time = "10:42 AM")
        )
    }

    // Voice Recorder states
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var recordedAudioPath by remember { mutableStateOf<String?>(null) }

    var activeMediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var activePlayingPath by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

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
            Toast.makeText(context, "Microphone permission is required to record voice messages.", Toast.LENGTH_LONG).show()
        }
    }

    // GPS retriever helper
    fun shareLiveLocationOnStart() {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val hasGps = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val hasNetwork = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

        val listener = object : LocationListener {
            override fun onLocationChanged(loc: Location) {
                val lat = loc.latitude
                val lng = loc.longitude
                messages.add(
                    ChatMessage(
                        content = "Location Shared Automatically: http://maps.google.com/?q=$lat,$lng",
                        isUser = true
                    )
                )

                // Socket update emission
                scope.launch(Dispatchers.IO) {
                    try {
                        val payload = JSONObject().apply {
                            val arr = org.json.JSONArray().apply {
                                put(lng)
                                put(lat)
                            }
                            put("coordinates", arr)
                        }
                        NetworkService.socket?.emit("location_update", payload)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                locationManager.removeUpdates(this)
            }
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        try {
            if (hasGps) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f, listener)
            } else if (hasNetwork) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0L, 0f, listener)
            }
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    // Listen to real socket messages & share location
    DisposableEffect(Unit) {
        shareLiveLocationOnStart()

        val socket = NetworkService.socket
        val chatMessageListener = io.socket.emitter.Emitter.Listener { args ->
            val data = args.getOrNull(0) as? JSONObject ?: return@Listener
            val sender = data.optString("sender", "ai")
            val content = data.optString("content", "")
            if (content.isNotEmpty()) {
                scope.launch(Dispatchers.Main) {
                    messages.add(
                        ChatMessage(
                            content = content,
                            isUser = false,
                            isAi = (sender == "ai"),
                            isHuman = (sender == "operator" || sender == "human")
                        )
                    )
                }
            }
        }

        val statusUpdateListener = io.socket.emitter.Emitter.Listener { args ->
            val data = args.getOrNull(0) as? JSONObject ?: return@Listener
            val status = data.optString("status", "")
            val message = data.optString("message", "")
            if (status.isNotEmpty()) {
                scope.launch(Dispatchers.Main) {
                    if (status == "human") {
                        isHumanMode = true
                    }
                    if (message.isNotEmpty()) {
                        messages.add(
                            ChatMessage(
                                content = message,
                                isUser = false,
                                isHuman = (status == "human"),
                                isAi = (status == "ai")
                            )
                        )
                    }
                }
            }
        }

        socket?.on("chat_message_receive", chatMessageListener)
        socket?.on("chat_status_update", statusUpdateListener)

        onDispose {
            socket?.off("chat_message_receive", chatMessageListener)
            socket?.off("chat_status_update", statusUpdateListener)
        }
    }

    // Handle AI/Human toggle switch responses
    LaunchedEffect(isHumanMode) {
        if (isHumanMode) {
            // Trigger actual human handoff on the backend by sending a trigger keyword
            scope.launch(Dispatchers.IO) {
                try {
                    val payload = JSONObject().apply {
                        put("text", "Please connect me to a human operator/dispatcher immediately.")
                    }
                    NetworkService.socket?.emit("chat_message", payload)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    Scaffold(
        containerColor = BackgroundColor
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // AI vs Human Dispatcher Mode Toggle Selector (Tab Headerless design)
            Surface(
                color = SurfaceContainerLow,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                TabRow(
                    selectedTabIndex = if (isHumanMode) 1 else 0,
                    containerColor = Color.Transparent,
                    contentColor = PrimaryColor,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                ) {
                    Tab(
                        selected = !isHumanMode,
                        onClick = { isHumanMode = false },
                        text = { Text("Negahban AI Agent", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                        icon = { Icon(Icons.Default.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = isHumanMode,
                        onClick = { isHumanMode = true },
                        text = { Text("Human Dispatcher", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                        icon = { Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }

            // Chat Feed Area
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(SurfaceContainerLow, Color.White)
                        )
                    )
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(modifier = Modifier.height(12.dp)) }

                // Messages list
                items(messages) { message ->
                    val align = if (message.isUser) Alignment.End else Alignment.Start
                    val bubbleColor = when {
                        message.isUser -> PrimaryColor
                        message.isAi -> SafeGreen.copy(alpha = 0.12f)
                        message.isHuman -> SecondaryColor.copy(alpha = 0.12f)
                        else -> SurfaceContainerHighest
                    }
                    val contentColor = if (message.isUser) Color.White else OnSurface

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = align
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 280.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 16.dp,
                                        topEnd = 16.dp,
                                        bottomStart = if (message.isUser) 16.dp else 4.dp,
                                        bottomEnd = if (message.isUser) 4.dp else 16.dp
                                    )
                                )
                                .background(bubbleColor)
                                .padding(12.dp)
                        ) {
                            Column {
                                if (message.isAi) {
                                    Text("Negahban AI", fontWeight = FontWeight.Black, color = SafeGreen, fontSize = 10.sp, modifier = Modifier.padding(bottom = 2.dp))
                                } else if (message.isHuman) {
                                    Text("Command Center", fontWeight = FontWeight.Black, color = SecondaryColor, fontSize = 10.sp, modifier = Modifier.padding(bottom = 2.dp))
                                }

                                if (message.isVoice && message.voicePath != null) {
                                    // Voice bubble card renderer
                                    val isPlayingThis = activePlayingPath == message.voicePath
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable {
                                            if (isPlayingThis) {
                                                try {
                                                    activeMediaPlayer?.stop()
                                                    activeMediaPlayer?.release()
                                                } catch (e: Exception) {}
                                                activeMediaPlayer = null
                                                activePlayingPath = null
                                            } else {
                                                val player = MediaPlayer().apply {
                                                    setDataSource(message.voicePath)
                                                    prepare()
                                                    start()
                                                    setOnCompletionListener {
                                                        activePlayingPath = null
                                                        release()
                                                    }
                                                }
                                                activeMediaPlayer = player
                                                activePlayingPath = message.voicePath
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isPlayingThis) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = if (message.isUser) Color.White else PrimaryColor
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isPlayingThis) "Playing..." else "Voice Message",
                                            color = contentColor,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    Text(message.content, color = contentColor, fontSize = 14.sp, lineHeight = 20.sp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(message.time, fontSize = 9.sp, color = OnSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }

            // Input Row
            Surface(
                color = SurfaceColor,
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    // Recording Mic Button
                    IconButton(
                        onClick = {
                            if (!micPermissionGranted) {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                return@IconButton
                            }
                            if (isRecording) {
                                // Stop and send voice clip
                                try {
                                    mediaRecorder?.stop()
                                    mediaRecorder?.release()
                                } catch (e: Exception) { e.printStackTrace() }
                                mediaRecorder = null
                                isRecording = false

                                recordedAudioPath?.let { path ->
                                    messages.add(
                                        ChatMessage(
                                            content = "Voice Clip",
                                            isUser = true,
                                            isVoice = true,
                                            voicePath = path
                                        )
                                    )
                                    // socket emit voice mockup
                                    scope.launch(Dispatchers.IO) {
                                        NetworkService.socket?.emit("voice_message", JSONObject().apply { put("duration", 4) })
                                    }
                                    Toast.makeText(context, "Voice message sent.", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                // Start voice recording
                                val file = File(context.cacheDir, "chat_voice_${System.currentTimeMillis()}.mp4")
                                try {
                                    val rec = MediaRecorder().apply {
                                        setAudioSource(MediaRecorder.AudioSource.MIC)
                                        setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                                        setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                                        setOutputFile(file.absolutePath)
                                        prepare()
                                        start()
                                    }
                                    mediaRecorder = rec
                                    isRecording = true
                                    recordedAudioPath = file.absolutePath
                                    Toast.makeText(context, "Recording voice message...", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Voice mic permission error.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (isRecording) DangerRed.copy(alpha = 0.15f) else PrimaryColor.copy(alpha = 0.1f))
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = "Voice Record",
                            tint = if (isRecording) DangerRed else PrimaryColor
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text(if (isRecording) "Recording..." else Loc.getString(LocKey.WRITE_MESSAGE)) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        singleLine = true,
                        enabled = !isRecording,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryColor,
                            unfocusedBorderColor = OutlineVariant
                        )
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    FloatingActionButton(
                        onClick = {
                            if (textInput.isBlank()) return@FloatingActionButton
                            val userMsg = textInput
                            messages.add(ChatMessage(userMsg, isUser = true))
                            textInput = ""

                            // Send Socket message
                            scope.launch(Dispatchers.IO) {
                                try {
                                    val payload = JSONObject().apply {
                                        put("text", userMsg)
                                    }
                                    NetworkService.socket?.emit("chat_message", payload)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        },
                        containerColor = PrimaryColor,
                        contentColor = Color.White,
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Send", modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
