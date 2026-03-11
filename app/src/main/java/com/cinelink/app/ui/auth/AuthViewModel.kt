package com.cinelink.app.ui.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinelink.app.data.AuthRepository
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val phone: String = "+91",
    val verificationId: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isAuthenticated: Boolean = false,
    val role: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repo: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun updatePhone(phone: String) {
        _state.update { it.copy(phone = phone) }
    }

    fun startPhoneVerification(activity: Activity, callbacks: PhoneAuthProvider.OnVerificationStateChangedCallbacks) {
        val phone = state.value.phone
        _state.update { it.copy(isLoading = true, error = null) }
        try {
            repo.startPhoneNumberVerification(activity, phone, callbacks)
        } catch (e: Exception) {
            _state.update { it.copy(isLoading = false, error = e.message) }
        }
    }

    fun onVerificationIdReceived(verificationId: String) {
        _state.update { it.copy(verificationId = verificationId, isLoading = false, error = null) }
    }

    fun onError(msg: String?) {
        _state.update { it.copy(isLoading = false, error = msg) }
    }

    // --- NEW FUNCTION ADDED HERE TO FIX THE ERROR ---
    fun verifyOtp(verificationId: String, code: String) {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val credential = PhoneAuthProvider.getCredential(verificationId, code)
                val user = repo.signInWithCredential(credential)

                // Fetch role after successful sign in
                val role = user?.let { repo.fetchUserRole(it.uid) }

                _state.update {
                    it.copy(
                        isLoading = false,
                        isAuthenticated = user != null,
                        role = role
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    // You can keep this if other parts use it, or remove it in favor of verifyOtp
    fun verifyCodeAndSignIn(verificationId: String, code: String, onSuccess: (String?) -> Unit, onError: (String) -> Unit) {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val credential = PhoneAuthProvider.getCredential(verificationId, code)
                val user = repo.signInWithCredential(credential)
                val role = user?.let { repo.fetchUserRole(it.uid) }

                _state.update {
                    it.copy(
                        isLoading = false,
                        isAuthenticated = user != null,
                        role = role
                    )
                }
                onSuccess(role)
            } catch (e: Exception) {
                _state.update { it.copy(isLoading = false, error = e.message) }
                onError(e.message ?: "Sign-in failed")
            }
        }
    }



    fun signOut() {
        repo.signOut()
        _state.update { AuthUiState() }
    }
}