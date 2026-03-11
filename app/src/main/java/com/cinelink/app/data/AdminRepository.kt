package com.cinelink.app.data

import com.cinelink.app.data.model.AdminSettings
import com.cinelink.app.data.model.Theatre
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.ktx.functions
import com.google.firebase.ktx.Firebase

@Singleton
class AdminRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val functions = Firebase.functions

    // --- APPROVALS ---

    suspend fun getPendingTheatres(): List<Theatre> {
        val snap = firestore.collection("theatres")
            .whereEqualTo("approved", false)
            .get()
            .await()
        return snap.toObjects(Theatre::class.java)
    }

    suspend fun approveTheatre(theatreId: String) {
        firestore.collection("theatres").document(theatreId)
            .update("approved", true)
            .await()
    }

    // --- SETTINGS ---

    suspend fun getSettings(): AdminSettings {
        val snap = firestore.collection("admin_settings").document("global").get().await()
        return snap.toObject(AdminSettings::class.java) ?: AdminSettings()
    }

    suspend fun updateReferralPercentages(percentages: List<Double>) {
        if (percentages.sum() != 100.0) throw Exception("Percentages must sum to 100")

        firestore.collection("admin_settings").document("global")
            .update("referralDistribution", percentages)
            .await()
    }

    /**
     * Triggers the server-side reconciliation job.
     * Returns a map with results (scanned count, mismatches).
     */
    suspend fun runReconciliation(): Map<String, Any> {
        val callable = functions.getHttpsCallable("reconcileWallets")
        val result = callable.call().await()
        @Suppress("UNCHECKED_CAST")
        return result.data as Map<String, Any>
    }
}