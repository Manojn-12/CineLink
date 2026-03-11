package com.cinelink.app.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

data class Referral(
    @DocumentId
    val referralId: String = "",

    val referrerUid: String = "",

    val referredUid: String = "",

    val bookingId: String = "",

    val referralCodeId: String = "",

    val level: Int = 1,

    val amount: Double = 0.0,

    val percentage: Double = 0.0,

    val status: String = "pending", // pending, credited, reverted

    @ServerTimestamp
    val createdAt: Timestamp? = null,

    val creditedAt: Timestamp? = null
) {
    constructor() : this(referralId = "")
}