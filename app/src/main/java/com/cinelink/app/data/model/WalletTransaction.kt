package com.cinelink.app.data.model

import com.cinelink.app.data.model.enums.TransactionType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

data class WalletTransaction(
    @DocumentId
    val txnId: String = "",

    val walletOwner: String = "",

    val amount: Double = 0.0,

    @PropertyName("type")
    val typeString: String = TransactionType.CREDIT.value,

    val source: String = "", // referral_level_1, booking, refund, admin_adjustment

    val bookingId: String? = null,

    val mlmTxnId: String? = null,

    val referenceId: String? = null,

    val description: String = "",

    val balanceAfter: Double = 0.0,

    @ServerTimestamp
    val timestamp: Timestamp? = null,

    val metadata: TransactionMetadata = TransactionMetadata()
) {
    val type: TransactionType
        get() = TransactionType.fromString(typeString)

    constructor() : this(txnId = "")
}

data class TransactionMetadata(
    val level: Int? = null,
    val fromUser: String? = null,
    val notes: String? = null
)