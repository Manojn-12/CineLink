package com.cinelink.app.ui.referral

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinelink.app.ui.theme.CinemaGold
import com.cinelink.app.ui.theme.DarkBackground
import com.cinelink.app.ui.theme.SurfaceLight
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferralScreen(onFinished: () -> Unit) {
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val functions = remember { FirebaseFunctions.getInstance() }

    Box(modifier = Modifier.fillMaxSize().background(DarkBackground)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(80.dp),
                shape = CircleShape,
                color = CinemaGold.copy(alpha = 0.1f)
            ) {
                Icon(
                    Icons.Default.CardGiftcard,
                    contentDescription = null,
                    tint = CinemaGold,
                    modifier = Modifier.padding(20.dp)
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Join the Network",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Enter an invitation code to unlock network rewards and commissions.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(Modifier.height(40.dp))

            OutlinedTextField(
                value = code,
                onValueChange = { if (it.length <= 15) code = it.uppercase() },
                label = { Text("Invitation Code") },
                placeholder = { Text("E.G. MANOJ2025") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    focusedBorderColor = CinemaGold,
                    unfocusedBorderColor = SurfaceLight,
                    cursorColor = CinemaGold,
                    containerColor = SurfaceLight.copy(alpha = 0.3f)
                )
            )

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    scope.launch {
                        loading = true
                        try {
                            val result = functions.getHttpsCallable("redeemReferralCode")
                                .call(mapOf("code" to code.trim())).await()
                            message = "Successfully joined the network!"
                        } catch (e: Exception) {
                            message = e.localizedMessage
                        } finally { loading = false }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = Color.Black),
                enabled = code.isNotBlank() && !loading
            ) {
                if (loading) CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(24.dp))
                else Text("REDEEM & CONTINUE", fontWeight = FontWeight.ExtraBold)
            }

            TextButton(onClick = onFinished) {
                Text("Skip for now", color = Color.Gray)
            }

            message?.let {
                Text(
                    it,
                    color = CinemaGold,
                    modifier = Modifier.padding(top = 16.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}