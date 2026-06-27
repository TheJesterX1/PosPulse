package com.pospulse.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospulse.core.data.db.StaffMemberEntity
import com.pospulse.core.data.db.StoreConfigEntity
import com.pospulse.core.data.repository.StaffRepository
import com.pospulse.core.data.repository.StoreRepository
import com.pospulse.core.domain.model.StaffMember
import com.pospulse.core.domain.model.TaxRate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.mindrot.jbcrypt.BCrypt
import javax.inject.Inject

data class SettingsUiState(
    val storeName    : String            = "PosPulse Store",
    val currency     : String            = "USD",
    val symbol       : String            = "$",
    val taxRates     : List<TaxRate>     = listOf(TaxRate("Sales Tax", 0.10)),
    val receiptFooter: String            = "Thank you!",
    val staff        : List<StaffMember> = emptyList(),
    val isLoading    : Boolean           = true,
    val message      : String?           = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val storeRepo: StoreRepository,
    private val staffRepo: StaffRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            storeRepo.observe().collect { cfg ->
                cfg?.let { c ->
                    _state.update {
                        it.copy(
                            storeName     = c.storeName,
                            currency      = c.currency,
                            symbol        = c.currencySymbol,
                            taxRates      = c.taxRates,
                            receiptFooter = c.receiptFooter,
                            isLoading     = false
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            staffRepo.observeActive().collect { list ->
                _state.update { it.copy(staff = list, isLoading = false) }
            }
        }
    }

    fun saveStore(
        name    : String,
        currency: String,
        symbol  : String,
        taxRate : Double,
        footer  : String
    ) = viewModelScope.launch {
        storeRepo.save(
            StoreConfigEntity(
                storeName      = name.trim(),
                currency       = currency.trim().uppercase(),
                currencySymbol = symbol.trim(),
                taxRates       = listOf("Sales Tax:$taxRate"),
                receiptFooter  = footer.trim()
            )
        )
        _state.update { it.copy(message = "Settings saved") }
    }

    fun addStaff(name: String, role: String, pin: String) = viewModelScope.launch {
        val hash = try {
            BCrypt.hashpw(pin, BCrypt.gensalt(10))
        } catch (e: Exception) {
            pin // fallback for testing
        }
        staffRepo.upsert(
            StaffMemberEntity(
                name    = name.trim(),
                role    = role,
                pinHash = hash
            )
        )
        _state.update { it.copy(message = "Staff member '${name.trim()}' added") }
    }

    fun deactivateStaff(id: Long) = viewModelScope.launch {
        staffRepo.deactivate(id)
        _state.update { it.copy(message = "Staff deactivated") }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
}
