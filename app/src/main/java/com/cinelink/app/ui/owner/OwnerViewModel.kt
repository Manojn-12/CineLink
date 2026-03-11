package com.cinelink.app.ui.owner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinelink.app.data.OwnerRepository
import com.cinelink.app.data.model.Show
import com.cinelink.app.data.model.Theatre
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OwnerViewModel @Inject constructor(
    private val repository: OwnerRepository
) : ViewModel() {

    private val _theatres = MutableStateFlow<List<Theatre>>(emptyList())
    val theatres: StateFlow<List<Theatre>> = _theatres

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    init {
        loadMyTheatres()
    }

    fun loadMyTheatres() {
        viewModelScope.launch {
            _loading.value = true
            try {
                _theatres.value = repository.getMyTheatres()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _loading.value = false
            }
        }
    }

    fun addTheatre(name: String, city: String) {
        viewModelScope.launch {
            _loading.value = true
            try {
                // Simplified creation for Phase 8 demo
                val t = Theatre(
                    name = name,
                    address = com.cinelink.app.data.model.Address(city = city)
                )
                repository.addTheatre(t)
                loadMyTheatres() // refresh
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _loading.value = false
            }
        }
    }
}