package com.cinelink.app.ui.booking



import android.app.Activity

import android.content.Context

import android.content.ContextWrapper

import android.widget.Toast

import androidx.compose.foundation.Canvas

import androidx.compose.foundation.layout.*

import androidx.compose.foundation.rememberScrollState

import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.foundation.verticalScroll

import androidx.compose.material.icons.Icons

import androidx.compose.material.icons.filled.AccountBalanceWallet

import androidx.compose.material.icons.filled.ArrowBack

import androidx.compose.material3.*

import androidx.compose.runtime.*

import androidx.compose.ui.Alignment

import androidx.compose.ui.Modifier

import androidx.compose.ui.geometry.Offset

import androidx.compose.ui.graphics.Color

import androidx.compose.ui.graphics.PathEffect

import androidx.compose.ui.platform.LocalContext

import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.unit.dp

import androidx.compose.ui.unit.sp

import androidx.hilt.navigation.compose.hiltViewModel

import androidx.navigation.NavController

import com.cinelink.app.payment.PaymentResultBus

import com.cinelink.app.payment.RazorpayManager

import com.cinelink.app.ui.theme.CinemaGold

import com.cinelink.app.ui.theme.DarkBackground

import com.cinelink.app.ui.theme.SurfaceLight

import com.google.firebase.auth.FirebaseAuth

import com.google.firebase.firestore.FirebaseFirestore

import kotlinx.coroutines.launch

import kotlinx.coroutines.tasks.await

import android.util.Log



// 🛡️ Helper to prevent "App Closing" by finding the real Activity

fun Context.findActivity(): Activity? = when (this) {

    is Activity -> this

    is ContextWrapper -> baseContext.findActivity()

    else -> null

}



@OptIn(ExperimentalMaterial3Api::class)

@Composable

fun PaymentScreen(

    navController: NavController,

    showId: String,

    seatsParam: String,

    viewModel: BookingViewModel = hiltViewModel()

) {

    val context = LocalContext.current

    val scope = rememberCoroutineScope()

    val auth = remember { FirebaseAuth.getInstance() }

    val db = remember { FirebaseFirestore.getInstance() }

    val selectedSeats = remember(seatsParam) { seatsParam.split(",").filter { it.isNotEmpty() } }



    var walletBalance by remember { mutableDoubleStateOf(0.0) }

    var useWallet by remember { mutableStateOf(false) }

    var referralInput by remember { mutableStateOf("") }

    var showBasePrice by remember { mutableDoubleStateOf(200.0) }

    var isProcessing by remember { mutableStateOf(false) }



// 📡 Load Wallet & Price

    LaunchedEffect(showId) {

        db.collection("shows").document(showId).get().await().let { doc ->

            showBasePrice = doc.getDouble("basePrice") ?: 200.0

        }

        auth.currentUser?.uid?.let { uid ->

            db.collection("wallets").document(uid).addSnapshotListener { snap, _ ->

                walletBalance = snap?.getDouble("balance") ?: 0.0

            }

        }

    }



// 📡 Navigation Trigger

    LaunchedEffect(Unit) {

        PaymentResultBus.results.collect { result ->

            if (result.isSuccess) {

                navController.navigate("booking_success/${result.bookingId}") {

                    popUpTo("movie_details") { inclusive = false }

                }

            } else {

                isProcessing = false

                Toast.makeText(context, result.error ?: "Payment Failed", Toast.LENGTH_SHORT).show()

            }

        }

    }



// --- Price Math ---

    val ticketTotal = showBasePrice * selectedSeats.size

    val fee = ticketTotal * 0.10

    val grandTotal = ticketTotal + fee

    val walletDeduction = if (useWallet) minOf(walletBalance, grandTotal) else 0.0

    val finalAmount = grandTotal - walletDeduction



    Scaffold(

        containerColor = DarkBackground,

        bottomBar = {

            Surface(color = SurfaceLight, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {

                Row(Modifier.fillMaxWidth().padding(24.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {

                    Column {

                        Text("TOTAL PAYABLE", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)

                        Text("₹${finalAmount.toInt()}", color = CinemaGold, fontSize = 26.sp, fontWeight = FontWeight.Black)

                    }

                    Button(

                        onClick = {

                            val activity = context.findActivity() ?: return@Button

                            isProcessing = true

                            scope.launch {

                                try {

                                    val result = viewModel.createOrderAndLock(showId, selectedSeats, if (viewModel.isReferralValid) referralInput else null, useWallet)



                                    val success = result["success"] as? Boolean ?: false

                                    val orderId = result["orderId"] as? String

                                    val bookingId = result["bookingId"] as? String

                                    val rawAmount = result["amountPaise"]



                                    if (success && orderId != null && bookingId != null && rawAmount != null) {

                                        val amountLong = (rawAmount as? Number)?.toLong() ?: 0L

                                        RazorpayManager.startPayment(activity, orderId, bookingId, amountLong)

                                    } else {

                                        isProcessing = false

                                        Toast.makeText(context, result["message"]?.toString() ?: "Error", Toast.LENGTH_SHORT).show()

                                    }

                                } catch (e: Exception) {

                                    isProcessing = false

                                    Toast.makeText(context, "Local Error: ${e.message}", Toast.LENGTH_SHORT).show()

                                }

                            }

                        },

                        enabled = !isProcessing

                    ) {

                        if (isProcessing) CircularProgressIndicator(Modifier.size(20.dp), Color.Black)

                        else Text("PAY NOW")

                    }

                }

            }

        }

    ) { padding ->

        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {

// Wallet Section

            Card(colors = CardDefaults.cardColors(containerColor = SurfaceLight)) {

                Column(Modifier.padding(16.dp)) {

                    Row(verticalAlignment = Alignment.CenterVertically) {

                        Icon(Icons.Default.AccountBalanceWallet, null, tint = CinemaGold)

                        Column(Modifier.weight(1f).padding(start = 12.dp)) {

                            Text("Wallet Balance", color = Color.White, fontWeight = FontWeight.Bold)

                            Text("Available: ₹${walletBalance.toInt()}", color = Color.Gray, fontSize = 12.sp)

                        }

                        Switch(checked = useWallet, onCheckedChange = { useWallet = it }, enabled = walletBalance > 0)

                    }



// Referral Section

                    OutlinedTextField(

                        value = referralInput,

                        onValueChange = { referralInput = it },

                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),

                        placeholder = { Text("Referral Code", color = Color.Gray) },

                        trailingIcon = {

                            TextButton(onClick = { viewModel.validateReferral(referralInput) }) {

                                Text("APPLY", color = CinemaGold)

                            }

                        },

                        supportingText = {

                            viewModel.referralStatusMessage?.let { Text(it, color = if (viewModel.isReferralValid) Color.Green else Color.Red) }

                        }

                    )

                }

            }



            Spacer(Modifier.height(24.dp))



// Bill Summary

            BillSummaryCard(ticketTotal, fee, walletDeduction, finalAmount)

        }

    }

}



@Composable

fun BillSummaryCard(ticket: Double, fee: Double, wallet: Double, total: Double) {

    Card(colors = CardDefaults.cardColors(containerColor = SurfaceLight)) {

        Column(Modifier.padding(16.dp)) {

            BillRow("Tickets", "₹${ticket.toInt()}")

            BillRow("Fees", "₹${fee.toInt()}")

            if (wallet > 0) BillRow("Wallet Used", "-₹${wallet.toInt()}", CinemaGold)

            Divider(Modifier.padding(vertical = 12.dp), color = Color.Gray.copy(0.2f))

            BillRow("Grand Total", "₹${total.toInt()}", Color.White)

        }

    }

}



@Composable

fun BillRow(label: String, value: String, color: Color = Color.Gray) {

    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {

        Text(label, color = color)

        Text(value, color = Color.White, fontWeight = FontWeight.Bold)

    }

}