package com.cinelink.app.ui.booking

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.cinelink.app.data.model.Movie
import com.cinelink.app.data.model.Show
import com.cinelink.app.data.model.Theatre
import com.cinelink.app.ui.theme.CinemaGold
import com.cinelink.app.ui.theme.DarkBackground
import com.cinelink.app.ui.theme.SurfaceLight
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShowsListScreen(
    navController: NavController,
    movieId: String,
    selectedLanguage: String,
    selectedCity: String
) {
    val db = FirebaseFirestore.getInstance()

    // --- STATE ---
    var allShows by remember { mutableStateOf<List<Show>>(emptyList()) }
    var movie by remember { mutableStateOf<Movie?>(null) }
    var theatresMap by remember { mutableStateOf<Map<String, Theatre>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }

    // Date Selection State (Default to Today)
    val today = remember { Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.time }
    var selectedDate by remember { mutableStateOf(today) }

    // --- DATA FETCHING ---
    LaunchedEffect(movieId, selectedLanguage, selectedCity) {
        loading = true
        try {
            // 1. Fetch Movie
            val movieSnap = db.collection("movies").document(movieId).get().await()
            movie = movieSnap.toObject(Movie::class.java)

            // 2. Fetch Theatres in Selected City
            val theatreSnap = db.collection("theatres")
                .whereEqualTo("isActive", true)
                .whereEqualTo("approved", true)
                .whereEqualTo("city", selectedCity) // <--- FILTER BY CITY
                .get()
                .await()

            val fetchedTheatres = theatreSnap.documents.mapNotNull { it.toObject(Theatre::class.java) }
            val cityTheatreIds = fetchedTheatres.map { it.theatreId }.toSet()

            theatresMap = fetchedTheatres.associateBy { it.theatreId }

            // 3. Fetch Shows (Movie + Language)
            val showSnap = db.collection("shows")
                .whereEqualTo("isActive", true)
                .whereEqualTo("movieId", movieId)
                .whereEqualTo("language", selectedLanguage)
                .get()
                .await()

            // 4. Filter Shows by City Theatres (Client-side join)
            val rawShows = showSnap.documents.mapNotNull { it.toObject(Show::class.java)?.copy(showId = it.id) }
            allShows = rawShows.filter { show -> cityTheatreIds.contains(show.theatreId) }

        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            loading = false
        }
    }

    // --- GROUPING LOGIC ---
    // 1. Filter shows by Selected Date
    val filteredShows = remember(allShows, selectedDate) {
        allShows.filter { show ->
            val showDate = show.datetime?.toDate() ?: return@filter false
            isSameDay(showDate, selectedDate)
        }.sortedBy { it.datetime?.toDate() }
    }

    // 2. Group by Theatre
    val groupedShows = remember(filteredShows) {
        filteredShows.groupBy { it.theatreId }
    }

    Scaffold(
        topBar = {
            Column(Modifier.background(DarkBackground)) {
                TopAppBar(
                    title = {
                        Column {
                            Text(movie?.title ?: "Select Show", color = Color.White, fontWeight = FontWeight.Bold)
                            // Show Language AND City
                            Text("$selectedLanguage • $selectedCity", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBackground)
                )
                DateSelector(selectedDate = selectedDate, onDateSelected = { selectedDate = it })
                Divider(color = Color.Gray.copy(alpha = 0.2f))
            }
        },
        containerColor = DarkBackground
    ) { padding ->
        // ... (Keep the existing LazyColumn grouping logic) ...
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (loading) {
                CircularProgressIndicator(color = CinemaGold, modifier = Modifier.align(Alignment.Center))
            } else if (allShows.isEmpty()) { // Changed from groupedShows.isEmpty() check to allShows for safer state
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No shows in $selectedCity", color = Color.Gray)
                }
            } else {
                // Re-apply grouping logic here or keep it outside
                val filteredShows = allShows.filter { show ->
                    val showDate = show.datetime?.toDate() ?: return@filter false
                    isSameDay(showDate, selectedDate)
                }.sortedBy { it.datetime?.toDate() }

                val groupedShows = filteredShows.groupBy { it.theatreId }

                if (groupedShows.isEmpty()) {
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No shows available for this date.", color = Color.Gray)
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                        groupedShows.forEach { (theatreId, shows) ->
                            val theatre = theatresMap[theatreId]
                            if (theatre != null) {
                                item { TheatreShowCard(theatre, shows, navController) }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- COMPONENTS ---

@Composable
fun DateSelector(selectedDate: Date, onDateSelected: (Date) -> Unit) {
    // Generate next 7 days
    val dates = remember {
        val list = mutableListOf<Date>()
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        for (i in 0..6) {
            list.add(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        list
    }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(dates) { date ->
            val isSelected = isSameDay(date, selectedDate)
            val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
            val dateFormat = SimpleDateFormat("dd", Locale.getDefault())

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) CinemaGold else SurfaceLight)
                    .clickable { onDateSelected(date) }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = dayFormat.format(date).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) Color.Black else Color.Gray
                )
                Text(
                    text = dateFormat.format(date),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.Black else Color.White
                )
            }
        }
    }
}

@Composable
fun TheatreShowCard(theatre: Theatre, shows: List<Show>, navController: NavController) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceLight),
        shape = RoundedCornerShape(0.dp), // Full width look
        modifier = Modifier.fillMaxWidth().padding(bottom = 1.dp) // 1dp gap for separator effect
    ) {
        Column(Modifier.padding(16.dp)) {
            // Theatre Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = theatre.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Text(
                text = theatre.facilities.joinToString(" • "),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF00C853), // Green text for facilities
                modifier = Modifier.padding(start = 24.dp, top = 4.dp)
            )

            Spacer(Modifier.height(16.dp))

            // Shows Grid: MANUAL CHUNKING (Replaces FlowLayout to fix compilation error)
            // Break shows into rows of 3
            val rows = shows.chunked(3)

            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { show ->
                        // Wrap in Box to manage weight/sizing if needed, or simple item
                        Box(Modifier.weight(1f)) {
                            ShowTimeButton(show) {
                                navController.navigate("seats/${show.showId}")
                            }
                        }
                    }
                    // Fill empty spaces in the last row to keep alignment
                    for (i in 0 until (3 - rowItems.size)) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun ShowTimeButton(show: Show, onClick: () -> Unit) {
    val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
    val timeStr = show.datetime?.toDate()?.let { timeFormat.format(it) } ?: "N/A"

    // Determine availability color
    val isFillingFast = show.availableSeats < 20
    val borderColor = if (isFillingFast) Color(0xFFFF9800) else Color(0xFF00C853) // Orange or Green

    Surface(
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor.copy(alpha = 0.5f)),
        color = DarkBackground,
        modifier = Modifier
            .fillMaxWidth() // Fill the weight box
            .clickable { onClick() }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            Text(
                text = timeStr,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF00C853),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "₹${show.basePrice.toInt()}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
                fontSize = 10.sp
            )
        }
    }
}

// Simple helper to check same day
fun isSameDay(d1: Date, d2: Date): Boolean {
    val fmt = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
    return fmt.format(d1) == fmt.format(d2)
}