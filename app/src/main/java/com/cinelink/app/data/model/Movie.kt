package com.cinelink.app.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.ServerTimestamp

data class Movie(
    val movieId: String = "",

    val title: String = "",
    val description: String = "",
    val posterUrl: String = "",
    val trailerUrl: String? = null,
    val genres: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val duration: Int = 0,
    val certification: String = "U",
    val releaseDate: Timestamp? = null,
    val cast: List<CastMember> = emptyList(),
    val director: String = "",
    val rating: Double = 0.0,
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    constructor() : this(movieId = "")
}

data class CastMember(
    val name: String = "",
    val role: String = ""
)