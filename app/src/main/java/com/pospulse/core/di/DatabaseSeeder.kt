package com.pospulse.core.di

import android.content.Context
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.pospulse.core.data.db.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.mindrot.jbcrypt.BCrypt

class DatabaseSeeder(private val context: Context) : RoomDatabase.Callback() {

    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        // Seed runs once on first install
        CoroutineScope(Dispatchers.IO).launch {
            seedDatabase(db)
        }
    }

    private fun seedDatabase(db: SupportSQLiteDatabase) {
        // ── Store config ──────────────────────────────────────────────────────
        db.execSQL("""
            INSERT INTO store_config (id, storeName, currency, currencySymbol, taxRates, receiptFooter, lowStockDefault)
            VALUES (1, 'PosPulse Café', 'USD', '$', 'Sales Tax:0.10', 'Thank you for your visit! ☕', 5)
        """)

        // ── Categories ────────────────────────────────────────────────────────
        val categories = listOf(
            Triple("☕", "Drinks",  0xFF2563EBL),
            Triple("🍔", "Food",    0xFF059669L),
            Triple("🥐", "Bakery",  0xFFD97706L),
            Triple("🛍️", "Retail", 0xFF7C3AEDL),
            Triple("💻", "Tech",    0xFF6366F1L)
        )
        categories.forEachIndexed { i, (icon, name, color) ->
            db.execSQL(
                "INSERT INTO categories (id, name, iconEmoji, colorHex) VALUES (${i+1}, ?, ?, ?)",
                arrayOf(name, icon, color)
            )
        }

        // ── Products ──────────────────────────────────────────────────────────
        val products = listOf(
            // id, name, price, cost, categoryId, stock, alert, sku
            arrayOf(1,  "Espresso",         3.50, 0.80, 1, 100, 10, "ESP001"),
            arrayOf(2,  "Cappuccino",        4.50, 1.20, 1, 80,  10, "CAP001"),
            arrayOf(3,  "Flat White",        4.50, 1.30, 1, 80,  10, "FLW001"),
            arrayOf(4,  "Latte",             5.00, 1.40, 1, 80,  10, "LAT001"),
            arrayOf(5,  "Cold Brew",         5.50, 1.50, 1, 40,  10, "COL001"),
            arrayOf(6,  "Mineral Water",     2.00, 0.30, 1, 200, 20, "WAT001"),
            arrayOf(7,  "Orange Juice",      3.50, 0.80, 1, 8,   10, "OJ001"),
            arrayOf(8,  "Avocado Toast",     8.00, 2.50, 2, 15,  5,  "AVO001"),
            arrayOf(9,  "Club Sandwich",     9.50, 3.00, 2, 12,  5,  "SND001"),
            arrayOf(10, "Caesar Salad",     10.00, 3.50, 2, 10,  5,  "SAL001"),
            arrayOf(11, "Breakfast Burrito", 9.00, 2.80, 2, 8,   5,  "BUR001"),
            arrayOf(12, "Croissant",         3.50, 0.90, 3, 4,   5,  "CRO001"),
            arrayOf(13, "Blueberry Muffin",  3.00, 0.75, 3, 20,  5,  "MUF001"),
            arrayOf(14, "Cinnamon Roll",     4.00, 1.00, 3, 15,  5,  "CIN001"),
            arrayOf(15, "Banana Bread",      3.50, 0.85, 3, 10,  5,  "BAN001"),
            arrayOf(16, "Tote Bag",         25.00, 8.00, 4, 3,   3,  "TOT001"),
            arrayOf(17, "T-Shirt S/M/L",    30.00, 9.00, 4, 10,  3,  "TSH001"),
            arrayOf(18, "USB-C Hub",        45.00,18.00, 5, 7,   3,  "USB001"),
            arrayOf(19, "Phone Stand",      15.00, 4.00, 5, 2,   3,  "STD001"),
            arrayOf(20, "Screen Cleaner",    6.00, 1.50, 5, 25,  5,  "SCR001")
        )
        val now = System.currentTimeMillis() / 1000
        products.forEach { p ->
            db.execSQL("""
                INSERT INTO products (id, name, price, costOfGoods, categoryId, stockQty, stockAlertThreshold, sku, isAvailable, createdAt, updatedAt)
                VALUES (${p[0]}, ?, ${p[2]}, ${p[3]}, ${p[4]}, ${p[5]}, ${p[6]}, ?, 1, $now, $now)
            """, arrayOf(p[1], p[7]))
        }

        // ── Staff ─────────────────────────────────────────────────────────────
        // Hashing PINs with BCrypt
        val staffList = listOf(
            Triple("Alex",   "Manager", "1234"),
            Triple("Jordan", "Cashier", "5678"),
            Triple("Riley",  "Cashier", "9012")
        )
        val colors = listOf(0xFF6366F1L, 0xFF10B981L, 0xFF06B6D4L)
        staffList.forEachIndexed { i, (name, role, pin) ->
            val hash = try { BCrypt.hashpw(pin, BCrypt.gensalt(10)) } catch (e: Exception) { pin }
            db.execSQL("""
                INSERT INTO staff_members (id, name, role, pinHash, avatarColor, isActive, createdAt)
                VALUES (${i+1}, ?, ?, ?, ${colors[i]}, 1, $now)
            """, arrayOf(name, role, hash))
        }
    }
}
