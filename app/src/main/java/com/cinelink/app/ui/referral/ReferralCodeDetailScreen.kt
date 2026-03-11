package com.cinelink.app.ui.referral

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.cinelink.app.ui.theme.CinemaGold
import com.cinelink.app.ui.theme.DarkBackground
import com.cinelink.app.ui.theme.SurfaceLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferralCodeDetailScreen(
    code: String,
    navController: NavController,
    viewModel: ReferralTreeViewModel = hiltViewModel()
) {
    // Trigger load
    LaunchedEffect(code) {
        viewModel.loadCodeDetails(code)
    }

    val bookings by viewModel.selectedCodeEarnings.collectAsState()
    val loading by viewModel.loading.collectAsState()

    // Calculate total earned from this code
    val totalEarned = bookings.sumOf { it.amount }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                title = { Text("CODE: $code", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground,
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CinemaGold)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // --- SECTION 1: Earnings Summary for this Code ---
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SurfaceLight),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(Modifier.padding(20.dp)) {
                            Text("Direct Revenue (Level 1)", color = Color.Gray, fontSize = 12.sp)
                            Text(
                                text = "₹${String.format("%.2f", totalEarned)}",
                                color = CinemaGold,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "${bookings.size} / 2 Uses",
                                color = if (bookings.size >= 2) Color(0xFFFF5252) else Color(0xFF4CAF50),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text("USAGE HISTORY", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                }

                // --- SECTION 2: Transaction List ---
                if (bookings.isEmpty()) {
                    item {
                        Text(
                            "This code has not been used yet.",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    items(bookings) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceLight.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            ListItem(
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                leadingContent = {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(CinemaGold.copy(0.1f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Person, null, tint = CinemaGold)
                                    }
                                },
                                headlineContent = {
                                    Text("User: ${item.fromUser}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                },
                                supportingContent = {
                                    Text("Commission: +₹${String.format("%.2f", item.amount)}", color = Color(0xFF4CAF50), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                },
                                trailingContent = {
                                    Text("LEVEL 1", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}