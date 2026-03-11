package com.cinelink.app.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

data class Show(
    val showId: String = "",
    val movieId: String = "",
    val movieTitle: String = "", // <--- Added
    val theatreId: String = "",
    val theatreName: String = "", // <--- Added
    val screenId: String = "",
    val language: String = "",    // <--- Added (needed for language filtering)
    val datetime: com.google.firebase.Timestamp? = null,
    val basePrice: Double = 0.0,
    val availableSeats: Int = 0,
    val lockedSeats: List<LockedSeat> = emptyList(),
    val bookedSeats: List<String> = emptyList(),
    val isActive: Boolean = true,
    val createdAt: com.google.firebase.Timestamp? = null,
    val updatedAt: com.google.firebase.Timestamp? = null
) {
    constructor() : this(showId = "")
}

data class LockedSeat(
    val seatId: String = "",
    val lockedBy: String = "",
    val lockedUntil: Timestamp? = null
)