package com.cinelink.app.ui.profile

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinelink.app.data.AuthRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

data class ProfileUiState(
    val userId: String = "",   // This is the System UID (immutable)
    val username: String = "", // This is the Editable ID (custom handle)
    val name: String = "User",
    val email: String = "",
    val phone: String = "",
    val role: String = "USER",
    val joinDate: String = "Loading...",
    val rank: String = "Member",
    val networkSize: Int = 0,
    val totalEarned: Double = 0.0,
    val isLoading: Boolean = true
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepo: AuthRepository,
    private val db: FirebaseFirestore,
    private val app: Application
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state = _state.asStateFlow()

    private var userListener: ListenerRegistration? = null

    init {
        listenToProfileData()
    }

    private fun listenToProfileData() {
        viewModelScope.launch {
            val user = authRepo.getCurrentUser()
            if (user == null) {
                _state.update { it.copy(isLoading = false) }
                return@launch
            }

            // 1. REAL-TIME LISTENER
            userListener = db.collection("users").document(user.uid)
                .addSnapshotListener { snapshot, e ->
                    if (e != null || snapshot == null || !snapshot.exists()) return@addSnapshotListener

                    val role = snapshot.getString("role") ?: "user"
                    val name = snapshot.getString("displayName") ?: "CineLink Member"
                    val email = snapshot.getString("email") ?: ""
                    // Fetch custom username, fallback to UID if empty
                    val customId = snapshot.getString("username") ?: user.uid

                    var joinDateStr = "Recent"
                    val timestamp = snapshot.getTimestamp("createdAt")
                    if (timestamp != null) {
                        val sdf = SimpleDateFormat("MMM yyyy", Locale.getDefault())
                        joinDateStr = sdf.format(timestamp.toDate())
                    }

                    _state.update {
                        it.copy(
                            userId = user.uid,
                            username = customId, // Set the editable ID
                            role = role.uppercase(),
                            name = name,
                            email = email,
                            phone = user.phoneNumber ?: "",
                            joinDate = joinDateStr
                        )
                    }
                }

            // 2. Fetch Wallet & Network (Async)
            launch {
                var earned = 0.0
                try {
                    val walletDoc = db.collection("wallets").document(user.uid).get().await()
                    if (walletDoc.exists()) earned = walletDoc.getDouble("totalEarned") ?: 0.0
                } catch (_: Exception) {}

                var networkCount = 0
                try {
                    val refs = db.collection("referrals").whereEqualTo("referrerUid", user.uid).get().await()
                    networkCount = refs.size()
                } catch (_: Exception) {}

                val rank = calculateRank(networkCount, earned)

                _state.update {
                    it.copy(
                        rank = rank,
                        networkSize = networkCount,
                        totalEarned = earned,
                        isLoading = false
                    )
                }
            }
        }
    }

    private fun calculateRank(network: Int, earned: Double): String {
        return when {
            earned > 50000 -> "Diamond"
            earned > 10000 -> "Gold"
            network > 5 -> "Silver"
            else -> "Bronze"
        }
    }

    override fun onCleared() {
        super.onCleared()
        userListener?.remove()
    }
}