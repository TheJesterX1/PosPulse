package com.pospulse.feature.refund

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospulse.core.data.repository.SaleRepository
import com.pospulse.core.domain.model.SaleRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RefundUiState(
    val sales    : List<SaleRecord> = emptyList(),
    val search   : String          = "",
    val isLoading: Boolean         = true,
    val message  : String?         = null
) {
    val filtered: List<SaleRecord> get() {
        if (search.isBlank()) return sales
        return sales.filter {
            it.id.toString().contains(search) ||
            it.items.any { i -> i.productName.contains(search, ignoreCase = true) }
        }
    }
}

@HiltViewModel
class RefundViewModel @Inject constructor(
    private val saleRepo: SaleRepository
) : ViewModel() {

    private val _state = MutableStateFlow(RefundUiState())
    val state: StateFlow<RefundUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            saleRepo.observeRecent().collect { sales ->
                _state.update { it.copy(sales = sales, isLoading = false) }
            }
        }
    }

    fun search(q: String) = _state.update { it.copy(search = q) }

    fun processRefund(saleId: Long) = viewModelScope.launch {
        val sale = saleRepo.getSaleById(saleId) ?: return@launch
        val pairs = sale.items.map { it.id to it.quantity }
        saleRepo.processRefund(saleId, pairs)
        _state.update { it.copy(message = "Refund processed — stock restored") }
    }

    fun voidSale(saleId: Long) = viewModelScope.launch {
        saleRepo.voidSale(saleId)
        _state.update { it.copy(message = "Sale voided") }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
}
