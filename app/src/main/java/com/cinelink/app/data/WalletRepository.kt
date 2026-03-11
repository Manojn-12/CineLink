package com.cinelink.app.data

import com.cinelink.app.data.model.Wallet
import com.cinelink.app.data.model.WalletTransaction
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WalletRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    /**
     * Fetches the current user's wallet summary (Balance, Total Earned).
     */
    suspend fun getWallet(): Wallet? {
        val uid = auth.currentUser?.uid ?: return null
        val snap = firestore.collection("wallets").document(uid).get().await()
        return snap.toObject(Wallet::class.java)
    }

    /**
     * Fetches recent transactions for the ledger.
     */
    suspend fun getTransactions(limit: Long = 20): List<WalletTransaction> {
        val uid = auth.currentUser?.uid ?: return emptyList()
        val snap = firestore.collection("wallet_transactions")
            .whereEqualTo("walletOwner", uid)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(limit)
            .get()
            .await()

        return snap.toObjects(WalletTransaction::class.java)
    }
}