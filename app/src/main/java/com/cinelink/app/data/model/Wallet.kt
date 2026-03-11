package com.cinelink.app.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

data class Wallet(
    @DocumentId
    val walletId: String = "",

    val userId: String = "",

    val balance: Double = 0.0,

    val totalEarned: Double = 0.0,

    val totalSpent: Double = 0.0,

    val currency: String = "INR",

    val lastTransactionAt: Timestamp? = null,

    @ServerTimestamp
    val createdAt: Timestamp? = null,

    @ServerTimestamp
    val updatedAt: Timestamp? = null
) {
    constructor() : this(walletId = "")
}