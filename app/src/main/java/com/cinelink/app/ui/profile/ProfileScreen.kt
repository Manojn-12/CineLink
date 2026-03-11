package com.cinelink.app.ui.profile

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.cinelink.app.ui.auth.AuthViewModel
import com.cinelink.app.ui.theme.CinemaGold
import com.cinelink.app.ui.theme.DarkBackground
import com.cinelink.app.ui.theme.SurfaceLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    authViewModel: AuthViewModel,
    profileViewModel: ProfileViewModel = hiltViewModel(),
    role: String?,
    rootNavController: NavController,
    onSignOut: () -> Unit
) {
    val state by profileViewModel.state.collectAsState()
    val context = LocalContext.current

    // Dialog States
    var showHelpDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = SurfaceLight,
            title = { Text("Help & Support", color = Color.White) },
            text = { Text("Email: support@cinelink.com\nPhone: 1800-123-4567", color = Color.Gray) },
            confirmButton = { TextButton(onClick = { showHelpDialog = false }) { Text("OK", color = CinemaGold) } }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = SurfaceLight,
            title = { Text("About CineLink", color = Color.White) },
            text = { Text("CineLink v1.0.0\n© 2025 CineLink Inc.", color = Color.Gray) },
            confirmButton = { TextButton(onClick = { showAboutDialog = false }) { Text("Close", color = CinemaGold) } }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))

        // --- HEADER: AVATAR ---
        Box(contentAlignment = Alignment.BottomEnd) {
            Surface(
                shape = CircleShape,
                color = SurfaceLight,
                modifier = Modifier.size(110.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = CinemaGold,
                    modifier = Modifier.padding(8.dp).fillMaxSize()
                )
            }
            // Camera Button
            Surface(
                shape = CircleShape,
                color = CinemaGold,
                border = androidx.compose.foundation.BorderStroke(3.dp, DarkBackground),
                modifier = Modifier
                    .size(40.dp)
                    .clickable { rootNavController.navigate("edit_profile") }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Edit",
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // --- USER DETAILS (Centered) ---
        // 1. Name
        Text(
            text = if(state.name.isNotBlank()) state.name else "CineLink Member",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )

        // 2. User ID (NEW LOCATION - Clickable to Copy)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(top = 4.dp)
                .clickable {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = android.content.ClipData.newPlainText("User ID", state.username)
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(context, "ID Copied", Toast.LENGTH_SHORT).show()
                }
        ) {
            Text(
                text = "@${state.username}",
                style = MaterialTheme.typography.bodyLarge,
                color = CinemaGold,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Default.ContentCopy, null, tint = CinemaGold.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
        }

        // 3. Phone
        Text(
            text = state.phone,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(Modifier.height(24.dp))

        // --- STATS ROW ---
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            ProfileStatItem("Rank", state.rank)
            ProfileStatItem("Network", "${state.networkSize}")
            ProfileStatItem("Earned", "₹${String.format("%.0f", state.totalEarned)}")
        }

        Spacer(Modifier.height(32.dp))

        // --- SECTION 1: MY ACCOUNT ---
        Text("MY ACCOUNT", style = MaterialTheme.typography.labelSmall, color = CinemaGold, modifier = Modifier.fillMaxWidth().padding(start = 8.dp, bottom = 8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceLight),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column {
                ProfileMenuItem(Icons.Default.ConfirmationNumber, "Your Orders") {
                    rootNavController.navigate("order_history")
                }
                Divider(color = DarkBackground.copy(alpha = 0.5f))

                ProfileMenuItem(Icons.Default.Person, "Personal Data & Photo") {
                    rootNavController.navigate("edit_profile")
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // --- SECTION 2: APP SETTINGS ---
        Text("APP SETTINGS", style = MaterialTheme.typography.labelSmall, color = Color.Gray, modifier = Modifier.fillMaxWidth().padding(start = 8.dp, bottom = 8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceLight),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column {
                ProfileMenuItem(Icons.Default.Notifications, "Notifications") {
                    Toast.makeText(context, "Notifications enabled", Toast.LENGTH_SHORT).show()
                }
                Divider(color = DarkBackground.copy(alpha = 0.5f))
                ProfileMenuItem(Icons.Default.Help, "Help & Support") { showHelpDialog = true }
                Divider(color = DarkBackground.copy(alpha = 0.5f))
                ProfileMenuItem(Icons.Default.Info, "About CineLink") { showAboutDialog = true }
            }
        }

        Spacer(Modifier.height(24.dp))

        // --- LOGOUT BUTTON ---
        Button(
            onClick = {
                authViewModel.signOut()
                onSignOut()
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFCF6679)),
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.ExitToApp, null, tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text("Sign Out", color = Color.White, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(32.dp))
    }
}

// Helpers
@Composable
fun ProfileStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
    }
}

@Composable
fun ProfileMenuItem(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Color.Gray, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(16.dp))
        Text(title, color = Color.White, modifier = Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, null, tint = Color.DarkGray)
    }
}