package com.pospulse.core.data.repository

import com.pospulse.core.data.db.*
import com.pospulse.core.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

// ─── ProductRepository ────────────────────────────────────────────────────────

interface ProductRepository {
    fun observeAll(): Flow<List<Product>>
    fun observeByCategory(catId: Long): Flow<List<Product>>
    fun observeLowStock(): Flow<List<Product>>
    fun observeCategories(): Flow<List<Category>>
    suspend fun getCategories(): List<Category>
    suspend fun findBySku(sku: String): Product?
    suspend fun upsert(entity: ProductEntity): Long
    suspend fun softDelete(id: Long)
    suspend fun decrementStock(id: Long, qty: Int)
    suspend fun incrementStock(id: Long, qty: Int)
    suspend fun setStock(id: Long, qty: Int)
    suspend fun upsertCategory(entity: CategoryEntity): Long
}

@Singleton
class ProductRepositoryImpl @Inject constructor(
    private val productDao : ProductDao,
    private val categoryDao: CategoryDao
) : ProductRepository {

    private var catCache: Map<Long, CategoryEntity> = emptyMap()

    override fun observeCategories(): Flow<List<Category>> =
        categoryDao.observeAll().map { list ->
            catCache = list.associateBy { it.id }
            list.map { it.toDomain() }
        }

    override fun observeAll(): Flow<List<Product>> =
        combine(productDao.observeAll(), categoryDao.observeAll()) { products, cats ->
            val catMap = cats.associateBy { it.id }
            products.map { it.toDomain(catMap[it.categoryId]) }
        }

    override fun observeByCategory(catId: Long): Flow<List<Product>> =
        combine(productDao.observeByCategory(catId), categoryDao.observeAll()) { products, cats ->
            val catMap = cats.associateBy { it.id }
            products.map { it.toDomain(catMap[it.categoryId]) }
        }

    override fun observeLowStock(): Flow<List<Product>> =
        combine(productDao.observeLowStock(), categoryDao.observeAll()) { products, cats ->
            val catMap = cats.associateBy { it.id }
            products.map { it.toDomain(catMap[it.categoryId]) }
        }

    override suspend fun getCategories(): List<Category> =
        categoryDao.getAll().map { it.toDomain() }

    override suspend fun findBySku(sku: String): Product? =
        productDao.findBySku(sku)?.toDomain(catCache[productDao.findBySku(sku)?.categoryId])

    override suspend fun upsert(entity: ProductEntity): Long =
        productDao.upsert(entity)

    override suspend fun softDelete(id: Long) = productDao.softDelete(id)

    override suspend fun decrementStock(id: Long, qty: Int) =
        productDao.decrementStock(id, qty)

    override suspend fun incrementStock(id: Long, qty: Int) =
        productDao.incrementStock(id, qty)

    override suspend fun setStock(id: Long, qty: Int) =
        productDao.setStock(id, qty)

    override suspend fun upsertCategory(entity: CategoryEntity): Long =
        categoryDao.upsert(entity)

    // ── Mappers ───────────────────────────────────────────────────────────────

    private fun ProductEntity.toDomain(cat: CategoryEntity?): Product = Product(
        id                  = id,
        name                = name,
        price               = price,
        costOfGoods         = costOfGoods,
        sku                 = sku,
        barcode             = barcode,
        categoryId          = categoryId,
        categoryName        = cat?.name     ?: "General",
        categoryColor       = cat?.colorHex ?: 0xFF6366F1L,
        categoryIcon        = cat?.iconEmoji ?: "📦",
        stockQty            = stockQty,
        stockAlertThreshold = stockAlertThreshold,
        isAvailable         = isAvailable
    )

    private fun CategoryEntity.toDomain(): Category = Category(id, name, iconEmoji, colorHex)
}

// ─── SaleRepository ───────────────────────────────────────────────────────────

interface SaleRepository {
    suspend fun recordSale(
        basket      : Basket,
        taxAmount   : Double,
        total       : Double,
        paymentType : PaymentType,
        cashTendered: Double?,
        staffId     : Long?
    ): Long

    suspend fun processRefund(saleId: Long, refundItems: List<Pair<Long, Int>>)
    suspend fun voidSale(saleId: Long)
    suspend fun getSaleById(id: Long): SaleRecord?

    fun observeRecent(): Flow<List<SaleRecord>>
    fun observeByDate(date: String): Flow<List<SaleRecord>>
    fun observeDailySummaries(): Flow<List<DailySummary>>
    suspend fun getTopProductsForDate(date: String): List<TopProduct>
}

@Singleton
class SaleRepositoryImpl @Inject constructor(
    private val saleDao   : SaleDao,
    private val productDao: ProductDao,
    private val staffDao  : StaffDao
) : SaleRepository {

    override suspend fun recordSale(
        basket      : Basket,
        taxAmount   : Double,
        total       : Double,
        paymentType : PaymentType,
        cashTendered: Double?,
        staffId     : Long?
    ): Long {
        val orderType = when (basket.orderType) {
            OrderType.DINE_IN  -> com.pospulse.core.data.db.OrderType.DINE_IN
            OrderType.TAKEOUT  -> com.pospulse.core.data.db.OrderType.TAKEOUT
        }
        val entity = SaleEntity(
            staffId        = staffId,
            subtotal       = basket.discounted,
            taxAmount      = taxAmount,
            discountAmount  = basket.discountAmt,
            total          = total,
            paymentType    = paymentType,
            cashTendered   = cashTendered,
            changeGiven    = cashTendered?.minus(total)?.coerceAtLeast(0.0),
            orderType      = orderType,
            tableNumber    = basket.tableNumber.ifBlank { null },
            buzzerNumber   = basket.buzzerNumber.ifBlank { null }
        )
        val saleId = saleDao.insertSale(entity)
        val items = basket.items.map { item ->
            SaleItemEntity(
                saleId        = saleId,
                productId     = item.product.id,
                productName   = item.product.name,
                unitPrice     = item.product.price,
                quantity      = item.quantity,
                discountAmount = item.itemDiscount,
                lineTotal     = item.lineTotal
            )
        }
        saleDao.insertSaleItems(items)
        return saleId
    }

    override suspend fun processRefund(saleId: Long, refundItems: List<Pair<Long, Int>>) {
        val sale = saleDao.getById(saleId) ?: return
        val allItems = saleDao.getItemsForSale(saleId)

        refundItems.forEach { (itemId, qty) ->
            val item = allItems.find { it.id == itemId } ?: return@forEach
            val newRefunded = item.refundedQty + qty
            val fullyDone   = newRefunded >= item.quantity
            saleDao.updateSaleItem(item.copy(refundedQty = newRefunded, isRefunded = fullyDone))
            item.productId?.let { productDao.incrementStock(it, qty) }
        }

        val refreshed = saleDao.getItemsForSale(saleId)
        val allRefunded = refreshed.all { it.refundedQty >= it.quantity }
        val newStatus = if (allRefunded) SaleStatus.FULLY_REFUNDED else SaleStatus.PARTIALLY_REFUNDED
        saleDao.updateSale(sale.copy(status = newStatus))
    }

    override suspend fun voidSale(saleId: Long) {
        val sale  = saleDao.getById(saleId) ?: return
        val items = saleDao.getItemsForSale(saleId)
        items.forEach { it.productId?.let { id -> productDao.incrementStock(id, it.quantity) } }
        saleDao.updateSale(sale.copy(status = SaleStatus.VOIDED))
    }

    override suspend fun getSaleById(id: Long): SaleRecord? {
        val sale  = saleDao.getById(id) ?: return null
        val items = saleDao.getItemsForSale(id)
        val staff = sale.staffId?.let { staffDao.getById(it) }
        return sale.toDomain(items, staff?.name)
    }

    override fun observeRecent(): Flow<List<SaleRecord>> =
        saleDao.observeRecent().map { list ->
            list.map { it.toDomain() }
        }

    override fun observeByDate(date: String): Flow<List<SaleRecord>> =
        saleDao.observeByDate(date).map { list -> list.map { it.toDomain() } }

    override fun observeDailySummaries(): Flow<List<DailySummary>> =
        saleDao.observeDailySummaries().map { list ->
            list.map { row ->
                DailySummary(
                    date         = row.saleDate,
                    grossRevenue  = row.grossRevenue,
                    totalTax     = row.totalTax,
                    totalDiscount= row.totalDiscount,
                    orderCount   = row.orderCount,
                    dineInCount  = row.dineInCount,
                    takeoutCount = row.takeoutCount
                )
            }
        }

    override suspend fun getTopProductsForDate(date: String): List<TopProduct> =
        saleDao.getTopProductsForDate(date).map {
            TopProduct(it.name, it.totalQty, it.totalRevenue)
        }

    // ── Mappers ───────────────────────────────────────────────────────────────

    private fun SaleWithItemsRelation.toDomain(): SaleRecord =
        sale.toDomain(items, null)

    private fun SaleEntity.toDomain(
        items    : List<SaleItemEntity>,
        staffName: String?
    ): SaleRecord = SaleRecord(
        id          = id,
        timestamp   = timestamp,
        total       = total,
        tax         = taxAmount,
        discount    = discountAmount,
        paymentType = paymentType.name,
        orderType   = when (orderType) {
            com.pospulse.core.data.db.OrderType.DINE_IN  -> OrderType.DINE_IN
            com.pospulse.core.data.db.OrderType.TAKEOUT  -> OrderType.TAKEOUT
        },
        tableNumber = tableNumber,
        staffName   = staffName,
        status      = status.name,
        items       = items.map { it.toDomain() }
    )

    private fun SaleItemEntity.toDomain() = SaleItemRecord(
        id          = id,
        productName = productName,
        unitPrice   = unitPrice,
        quantity    = quantity,
        lineTotal   = lineTotal,
        isRefunded  = isRefunded,
        refundedQty = refundedQty
    )
}

// ─── StoreRepository ──────────────────────────────────────────────────────────

interface StoreRepository {
    fun observe(): Flow<StoreConfig?>
    suspend fun get(): StoreConfig?
    suspend fun save(config: StoreConfigEntity)
}

@Singleton
class StoreRepositoryImpl @Inject constructor(
    private val dao: StoreConfigDao
) : StoreRepository {
    override fun observe(): Flow<StoreConfig?> = dao.observe().map { it?.toDomain() }
    override suspend fun get(): StoreConfig? = dao.get()?.toDomain()
    override suspend fun save(config: StoreConfigEntity) = dao.save(config)

    private fun StoreConfigEntity.toDomain(): StoreConfig {
        val rates = taxRates.mapNotNull { raw ->
            val parts = raw.split(":")
            if (parts.size == 2) TaxRate(parts[0], parts[1].toDoubleOrNull() ?: 0.0)
            else null
        }
        return StoreConfig(storeName, logoUri, currency, currencySymbol, rates, receiptFooter, lowStockDefault)
    }
}

// ─── StaffRepository ──────────────────────────────────────────────────────────

interface StaffRepository {
    fun observeActive(): Flow<List<StaffMember>>
    suspend fun getById(id: Long): StaffMember?
    suspend fun upsert(entity: StaffMemberEntity): Long
    suspend fun deactivate(id: Long)
    suspend fun verifyPin(staffId: Long, pin: String): Boolean
}

@Singleton
class StaffRepositoryImpl @Inject constructor(
    private val dao: StaffDao
) : StaffRepository {
    override fun observeActive(): Flow<List<StaffMember>> =
        dao.observeActive().map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: Long): StaffMember? = dao.getById(id)?.toDomain()

    override suspend fun upsert(entity: StaffMemberEntity): Long = dao.upsert(entity)

    override suspend fun deactivate(id: Long) = dao.deactivate(id)

    override suspend fun verifyPin(staffId: Long, pin: String): Boolean {
        val staff = dao.getById(staffId) ?: return false
        return try {
            org.mindrot.jbcrypt.BCrypt.checkpw(pin, staff.pinHash)
        } catch (e: Exception) {
            // Fallback for plain PINs (seed data)
            pin == staff.pinHash
        }
    }

    private fun StaffMemberEntity.toDomain() =
        StaffMember(id, name, role, pinHash, avatarColor, isActive)
}
