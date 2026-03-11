package com.cinelink.app.data

import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookingRepository @Inject constructor(
    private val functions: FirebaseFunctions
) {
    /**
     * Sends booking data to the backend.
     * Note: Parameter names MUST match what the Cloud Function expects.
     */
    suspend fun createOrderAndLock(
        showId: String,
        seats: List<String>,
        referralCode: String? = null,
        useWallet: Boolean = false
    ): Map<String, Any> {
        return try {
            val data = hashMapOf(
                "showId" to showId,
                "seats" to seats,
                "referralCode" to referralCode,
                "useWallet" to useWallet
            )

            val result = functions
                .getHttpsCallable("createOrderAndLock")
                .call(data)
                .await()

            @Suppress("UNCHECKED_CAST")
            result.data as Map<String, Any>
        } catch (e: Exception) {
            mapOf("success" to false, "message" to (e.message ?: "Unknown error"))
        }
    }

    suspend fun confirmPayment(
        orderId: String,
        paymentId: String,
        signature: String,
        bookingId: String
    ): Map<String, Any> {
        val data = hashMapOf(
            "orderId" to orderId,
            "paymentId" to paymentId,
            "signature" to signature,
            "bookingId" to bookingId
        )
        val result = functions.getHttpsCallable("confirmPayment").call(data).await()
        return result.data as Map<String, Any>
    }
}