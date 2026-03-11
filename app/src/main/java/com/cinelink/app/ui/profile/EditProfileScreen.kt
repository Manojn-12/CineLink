package com.cinelink.app.ui.profile

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.cinelink.app.ui.theme.CinemaGold
import com.cinelink.app.ui.theme.DarkBackground
import com.cinelink.app.ui.theme.SurfaceLight
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(navController: NavController) {
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val uid = auth.currentUser?.uid ?: ""

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var originalUsername by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(auth.currentUser?.phoneNumber ?: "") }
    var loading by remember { mutableStateOf(false) }

    // Fetch existing data
    LaunchedEffect(Unit) {
        if (uid.isNotEmpty()) {
            db.collection("users").document(uid).get().addOnSuccessListener { doc ->
                if (doc.exists()) {
                    name = doc.getString("displayName") ?: ""
                    email = doc.getString("email") ?: ""
                    // If no username set, default to UID (but allow editing it)
                    val currentId = doc.getString("username") ?: uid
                    username = currentId
                    originalUsername = currentId
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Personal Data", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBackground)
            )
        },
        containerColor = DarkBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // --- PROFILE PHOTO ---
            Box(contentAlignment = Alignment.BottomEnd) {
                Surface(
                    modifier = Modifier.size(120.dp),
                    shape = CircleShape,
                    color = SurfaceLight
                ) {
                    Icon(
                        Icons.Default.Person, null,
                        tint = Color.Gray,
                        modifier = Modifier.padding(24.dp).fillMaxSize()
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = CinemaGold,
                    modifier = Modifier.size(40.dp).clickable {
                        Toast.makeText(context, "Photo upload coming soon", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.CameraAlt, null, tint = Color.Black, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            // --- SECTION 1: PUBLIC INFO ---
            Text("PUBLIC INFO", style = MaterialTheme.typography.labelSmall, color = CinemaGold, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))

            // DISPLAY NAME
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Display Name") },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    focusedBorderColor = CinemaGold,
                    unfocusedBorderColor = Color.Gray,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            Spacer(Modifier.height(16.dp))

            // USERNAME (EDITABLE)
            OutlinedTextField(
                value = username,
                onValueChange = { username = it.trim() },
                label = { Text("Username (Unique ID)") },
                placeholder = { Text("cinema_lover_99") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    focusedBorderColor = CinemaGold,
                    unfocusedBorderColor = Color.Gray,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
            Text(
                "This is your custom handle (e.g. @manu).",
                color = Color.Gray,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(start = 8.dp, top = 4.dp).align(Alignment.Start)
            )

            Spacer(Modifier.height(24.dp))

            // --- SECTION 2: PRIVATE DETAILS ---
            Text("PRIVATE DETAILS", style = MaterialTheme.typography.labelSmall, color = CinemaGold, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))

            // EMAIL
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address") },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    focusedBorderColor = CinemaGold,
                    unfocusedBorderColor = Color.Gray,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            Spacer(Modifier.height(16.dp))

            // PHONE (READ ONLY)
            OutlinedTextField(
                value = phone,
                onValueChange = {},
                label = { Text("Phone Number") },
                readOnly = true,
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    disabledTextColor = Color.Gray,
                    disabledBorderColor = Color.DarkGray,
                    disabledLabelColor = Color.DarkGray
                )
            )

            Spacer(Modifier.height(16.dp))

            // SYSTEM UID (READ ONLY - Displays the backend ID)
            OutlinedTextField(
                value = uid,
                onValueChange = {},
                label = { Text("System UID (Secure)") },
                readOnly = true,
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    disabledTextColor = Color.DarkGray,
                    disabledBorderColor = Color.DarkGray.copy(alpha=0.3f),
                    disabledLabelColor = Color.DarkGray
                )
            )
            Text(
                "Unique Account ID (Cannot be changed).",
                color = Color.DarkGray,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(start = 8.dp, top = 4.dp).align(Alignment.Start)
            )

            Spacer(Modifier.height(32.dp))

            // --- SAVE BUTTON ---
            Button(
                onClick = {
                    if (username.isBlank()) {
                        Toast.makeText(context, "Username cannot be empty", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    loading = true

                    // 1. If username hasn't changed, just save
                    if (username == originalUsername) {
                        updateProfile(db, uid, name, email, username) { success ->
                            loading = false
                            if (success) {
                                Toast.makeText(context, "Profile Updated!", Toast.LENGTH_SHORT).show()
                                navController.popBackStack()
                            } else {
                                Toast.makeText(context, "Update failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        // 2. If changed, check availability
                        db.collection("users")
                            .whereEqualTo("username", username)
                            .get()
                            .addOnSuccessListener { snapshot ->
                                if (!snapshot.isEmpty) {
                                    val existingDoc = snapshot.documents.first()
                                    if (existingDoc.id != uid) {
                                        loading = false
                                        Toast.makeText(context, "Username '@$username' is taken.", Toast.LENGTH_LONG).show()
                                        return@addOnSuccessListener
                                    }
                                }

                                // Available -> Save
                                updateProfile(db, uid, name, email, username) { success ->
                                    loading = false
                                    if (success) {
                                        Toast.makeText(context, "Profile Updated!", Toast.LENGTH_SHORT).show()
                                        navController.popBackStack()
                                    } else {
                                        Toast.makeText(context, "Update failed", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            .addOnFailureListener {
                                loading = false
                                Toast.makeText(context, "Error checking availability", Toast.LENGTH_SHORT).show()
                            }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CinemaGold, contentColor = Color.Black),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(24.dp))
                } else {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun updateProfile(
    db: FirebaseFirestore,
    uid: String,
    name: String,
    email: String,
    username: String,
    onResult: (Boolean) -> Unit
) {
    val data = hashMapOf(
        "displayName" to name,
        "email" to email,
        "username" to username
    )

    db.collection("users").document(uid)
        .set(data, SetOptions.merge())
        .addOnSuccessListener { onResult(true) }
        .addOnFailureListener { onResult(false) }
}