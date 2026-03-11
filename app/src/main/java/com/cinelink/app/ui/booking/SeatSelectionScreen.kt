package com.cinelink.app.ui.booking

import com.cinelink.app.ui.theme.CinemaGold
import com.cinelink.app.ui.theme.DarkBackground
import com.cinelink.app.ui.theme.SurfaceLight
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.cinelink.app.data.model.Show
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Seat Status Enum for UI logic
 */
enum class SeatStatus { AVAILABLE, SELECTED, LOCKED, BOOKED }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeatSelectionScreen(
    showId: String,
    navController: NavController
) {
    // Standard Firestore instance redirected to port 8086
    val db = remember { FirebaseFirestore.getInstance() }
    val snackbarHostState = remember { SnackbarHostState() }

    // Data State
    var show by remember { mutableStateOf<Show?>(null) }
    var theatreName by remember { mutableStateOf("") }
    var seatLayout by remember { mutableStateOf<Map<String, Any>?>(null) }
    var seatStatusMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    // UI States
    val selectedSeats = remember { mutableStateListOf<String>() }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }



    LaunchedEffect(showId) {
        if (showId.isEmpty()) return@LaunchedEffect

        // 1. Listen for main Show metadata and current locked seats
        db.collection("shows").document(showId).addSnapshotListener { doc, err ->
            if (err != null) { error = err.message; return@addSnapshotListener }

            if (doc != null && doc.exists()) {
                show = doc.toObject(Show::class.java)
                val tId = doc.getString("theatreId") ?: ""
                if (tId.isNotEmpty()) {
                    db.collection("theatres").document(tId).get().addOnSuccessListener { tDoc ->
                        theatreName = tDoc.getString("name") ?: "Unknown Theatre"
                    }
                }
                seatLayout = doc.get("seatLayout") as? Map<String, Any>
            }
            loading = false
        }

        // 2. Listen for permanent 'sold' status in the subcollection
        db.collection("shows").document(showId).collection("seats")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    seatStatusMap = snapshot.documents.associate {
                        it.id to (it.getString("status") ?: "available")
                    }
                }
            }
    }

    Scaffold(
        containerColor = DarkBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(show?.movieTitle ?: "Select Seats", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(theatreName, color = CinemaGold, fontSize = 12.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = DarkBackground)
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (loading) {
                CircularProgressIndicator(color = CinemaGold, modifier = Modifier.align(Alignment.Center))
            } else if (error != null) {
                Text("Error: $error", color = Color.Red, modifier = Modifier.align(Alignment.Center))
            } else if (show != null) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(24.dp))
                    CinemaScreenShape()
                    Spacer(Modifier.height(40.dp))

                    val columns = (seatLayout?.get("columns") as? Long)?.toInt() ?: 8
                    val rows = (seatLayout?.get("rows") as? Long)?.toInt() ?: 10

                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(end = 16.dp, top = 4.dp)) {
                            for (r in 0 until rows) {
                                Text(text = ('A' + r).toString(), color = Color.Gray, fontSize = 12.sp, modifier = Modifier.height(34.dp).wrapContentHeight())
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            for (r in 0 until rows) {
                                val rowLabel = ('A' + r).toString()
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    for (c in 1..columns) {
                                        val seatId = "$rowLabel$c"

                                        // FIXED LOGIC: Removed .toMillis() to avoid internal access error
                                        val isSold = seatStatusMap[seatId] == "sold"
                                        val isLocked = show?.lockedSeats?.any { lock ->
                                            lock.seatId == seatId &&
                                                    (lock.lockedUntil?.toDate()?.time ?: 0L) > System.currentTimeMillis()
                                        } == true
                                        val isSelected = selectedSeats.contains(seatId)

                                        PremiumCinemaSeat(
                                            status = when {
                                                isSold -> SeatStatus.BOOKED
                                                isLocked -> SeatStatus.LOCKED
                                                isSelected -> SeatStatus.SELECTED
                                                else -> SeatStatus.AVAILABLE
                                            },
                                            onClick = {
                                                if (!isSold && !isLocked) {
                                                    if (isSelected) selectedSeats.remove(seatId)
                                                    else selectedSeats.add(seatId)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(48.dp))
                    LegendRow()
                    Spacer(Modifier.height(120.dp))
                }
            }

            if (selectedSeats.isNotEmpty() && show != null) {
                Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                    BookingSummaryBar(
                        count = selectedSeats.size,
                        totalPrice = selectedSeats.size * (show?.basePrice ?: 0.0),
                        onProceed = {
                            val seatsParam = selectedSeats.joinToString(",")
                            navController.navigate("payment/$showId/$seatsParam")
                        }
                    )
                }
            }
        }
    }
}

// ... (Rest of the file remains same as before)
@Composable
fun PremiumCinemaSeat(status: SeatStatus, onClick: () -> Unit) {
    // UPDATED: High contrast colors for visibility
    val fill = when (status) {
        SeatStatus.AVAILABLE -> Color.Transparent
        SeatStatus.SELECTED -> CinemaGold
        SeatStatus.LOCKED -> Color.White.copy(0.1f)
        SeatStatus.BOOKED -> Color.Gray.copy(0.5f) // Clearly visible gray
    }

    // UPDATED: Keep border for BOOKED seats to show they are occupied
    val borderCol = when(status) {
        SeatStatus.AVAILABLE -> Color.Gray.copy(alpha = 0.6f)
        SeatStatus.BOOKED -> Color.Gray.copy(alpha = 0.2f)
        else -> Color.Transparent
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(34.dp)
            .clickable(enabled = status == SeatStatus.AVAILABLE || status == SeatStatus.SELECTED) { onClick() }
    ) {
        Box(
            Modifier
                .width(28.dp)
                .height(20.dp)
                .background(fill, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                .border(1.5.dp, borderCol, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
        )
        Spacer(Modifier.height(2.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(12.dp)
                .background(fill, RoundedCornerShape(4.dp))
                .border(1.5.dp, borderCol, RoundedCornerShape(4.dp))
        )
    }
}

@Composable
fun LegendRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
        LegendItem(SeatStatus.AVAILABLE, "Available")
        LegendItem(SeatStatus.LOCKED, "Locked")
        LegendItem(SeatStatus.BOOKED, "Sold")
    }
}

@Composable
fun LegendItem(status: SeatStatus, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(16.dp).background(
            when(status) {
                SeatStatus.AVAILABLE -> Color.Transparent
                SeatStatus.SELECTED -> CinemaGold
                SeatStatus.LOCKED -> Color.Gray.copy(0.3f)
                else -> Color.DarkGray
            }, RoundedCornerShape(4.dp)
        ).border(if(status == SeatStatus.AVAILABLE) 1.dp else 0.dp, Color.Gray))
        Spacer(Modifier.width(8.dp))
        Text(text, color = Color.Gray, fontSize = 12.sp)
    }
}

@Composable
fun CinemaScreenShape() {
    Canvas(modifier = Modifier.fillMaxWidth(0.85f).height(40.dp)) {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width * 0.92f, size.height)
            lineTo(size.width * 0.08f, size.height)
            close()
        }
        drawPath(path = path, brush = Brush.verticalGradient(colors = listOf(CinemaGold.copy(0.5f), Color.Transparent), startY = 0f, endY = size.height * 1.2f))
        drawLine(color = CinemaGold, start = androidx.compose.ui.geometry.Offset(0f, 0f), end = androidx.compose.ui.geometry.Offset(size.width, 0f), strokeWidth = 6f)
    }
}

@Composable
fun BookingSummaryBar(count: Int, totalPrice: Double, onProceed: () -> Unit) {
    Surface(color = SurfaceLight, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("TOTAL PRICE", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("₹${totalPrice.toInt()}", color = CinemaGold, fontSize = 26.sp, fontWeight = FontWeight.Black)
                Text("$count seats selected", color = Color.White.copy(0.7f), fontSize = 12.sp)
            }
            Button(onClick = onProceed, colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = Color.Black), shape = RoundedCornerShape(12.dp)) {
                Text("Proceed", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}