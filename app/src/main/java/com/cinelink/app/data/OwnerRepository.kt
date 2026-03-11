package com.cinelink.app.data

import com.cinelink.app.data.model.Show
import com.cinelink.app.data.model.Theatre
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OwnerRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    // --- THEATRES ---

    suspend fun getMyTheatres(): List<Theatre> {
        val uid = auth.currentUser?.uid ?: return emptyList()
        val snap = firestore.collection("theatres")
            .whereEqualTo("ownerUid", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .await()
        return snap.toObjects(Theatre::class.java)
    }

    suspend fun addTheatre(theatre: Theatre) {
        val uid = auth.currentUser?.uid ?: throw Exception("Not logged in")
        val newRef = firestore.collection("theatres").document()
        val finalTheatre = theatre.copy(
            theatreId = newRef.id,
            ownerUid = uid,
            approved = false, // Always requires admin approval
            isActive = true
        )
        newRef.set(finalTheatre).await()
    }

    // --- SHOWS ---

    suspend fun getShowsForTheatre(theatreId: String): List<Show> {
        val snap = firestore.collection("shows")
            .whereEqualTo("theatreId", theatreId)
            .orderBy("datetime", Query.Direction.ASCENDING)
            .get()
            .await()
        return snap.toObjects(Show::class.java)
    }

    suspend fun addShow(show: Show) {
        val newRef = firestore.collection("shows").document()
        val finalShow = show.copy(
            showId = newRef.id,
            isActive = true,
            availableSeats = 100 // Default placeholder, real app would sum screen seats
        )
        newRef.set(finalShow).await()
    }
}