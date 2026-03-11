package com.cinelink.app.data

import android.util.Log
import com.cinelink.app.data.model.MlmTransaction
import com.cinelink.app.data.model.ReferralCode
import com.cinelink.app.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReferralRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    /**
     * Fetches all active sharing codes owned by Manoj.
     */
    suspend fun getMyReferralCodes(): List<ReferralCode> {
        // 🟢 REVERTED FIX: Dynamic ID
        val uid = auth.currentUser?.uid ?: return emptyList()
        return try {
            val snap = firestore.collection("referralCodes")
                .whereEqualTo("ownerUid", uid)
                .whereEqualTo("active", true)
                .get()
                .await()
            snap.toObjects(ReferralCode::class.java)
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Fetches all transactions where Manoj is the recipient.
     * FIX: Temporarily removed .orderBy to bypass Index requirement
     */
    suspend fun getMlmEarnings(): List<MlmTransaction> {
        // 🟢 REVERTED FIX: Get the ID of the currently logged-in user
        val uid = auth.currentUser?.uid ?: return emptyList()

        // Log who we are fetching for (to verify in Logcat)
        android.util.Log.d("CineLink_MLM", "Fetching dynamic earnings for: $uid")

        return try {
            // Query matches 'toUser' with the dynamic UID
            val snap = firestore.collection("mlm_transactions")
                .whereEqualTo("toUser", uid)
                // .orderBy("timestamp") <--- Keep commented out until you add index for every user (optional)
                .get()
                .await()

            android.util.Log.d("CineLink_MLM", "Found ${snap.size()} transactions for $uid")

            // Use the safe mapping we created earlier
            snap.documents.mapNotNull { doc ->
                try {
                    // Manual mapping ensures no crashes on missing fields
                    MlmTransaction(
                        mlmTxnId = doc.id,
                        fromUser = doc.getString("fromUser") ?: "",
                        toUser = doc.getString("toUser") ?: "",
                        level = doc.getLong("level")?.toInt() ?: 0,
                        amount = doc.getDouble("amount") ?: 0.0,
                        bookingId = doc.getString("bookingId") ?: (doc.getString("mlmTxnId")?.replace("mlm-", "") ?: ""),
                        timestamp = doc.getTimestamp("timestamp")
                    )
                } catch (e: Exception) {
                    null
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("CineLink_MLM", "Error fetching data: ${e.message}")
            emptyList()
        }
    }

    /**
     * Fetches the specific bookings that used a particular referral code.
     * Used for the Code Detail Screen.
     */
    suspend fun getBookingsByCode(code: String): List<MlmTransaction> {
        val uid = auth.currentUser?.uid ?: return emptyList()

        return try {
            // 1. Find who used the code (Query Bookings)
            val bookingSnap = firestore.collection("bookings")
                .whereEqualTo("referralCodeUsed", code)
                .get()
                .await()

            if (bookingSnap.isEmpty) return emptyList()

            // 2. Extract the Booking IDs (e.g., ["bk-uid1", "bk-uid2"])
            val bookingIds = bookingSnap.documents.map { it.id }

            // 3. Find the actual Commission paid to Manoj for these bookings
            // We use 'in' query to find transactions matching these bookings
            val txnSnap = firestore.collection("mlm_transactions")
                .whereEqualTo("toUser", uid)
                .whereIn("bookingId", bookingIds)
                .get()
                .await()

            // 4. Return the real transactions with amounts
            txnSnap.toObjects(MlmTransaction::class.java)

        } catch (e: Exception) {
            android.util.Log.e("ReferralRepo", "Error fetching code details: ${e.message}")
            emptyList()
        }
    }

    /**
     * Fetches direct Level 1 referrals.
     */
    suspend fun getDirectReferrals(): List<User> {
        val uid = auth.currentUser?.uid ?: return emptyList()
        return try {
            val snap = firestore.collection("users")
                .whereEqualTo("referredBy", uid)
                .get()
                .await()
            snap.toObjects(User::class.java)
        } catch (e: Exception) {
            emptyList()
        }
    }
}