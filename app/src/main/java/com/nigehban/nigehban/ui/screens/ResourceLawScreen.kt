package com.nigehban.nigehban.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResourceLawScreen() {
    var searchQuery by remember { mutableStateOf("") }
    val helplines = listOf(
        Helpline("Police Emergency", "15"),
        Helpline("Women Helpline", "1094"),
        Helpline("Ambulance", "1122"),
        Helpline("Cyber Crime", "1991")
    )

    Scaffold(
        topBar = { TopAppBar(title = { Text("Resource & Law Center") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                placeholder = { Text("Search laws or helplines...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = MaterialTheme.shapes.medium
            )

            Text("Emergency Helplines", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(helplines) { helpline ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        ListItem(
                            headlineContent = { Text(helpline.name, fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text(helpline.number) },
                            trailingContent = {
                                IconButton(onClick = { /* Call */ }) {
                                    Icon(Icons.Default.Call, contentDescription = "Call", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Text("Women's Legal Rights", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                val laws = listOf(
                    Law("Protection Against Harassment", "Brief summary of the Act and how to invoke it..."),
                    Law("Inheritance Rights", "Details about legal inheritance in different scenarios..."),
                    Law("Domestic Violence Act", "Summary of protections and legal recourse...")
                )

                items(laws) { law ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        elevation = CardDefaults.cardElevation(0.dp),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        ListItem(
                            headlineContent = { Text(law.title, fontWeight = FontWeight.Medium) },
                            supportingContent = { Text(law.summary, maxLines = 2) },
                            leadingContent = { Icon(Icons.Default.Gavel, contentDescription = null) }
                        )
                    }
                }
            }
        }
    }
}

data class Helpline(val name: String, val number: String)
data class Law(val title: String, val summary: String)
