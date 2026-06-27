package com.pospulse.core.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime
import java.time.ZoneOffset

// ─── Type Converters ──────────────────────────────────────────────────────────

class Converters {
    @TypeConverter fun fromTimestamp(v: Long?): LocalDateTime? =
        v?.let { LocalDateTime.ofEpochSecond(it, 0, ZoneOffset.UTC) }
    @TypeConverter fun toTimestamp(d: LocalDateTime?): Long? =
        d?.toEpochSecond(ZoneOffset.UTC)
    @TypeConverter fun fromStringList(v: String): List<String> =
        if (v.isBlank()) emptyList() else v.split("||")
    @TypeConverter fun toStringList(l: List<String>): String =
        l.joinToString("||")
    @TypeConverter fun fromPaymentType(v: PaymentType): String = v.name
    @TypeConverter fun toPaymentType(v: String): PaymentType = PaymentType.valueOf(v)
    @TypeConverter fun fromOrderType(v: OrderType): String = v.name
    @TypeConverter fun toOrderType(v: String): OrderType = OrderType.valueOf(v)
    @TypeConverter fun fromSaleStatus(v: SaleStatus): String = v.name
    @TypeConverter fun toSaleStatus(v: String): SaleStatus = SaleStatus.valueOf(v)
}

// ─── Enums ────────────────────────────────────────────────────────────────────

enum class PaymentType { CASH, CARD, MOBILE_PAY, SPLIT }
enum class OrderType    { DINE_IN, TAKEOUT }
enum class SaleStatus   { COMPLETED, PARTIALLY_REFUNDED, FULLY_REFUNDED, VOIDED }

// ─── Entities ─────────────────────────────────────────────────────────────────

@Entity(tableName = "store_config")
data class StoreConfigEntity(
    @PrimaryKey val id: Int = 1,
    val storeName      : String = "PosPulse Store",
    val logoUri        : String? = null,
    val currency       : String = "USD",
    val currencySymbol : String = "$",
    val taxRates       : List<String> = listOf("Sales Tax:0.10"),
    val receiptFooter  : String = "Thank you for your visit!",
    val lowStockDefault: Int = 5
)

@Entity(tableName = "staff_members")
data class StaffMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name        : String,
    val role        : String = "Cashier",
    val pinHash     : String,
    val avatarColor : Long = 0xFF6366F1,
    val isActive    : Boolean = true,
    val createdAt   : LocalDateTime = LocalDateTime.now()
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name      : String,
    val iconEmoji : String = "📦",
    val colorHex  : Long = 0xFF6366F1
)

@Entity(
    tableName = "products",
    foreignKeys = [ForeignKey(
        entity        = CategoryEntity::class,
        parentColumns = ["id"],
        childColumns  = ["categoryId"],
        onDelete      = ForeignKey.SET_NULL
    )],
    indices = [Index("categoryId"), Index("sku")]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name                : String,
    val price               : Double,
    val costOfGoods         : Double = 0.0,
    val sku                 : String = "",
    val barcode             : String = "",
    val categoryId          : Long?  = null,
    val stockQty            : Int    = 0,
    val stockAlertThreshold : Int    = 5,
    val isAvailable         : Boolean = true,
    val createdAt           : LocalDateTime = LocalDateTime.now(),
    val updatedAt           : LocalDateTime = LocalDateTime.now()
)

@Entity(
    tableName = "sales",
    foreignKeys = [ForeignKey(
        entity        = StaffMemberEntity::class,
        parentColumns = ["id"],
        childColumns  = ["staffId"],
        onDelete      = ForeignKey.SET_NULL
    )],
    indices = [Index("staffId"), Index("timestamp")]
)
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val staffId        : Long?       = null,
    val subtotal       : Double,
    val taxAmount      : Double,
    val discountAmount  : Double,
    val total          : Double,
    val paymentType    : PaymentType,
    val cashTendered   : Double?     = null,
    val changeGiven    : Double?     = null,
    val orderType      : OrderType,
    val tableNumber    : String?     = null,
    val buzzerNumber   : String?     = null,
    val status         : SaleStatus  = SaleStatus.COMPLETED,
    val receiptNote    : String?     = null,
    val timestamp      : LocalDateTime = LocalDateTime.now()
)

@Entity(
    tableName = "sale_items",
    foreignKeys = [
        ForeignKey(SaleEntity::class,    ["id"], ["saleId"],    ForeignKey.CASCADE),
        ForeignKey(ProductEntity::class, ["id"], ["productId"], ForeignKey.SET_NULL)
    ],
    indices = [Index("saleId"), Index("productId")]
)
data class SaleItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saleId         : Long,
    val productId      : Long?,
    val productName    : String,
    val unitPrice      : Double,
    val quantity       : Int,
    val discountAmount  : Double = 0.0,
    val lineTotal      : Double,
    val isRefunded     : Boolean = false,
    val refundedQty    : Int     = 0
)

// ─── Relations ────────────────────────────────────────────────────────────────

data class SaleWithItemsRelation(
    @Embedded val sale: SaleEntity,
    @Relation(
        parentColumn  = "id",
        entityColumn  = "saleId"
    )
    val items: List<SaleItemEntity>
)

// ─── DAOs ─────────────────────────────────────────────────────────────────────

@Dao
interface StoreConfigDao {
    @Query("SELECT * FROM store_config WHERE id = 1")
    fun observe(): Flow<StoreConfigEntity?>

    @Query("SELECT * FROM store_config WHERE id = 1")
    suspend fun get(): StoreConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(config: StoreConfigEntity)
}

@Dao
interface StaffDao {
    @Query("SELECT * FROM staff_members WHERE isActive = 1 ORDER BY name")
    fun observeActive(): Flow<List<StaffMemberEntity>>

    @Query("SELECT * FROM staff_members WHERE id = :id")
    suspend fun getById(id: Long): StaffMemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(staff: StaffMemberEntity): Long

    @Update
    suspend fun update(staff: StaffMemberEntity)

    @Query("UPDATE staff_members SET isActive = 0 WHERE id = :id")
    suspend fun deactivate(id: Long)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY name")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY name")
    suspend fun getAll(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity): Long

    @Delete
    suspend fun delete(category: CategoryEntity)
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE isAvailable = 1 ORDER BY name")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE isAvailable = 1 ORDER BY name")
    suspend fun getAll(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE categoryId = :catId AND isAvailable = 1")
    fun observeByCategory(catId: Long): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE stockQty <= stockAlertThreshold AND isAvailable = 1")
    fun observeLowStock(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE sku = :sku OR barcode = :sku LIMIT 1")
    suspend fun findBySku(sku: String): ProductEntity?

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getById(id: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(product: ProductEntity): Long

    @Query("UPDATE products SET stockQty = stockQty - :qty, updatedAt = :ts WHERE id = :id")
    suspend fun decrementStock(id: Long, qty: Int, ts: LocalDateTime = LocalDateTime.now())

    @Query("UPDATE products SET stockQty = stockQty + :qty, updatedAt = :ts WHERE id = :id")
    suspend fun incrementStock(id: Long, qty: Int, ts: LocalDateTime = LocalDateTime.now())

    @Query("UPDATE products SET stockQty = :qty, updatedAt = :ts WHERE id = :id")
    suspend fun setStock(id: Long, qty: Int, ts: LocalDateTime = LocalDateTime.now())

    @Query("UPDATE products SET isAvailable = 0, updatedAt = :ts WHERE id = :id")
    suspend fun softDelete(id: Long, ts: LocalDateTime = LocalDateTime.now())
}

@Dao
interface SaleDao {
    @Transaction
    @Query("SELECT * FROM sales ORDER BY timestamp DESC LIMIT 200")
    fun observeRecent(): Flow<List<SaleWithItemsRelation>>

    @Transaction
    @Query("""
        SELECT * FROM sales 
        WHERE strftime('%Y-%m-%d', datetime(timestamp / 1, 'unixepoch')) = :date
        ORDER BY timestamp DESC
    """)
    fun observeByDate(date: String): Flow<List<SaleWithItemsRelation>>

    @Query("""
        SELECT
            strftime('%Y-%m-%d', datetime(timestamp / 1, 'unixepoch')) as saleDate,
            SUM(total)          as grossRevenue,
            SUM(taxAmount)      as totalTax,
            SUM(discountAmount) as totalDiscount,
            COUNT(*)            as orderCount,
            SUM(CASE WHEN orderType = 'DINE_IN'  THEN 1 ELSE 0 END) as dineInCount,
            SUM(CASE WHEN orderType = 'TAKEOUT'  THEN 1 ELSE 0 END) as takeoutCount
        FROM sales
        WHERE status != 'VOIDED'
        GROUP BY saleDate
        ORDER BY saleDate DESC
    """)
    fun observeDailySummaries(): Flow<List<DailySummaryRow>>

    @Query("SELECT * FROM sales WHERE id = :id")
    suspend fun getById(id: Long): SaleEntity?

    @Query("SELECT * FROM sale_items WHERE saleId = :saleId")
    suspend fun getItemsForSale(saleId: Long): List<SaleItemEntity>

    @Query("""
        SELECT si.productName as name, SUM(si.quantity) as totalQty, SUM(si.lineTotal) as totalRevenue
        FROM sale_items si
        INNER JOIN sales s ON s.id = si.saleId
        WHERE strftime('%Y-%m-%d', datetime(s.timestamp / 1, 'unixepoch')) = :date
          AND s.status != 'VOIDED'
        GROUP BY si.productId, si.productName
        ORDER BY totalQty DESC
        LIMIT 5
    """)
    suspend fun getTopProductsForDate(date: String): List<TopProductRow>

    @Insert
    suspend fun insertSale(sale: SaleEntity): Long

    @Insert
    suspend fun insertSaleItems(items: List<SaleItemEntity>)

    @Update
    suspend fun updateSale(sale: SaleEntity)

    @Update
    suspend fun updateSaleItem(item: SaleItemEntity)
}

// ─── Query result POJOs ───────────────────────────────────────────────────────

data class DailySummaryRow(
    val saleDate     : String,
    val grossRevenue  : Double,
    val totalTax     : Double,
    val totalDiscount: Double,
    val orderCount   : Int,
    val dineInCount  : Int,
    val takeoutCount : Int
)

data class TopProductRow(
    val name        : String,
    val totalQty    : Int,
    val totalRevenue: Double
)

// ─── Database ─────────────────────────────────────────────────────────────────

@Database(
    entities = [
        StoreConfigEntity::class,
        StaffMemberEntity::class,
        CategoryEntity::class,
        ProductEntity::class,
        SaleEntity::class,
        SaleItemEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class PosPulseDatabase : RoomDatabase() {
    abstract fun storeConfigDao(): StoreConfigDao
    abstract fun staffDao()      : StaffDao
    abstract fun categoryDao()   : CategoryDao
    abstract fun productDao()    : ProductDao
    abstract fun saleDao()       : SaleDao

    companion object {
        const val DB_NAME = "pospulse.db"
    }
}
