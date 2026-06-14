package com.nigehban.nigehban.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nigehban.nigehban.ui.theme.PrimaryColor
import com.nigehban.nigehban.ui.theme.SecondaryColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyHubScreen() {
    val guardians = listOf(
        Guardian("Mom", "Online - Home", true),
        Guardian("Dad", "Online - Office", true),
        Guardian("Brother", "Last seen 2h ago", false)
    )

    Scaffold(
        topBar = { TopAppBar(title = { Text("Family Hub") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { }, containerColor = PrimaryColor, contentColor = Color.White) {
                Icon(Icons.Default.Add, contentDescription = "Add Guardian")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Active Trip Card
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                colors = CardDefaults.cardColors(containerColor = PrimaryColor),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text("Live Tracking Active", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("3 Guardians are monitoring your trip", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Text("Designated Guardians", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(guardians) { guardian ->
                    GuardianItem(guardian)
                }
            }
        }
    }
}

@Composable
fun GuardianItem(guardian: Guardian) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        ListItem(
            headlineContent = { Text(guardian.name, fontWeight = FontWeight.Medium) },
            supportingContent = { Text(guardian.status) },
            leadingContent = {
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(SecondaryColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(guardian.name.first().toString(), fontWeight = FontWeight.Bold, color = PrimaryColor)
                }
            },
            trailingContent = {
                if (guardian.isTracking) {
                    Icon(Icons.Default.LocationOn, contentDescription = "Tracking", tint = PrimaryColor)
                }
            }
        )
    }
}

data class Guardian(val name: String, val status: String, val isTracking: Boolean)
