package com.nigehban.nigehban

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.border
import com.nigehban.nigehban.network.NetworkService
import com.nigehban.nigehban.ui.screens.*
import com.nigehban.nigehban.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Network Stack and local storage session
        NetworkService.initialize(applicationContext)
        LanguageManager.initialize(applicationContext)

        setContent {
            NigehbanTheme {
                MainApp()
            }
        }
    }
}

@Composable
fun MainApp() {
    val navController = rememberNavController()
    var showOnboarding by remember { mutableStateOf(!NetworkService.isLoggedIn) }

    // Fake call simulator overlay states
    var showFakeCall by remember { mutableStateOf(false) }
    var fakeCallState by remember { mutableStateOf(0) } // 0: Incoming, 1: Active
    var callSeconds by remember { mutableStateOf(0) }

    // Increment call timer when call is active
    LaunchedEffect(fakeCallState, showFakeCall) {
        if (showFakeCall && fakeCallState == 1) {
            callSeconds = 0
            while (true) {
                kotlinx.coroutines.delay(1000)
                callSeconds++
            }
        }
    }

    val currentLang = LanguageManager.currentLanguage

    CompositionLocalProvider(LocalLayoutDirection provides currentLang.layoutDirection) {
        Box(modifier = Modifier.fillMaxSize()) {
        if (showOnboarding) {
            OnboardingScreen(onLoginSuccess = { showOnboarding = false })
        } else {
            val items = listOf(
                Screen.Home,
                Screen.Nearby,
                Screen.Chat,
                Screen.Location
            )

            Scaffold(
                bottomBar = {
                    NavigationBar(
                        containerColor = SurfaceContainerLowest,
                        tonalElevation = 8.dp,
                        modifier = Modifier.clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    ) {
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentDestination = navBackStackEntry?.destination
                        items.forEach { screen ->
                            val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                            NavigationBarItem(
                                icon = {
                                    Icon(
                                        imageVector = screen.icon,
                                        contentDescription = null,
                                        tint = if (selected) OnPrimary else PrimaryColor
                                    )
                                },
                                label = { Text(screen.title, fontWeight = FontWeight.Bold) },
                                selected = selected,
                                onClick = {
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = PrimaryColor
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = Screen.Home.route,
                    modifier = Modifier.padding(innerPadding)
                ) {
                    composable(Screen.Home.route) {
                        DashboardScreen(
                            onNavigate = { route -> navController.navigate(route) },
                            onStartFakeCall = {
                                fakeCallState = 0
                                showFakeCall = true
                            },
                            onLogout = {
                                NetworkService.clearAuth()
                                showOnboarding = true
                            }
                        )
                    }
                    composable(Screen.Nearby.route) { NearbyHelpScreen() }
                    composable(Screen.Chat.route) { ChatScreen() }
                    composable(Screen.Location.route) { LocationScreen() }

                    // Secondary Screens
                    composable("resource") { ResourceLawScreen(onBack = { navController.navigateUp() }) }
                    composable("family") { FamilyHubScreen(onBack = { navController.navigateUp() }) }
                    composable("incident") { IncidentHubScreen(onBack = { navController.navigateUp() }) }
                }
            }
        }

        // --- FULLSCREEN FAKE CALL SIMULATOR OVERLAY ---
        AnimatedVisibility(
            visible = showFakeCall,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0F172A)) // Very dark slate color
                    .padding(32.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Spacer(modifier = Modifier.height(48.dp))

                    Text(
                        text = "NEGAHBAN DISPATCH",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Command Center #4",
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (fakeCallState == 0) "INCOMING CALL..." else {
                            val mins = callSeconds / 60
                            val secs = callSeconds % 60
                            String.format("%02d:%02d", mins, secs)
                        },
                        color = if (fakeCallState == 0) DangerRed else SafeGreen,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(64.dp))

                    // Center Avatar icon
                    Box(
                        modifier = Modifier
                            .size(140.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(2.dp, Color.White.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SupportAgent,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(64.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(48.dp))

                    // Subtitles or Active Call text helper
                    if (fakeCallState == 1) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.VolumeUp,
                                        contentDescription = null,
                                        tint = SafeGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Dispatcher Amina (Live Help)",
                                        color = SafeGreen,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (callSeconds < 5) {
                                        "\"Hello, this is Nigehbaan Emergency Command Center. We noticed you initiated a safety protocol check. Are you safe?\""
                                    } else if (callSeconds < 12) {
                                        "\"If you are in danger, please remain on the line. We have mapped your GPS location and emergency dispatch Unit #18 is nearby.\""
                                    } else {
                                        "\"Please talk normally or click the Chat helper to input details. I'll maintain this active watch until you hang up.\""
                                    },
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Action buttons
                    if (fakeCallState == 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            // Decline Button
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                FloatingActionButton(
                                    onClick = { showFakeCall = false },
                                    containerColor = DangerRed,
                                    contentColor = Color.White,
                                    shape = CircleShape,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Icon(Icons.Default.CallEnd, contentDescription = "Decline", modifier = Modifier.size(28.dp))
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Decline", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                            }

                            // Accept Button
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                FloatingActionButton(
                                    onClick = { fakeCallState = 1 },
                                    containerColor = SafeGreen,
                                    contentColor = Color.White,
                                    shape = CircleShape,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = "Answer", modifier = Modifier.size(28.dp))
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Answer", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                            }
                        }
                    } else {
                        // End Active Call Button
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(bottom = 32.dp)
                        ) {
                            FloatingActionButton(
                                onClick = { showFakeCall = false },
                                containerColor = DangerRed,
                                contentColor = Color.White,
                                shape = CircleShape,
                                modifier = Modifier.size(72.dp)
                            ) {
                                Icon(Icons.Default.CallEnd, contentDescription = "End Call", modifier = Modifier.size(32.dp))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Hang Up", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
}

sealed class Screen(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Nearby : Screen("nearby", "Nearby", Icons.Default.People)
    object Chat : Screen("chat", "Chat", Icons.Default.Chat)
    object Location : Screen("location", "Location", Icons.Default.MyLocation)
}
