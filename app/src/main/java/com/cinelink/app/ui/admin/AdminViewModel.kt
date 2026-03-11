package com.cinelink.app.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinelink.app.data.AdminRepository
import com.cinelink.app.data.model.AdminSettings
import com.cinelink.app.data.model.Theatre
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AdminViewModel @Inject constructor(
    private val repository: AdminRepository
) : ViewModel() {

    private val _pendingTheatres = MutableStateFlow<List<Theatre>>(emptyList())
    val pendingTheatres: StateFlow<List<Theatre>> = _pendingTheatres

    private val _settings = MutableStateFlow(AdminSettings())
    val settings: StateFlow<AdminSettings> = _settings

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _reconciliationResult = MutableStateFlow<Map<String, Any>?>(null)
    val reconciliationResult: StateFlow<Map<String, Any>?> = _reconciliationResult

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _loading.value = true
            try {
                _pendingTheatres.value = repository.getPendingTheatres()
                _settings.value = repository.getSettings()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _loading.value = false
            }
        }
    }

    fun approveTheatre(theatreId: String) {
        viewModelScope.launch {
            try {
                repository.approveTheatre(theatreId)
                loadData() // refresh list
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun runReconciliationJob() {
        viewModelScope.launch {
            _loading.value = true
            try {
                _reconciliationResult.value = repository.runReconciliation()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _loading.value = false
            }
        }
    }
}