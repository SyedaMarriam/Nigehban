package com.nigehban.nigehban.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nigehban.nigehban.network.AlertData
import com.nigehban.nigehban.network.CommunityAlertRequest
import com.nigehban.nigehban.network.NetworkService
import com.nigehban.nigehban.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyHelpScreen() {
    var alertsList by remember { mutableStateOf<List<AlertData>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    // Dialog & overlay controllers
    var showBroadcastDialog by remember { mutableStateOf(false) }
    var broadcastMessage by remember { mutableStateOf("") }
    var broadcastLoading by remember { mutableStateOf(false) }
    var activeMyAlert by remember { mutableStateOf<AlertData?>(null) }

    // Active Responder Chat Panel
    var activeChatId by remember { mutableStateOf<String?>(null) }
    var showChatPanel by remember { mutableStateOf(false) }
    var chatMessageText by remember { mutableStateOf("") }
    val chatMessages = remember { mutableStateListOf<Pair<Boolean, String>>() } // Pair(isUser, text)

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Fetch active community alerts
    fun loadNearbyAlerts() {
        isLoading = true
        scope.launch(Dispatchers.IO) {
            try {
                // Query coordinates 73.0479, 33.6844
                val call = NetworkService.api?.getNearbyAlerts(73.0479, 33.6844, 5000)?.execute()
                withContext(Dispatchers.Main) {
                    isLoading = false
                    if (call != null && call.isSuccessful) {
                        alertsList = call.body()?.data ?: emptyList()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isLoading = false
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        loadNearbyAlerts()
    }

    // Animation for radar sweep
    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val sweepProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(Loc.getString(LocKey.NEARBY_HELP_TITLE), fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = BackgroundColor)
            )
        },
        containerColor = BackgroundColor
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Radar visual header card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLow),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            // Radar Canvas
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val centerOffset = center
                                val maxRadius = size.width.coerceAtLeast(size.height) / 1.5f

                                // Outer circles
                                drawCircle(
                                    color = PrimaryColor.copy(alpha = 0.05f),
                                    radius = maxRadius * 0.8f,
                                    center = centerOffset
                                )
                                drawCircle(
                                    color = PrimaryColor.copy(alpha = 0.1f),
                                    radius = maxRadius * 0.5f,
                                    center = centerOffset
                                )

                                // Scanning sweep circle
                                drawCircle(
                                    color = PrimaryColor.copy(alpha = (1f - sweepProgress) * 0.4f),
                                    radius = maxRadius * sweepProgress,
                                    center = centerOffset,
                                    style = Stroke(width = 4.dp.toPx())
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = Loc.getString(LocKey.NEARBY_HELP_TITLE),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryColor
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = Loc.getString(LocKey.NEARBY_SCAN_DESC),
                                    color = OnSurfaceVariant,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }

                // Urgent Broadcast Button
                item {
                    if (activeMyAlert == null) {
                        Button(
                            onClick = { showBroadcastDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SecondaryColor),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(Loc.getString(LocKey.BROADCAST_URGENT), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = SafeGreen.copy(alpha = 0.12f)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, SafeGreen),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Your active community alert is live:", fontWeight = FontWeight.Bold, color = SafeGreen)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("\"${activeMyAlert?.message}\"", style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        scope.launch(Dispatchers.IO) {
                                            try {
                                                val call = NetworkService.api?.closeCommunityAlert(activeMyAlert!!.id)?.execute()
                                                withContext(Dispatchers.Main) {
                                                    if (call != null && call.isSuccessful) {
                                                        activeMyAlert = null
                                                        Toast.makeText(context, "Alert resolved successfully.", Toast.LENGTH_SHORT).show()
                                                        loadNearbyAlerts()
                                                    }
                                                }
                                            } catch (e: Exception) {
                                                withContext(Dispatchers.Main) {
                                                    Toast.makeText(context, "Error closing: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SafeGreen),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Resolve / Close Alert")
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Active Requests Nearby", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { loadNearbyAlerts() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reload Requests", tint = PrimaryColor)
                        }
                    }
                }

                if (isLoading) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = PrimaryColor)
                        }
                    }
                } else if (alertsList.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.VolunteerActivism, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(40.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("No Active Requests", fontWeight = FontWeight.Bold, color = OnSurface)
                                Text("There are no active safety help requests in your area right now.", color = OnSurfaceVariant, fontSize = 12.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                } else {
                    items(alertsList) { alert ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = { Text("Peer Assistance", fontWeight = FontWeight.Bold) },
                                supportingContent = {
                                    Column {
                                        Text(alert.message, color = OnSurface, modifier = Modifier.padding(vertical = 4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = PrimaryColor)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Within 1.5 km", fontSize = 11.sp, color = OnSurfaceVariant)
                                        }
                                    }
                                },
                                leadingContent = {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(SecondaryColor.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Emergency, contentDescription = null, tint = SecondaryColor, modifier = Modifier.size(20.dp))
                                    }
                                },
                                trailingContent = {
                                    Button(
                                        onClick = {
                                            scope.launch(Dispatchers.IO) {
                                                try {
                                                    val call = NetworkService.api?.respondToAlert(alert.id)?.execute()
                                                    withContext(Dispatchers.Main) {
                                                        if (call != null && call.isSuccessful && call.body()?.success == true) {
                                                            val body = call.body()!!
                                                            activeChatId = body.chat?.id
                                                            chatMessages.clear()
                                                            chatMessages.add(Pair(false, "Seeker details linked. You are now in communication. Coordinate rescue here!"))
                                                            showChatPanel = true
                                                        } else {
                                                            Toast.makeText(context, "Cannot link to alert. Verify details.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                } catch (e: Exception) {
                                                    withContext(Dispatchers.Main) {
                                                        Toast.makeText(context, "Respond failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                                    ) {
                                        Text("Respond")
                                    }
                                }
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(48.dp)) }
            }

            // --- CHAT DIALOG FOR LINKED ALERTS ---
            if (showChatPanel) {
                AlertDialog(
                    onDismissRequest = { showChatPanel = false },
                    title = { Text("Peer Rescue Chat", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(modifier = Modifier.height(300.dp)) {
                            LazyColumn(
                                modifier = Modifier.weight(1f).background(SurfaceContainerLow, RoundedCornerShape(8.dp)).padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(chatMessages) { msg ->
                                    val align = if (msg.first) Alignment.CenterEnd else Alignment.CenterStart
                                    val col = if (msg.first) PrimaryColor else SurfaceContainerHigh
                                    val txtCol = if (msg.first) Color.White else OnSurface

                                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = align) {
                                        Text(
                                            text = msg.second,
                                            color = txtCol,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(col)
                                                .padding(8.dp),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = chatMessageText,
                                    onValueChange = { chatMessageText = it },
                                    placeholder = { Text("Type message...") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(
                                    onClick = {
                                        if (chatMessageText.isBlank() || activeChatId == null) return@IconButton
                                        val messageToSend = chatMessageText
                                        chatMessages.add(Pair(true, messageToSend))
                                        chatMessageText = ""

                                        scope.launch(Dispatchers.IO) {
                                            try {
                                                NetworkService.api?.sendChatMessage(
                                                    activeChatId!!,
                                                    com.nigehban.nigehban.network.SendMessageRequest(messageToSend)
                                                )?.execute()
                                            } catch (e: Exception) {
                                                // Ignore REST fail since WebSockets will back it up
                                            }
                                        }
                                    },
                                    colors = IconButtonDefaults.iconButtonColors(containerColor = PrimaryColor, contentColor = Color.White)
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = "Send Message")
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showChatPanel = false }) {
                            Text("CLOSE")
                        }
                    }
                )
            }
        }

        // Broadcast alert request Dialog
        if (showBroadcastDialog) {
            AlertDialog(
                onDismissRequest = { showBroadcastDialog = false },
                title = { Text("Broadcast Emergency") },
                text = {
                    Column {
                        Text("Describe your situation. All nearby users will receive a push notification.")
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = broadcastMessage,
                            onValueChange = { broadcastMessage = it },
                            label = { Text("Situation Description") },
                            placeholder = { Text("e.g. Lost in dark market. Need safe escort.") },
                            modifier = Modifier.fillMaxWidth().height(96.dp),
                            maxLines = 4
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (broadcastMessage.isBlank()) return@Button
                            broadcastLoading = true
                            scope.launch(Dispatchers.IO) {
                                try {
                                    val call = NetworkService.api?.createCommunityAlert(
                                        CommunityAlertRequest(73.0479, 33.6844, broadcastMessage)
                                    )?.execute()

                                    withContext(Dispatchers.Main) {
                                        broadcastLoading = false
                                        if (call != null && call.isSuccessful && call.body()?.success == true) {
                                            activeMyAlert = call.body()?.alert
                                            showBroadcastDialog = false
                                            broadcastMessage = ""
                                            Toast.makeText(context, "Alert broadcasted to nearby responders.", Toast.LENGTH_LONG).show()
                                            loadNearbyAlerts()
                                        } else {
                                            Toast.makeText(context, "Broadcast failed.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                } catch (e: Exception) {
                                    withContext(Dispatchers.Main) {
                                        broadcastLoading = false
                                        Toast.makeText(context, "Error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SecondaryColor),
                        enabled = !broadcastLoading
                    ) {
                        if (broadcastLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp))
                        } else {
                            Text("BROADCAST")
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showBroadcastDialog = false
                            broadcastMessage = ""
                        }
                    ) {
                        Text("CANCEL")
                    }
                }
            )
        }
    }
}
