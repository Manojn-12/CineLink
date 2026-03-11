package com.cinelink.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.cinelink.app.data.AuthRepository
import com.cinelink.app.payment.PaymentResultBus
import com.cinelink.app.payment.RazorpayManager
import com.cinelink.app.ui.booking.BookingViewModel
import com.cinelink.app.ui.nav.CineNavGraph
import com.cinelink.app.ui.theme.CineLinkTheme
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.activity.viewModels
import com.cinelink.app.payment.PaymentResult

@AndroidEntryPoint
class MainActivity : ComponentActivity(), PaymentResultWithDataListener {

    private val bookingViewModel: BookingViewModel by viewModels()
    @Inject lateinit var authRepo: AuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        com.razorpay.Checkout.preload(applicationContext)
        setContent {
            CineLinkTheme {
                CineNavGraph(authRepo = authRepo)
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentID: String?, data: PaymentData?) {
        // 1. Access the now-public currentBookingId
        val bId = RazorpayManager.currentBookingId ?: return

        lifecycleScope.launch {
            try {
                val result = bookingViewModel.confirmPayment(
                    orderId = data?.orderId ?: "",
                    paymentId = razorpayPaymentID ?: "",
                    signature = data?.signature ?: "",
                    bookingId = bId
                )

                if (result["success"] == true) {
                    // 2. Emit the full PaymentResult object
                    val successResult = PaymentResult(
                        isSuccess = true,
                        orderId = data?.orderId,
                        paymentId = razorpayPaymentID,
                        signature = data?.signature,
                        bookingId = bId
                    )
                    PaymentResultBus.emitResult(successResult)
                } else {
                    val msg = result["message"]?.toString() ?: "Verification failed"
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Confirmation error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onPaymentError(code: Int, response: String?, data: PaymentData?) {
        // Logic for failed or canceled payments
        Toast.makeText(this, "Payment Canceled or Failed", Toast.LENGTH_SHORT).show()
    }
}