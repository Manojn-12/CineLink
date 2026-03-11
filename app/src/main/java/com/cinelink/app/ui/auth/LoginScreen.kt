package com.cinelink.app.ui.auth

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cinelink.app.ui.components.CineLinkLogo // Uses your new Vector Logo
import com.cinelink.app.ui.theme.CinemaGold
import com.cinelink.app.ui.theme.DarkBackground
import com.google.firebase.FirebaseException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: AuthViewModel = hiltViewModel(),
    onOtpSent: (String) -> Unit
) {
    val ctx = LocalContext.current as Activity
    val state by viewModel.state.collectAsState()
    var phone by remember { mutableStateOf(state.phone) }

    // Full Screen Container with Dark Background
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- 1. THE LOGO ---
        // This now renders the "Golden Link" vector graphic
        CineLinkLogo(size = 160.dp)

        Spacer(Modifier.height(16.dp))
        Text(
            text = "Your Ticket to the Movies",
            fontSize = 16.sp,
            color = Color.Gray,
            letterSpacing = 1.sp
        )

        Spacer(Modifier.height(48.dp))

        // --- 2. PHONE INPUT ---
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone Number") },
            placeholder = { Text("+91 98765 43210") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            colors = TextFieldDefaults.outlinedTextFieldColors(
                // Border Colors
                focusedBorderColor = CinemaGold,
                unfocusedBorderColor = Color.Gray,
                // Label Colors
                focusedLabelColor = CinemaGold,
                unfocusedLabelColor = Color.Gray,
                // Text Colors (Fixed for M3)
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = CinemaGold,
                // Container
                containerColor = Color.Transparent
            ),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // --- 3. GOLD ACTION BUTTON ---
        Button(
            onClick = {
                if (!phone.startsWith("+") || phone.length < 10) {
                    viewModel.onError("Enter phone in E.164 format (e.g. +919800000003)")
                    return@Button
                }
                viewModel.updatePhone(phone)
                val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    override fun onVerificationCompleted(credential: PhoneAuthCredential) {}
                    override fun onVerificationFailed(e: FirebaseException) {
                        viewModel.onError(e.message ?: "Verification failed")
                    }
                    override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
                        viewModel.onVerificationIdReceived(verificationId)
                        onOtpSent(verificationId)
                    }
                }
                viewModel.startPhoneVerification(ctx, callbacks)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp), // Taller, easier to tap
            colors = ButtonDefaults.buttonColors(
                containerColor = CinemaGold,
                contentColor = Color.Black // Black text for high contrast on Gold
            ),
            shape = RoundedCornerShape(12.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
        ) {
            Text(
                "Get OTP",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }

        Spacer(Modifier.height(24.dp))

        // --- 4. FEEDBACK ---
        if (state.isLoading) {
            CircularProgressIndicator(color = CinemaGold)
        }

        state.error?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}