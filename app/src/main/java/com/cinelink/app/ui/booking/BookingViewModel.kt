package com.cinelink.app.ui.booking

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.functions.FirebaseFunctions
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

@HiltViewModel
class BookingViewModel @Inject constructor() : ViewModel() {

    // 🚀 Uses the default instance (already redirected in CineLinkApplication)
    private val functions = FirebaseFunctions.getInstance("us-central1")

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    var referralStatusMessage by mutableStateOf<String?>(null)
    var isReferralLoading by mutableStateOf(false)
    var isReferralValid by mutableStateOf(false)

    fun validateReferral(code: String) {
        if (code.isBlank()) {
            referralStatusMessage = "Please enter a code"
            return
        }
        isReferralLoading = true
        referralStatusMessage = null

        viewModelScope.launch {
            try {
                val data = mapOf("code" to code)
                val result = functions.getHttpsCallable("validateReferralCode").call(data).await()

                @Suppress("UNCHECKED_CAST")
                val resultData = result.data as Map<String, Any>
                isReferralValid = resultData["success"] as? Boolean ?: false
                referralStatusMessage = resultData["message"] as? String
            } catch (e: Exception) {
                referralStatusMessage = "Error: ${e.localizedMessage}"
                isReferralValid = false
            } finally {
                isReferralLoading = false
            }
        }
    }

    suspend fun createOrderAndLock(
        showId: String,
        seats: List<String>,
        referralCode: String? = null,
        useWallet: Boolean = false
    ): Map<String, Any> {
        _isLoading.value = true
        return try {
            val data = mapOf(
                "showId" to showId,
                "seats" to seats,
                "referralCode" to referralCode,
                "useWallet" to useWallet
            )
            val result = functions.getHttpsCallable("createOrderAndLock").call(data).await()
            @Suppress("UNCHECKED_CAST")
            result.data as Map<String, Any>
        } catch (e: Exception) {
            mapOf("success" to false, "message" to (e.message ?: "Local function error"))
        } finally {
            _isLoading.value = false
        }
    }

    suspend fun confirmPayment(
        orderId: String,
        paymentId: String,
        signature: String,
        bookingId: String
    ): Map<String, Any> {
        return try {
            val data = mapOf(
                "razorpay_order_id" to orderId,
                "razorpay_payment_id" to paymentId,
                "razorpay_signature" to signature,
                "bookingId" to bookingId
            )
            val result = functions.getHttpsCallable("confirmPayment").call(data).await()
            @Suppress("UNCHECKED_CAST")
            result.data as Map<String, Any>
        } catch (e: Exception) {
            mapOf("success" to false, "message" to "Confirmation failed")
        }
    }
}