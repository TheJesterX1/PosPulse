package com.pospulse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospulse.core.data.repository.ProductRepository
import com.pospulse.core.data.repository.StaffRepository
import com.pospulse.core.domain.model.StaffMember
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class AuthState {
    object Locked : AuthState()
    data class Authenticated(val staff: StaffMember) : AuthState()
}

data class AppUiState(
    val authState    : AuthState         = AuthState.Locked,
    val staffList    : List<StaffMember> = emptyList(),
    val lowStockCount: Int               = 0,
    val isInitialising: Boolean          = true
)

@HiltViewModel
class AppViewModel @Inject constructor(
    private val staffRepo  : StaffRepository,
    private val productRepo: ProductRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            staffRepo.observeActive().collect { list ->
                _state.update { it.copy(staffList = list, isInitialising = false) }
            }
        }
        viewModelScope.launch {
            productRepo.observeLowStock().collect { list ->
                _state.update { it.copy(lowStockCount = list.size) }
            }
        }
    }

    fun authenticate(staff: StaffMember) {
        _state.update { it.copy(authState = AuthState.Authenticated(staff)) }
    }

    fun lock() {
        _state.update { it.copy(authState = AuthState.Locked) }
    }

    suspend fun verifyPin(staffId: Long, pin: String): Boolean =
        staffRepo.verifyPin(staffId, pin)
}
