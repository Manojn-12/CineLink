package com.cinelink.app.data.model

import com.cinelink.app.data.model.enums.PaymentStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

data class Payment(
    @DocumentId
    val paymentId: String = "",

    val bookingId: String = "",

    val userUid: String = "",

    val amount: Double = 0.0,

    val currency: String = "INR",

    val razorpayOrderId: String = "",

    val razorpayPaymentId: String? = null,

    val razorpaySignature: String? = null,

    val method: String? = null, // card, upi, netbanking, wallet

    @PropertyName("status")
    val statusString: String = PaymentStatus.CREATED.value,

    val failureReason: String? = null,

    val refundId: String? = null,

    val refundAmount: Double? = null,

    @ServerTimestamp
    val createdAt: Timestamp? = null,

    @ServerTimestamp
    val updatedAt: Timestamp? = null
) {
    val status: PaymentStatus
        get() = PaymentStatus.fromString(statusString)

    constructor() : this(paymentId = "")
}