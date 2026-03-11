package com.cinelink.app.data

import android.app.Activity
import android.content.Context
import android.util.Log
import com.cinelink.app.utils.DeviceUtils
import com.google.firebase.auth.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    @ApplicationContext private val context: Context // <--- Added Context
) {

    fun startPhoneNumberVerification(activity: Activity, phoneNumber: String, callbacks: PhoneAuthProvider.OnVerificationStateChangedCallbacks) {
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    suspend fun signInWithCredential(credential: PhoneAuthCredential): FirebaseUser? {
        val result = try {
            auth.signInWithCredential(credential).await()
        } catch (e: Exception) {
            Log.e("AuthRepo", "signInWithCredential failed", e)
            throw e
        }
        val user = result.user

        user?.let {
            val deviceHash = DeviceUtils.getDeviceHash(context)
            val userRef = firestore.collection("users").document(it.uid)

            // Prepare update data
            val updateData = mutableMapOf<String, Any>(
                "lastLoginAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                "deviceHash" to deviceHash
            )

            val snap = userRef.get().await()
            if (!snap.exists()) {
                // Create new user profile
                val profile = mapOf(
                    "uid" to it.uid,
                    "name" to (it.displayName ?: ""),
                    "phone" to (it.phoneNumber ?: ""),
                    "role" to "user",
                    "isActive" to true,
                    "isVerified" to true,
                    "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                    "deviceHash" to deviceHash, // <--- Bind device
                    "walletBalance" to 0.0
                )
                userRef.set(profile).await()

                // Initialize Wallet
                val walletRef = firestore.collection("wallets").document(it.uid)
                walletRef.set(mapOf(
                    "walletId" to it.uid,
                    "userId" to it.uid,
                    "balance" to 0.0,
                    "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )).await()
            } else {
                // Existing user: just update login time and device hash
                userRef.set(updateData, SetOptions.merge()).await()
            }
        }
        return user
    }

    fun signOut() {
        auth.signOut()
    }

    fun getCurrentUser() = auth.currentUser

    suspend fun fetchUserRole(uid: String): String? {
        val doc = firestore.collection("users").document(uid).get().await()
        return if (doc.exists()) doc.getString("role") else null
    }
}