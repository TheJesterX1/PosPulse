package com.pospulse.core.domain.model

import java.time.LocalDateTime
import java.util.UUID

// ─── Core domain models ───────────────────────────────────────────────────────

data class Product(
    val id                  : Long,
    val name                : String,
    val price               : Double,
    val costOfGoods         : Double,
    val sku                 : String,
    val barcode             : String,
    val categoryId          : Long?,
    val categoryName        : String,
    val categoryColor       : Long,
    val categoryIcon        : String,
    val stockQty            : Int,
    val stockAlertThreshold : Int,
    val isAvailable         : Boolean = true
) {
    val isLowStock: Boolean get() = stockQty <= stockAlertThreshold
    val grossMargin: Double get() = if (price > 0) (price - costOfGoods) / price * 100 else 0.0
    val grossProfit: Double get() = price - costOfGoods
}

data class Category(
    val id       : Long,
    val name     : String,
    val iconEmoji: String,
    val colorHex : Long
)

data class StaffMember(
    val id         : Long,
    val name       : String,
    val role       : String,
    val pinHash    : String,
    val avatarColor: Long,
    val isActive   : Boolean = true
)

data class StoreConfig(
    val storeName      : String,
    val logoUri        : String?,
    val currency       : String,
    val currencySymbol : String,
    val taxRates       : List<TaxRate>,
    val receiptFooter  : String,
    val lowStockDefault: Int
) {
    val primaryTaxRate: Double get() = taxRates.firstOrNull()?.rate ?: 0.0
}

data class TaxRate(val label: String, val rate: Double)

// ─── Basket models ────────────────────────────────────────────────────────────

enum class OrderType { DINE_IN, TAKEOUT }

data class BasketItem(
    val id            : String  = UUID.randomUUID().toString(),
    val product       : Product,
    val quantity      : Int,
    val itemDiscount  : Double  = 0.0
) {
    val lineTotal: Double get() = (product.price * quantity) - itemDiscount
}

data class Basket(
    val id             : String    = UUID.randomUUID().toString(),
    val label          : String,
    val orderType      : OrderType = OrderType.TAKEOUT,
    val tableNumber    : String    = "",
    val buzzerNumber   : String    = "",
    val items          : List<BasketItem> = emptyList(),
    val basketDiscount : Double    = 0.0,
    val basketDiscountPct: Double  = 0.0,
    val staffId        : Long?     = null,
    val createdAt      : LocalDateTime = LocalDateTime.now()
) {
    val subtotal   : Double get() = items.sumOf { it.lineTotal }
    val discountAmt: Double get() = basketDiscount + (subtotal * basketDiscountPct / 100.0)
    val discounted : Double get() = (subtotal - discountAmt).coerceAtLeast(0.0)
    val totalItems : Int    get() = items.sumOf { it.quantity }
    val isEmpty    : Boolean get() = items.isEmpty()
}

data class CheckoutSummary(
    val basket         : Basket,
    val taxBreakdown   : List<Pair<String, Double>>,
    val totalTax       : Double,
    val finalTotal     : Double,
    val currencySymbol : String
)

// ─── Analytics models ─────────────────────────────────────────────────────────

data class DailySummary(
    val date        : String,   // yyyy-MM-dd
    val grossRevenue : Double,
    val totalTax    : Double,
    val totalDiscount: Double,
    val orderCount  : Int,
    val dineInCount : Int,
    val takeoutCount: Int
) {
    val netRevenue: Double get() = grossRevenue - totalTax
}

data class TopProduct(
    val name        : String,
    val totalQty    : Int,
    val totalRevenue: Double
)

data class SaleRecord(
    val id          : Long,
    val timestamp   : LocalDateTime,
    val total       : Double,
    val tax         : Double,
    val discount    : Double,
    val paymentType : String,
    val orderType   : OrderType,
    val tableNumber : String?,
    val staffName   : String?,
    val status      : String,
    val items       : List<SaleItemRecord>
)

data class SaleItemRecord(
    val id          : Long,
    val productName : String,
    val unitPrice   : Double,
    val quantity    : Int,
    val lineTotal   : Double,
    val isRefunded  : Boolean,
    val refundedQty : Int
)
