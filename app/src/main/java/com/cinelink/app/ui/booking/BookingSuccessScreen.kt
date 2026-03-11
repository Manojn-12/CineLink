package com.cinelink.app.ui.booking

import android.content.Intent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.cinelink.app.data.model.Booking
import com.cinelink.app.ui.theme.CinemaGold
import com.cinelink.app.ui.theme.DarkBackground
import com.cinelink.app.ui.theme.SurfaceLight
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import io.github.alexzhirkevich.qrose.rememberQrCodePainter
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun BookingSuccessScreen(
    navController: NavController,
    bookingId: String
) {
    val context = LocalContext.current
    // Uses the redirected default instances
    val db = remember { FirebaseFirestore.getInstance() }
    val auth = remember { FirebaseAuth.getInstance() }

    var booking by remember { mutableStateOf<Booking?>(null) }
    var referralCode by remember { mutableStateOf("Generating...") }

    // REAL-TIME UPDATES: Watch the local emulator for changes
    LaunchedEffect(bookingId) {
        val uid = auth.currentUser?.uid ?: return@LaunchedEffect

        // Listen for status change from 'pending' to 'confirmed'
        db.collection("bookings").document(bookingId).addSnapshotListener { snapshot, _ ->
            if (snapshot != null && snapshot.exists()) {
                booking = snapshot.toObject(Booking::class.java)
            }
        }

        // Fetch the generated referral code for the user
        db.collection("referralCodes")
            .whereEqualTo("ownerUid", uid)
            .addSnapshotListener { snap, _ ->
                if (snap != null && !snap.isEmpty) {
                    referralCode = snap.documents[0].getString("code") ?: "CODE_ERROR"
                }
            }
    }

    val displayTimestamp = booking?.datetime ?: booking?.confirmedAt

    val formattedDate = remember(displayTimestamp) {
        displayTimestamp?.toDate()?.let {
            SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(it)
        } ?: "Syncing Date..."
    }

    val formattedTime = remember(displayTimestamp) {
        displayTimestamp?.toDate()?.let {
            SimpleDateFormat("hh:mm a", Locale.getDefault()).format(it)
        } ?: "Syncing Time..."
    }

    val seatList = remember(booking?.seats) {
        booking?.seats?.joinToString(", ") { it.seatId } ?: "..."
    }

    Box(modifier = Modifier.fillMaxSize().background(DarkBackground)) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(40.dp))

            Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF4CAF50), modifier = Modifier.size(68.dp))
            Text("Booking Confirmed!", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)

            Spacer(Modifier.height(32.dp))

            // THE TICKET VIEW
            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(SurfaceLight)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(Modifier.padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(booking?.movieTitle?.uppercase() ?: "LOADING...", color = CinemaGold, fontSize = 24.sp, fontWeight = FontWeight.Black)
                        Text(booking?.theatreName ?: "Theatre Location", color = Color.White.copy(0.8f), fontSize = 16.sp)

                        Spacer(Modifier.height(12.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(formattedDate, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("  •  ", color = CinemaGold)
                            Text(formattedTime, color = Color.White, fontWeight = FontWeight.Bold)
                        }

                        Text("Seats: $seatList", color = CinemaGold, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp))
                    }

                    // Ticket Scalloped Divider
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(Modifier.offset(x = (-15).dp).size(30.dp).background(DarkBackground, CircleShape))
                        Canvas(Modifier.weight(1f).height(1.dp)) {
                            drawLine(color = Color.Gray.copy(0.2f), start = Offset(0f, 0f), end = Offset(size.width, 0f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f)))
                        }
                        Box(Modifier.offset(x = 15.dp).size(30.dp).background(DarkBackground, CircleShape))
                    }

                    Column(Modifier.padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(color = Color.White, shape = RoundedCornerShape(16.dp), modifier = Modifier.size(160.dp)) {
                            Image(
                                painter = rememberQrCodePainter("ticket://$bookingId"),
                                contentDescription = "Booking QR",
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Text("Reference ID: $bookingId", color = Color.Gray, fontSize = 10.sp, modifier = Modifier.padding(top = 16.dp))
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            // REFERRAL SECTION
            Text("SHARE TO EARN COMMISSION", color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Box(modifier = Modifier.padding(top = 8.dp).fillMaxWidth().background(Color.White.copy(0.05f), RoundedCornerShape(20.dp)).border(1.dp, CinemaGold.copy(0.2f), RoundedCornerShape(20.dp))) {
                Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(referralCode, color = CinemaGold, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        Text("Invite friends & earn cashback", color = Color.Gray, fontSize = 11.sp)
                    }
                    FilledIconButton(
                        onClick = {
                            val msg = "I just booked tickets for ${booking?.movieTitle}! 🎬\nUse my code $referralCode for a discount!"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, msg)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share"))
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = CinemaGold)
                    ) { Icon(Icons.Default.Share, null, tint = Color.Black) }
                }
            }

            Spacer(Modifier.height(40.dp))

            Button(
                onClick = { navController.navigate("home") { popUpTo("home") { inclusive = true } } },
                modifier = Modifier.fillMaxWidth().height(58.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text("DONE", color = Color.Black, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}