package com.nigehban.nigehban.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nigehban.nigehban.network.LawItem
import com.nigehban.nigehban.network.EmergencyContactItem
import com.nigehban.nigehban.network.NetworkService
import com.nigehban.nigehban.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResourceLawScreen(onBack: () -> Unit) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(0) } // 0: Emergency, 1: Legal, 2: Survival

    var lawsList by remember { mutableStateOf<List<LawItem>>(emptyList()) }
    var emergencyList by remember { mutableStateOf<List<EmergencyContactItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Local static fallback laws
    val fallbackLaws = listOf(
        LawItem(
            category = "procedural",
            title = "Right to Zero FIR",
            legalDescription = "A Zero FIR can be filed in any police station, regardless of where the incident occurred. The police must accept your complaint and later transfer it to the appropriate jurisdiction. This ensures immediate legal action.",
            survivalInstructions = listOf("Shout to gather public support.", "Document proof if safe."),
            precautions = listOf("Avoid poorly lit pedestrian routes.")
        ),
        LawItem(
            category = "constitutional",
            title = "Right to Free Legal Aid",
            legalDescription = "Under Article 39A of the Constitution, women are entitled to free legal services from the state, regardless of their income or financial status. This includes representation by a lawyer.",
            survivalInstructions = listOf("Request free legal advocate."),
            precautions = emptyList()
        ),
        LawItem(
            category = "arrest",
            title = "Arrest Restrictions",
            legalDescription = "Except in exceptional circumstances, a woman cannot be arrested after sunset and before sunrise. Any such arrest must be made by a female officer and requires the prior permission of a Judicial Magistrate.",
            survivalInstructions = listOf("Demand presence of a female officer."),
            precautions = emptyList()
        )
    )

    // Load Emergency Directory contacts
    fun loadEmergencyContacts() {
        isLoading = true
        scope.launch(Dispatchers.IO) {
            try {
                val call = NetworkService.api?.getEmergencyContacts()?.execute()
                withContext(Dispatchers.Main) {
                    isLoading = false
                    if (call != null && call.isSuccessful) {
                        emergencyList = call.body()?.data ?: emptyList()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isLoading = false
                    // Offline fallback
                    emergencyList = listOf(
                        EmergencyContactItem("1", "Women Helpline", "1091", "Nationwide harassment response dispatcher"),
                        EmergencyContactItem("2", "National Police", "15", "Immediate security dispatch"),
                        EmergencyContactItem("3", "Cyber Crime Wing", "1991", "FIA reporting cell for online threats"),
                        EmergencyContactItem("4", "Edhi Ambulance", "115", "Emergency medical support dispatch")
                    )
                }
            }
        }
    }

    // Load Legal Rights laws
    fun fetchLaws() {
        isLoading = true
        scope.launch(Dispatchers.IO) {
            try {
                val call = NetworkService.api?.getLaws()?.execute()
                withContext(Dispatchers.Main) {
                    isLoading = false
                    if (call != null && call.isSuccessful && !call.body()?.data.isNullOrEmpty()) {
                        lawsList = call.body()?.data ?: emptyList()
                    } else {
                        lawsList = fallbackLaws
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isLoading = false
                    lawsList = fallbackLaws
                }
            }
        }
    }

    // Synchronize data on launch
    LaunchedEffect(selectedTab) {
        if (selectedTab == 0) {
            loadEmergencyContacts()
        } else {
            fetchLaws()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(Loc.getString(LocKey.RESOURCE_CENTER_TITLE), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = PrimaryColor)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = BackgroundColor)
            )
        },
        containerColor = BackgroundColor
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Three Card Tab selector
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = PrimaryColor,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Emergency Directory", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Legal Rights", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Survival Guide", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                )
            }

            // Search Bar Filter
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(Loc.getString(LocKey.SEARCH_PLACEHOLDER)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                shape = RoundedCornerShape(24.dp),
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = OnSurfaceVariant) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryColor,
                    unfocusedBorderColor = OutlineVariant
                )
            )

            // Content List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isLoading) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = PrimaryColor)
                        }
                    }
                } else {
                    when (selectedTab) {
                        0 -> {
                            // EMERGENCY DIRECTORY TAB
                            val filteredEmergency = emergencyList.filter {
                                it.name.contains(searchQuery, ignoreCase = true) || it.phone.contains(searchQuery)
                            }
                            if (filteredEmergency.isEmpty()) {
                                item {
                                    Text("No matching helplines found.", color = OnSurfaceVariant, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(32.dp))
                                }
                            } else {
                                items(filteredEmergency) { item ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        ListItem(
                                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                            headlineContent = { Text(item.name, fontWeight = FontWeight.Bold) },
                                            supportingContent = { Text(item.description, color = OnSurfaceVariant, fontSize = 12.sp) },
                                            leadingContent = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(CircleShape)
                                                        .background(PrimaryColor.copy(alpha = 0.1f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.PhoneInTalk, contentDescription = null, tint = PrimaryColor, modifier = Modifier.size(18.dp))
                                                }
                                            },
                                            trailingContent = {
                                                Button(
                                                    onClick = {
                                                        val intent = Intent(Intent.ACTION_DIAL).apply {
                                                            data = Uri.parse("tel:${item.phone}")
                                                        }
                                                        context.startActivity(intent)
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = SafeGreen)
                                                ) {
                                                    Icon(Icons.Default.Call, contentDescription = "Call", modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(item.phone, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        1 -> {
                            // LEGAL RIGHTS TAB
                            val filteredLaws = lawsList.filter {
                                it.title.contains(searchQuery, ignoreCase = true) || it.legalDescription.contains(searchQuery, ignoreCase = true)
                            }
                            if (filteredLaws.isEmpty()) {
                                item {
                                    Text("No matching laws found.", color = OnSurfaceVariant, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(32.dp))
                                }
                            } else {
                                items(filteredLaws) { law ->
                                    ExpandableLawCard(law = law)
                                }
                            }
                        }
                        2 -> {
                            // SURVIVAL GUIDE TAB
                            // Local safety guides
                            val safetyGuides = listOf(
                                Pair("Stalker Threat Prevention", listOf(
                                    "Change your daily commute route patterns to remain unpredictable.",
                                    "Keep emergency dispatch dialers shortcut active on your lock screen.",
                                    "Identify public safe-havens like banks or police centers nearby.",
                                    "Trigger live-watch safety telemetry with coordinates share on Chat."
                                )),
                                Pair("Physical Self-Defense Keys", listOf(
                                    "Target soft sensitive points (eyes, throat, groin) if physically grabbed.",
                                    "Use force multiplier objects like keys, heavy bags, or alarms.",
                                    "Raise voice immediately to capture nearby citizen surveillance support.",
                                    "Do not turn your back; maintain balance stance to counter forces."
                                )),
                                Pair("Home & Transit Intruder Safety", listOf(
                                    "Lock transit carriage doors immediately when entering cabs.",
                                    "Share dynamic GPS trip tracking with family hubs on start.",
                                    "In case of home intrusion, barricade in safe room and trigger silent SOS."
                                ))
                            )

                            // Load from laws as well
                            val combinedInstructions = safetyGuides.toMutableList()
                            lawsList.forEach { law ->
                                if (law.survivalInstructions.isNotEmpty()) {
                                    combinedInstructions.add(Pair("Rights Survival: ${law.title}", law.survivalInstructions))
                                }
                            }

                            val filteredGuides = combinedInstructions.filter {
                                it.first.contains(searchQuery, ignoreCase = true) || it.second.any { step -> step.contains(searchQuery, ignoreCase = true) }
                            }

                            if (filteredGuides.isEmpty()) {
                                item {
                                    Text("No matching survival tips found.", color = OnSurfaceVariant, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(32.dp))
                                }
                            } else {
                                items(filteredGuides) { guide ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.HelpCenter, contentDescription = null, tint = SecondaryColor, modifier = Modifier.size(20.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(guide.first, fontWeight = FontWeight.Bold, color = OnSurface, fontSize = 14.sp)
                                            }
                                            Spacer(modifier = Modifier.height(12.dp))
                                            guide.second.forEachIndexed { index, step ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .padding(top = 4.dp)
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(SecondaryColor)
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Text(step, color = OnSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(32.dp)) }
            }
        }
    }
}

@Composable
private fun ExpandableLawCard(law: LawItem) {
    var expanded by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "rotateIcon")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(law.category.uppercase(), fontWeight = FontWeight.Black, color = PrimaryColor, fontSize = 10.sp, letterSpacing = 1.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(law.title, fontWeight = FontWeight.Bold, color = OnSurface, fontSize = 15.sp)
                }

                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = "Expand",
                        tint = OnSurfaceVariant,
                        modifier = Modifier.rotate(rotation)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Text(law.legalDescription, color = OnSurfaceVariant, fontSize = 13.sp, lineHeight = 20.sp)

                    if (law.precautions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Recommended Precautions", fontWeight = FontWeight.Bold, color = OnSurface, fontSize = 12.sp)
                        law.precautions.forEach { step ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(PrimaryColor))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(step, color = OnSurfaceVariant, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

data class HelplineItem(
    val name: String,
    val number: String,
    val color: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
