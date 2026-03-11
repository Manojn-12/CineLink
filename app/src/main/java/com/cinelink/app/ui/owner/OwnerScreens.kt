package com.cinelink.app.ui.owner

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerDashboardScreen(
    navController: NavController,
    viewModel: OwnerViewModel = hiltViewModel()
) {
    val theatres by viewModel.theatres.collectAsState()
    val loading by viewModel.loading.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Owner Dashboard") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, "Add Theatre")
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())

            LazyColumn(contentPadding = PaddingValues(16.dp)) {
                item { Text("My Theatres", style = MaterialTheme.typography.titleMedium) }
                items(theatres) { t ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (t.approved) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFFFEBEE)
                        )
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(t.name, style = MaterialTheme.typography.titleMedium)
                            Text(t.address.city, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(4.dp))
                            if (t.approved) {
                                Text("Approved • Active", color = Color(0xFF4CAF50), style = MaterialTheme.typography.labelSmall)
                            } else {
                                Text("Pending Approval", color = Color.Red, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        if (showAddDialog) {
            AddTheatreDialog(
                onDismiss = { showAddDialog = false },
                onConfirm = { name, city ->
                    viewModel.addTheatre(name, city)
                    showAddDialog = false
                }
            )
        }
    }
}

@Composable
fun AddTheatreDialog(onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Theatre") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Theatre Name") })
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") })
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank() && city.isNotBlank()) onConfirm(name, city) }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}