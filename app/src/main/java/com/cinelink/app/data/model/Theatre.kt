package com.cinelink.app.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.firestore.ServerTimestamp

data class Theatre(
    val theatreId: String = "",

    val name: String = "",
    val ownerUid: String = "",
    val address: Address = Address(),
    val screens: List<Screen> = emptyList(),
    val facilities: List<String> = emptyList(),
    val approved: Boolean = false,
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    constructor() : this(theatreId = "")
}

data class Address(
    val street: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val coordinates: GeoPoint? = null
)

data class Screen(
    val screenId: String = "",
    val name: String = "",
    val totalSeats: Int = 0,
    val seatLayout: SeatLayout = SeatLayout()
)

data class SeatLayout(
    val rows: Int = 0,
    val columns: Int = 0,
    val seats: List<Seat> = emptyList()
)

data class Seat(
    val row: String = "",
    val number: Int = 0,
    val type: String = "regular",
    val available: Boolean = true
)