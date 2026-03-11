package com.cinelink.app.data.model

import com.cinelink.app.data.model.enums.BookingStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

data class Booking(
    val bookingId: String = "",

    val userUid: String = "",

    val userName: String = "",

    val showId: String = "",

    val movieTitle: String = "",

    val theatreName: String = "",

    val screenName: String = "",

    val datetime: Timestamp? = null,

    val seats: List<BookedSeat> = emptyList(),

    val basePrice: Double = 0.0,

    val serviceFee: Double = 0.0,

    val convenienceFee: Double = 0.0,

    val totalAmount: Double = 0.0,

    val referralCodeUsed: String? = null,

    val referrerUid: String? = null,

    val paymentId: String? = null,

    @PropertyName("status")
    val statusString: String = BookingStatus.PENDING.value,

    val qrCode: String? = null,

    val bookingReference: String = "",

    @ServerTimestamp
    val createdAt: Timestamp? = null,

    val confirmedAt: Timestamp? = null,

    val cancelledAt: Timestamp? = null
) {
    val status: BookingStatus
        get() = BookingStatus.fromString(statusString)

    constructor() : this(bookingId = "")
}

data class BookedSeat(
    val seatId: String = "",
    val type: String = "regular",
    val price: Double = 0.0
)