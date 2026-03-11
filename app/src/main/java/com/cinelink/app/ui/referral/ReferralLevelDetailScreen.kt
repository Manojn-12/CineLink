package com.cinelink.app.ui.referral

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
fun ReferralLevelDetailScreen(
    level: Int,
    navController: NavController,
    viewModel: ReferralTreeViewModel = hiltViewModel()
) {
    // 1. Observe the same earnings list that is now working on the main screen
    val allEarnings by viewModel.earnings.collectAsState()

    // 2. Filter specifically for the selected level (e.g., Level 1)
    val levelTransactions = remember(allEarnings, level) {
        allEarnings.filter { it.level == level }
    }

    // 3. Calculate total just for this level
    val levelTotal = levelTransactions.sumOf { it.amount }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                title = { Text("LEVEL $level REWARDS", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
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
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            item {
                // Visual Chart for this level's performance
                LevelRevenueChart(levelTotal, level)
                Spacer(Modifier.height(24.dp))
                Text("TRANSACTION HISTORY", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
            }

            if (levelTransactions.isEmpty()) {
                item {
                    Text(
                        "No transactions found for Level $level.",
                        color = Color.Gray,
                        modifier = Modifier.padding(top = 20.dp)
                    )
                }
            } else {
                // List of users contributing to this level
                items(levelTransactions) { txn ->
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = {
                            // Display the User ID who made the booking
                            Text("User: ${txn.fromUser}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        },
                        supportingContent = {
                            // Show Booking ID reference
                            Text("Ref: ${txn.bookingId}", color = Color.Gray, fontSize = 12.sp)
                        },
                        trailingContent = {
                            // Show the exact commission amount (e.g. ₹2.50)
                            Text(
                                "+₹${String.format("%.2f", txn.amount)}",
                                color = Color(0xFF4CAF50),
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp
                            )
                        }
                    )
                    Divider(color = Color.White.copy(0.05f))
                }
            }
        }
    }
}

@Composable
fun LevelRevenueChart(amount: Double, level: Int) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceLight.copy(alpha = 0.3f)),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Level $level Total", color = Color.Gray, fontSize = 12.sp)
                Text("₹${String.format("%.2f", amount)}", color = CinemaGold, fontSize = 24.sp, fontWeight = FontWeight.Black)
            }

            // Simple visual bar indicating progress
            Canvas(modifier = Modifier.size(width = 100.dp, height = 40.dp)) {
                val barWidth = size.width
                val barHeight = size.height
                // Background track
                drawLine(
                    color = Color.Gray.copy(alpha = 0.2f),
                    start = Offset(0f, barHeight / 2),
                    end = Offset(barWidth, barHeight / 2),
                    strokeWidth = 8.dp.toPx()
                )
                // Foreground progress (gold)
                drawLine(
                    color = CinemaGold,
                    start = Offset(0f, barHeight / 2),
                    end = Offset(barWidth * 0.6f, barHeight / 2),
                    strokeWidth = 8.dp.toPx()
                )
            }
        }
    }
}