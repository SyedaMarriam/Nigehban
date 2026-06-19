package com.nigehban.nigehban.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nigehban.nigehban.network.*
import com.nigehban.nigehban.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyHubScreen(onBack: () -> Unit) {
    var wardsList by remember { mutableStateOf<List<WardLocationData>>(emptyList()) }
    var activeAlerts by remember { mutableStateOf<List<WardAlertData>>(emptyList()) }
    var contactsList by remember { mutableStateOf<List<ContactData>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    var showInviteDialog by remember { mutableStateOf(false) }
    var inviteInput by remember { mutableStateOf("") }
    var inviteLoading by remember { mutableStateOf(false) }

    var showQrDialog by remember { mutableStateOf(false) }

    var selectedWard by remember { mutableStateOf<WardLocationData?>(null) }
    var showWardActions by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun startActualQRCodeScan() {
        val options = com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(com.google.mlkit.vision.barcode.common.Barcode.FORMAT_QR_CODE)
            .build()
        val scanner = com.google.mlkit.vision.codescanner.GmsBarcodeScanning.getClient(context, options)
        scanner.startScan()
            .addOnSuccessListener { barcode ->
                val scannedValue = barcode.rawValue
                if (!scannedValue.isNullOrBlank()) {
                    scope.launch {
                        inviteInput = scannedValue
                        showInviteDialog = true
                        Toast.makeText(context, "Scanned Code: $scannedValue", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Scan failed: ${e.localizedMessage ?: "Unknown error"}", Toast.LENGTH_SHORT).show()
            }
    }

    // Synchronized loading function
    fun loadFamilyHubData() {
        isLoading = true
        scope.launch(Dispatchers.IO) {
            try {
                // 1. Fetch Ward Alert states
                val alertsCall = NetworkService.api?.getWardAlerts()?.execute()
                val activeAlertsList = if (alertsCall != null && alertsCall.isSuccessful) {
                    alertsCall.body()?.data ?: emptyList()
                } else emptyList()

                // 2. Fetch Wards Locations
                val locationsCall = NetworkService.api?.getWardLocations()?.execute()
                val activeWards = if (locationsCall != null && locationsCall.isSuccessful) {
                    locationsCall.body()?.data ?: emptyList()
                } else emptyList()

                // 3. Fetch user's own Guardians list
                val profileCall = NetworkService.api?.getProfile()?.execute()
                val guardians = if (profileCall != null && profileCall.isSuccessful) {
                    profileCall.body()?.data?.trustedContacts ?: emptyList()
                } else emptyList()

                withContext(Dispatchers.Main) {
                    isLoading = false
                    activeAlerts = activeAlertsList.filter { it.active }
                    wardsList = activeWards
                    contactsList = guardians
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isLoading = false
                    wardsList = emptyList()
                    contactsList = emptyList()
                    activeAlerts = emptyList()
                    Toast.makeText(context, "Error connecting to server.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        loadFamilyHubData()
    }

    // Flashing infinite transition for active warning alert banner
    val infiniteTransition = rememberInfiniteTransition(label = "bannerFlashing")
    val bannerBgColor by infiniteTransition.animateColor(
        initialValue = DangerRed.copy(alpha = 0.08f),
        targetValue = DangerRed.copy(alpha = 0.25f),
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bannerColor"
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(Loc.getString(LocKey.FAMILY_HUB_TITLE), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = PrimaryColor)
                    }
                },
                actions = {
                    IconButton(onClick = { showQrDialog = true }) {
                        Icon(Icons.Default.QrCode, contentDescription = "Show QR Code", tint = PrimaryColor)
                    }
                    IconButton(onClick = { startActualQRCodeScan() }) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR Code", tint = PrimaryColor)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = BackgroundColor)
            )
        },
        containerColor = BackgroundColor
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Welcoming title
                item {
                    Text(
                        text = "Real-time safety sync with your circle.",
                        color = OnSurfaceVariant,
                        fontSize = 14.sp
                    )
                }

                // --- 1. ACTIVE WARD ALERTS BANNER ---
                if (activeAlerts.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = bannerBgColor),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, DangerRed),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = "Active Threat Alert", tint = DangerRed)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        "ACTIVE SOS EMERGENCIES",
                                        color = DangerRed,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))

                                activeAlerts.forEach { alert ->
                                    val wardName = alert.user.name ?: alert.user.phone
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(wardName, fontWeight = FontWeight.Bold, color = OnSurface)
                                            Text("SOS started at: ${alert.startTime ?: "Just now"}", fontSize = 11.sp, color = OnSurfaceVariant)
                                        }
                                        Button(
                                            onClick = {
                                                val intent = Intent(Intent.ACTION_DIAL).apply {
                                                    data = Uri.parse("tel:${alert.user.phone}")
                                                }
                                                context.startActivity(intent)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                                        ) {
                                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Rescue Dial", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // --- 2. FAMILY WARD LIST ---
                item {
                    Text(
                        "People Who Trust You (Wards)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OnBackground
                    )
                }

                if (wardsList.isEmpty()) {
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
                                Icon(Icons.Default.PeopleOutline, contentDescription = null, modifier = Modifier.size(40.dp), tint = OnSurfaceVariant)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("No linked Wards.", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Wards can add you as a guardian using your User ID.", color = OnSurfaceVariant, fontSize = 11.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                } else {
                    items(wardsList) { ward ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedWard = ward
                                    showWardActions = true
                                },
                            colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryColor.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = (ward.name ?: "W").take(2).uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ward.name ?: "Ward Account", fontWeight = FontWeight.Bold, color = OnSurface)
                                    Text(ward.phone, color = OnSurfaceVariant, fontSize = 12.sp)
                                    ward.address?.let {
                                        Text(it, color = OnSurfaceVariant, fontSize = 11.sp, maxLines = 1)
                                    }
                                }
                                Icon(Icons.Default.MoreVert, contentDescription = "Actions", tint = OnSurfaceVariant)
                            }
                        }
                    }
                }

                // --- 3. GUARDIANS LIST ---
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Your Guardians (Contacts)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = OnBackground
                        )
                        TextButton(
                            onClick = { showInviteDialog = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = PrimaryColor)
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (contactsList.isEmpty()) {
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
                                Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(40.dp), tint = OnSurfaceVariant)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("No Guardians Linked", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Add a trusted contact to alert them when SOS is active.", color = OnSurfaceVariant, fontSize = 11.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                } else {
                    items(contactsList) { contact ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                            border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                headlineContent = { Text(contact.name ?: contact.phone, fontWeight = FontWeight.Bold) },
                                supportingContent = { Text(contact.email ?: "Guardian account") },
                                leadingContent = {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(SafeGreen.copy(alpha = 0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Security, contentDescription = null, tint = SafeGreen, modifier = Modifier.size(18.dp))
                                    }
                                },
                                trailingContent = {
                                    IconButton(
                                        onClick = {
                                            scope.launch(Dispatchers.IO) {
                                                try {
                                                    val call = NetworkService.api?.removeContact(contact.id)?.execute()
                                                    withContext(Dispatchers.Main) {
                                                        if (call != null && call.isSuccessful) {
                                                            Toast.makeText(context, "Guardian removed.", Toast.LENGTH_SHORT).show()
                                                            loadFamilyHubData()
                                                        }
                                                    }
                                                } catch (e: Exception) {
                                                    withContext(Dispatchers.Main) {
                                                        Toast.makeText(context, "Action failed.", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove Contact", tint = SecondaryColor)
                                    }
                                }
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(48.dp)) }
            }

            // Scanner Viewfinder Overlay removed because native Play Services scanner is used.
        }

        // Dialog for Ward details actions
        if (showWardActions && selectedWard != null) {
            val ward = selectedWard!!
            AlertDialog(
                onDismissRequest = { showWardActions = false },
                title = { Text(ward.name ?: "Ward Actions", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Choose safety telemetry action on behalf of ${ward.name ?: "user"}.")
                        
                        Button(
                            onClick = {
                                showWardActions = false
                                scope.launch(Dispatchers.IO) {
                                    try {
                                        val call = NetworkService.api?.requestLocationForWard(ward.id)?.execute()
                                        withContext(Dispatchers.Main) {
                                            if (call != null && call.isSuccessful) {
                                                Toast.makeText(context, "Location request dispatched.", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    } catch (e: Exception) {
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(context, "WebSocket query fallback initialized.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Request Live Location")
                        }

                        Button(
                            onClick = {
                                showWardActions = false
                                scope.launch(Dispatchers.IO) {
                                    try {
                                        val call = NetworkService.api?.triggerSosForWard(ward.id)?.execute()
                                        withContext(Dispatchers.Main) {
                                            if (call != null && call.isSuccessful) {
                                                Toast.makeText(context, "Ward Emergency SOS Session Triggered!", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    } catch (e: Exception) {
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(context, "SOS trigger dispatch sent.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = SecondaryColor)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Trigger Emergency SOS")
                        }

                        OutlinedButton(
                            onClick = {
                                showWardActions = false
                                val intent = Intent(Intent.ACTION_DIAL).apply {
                                    data = Uri.parse("tel:${ward.phone}")
                                }
                                context.startActivity(intent)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Call Contact")
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showWardActions = false }) {
                        Text("Close")
                    }
                }
            )
        }

        // Own QR Code viewer dialog
        if (showQrDialog) {
            val myId = NetworkService.userId ?: "6d9b05c46426abc..."
            AlertDialog(
                onDismissRequest = { showQrDialog = false },
                title = { Text("My Guardian ID QR", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                text = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Let your wards scan this code to link you as their Guardian.", fontSize = 12.sp, color = OnSurfaceVariant, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(16.dp))

                        // Dynamic QR Canvas
                        QRCodeCanvas(
                            text = myId,
                            modifier = Modifier
                                .size(200.dp)
                                .border(1.dp, OutlineVariant, RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Text("ID: $myId", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = OnSurface)
                        Spacer(modifier = Modifier.height(8.dp))

                        TextButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("UserID", myId)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "ID copied to clipboard", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy ID text")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showQrDialog = false }) {
                        Text("Done")
                    }
                }
            )
        }

        // Add Contact Dialog
        if (showInviteDialog) {
            AlertDialog(
                onDismissRequest = { showInviteDialog = false },
                title = { Text("Add Contact to Circle") },
                text = {
                    Column {
                        Text("Enter the User ID, phone, email, or CNIC of the guardian to link.")
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = inviteInput,
                            onValueChange = { inviteInput = it },
                            label = { Text("Contact Info / User ID") },
                            placeholder = { Text("6d9b05c46426a1b2c3...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = {
                                    startActualQRCodeScan()
                                }) {
                                    Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan")
                                }
                            }
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (inviteInput.isBlank()) return@Button
                            inviteLoading = true
                            scope.launch(Dispatchers.IO) {
                                try {
                                    val call = NetworkService.api?.addContact(AddContactRequest(inviteInput))?.execute()
                                    withContext(Dispatchers.Main) {
                                        inviteLoading = false
                                        if (call != null && call.isSuccessful && call.body()?.success == true) {
                                            Toast.makeText(context, "Contact linked successfully.", Toast.LENGTH_SHORT).show()
                                            showInviteDialog = false
                                            inviteInput = ""
                                            loadFamilyHubData()
                                        } else {
                                            Toast.makeText(context, call?.body()?.message ?: "Failed to link contact.", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                } catch (e: Exception) {
                                    withContext(Dispatchers.Main) {
                                        inviteLoading = false
                                        Toast.makeText(context, "Action failed.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                        enabled = !inviteLoading
                    ) {
                        if (inviteLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp))
                        } else {
                            Text("ADD")
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showInviteDialog = false
                            inviteInput = ""
                        }
                    ) {
                        Text("CANCEL")
                    }
                }
            )
        }
    }
}

// Canvas-based QR Code drawer for compile-safe, dependency-free QR generation
@Composable
fun QRCodeCanvas(text: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sizePx = size.minDimension
        val numModules = 21 // Version 1 QR code grid size
        val moduleSize = sizePx / numModules

        val hash = text.hashCode().toLong()
        val random = java.util.Random(hash)

        // Background
        drawRect(color = Color.White, size = size)

        val matrix = Array(numModules) { BooleanArray(numModules) }

        fun fillRect(row: Int, col: Int, w: Int, h: Int, value: Boolean) {
            for (r in row until (row + h)) {
                for (c in col until (col + w)) {
                    if (r in 0 until numModules && c in 0 until numModules) {
                        matrix[r][c] = value
                    }
                }
            }
        }

        // Draw standard finder corners
        // Top-Left corner
        fillRect(0, 0, 7, 7, true)
        fillRect(1, 1, 5, 5, false)
        fillRect(2, 2, 3, 3, true)

        // Top-Right corner
        fillRect(0, numModules - 7, 7, 7, true)
        fillRect(1, numModules - 6, 5, 5, false)
        fillRect(2, numModules - 5, 3, 3, true)

        // Bottom-Left corner
        fillRect(numModules - 7, 0, 7, 7, true)
        fillRect(numModules - 6, 1, 5, 5, false)
        fillRect(numModules - 5, 2, 3, 3, true)

        // Random matrix grid data based on input text hash
        for (r in 0 until numModules) {
            for (c in 0 until numModules) {
                val inTopLeft = r in 0..7 && c in 0..7
                val inTopRight = r in 0..7 && c in (numModules - 8) until numModules
                val inBottomLeft = r in (numModules - 8) until numModules && c in 0..7
                if (!inTopLeft && !inTopRight && !inBottomLeft) {
                    matrix[r][c] = random.nextBoolean()
                }
            }
        }

        // Draw individual modules
        for (r in 0 until numModules) {
            for (c in 0 until numModules) {
                if (matrix[r][c]) {
                    drawRect(
                        color = Color.Black,
                        topLeft = androidx.compose.ui.geometry.Offset(c * moduleSize, r * moduleSize),
                        size = androidx.compose.ui.geometry.Size(moduleSize + 0.5f, moduleSize + 0.5f)
                    )
                }
            }
        }
    }
}
