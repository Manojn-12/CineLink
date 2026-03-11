package com.cinelink.app.payment

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Data class to hold Razorpay callback values
 */
data class PaymentResult(
    val isSuccess: Boolean,
    val orderId: String? = null,
    val paymentId: String? = null,
    val signature: String? = null,
    val bookingId: String? = null,
    val error: String? = null
)

object PaymentResultBus {
    private val _results = MutableSharedFlow<PaymentResult>()
    // This is the reference your PaymentScreen was missing
    val results = _results.asSharedFlow()

    suspend fun emitResult(result: PaymentResult) {
        _results.emit(result)
    }
}