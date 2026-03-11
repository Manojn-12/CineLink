package com.cinelink.app.ui.referral

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.cinelink.app.data.model.MlmTransaction
import com.cinelink.app.data.model.ReferralCode
import com.cinelink.app.ui.theme.CinemaGold
import com.cinelink.app.ui.theme.DarkBackground
import com.cinelink.app.ui.theme.SurfaceLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferralTreeScreen(
    navController: NavController,
    viewModel: ReferralTreeViewModel = hiltViewModel()
) {
    val myCodes by viewModel.myCodes.collectAsState()
    val earnings by viewModel.earnings.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val rank by viewModel.rank.collectAsState()
    val context = LocalContext.current

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text("NETWORK LEDGER", fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 2.sp)
                },
                actions = {
                    IconButton(onClick = { viewModel.loadData() }) {
                        Icon(Icons.Default.Refresh, "Refresh", tint = CinemaGold)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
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
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(20.dp)
            ) {
                // --- SECTION 1: Summary Card ---
                item {
                    NetworkSummaryCard(earnings, rank)
                    Spacer(Modifier.height(32.dp))
                    Text("MY SHARING CODES", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                }

                // --- SECTION 2: Sharing Codes (The Updated Logic) ---
                if (myCodes.isEmpty()) {
                    item { Text("No codes generated yet.", color = Color.Gray) }
                } else {
                    items(myCodes) { code ->
                        ShareCodeCard(
                            code = code,
                            onClick = {
                                // Navigate to the new Detail Screen
                                navController.navigate("code_detail/${code.code}")
                            },
                            onShare = {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, "Use my CineLink code ${code.code} to join!")
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share via"))
                            }
                        )
                    }
                }

                // --- SECTION 3: Level Earnings ---
                item {
                    Spacer(Modifier.height(32.dp))
                    Text("EARNINGS BY LEVEL", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                }

                items((1..10).toList()) { level ->
                    val levelEarnings = earnings.filter { it.level == level }.sumOf { it.amount }
                    LevelRow(
                        level = level,
                        amount = levelEarnings,
                        onClick = { navController.navigate("level_detail/$level") }
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------------------
// SUB-COMPONENTS
// ----------------------------------------------------------------

@Composable
fun ShareCodeCard(code: ReferralCode, onClick: () -> Unit, onShare: () -> Unit) {
    // LOGIC: Code is full if usage is 2 or more
    val isFull = code.usageCount >= 2

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceLight.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() }, // Entire card is clickable
        border = BorderStroke(1.dp, if (isFull) Color.Red.copy(0.3f) else CinemaGold.copy(0.3f))
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(code.code, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)

                // Dynamic Status Label
                if (isFull) {
                    Text("FULL (2/2 USED)", color = Color(0xFFFF5252), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                } else {
                    Text("ACTIVE (${code.usageCount}/2 USED)", color = Color(0xFF4CAF50), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Hide Share Button if Full
            if (!isFull) {
                IconButton(onClick = onShare, modifier = Modifier.background(CinemaGold, CircleShape)) {
                    Icon(Icons.Default.Share, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                }
            } else {
                // Visual Lock/Check indicator
                Icon(Icons.Default.CheckCircle, null, tint = Color.Gray, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
fun NetworkSummaryCard(earnings: List<MlmTransaction>, rank: String) {
    val total = earnings.sumOf { it.amount }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceLight),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(Modifier.padding(24.dp)) {
            Text("Total Network Revenue", color = Color.Gray, fontSize = 12.sp)
            Text("₹${String.format("%.2f", total)}", color = CinemaGold, fontSize = 36.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column { Text("Referrals", color = Color.Gray, fontSize = 10.sp); Text("${earnings.size}", color = Color.White, fontWeight = FontWeight.Bold) }
                Column { Text("Levels", color = Color.Gray, fontSize = 10.sp); Text("10", color = Color.White, fontWeight = FontWeight.Bold) }
                Column { Text("Rank", color = Color.Gray, fontSize = 10.sp); Text(rank, color = CinemaGold, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun LevelRow(level: Int, amount: Double, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.padding(vertical = 4.dp).fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.03f)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).background(CinemaGold.copy(0.1f), CircleShape), contentAlignment = Alignment.Center) {
                Text("L$level", color = CinemaGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Spacer(Modifier.width(16.dp))
            Text("Level $level Commissions", color = Color.White, modifier = Modifier.weight(1f))
            Text(
                text = "₹${String.format("%.2f", amount)}",
                color = if (amount > 0) Color(0xFF4CAF50) else Color.Gray,
                fontWeight = FontWeight.Bold
            )
            Icon(Icons.Default.ChevronRight, null, tint = Color.DarkGray)
        }
    }
}