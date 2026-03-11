package com.cinelink.app.payment

import android.app.Activity
import android.util.Log
import com.razorpay.Checkout
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Handles Razorpay SDK initialization and payment callbacks
 */
object RazorpayManager : PaymentResultWithDataListener {
    private val scope = CoroutineScope(Dispatchers.Main)
    var currentBookingId: String? = null

    fun startPayment(activity: Activity, orderId: String, bookingId: String, amountPaise: Long) {
        this.currentBookingId = bookingId
        val checkout = Checkout()

        // ⚠️ FIX: Replace with your ACTUAL Razorpay Key from dashboard
        checkout.setKeyID("rzp_test_Rcoapq0yqoxwcU")

        try {
            val options = org.json.JSONObject().apply {
                put("name", "CineLink")
                put("description", "Movie Ticket Booking")
                put("currency", "INR")
                put("amount", amountPaise)
                put("order_id", orderId)

                val prefill = org.json.JSONObject().apply {
                    put("email", "customer@example.com")
                    put("contact", "9876543210")
                }
                put("prefill", prefill)
            }
            checkout.open(activity, options)
        } catch (e: Exception) {
            Log.e("Razorpay", "Error opening Razorpay", e)
        }
    }

    /**
     * Triggered when payment is successful
     */
    override fun onPaymentSuccess(razorpayPaymentId: String?, data: PaymentData?) {
        val result = PaymentResult(
            isSuccess = true,
            orderId = data?.orderId,
            paymentId = razorpayPaymentId,
            signature = data?.signature,
            bookingId = currentBookingId
        )

        // Emit to the Bus so PaymentScreen can navigate
        scope.launch {
            PaymentResultBus.emitResult(result)
        }
    }

    /**
     * Triggered when payment fails or is cancelled
     */
    override fun onPaymentError(errorCode: Int, errorMessage: String?, data: PaymentData?) {
        val result = PaymentResult(
            isSuccess = false,
            error = errorMessage ?: "Payment Cancelled"
        )

        scope.launch {
            PaymentResultBus.emitResult(result)
        }
    }
}

