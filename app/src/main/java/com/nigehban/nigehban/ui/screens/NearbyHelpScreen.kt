package com.nigehban.nigehban.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nigehban.nigehban.ui.theme.DangerRed
import com.nigehban.nigehban.ui.theme.PrimaryColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyHelpScreen() {
    val nearbyAlerts = listOf(
        HelpRequest("Amna", "200m away", "Feeling unsafe near Metro"),
        HelpRequest("Sana", "500m away", "Need assistance with transport"),
        HelpRequest("Zainab", "1.2km away", "Medical emergency")
    )

    Scaffold(
        topBar = { TopAppBar(title = { Text("Nearby Help") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                colors = CardDefaults.cardColors(containerColor = DangerRed),
                onClick = { /* Broadcase Alert */ }
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("BROADCAST HELP REQUEST", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Alert all Negahban users within 2km", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                }
            }

            Text("Help Requests Near You", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(nearbyAlerts) { request ->
                    HelpRequestItem(request)
                }
            }
        }
    }
}

@Composable
fun HelpRequestItem(request: HelpRequest) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        ListItem(
            headlineContent = { Text(request.name, fontWeight = FontWeight.Bold) },
            supportingContent = { 
                Column {
                    Text(request.issue)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, size = 14.dp, tint = PrimaryColor)
                        Text(request.distance, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            leadingContent = {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(PrimaryColor.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Handshake, contentDescription = null, tint = PrimaryColor)
                }
            },
            trailingContent = {
                Button(onClick = { /* Respond */ }) {
                    Text("Help")
                }
            }
        )
    }
}

data class HelpRequest(val name: String, val distance: String, val issue: String)
// Add the @Composable annotation here
@Composable
private fun Icon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    size: androidx.compose.ui.unit.Dp,
    tint: Color
) {
    Icon(icon, contentDescription, modifier = Modifier.size(size), tint = tint)
}
