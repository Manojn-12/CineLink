package com.cinelink.app.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

// Simplified model to match seed_network.js exactly
data class MlmTransaction(
    @DocumentId
    val mlmTxnId: String = "",

    @PropertyName("fromUser")
    val fromUser: String = "",

    @PropertyName("toUser")
    val toUser: String = "",

    @PropertyName("level")
    val level: Int = 0,

    @PropertyName("amount")
    val amount: Double = 0.0,

    @PropertyName("bookingId")
    val bookingId: String = "",

    @ServerTimestamp
    val timestamp: Timestamp? = null,

    // Made nullable to prevent crash if missing in DB
    @PropertyName("metadata")
    val metadata: MlmMetadata? = null
) {
    // Required empty constructor for Firestore deserialization
    constructor() : this(mlmTxnId = "")
}

data class MlmMetadata(
    val basePrice: Double = 0.0,
    val serviceFee: Double = 0.0
) {
    constructor() : this(0.0, 0.0)
}