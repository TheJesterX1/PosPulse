package com.pospulse.feature.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospulse.core.data.db.PaymentType
import com.pospulse.core.data.repository.*
import com.pospulse.core.domain.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

// ─── UI State ─────────────────────────────────────────────────────────────────

data class RegisterUiState(
    val baskets          : List<Basket>     = listOf(Basket(label = "Customer 1")),
    val activeBasketIndex: Int              = 0,
    val products         : List<Product>    = emptyList(),
    val categories       : List<Category>  = emptyList(),
    val selectedCategory : Long?           = null,
    val searchQuery      : String          = "",
    val currentStaff     : StaffMember?   = null,
    val storeConfig      : StoreConfig?   = null,
    val isCheckoutOpen   : Boolean         = false,
    val checkoutSummary  : CheckoutSummary? = null,
    val showSuccess      : Boolean         = false,
    val lowStockCount    : Int             = 0,
    val isLoading        : Boolean         = true
) {
    val activeBasket: Basket
        get() = baskets.getOrElse(activeBasketIndex) { baskets.first() }

    val filteredProducts: List<Product>
        get() {
            var list = products
            if (searchQuery.isNotBlank()) list = list.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.sku.contains(searchQuery, ignoreCase = true)
            }
            return list
        }

    val currencySymbol: String get() = storeConfig?.currencySymbol ?: "$"
}

// ─── Intent ───────────────────────────────────────────────────────────────────

sealed class RegisterIntent {
    data class AddProduct(val product: Product)                          : RegisterIntent()
    data class RemoveItem(val itemId: String)                            : RegisterIntent()
    data class UpdateQuantity(val itemId: String, val qty: Int)          : RegisterIntent()
    data class ApplyBasketDiscount(val flat: Double, val pct: Double)    : RegisterIntent()
    data class SetOrderType(val type: OrderType)                         : RegisterIntent()
    data class SetTableNumber(val number: String)                        : RegisterIntent()
    data class SwitchBasket(val index: Int)                              : RegisterIntent()
    data class SelectCategory(val id: Long?)                             : RegisterIntent()
    data class Search(val query: String)                                 : RegisterIntent()
    data class CompleteSale(
        val paymentType : PaymentType,
        val cashTendered: Double?
    )                                                                    : RegisterIntent()
    object AddBasket                                                      : RegisterIntent()
    data class RemoveBasket(val index: Int)                              : RegisterIntent()
    object OpenCheckout                                                   : RegisterIntent()
    object CloseCheckout                                                  : RegisterIntent()
    object DismissSuccess                                                 : RegisterIntent()
}

// ─── Effect ───────────────────────────────────────────────────────────────────

sealed class RegisterEffect {
    object HapticLight                          : RegisterEffect()
    object HapticSuccess                        : RegisterEffect()
    object HapticError                          : RegisterEffect()
    object TriggerConfetti                      : RegisterEffect()
    data class ShowSnack(val message: String)   : RegisterEffect()
}

// ─── ViewModel ────────────────────────────────────────────────────────────────

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val productRepo: ProductRepository,
    private val saleRepo   : SaleRepository,
    private val storeRepo  : StoreRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<RegisterEffect>()
    val effects: SharedFlow<RegisterEffect> = _effects.asSharedFlow()

    private var currentStaff: StaffMember? = null

    init {
        observeProducts()
        observeCategories()
        observeLowStock()
        observeStore()
    }

    fun setStaff(staff: StaffMember?) {
        currentStaff = staff
        _uiState.update { it.copy(currentStaff = staff) }
    }

    private fun observeProducts() = viewModelScope.launch {
        productRepo.observeAll().collect { products ->
            _uiState.update { it.copy(products = products, isLoading = false) }
        }
    }

    private fun observeCategories() = viewModelScope.launch {
        productRepo.observeCategories().collect { cats ->
            _uiState.update { it.copy(categories = cats) }
        }
    }

    private fun observeLowStock() = viewModelScope.launch {
        productRepo.observeLowStock().collect { list ->
            _uiState.update { it.copy(lowStockCount = list.size) }
        }
    }

    private fun observeStore() = viewModelScope.launch {
        storeRepo.observe().collect { config ->
            _uiState.update { it.copy(storeConfig = config) }
        }
    }

    fun onIntent(intent: RegisterIntent) = when (intent) {
        is RegisterIntent.AddProduct        -> addProduct(intent.product)
        is RegisterIntent.RemoveItem        -> removeItem(intent.itemId)
        is RegisterIntent.UpdateQuantity    -> updateQuantity(intent.itemId, intent.qty)
        is RegisterIntent.ApplyBasketDiscount -> applyDiscount(intent.flat, intent.pct)
        is RegisterIntent.SetOrderType      -> setOrderType(intent.type)
        is RegisterIntent.SetTableNumber    -> setTableNumber(intent.number)
        is RegisterIntent.SwitchBasket      -> switchBasket(intent.index)
        is RegisterIntent.SelectCategory    -> selectCategory(intent.id)
        is RegisterIntent.Search            -> search(intent.query)
        is RegisterIntent.CompleteSale      -> completeSale(intent.paymentType, intent.cashTendered)
        RegisterIntent.AddBasket            -> addBasket()
        is RegisterIntent.RemoveBasket      -> removeBasket(intent.index)
        RegisterIntent.OpenCheckout         -> openCheckout()
        RegisterIntent.CloseCheckout        -> closeCheckout()
        RegisterIntent.DismissSuccess       -> dismissSuccess()
    }

    private fun addProduct(product: Product) {
        updateBasket { basket ->
            val existing = basket.items.find { it.product.id == product.id }
            val items = if (existing != null) {
                basket.items.map { item ->
                    if (item.product.id == product.id)
                        item.copy(quantity = item.quantity + 1)
                    else item
                }
            } else {
                basket.items + BasketItem(product = product, quantity = 1)
            }
            basket.copy(items = items)
        }
        emit(RegisterEffect.HapticLight)
    }

    private fun removeItem(itemId: String) {
        updateBasket { it.copy(items = it.items.filter { i -> i.id != itemId }) }
        emit(RegisterEffect.HapticLight)
    }

    private fun updateQuantity(itemId: String, qty: Int) {
        if (qty <= 0) { removeItem(itemId); return }
        updateBasket { basket ->
            basket.copy(
                items = basket.items.map { item ->
                    if (item.id == itemId) item.copy(quantity = qty) else item
                }
            )
        }
    }

    private fun applyDiscount(flat: Double, pct: Double) {
        updateBasket { it.copy(basketDiscount = flat, basketDiscountPct = pct) }
        emit(RegisterEffect.HapticLight)
    }

    private fun setOrderType(type: OrderType) {
        updateBasket { it.copy(orderType = type) }
    }

    private fun setTableNumber(number: String) {
        updateBasket { it.copy(tableNumber = number) }
    }

    private fun switchBasket(index: Int) {
        _uiState.update { it.copy(activeBasketIndex = index) }
        emit(RegisterEffect.HapticLight)
    }

    private fun addBasket() {
        val state   = _uiState.value
        val newLabel = "Customer ${state.baskets.size + 1}"
        _uiState.update {
            it.copy(
                baskets           = it.baskets + Basket(label = newLabel),
                activeBasketIndex = it.baskets.size
            )
        }
    }

    private fun removeBasket(index: Int) {
        val state = _uiState.value
        if (state.baskets.size <= 1) return
        val updated   = state.baskets.filterIndexed { i, _ -> i != index }
        val newActive = state.activeBasketIndex.coerceAtMost(updated.size - 1)
        _uiState.update { it.copy(baskets = updated, activeBasketIndex = newActive) }
    }

    private fun selectCategory(id: Long?) {
        _uiState.update { it.copy(selectedCategory = id) }
        viewModelScope.launch {
            val products = if (id == null) {
                productRepo.observeAll()
            } else {
                productRepo.observeByCategory(id)
            }.first()
            _uiState.update { it.copy(products = products) }
        }
    }

    private fun search(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    private fun openCheckout() {
        val state  = _uiState.value
        val basket = state.activeBasket
        if (basket.isEmpty) return

        val config  = state.storeConfig
        val taxRate = config?.primaryTaxRate ?: 0.10
        val taxAmt  = basket.discounted * taxRate
        val breakdown = config?.taxRates?.map { it.label to basket.discounted * it.rate }
            ?: listOf("Tax" to taxAmt)

        val summary = CheckoutSummary(
            basket        = basket,
            taxBreakdown  = breakdown,
            totalTax      = taxAmt,
            finalTotal    = basket.discounted + taxAmt,
            currencySymbol = config?.currencySymbol ?: "$"
        )
        _uiState.update { it.copy(isCheckoutOpen = true, checkoutSummary = summary) }
    }

    private fun closeCheckout() {
        _uiState.update { it.copy(isCheckoutOpen = false) }
    }

    private fun completeSale(paymentType: PaymentType, cashTendered: Double?) {
        val summary = _uiState.value.checkoutSummary ?: return
        viewModelScope.launch {
            try {
                saleRepo.recordSale(
                    basket       = summary.basket,
                    taxAmount    = summary.totalTax,
                    total        = summary.finalTotal,
                    paymentType  = paymentType,
                    cashTendered = cashTendered,
                    staffId      = currentStaff?.id
                )
                // Decrement stock
                summary.basket.items.forEach { item ->
                    productRepo.decrementStock(item.product.id, item.quantity)
                }
                // Clear basket, show success
                val clearedBaskets = _uiState.value.baskets.mapIndexed { idx, basket ->
                    if (idx == _uiState.value.activeBasketIndex)
                        Basket(label = basket.label)
                    else basket
                }
                _uiState.update {
                    it.copy(
                        baskets         = clearedBaskets,
                        isCheckoutOpen  = false,
                        showSuccess     = true
                    )
                }
                emit(RegisterEffect.HapticSuccess)
                emit(RegisterEffect.TriggerConfetti)
            } catch (e: Exception) {
                emit(RegisterEffect.ShowSnack("Sale failed: ${e.message}"))
                emit(RegisterEffect.HapticError)
            }
        }
    }

    private fun dismissSuccess() {
        _uiState.update { it.copy(showSuccess = false, checkoutSummary = null) }
    }

    private fun updateBasket(transform: (Basket) -> Basket) {
        _uiState.update { state ->
            val updated = state.baskets.mapIndexed { idx, basket ->
                if (idx == state.activeBasketIndex) transform(basket) else basket
            }
            state.copy(baskets = updated)
        }
    }

    private fun emit(effect: RegisterEffect) = viewModelScope.launch {
        _effects.emit(effect)
    }
}
