package com.cinelink.app.ui.referral

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinelink.app.data.ReferralRepository
import com.cinelink.app.data.model.MlmTransaction
import com.cinelink.app.data.model.ReferralCode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReferralTreeViewModel @Inject constructor(
    private val repository: ReferralRepository
) : ViewModel() {

    // --- Main Screen Data ---
    private val _myCodes = MutableStateFlow<List<ReferralCode>>(emptyList())
    val myCodes: StateFlow<List<ReferralCode>> = _myCodes.asStateFlow()

    private val _earnings = MutableStateFlow<List<MlmTransaction>>(emptyList())
    val earnings: StateFlow<List<MlmTransaction>> = _earnings.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _rank = MutableStateFlow("Bronze")
    val rank: StateFlow<String> = _rank.asStateFlow()

    // --- NEW: Code Detail Data (Fixes your error) ---
    private val _selectedCodeEarnings = MutableStateFlow<List<MlmTransaction>>(emptyList())
    val selectedCodeEarnings: StateFlow<List<MlmTransaction>> = _selectedCodeEarnings.asStateFlow()

    init {
        loadData()
    }

    /**
     * Loads the main dashboard data.
     */
    fun loadData() {
        viewModelScope.launch {
            _loading.value = true
            try {
                val codes = repository.getMyReferralCodes()
                val mlmTxns = repository.getMlmEarnings()

                _myCodes.value = codes
                _earnings.value = mlmTxns

                // Calculate Rank
                val total = mlmTxns.sumOf { it.amount }
                _rank.value = when {
                    total >= 5000.0 -> "Gold"
                    total >= 1000.0 -> "Silver"
                    else -> "Bronze"
                }

            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _loading.value = false
            }
        }
    }

    /**
     * NEW FUNCTION: Loads specific usage history for one code.
     * Called by ReferralCodeDetailScreen.
     */
    fun loadCodeDetails(code: String) {
        viewModelScope.launch {
            _loading.value = true
            try {
                // This calls the Repository function we added in Step 1
                _selectedCodeEarnings.value = repository.getBookingsByCode(code)
            } catch (e: Exception) {
                e.printStackTrace()
                _selectedCodeEarnings.value = emptyList()
            } finally {
                _loading.value = false
            }
        }
    }
}