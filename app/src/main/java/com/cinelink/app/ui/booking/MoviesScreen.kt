package com.cinelink.app.ui.booking

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.cinelink.app.data.model.Movie
import com.cinelink.app.data.model.Show
import com.cinelink.app.data.model.Theatre
import com.cinelink.app.ui.theme.CinemaGold
import com.cinelink.app.ui.theme.DarkBackground
import com.cinelink.app.ui.theme.SurfaceLight
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.toObject
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoviesScreen(navController: NavController) {
    val db = FirebaseFirestore.getInstance()
    val scope = rememberCoroutineScope()

    // State
    var allMovies by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var displayedMovies by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    // UI State
    var location by remember { mutableStateOf("Bengaluru") } // Default
    var showLocationSheet by remember { mutableStateOf(false) }

    // Bottom Sheet State
    val sheetState = rememberModalBottomSheetState()
    var showLanguageSheet by remember { mutableStateOf(false) }
    var selectedMovieForSheet by remember { mutableStateOf<Movie?>(null) }

    // --- DATA FETCHING & FILTERING ---
    LaunchedEffect(location) {
        loading = true
        try {
            // 1. Fetch All Active Movies (Base List)
            if (allMovies.isEmpty()) {
                val movieSnap = db.collection("movies").whereEqualTo("isActive", true).get().await()
                allMovies = movieSnap.documents.mapNotNull { it.toObject<Movie>() }
            }

            // 2. Fetch Theatres in Selected City
            val theatreSnap = db.collection("theatres")
                .whereEqualTo("city", location)
                .whereEqualTo("isActive", true)
                .whereEqualTo("approved", true)
                .get()
                .await()
            val cityTheatreIds = theatreSnap.documents.map { it.id }.toSet()

            // 3. Fetch Active Shows
            // Optimization: In a real app, query by theatreId using 'whereIn' batches.
            // For this size, fetching all active shows is fast enough.
            val showSnap = db.collection("shows").whereEqualTo("isActive", true).get().await()
            val activeShows = showSnap.documents.mapNotNull { it.toObject<Show>() }

            // 4. Find Movies Playing in City
            // Logic: A movie is displayed ONLY if it has a show in one of the city's theatres
            val validMovieIds = activeShows
                .filter { show -> cityTheatreIds.contains(show.theatreId) }
                .map { it.movieId }
                .toSet()

            // 5. Filter the Movie List
            displayedMovies = allMovies.filter { movie -> validMovieIds.contains(movie.movieId) }

        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            loading = false
        }
    }

    // --- BOTTOM SHEET ---
    if (showLanguageSheet && selectedMovieForSheet != null) {
        ModalBottomSheet(
            onDismissRequest = { showLanguageSheet = false },
            sheetState = sheetState,
            containerColor = SurfaceLight,
            contentColor = Color.White
        ) {
            LanguageSelectionContent(
                movie = selectedMovieForSheet!!,
                onLanguageSelected = { lang ->
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) {
                            showLanguageSheet = false
                            // Pass LOCATION to the next screen
                            navController.navigate("shows/${selectedMovieForSheet!!.movieId}/$lang/$location")
                        }
                    }
                }
            )
        }
    }

    // --- LOCATION DIALOG ---
    if (showLocationSheet) {
        AlertDialog(
            onDismissRequest = { showLocationSheet = false },
            title = { Text("Select City") },
            text = {
                Column {
                    listOf("Bengaluru", "Mumbai", "Delhi", "Chennai", "Hyderabad").forEach { loc ->
                        TextButton(
                            onClick = { location = loc; showLocationSheet = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(loc, color = if (location == loc) CinemaGold else Color.Gray)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLocationSheet = false }) { Text("Cancel") } }
        )
    }

    Scaffold(
        topBar = {
            Surface(shadowElevation = 8.dp, color = DarkBackground) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Location", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showLocationSheet = true }
                        ) {
                            Icon(Icons.Default.LocationOn, null, tint = CinemaGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(location, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            Icon(Icons.Default.KeyboardArrowDown, null, tint = Color.Gray)
                        }
                    }
                    Text("MOVIES", style = MaterialTheme.typography.titleLarge, color = CinemaGold, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                }
            }
        },
        containerColor = DarkBackground
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (loading) {
                CircularProgressIndicator(color = CinemaGold, modifier = Modifier.align(Alignment.Center))
            } else if (displayedMovies.isEmpty()) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.BrokenImage, null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("No movies showing in $location", color = Color.Gray)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(displayedMovies) { movie ->
                        MovieGridItem(movie) {
                            if (movie.languages.size > 1) {
                                selectedMovieForSheet = movie
                                showLanguageSheet = true
                            } else {
                                val lang = movie.languages.firstOrNull() ?: "Hindi"
                                // Pass LOCATION to the next screen
                                navController.navigate("shows/${movie.movieId}/$lang/$location")
                            }
                        }
                    }
                }
            }
        }
    }
}

// ... (Keep LanguageSelectionContent and MovieGridItem same as before) ...
// (I will omit re-pasting them to save space, assuming you kept them in the file)
// Just ensure you have the helper composables at the bottom of the file.
@Composable
fun LanguageSelectionContent(movie: Movie, onLanguageSelected: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 48.dp)
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.width(40.dp).height(4.dp).background(Color.Gray.copy(alpha = 0.5f), RoundedCornerShape(2.dp)))
        }
        Spacer(Modifier.height(24.dp))
        Text(text = movie.title, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Text(text = "Select Language", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
        Spacer(Modifier.height(24.dp))
        movie.languages.forEach { lang ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, CinemaGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .clickable { onLanguageSelected(lang) }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Language, null, tint = CinemaGold)
                    Spacer(Modifier.width(16.dp))
                    Text(text = lang, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun MovieGridItem(movie: Movie, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceLight),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Column {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(movie.posterUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = movie.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(230.dp).background(Color.DarkGray),
                error = rememberVectorPainter(Icons.Default.BrokenImage)
            )
            Column(Modifier.padding(12.dp)) {
                Text(text = movie.title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val langText = if (movie.languages.size > 1) "${movie.languages.size} Languages" else movie.languages.firstOrNull() ?: "Unknown"
                Text(text = "$langText • ${movie.certification}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onClick, modifier = Modifier.fillMaxWidth().height(36.dp), contentPadding = PaddingValues(0.dp), colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = Color.Black), shape = RoundedCornerShape(8.dp)) {
                    Text("BOOK", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}