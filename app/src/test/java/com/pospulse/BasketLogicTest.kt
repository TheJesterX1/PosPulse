package com.pospulse

import com.pospulse.core.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class BasketLogicTest {

    private fun testProduct(
        id    : Long   = 1L,
        name  : String = "Espresso",
        price : Double = 3.50,
        cost  : Double = 0.80,
        stock : Int    = 100
    ) = Product(
        id                  = id,
        name                = name,
        price               = price,
        costOfGoods         = cost,
        sku                 = "TEST",
        barcode             = "",
        categoryId          = 1L,
        categoryName        = "Drinks",
        categoryColor       = 0xFF6366F1L,
        categoryIcon        = "☕",
        stockQty            = stock,
        stockAlertThreshold = 5
    )

    @Test
    fun `empty basket has zero subtotal`() {
        val basket = Basket(label = "Test")
        assertEquals(0.0, basket.subtotal, 0.001)
        assertTrue(basket.isEmpty)
    }

    @Test
    fun `adding item increases subtotal`() {
        val product = testProduct(price = 3.50)
        val item    = BasketItem(product = product, quantity = 2)
        val basket  = Basket(label = "Test", items = listOf(item))
        assertEquals(7.00, basket.subtotal, 0.001)
    }

    @Test
    fun `flat discount reduces discounted total`() {
        val product = testProduct(price = 10.00)
        val item    = BasketItem(product = product, quantity = 3)
        val basket  = Basket(
            label          = "Test",
            items          = listOf(item),
            basketDiscount = 5.00
        )
        assertEquals(30.00, basket.subtotal, 0.001)
        assertEquals(5.00,  basket.discountAmt, 0.001)
        assertEquals(25.00, basket.discounted, 0.001)
    }

    @Test
    fun `percentage discount is calculated on subtotal`() {
        val product = testProduct(price = 10.00)
        val item    = BasketItem(product = product, quantity = 1)
        val basket  = Basket(
            label             = "Test",
            items             = listOf(item),
            basketDiscountPct = 10.0   // 10%
        )
        assertEquals(10.00, basket.subtotal, 0.001)
        assertEquals(1.00,  basket.discountAmt, 0.001)
        assertEquals(9.00,  basket.discounted, 0.001)
    }

    @Test
    fun `combined flat and pct discount`() {
        val product = testProduct(price = 20.00)
        val item    = BasketItem(product = product, quantity = 1)
        val basket  = Basket(
            label              = "Test",
            items              = listOf(item),
            basketDiscount     = 2.00,   // flat $2
            basketDiscountPct  = 10.0    // 10% of $20 = $2
        )
        assertEquals(20.00, basket.subtotal, 0.001)
        assertEquals(4.00,  basket.discountAmt, 0.001)   // $2 flat + $2 pct
        assertEquals(16.00, basket.discounted, 0.001)
    }

    @Test
    fun `item lineTotal accounts for item discount`() {
        val product = testProduct(price = 5.00)
        val item    = BasketItem(product = product, quantity = 2, itemDiscount = 1.00)
        assertEquals(9.00, item.lineTotal, 0.001) // (5*2) - 1
    }

    @Test
    fun `totalItems sums all quantities`() {
        val p1 = testProduct(id = 1)
        val p2 = testProduct(id = 2, name = "Latte")
        val basket = Basket(
            label = "Test",
            items = listOf(
                BasketItem(product = p1, quantity = 3),
                BasketItem(product = p2, quantity = 2)
            )
        )
        assertEquals(5, basket.totalItems)
    }

    @Test
    fun `discounted cannot go below zero`() {
        val product = testProduct(price = 5.00)
        val item    = BasketItem(product = product, quantity = 1)
        val basket  = Basket(
            label          = "Test",
            items          = listOf(item),
            basketDiscount = 100.00   // Massive discount
        )
        assertEquals(0.0, basket.discounted, 0.001)
    }

    @Test
    fun `product isLowStock flag`() {
        val lowProduct  = testProduct(stock = 3)  // stockAlertThreshold = 5
        val okProduct   = testProduct(stock = 10)
        assertTrue(lowProduct.isLowStock)
        assertFalse(okProduct.isLowStock)
    }

    @Test
    fun `product grossMargin calculation`() {
        val product = testProduct(price = 10.00, cost = 4.00)
        assertEquals(60.0, product.grossMargin, 0.001)   // (10-4)/10 * 100
    }

    @Test
    fun `product grossProfit calculation`() {
        val product = testProduct(price = 5.00, cost = 2.00)
        assertEquals(3.00, product.grossProfit, 0.001)
    }

    @Test
    fun `basket tax calculation`() {
        val product = testProduct(price = 10.00)
        val item    = BasketItem(product = product, quantity = 1)
        val basket  = Basket(label = "Test", items = listOf(item))
        val taxRate = 0.10
        val tax     = basket.discounted * taxRate
        assertEquals(1.00, tax, 0.001)
    }

    @Test
    fun `checkout summary total equals discounted plus tax`() {
        val product  = testProduct(price = 20.00)
        val item     = BasketItem(product = product, quantity = 2)
        val basket   = Basket(label = "Test", items = listOf(item))
        val taxRate  = 0.10
        val taxAmt   = basket.discounted * taxRate
        val total    = basket.discounted + taxAmt
        assertEquals(40.00, basket.discounted, 0.001)
        assertEquals(4.00,  taxAmt, 0.001)
        assertEquals(44.00, total, 0.001)
    }

    @Test
    fun `checkout cash change calculation`() {
        val total   = 13.75
        val tendered = 20.00
        val change  = tendered - total
        assertEquals(6.25, change, 0.001)
    }

    @Test
    fun `basket label defaults correctly`() {
        val basket = Basket(label = "Customer 1")
        assertEquals("Customer 1", basket.label)
    }

    @Test
    fun `adding multiple different products`() {
        val p1   = testProduct(id = 1, price = 3.50)
        val p2   = testProduct(id = 2, price = 5.00)
        val basket = Basket(
            label = "Test",
            items = listOf(
                BasketItem(product = p1, quantity = 2),
                BasketItem(product = p2, quantity = 1)
            )
        )
        assertEquals(12.00, basket.subtotal, 0.001)   // 7.00 + 5.00
        assertEquals(3, basket.totalItems)
    }

    @Test
    fun `daily summary netRevenue excludes tax`() {
        val summary = DailySummary(
            date         = "2025-01-01",
            grossRevenue  = 100.00,
            totalTax     = 10.00,
            totalDiscount= 0.00,
            orderCount   = 5,
            dineInCount  = 3,
            takeoutCount = 2
        )
        assertEquals(90.00, summary.netRevenue, 0.001)
    }
}
