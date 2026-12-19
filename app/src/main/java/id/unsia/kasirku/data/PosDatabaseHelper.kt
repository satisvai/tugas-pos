package id.unsia.kasirku.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import id.unsia.kasirku.model.AppliedFee
import id.unsia.kasirku.model.CartItem
import id.unsia.kasirku.model.Category
import id.unsia.kasirku.model.DiscountConfig
import id.unsia.kasirku.model.Product
import id.unsia.kasirku.model.StockMovement
import id.unsia.kasirku.model.TaxChargeConfig
import id.unsia.kasirku.model.TopProductStat
import id.unsia.kasirku.model.Transaction
import id.unsia.kasirku.util.PosLogger

class PosDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_CATEGORIES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_PRODUCTS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                sku TEXT NOT NULL,
                name TEXT NOT NULL,
                category TEXT NOT NULL,
                cost_price INTEGER NOT NULL,
                price INTEGER NOT NULL,
                stock INTEGER NOT NULL,
                min_stock INTEGER NOT NULL DEFAULT 5,
                default_discount_percent INTEGER NOT NULL DEFAULT 0,
                image_path TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_TRANSACTIONS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                invoice_number TEXT NOT NULL,
                timestamp INTEGER NOT NULL,
                payment_method TEXT NOT NULL,
                subtotal INTEGER NOT NULL,
                item_discount_total INTEGER NOT NULL DEFAULT 0,
                discount_percent INTEGER NOT NULL DEFAULT 0,
                discount_amount INTEGER NOT NULL DEFAULT 0,
                discount_label TEXT NOT NULL DEFAULT '',
                charge_total INTEGER NOT NULL DEFAULT 0,
                tax_amount INTEGER NOT NULL DEFAULT 0,
                grand_total INTEGER NOT NULL,
                paid_amount INTEGER NOT NULL,
                change_amount INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_TRANSACTION_ITEMS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                transaction_id INTEGER NOT NULL,
                product_id INTEGER NOT NULL,
                product_name TEXT NOT NULL,
                product_category TEXT NOT NULL,
                unit_cost_price INTEGER NOT NULL DEFAULT 0,
                unit_price INTEGER NOT NULL,
                quantity INTEGER NOT NULL,
                discount_type TEXT NOT NULL DEFAULT 'NONE',
                discount_value INTEGER NOT NULL DEFAULT 0,
                discount_label TEXT NOT NULL DEFAULT '',
                FOREIGN KEY(transaction_id) REFERENCES $TABLE_TRANSACTIONS(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_TRANSACTION_FEES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                transaction_id INTEGER NOT NULL,
                name TEXT NOT NULL,
                category TEXT NOT NULL,
                rate_label TEXT NOT NULL,
                amount INTEGER NOT NULL,
                is_inclusive INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(transaction_id) REFERENCES $TABLE_TRANSACTIONS(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_STOCK_MOVEMENTS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                product_id INTEGER NOT NULL,
                product_name TEXT NOT NULL,
                type TEXT NOT NULL,
                quantity_delta INTEGER NOT NULL,
                stock_before INTEGER NOT NULL,
                stock_after INTEGER NOT NULL,
                unit_cost INTEGER NOT NULL DEFAULT 0,
                note TEXT NOT NULL,
                timestamp INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_TAX_CONFIGS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                category TEXT NOT NULL,
                value_type TEXT NOT NULL,
                value REAL NOT NULL,
                is_inclusive INTEGER NOT NULL DEFAULT 0,
                is_enabled INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_DISCOUNT_CONFIGS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                value_type TEXT NOT NULL,
                value INTEGER NOT NULL,
                scope TEXT NOT NULL,
                is_enabled INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )

        seedDefaultCategories(db)
        seedDefaultProducts(db)
        seedDefaultTaxConfigs(db)
        seedDefaultDiscountConfigs(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_DISCOUNT_CONFIGS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_TAX_CONFIGS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_STOCK_MOVEMENTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_TRANSACTION_FEES")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_TRANSACTION_ITEMS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_TRANSACTIONS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PRODUCTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CATEGORIES")
        onCreate(db)
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    private fun seedDefaultCategories(db: SQLiteDatabase) {
        val defaults = listOf("Kopi", "Minuman", "Makanan", "Snack")
        defaults.forEach { name ->
            val values = ContentValues().apply { put("name", name) }
            db.insert(TABLE_CATEGORIES, null, values)
        }
    }

    private fun seedDefaultProducts(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        val defaults = listOf(
            Product(sku = "KPI-001", name = "Kopi Susu Gula Aren", category = "Kopi", costPrice = 11000, price = 22000, stock = 28, minStock = 5, imagePath = "res:prod_kopi_susu"),
            Product(sku = "KPI-002", name = "Americano Iced", category = "Kopi", costPrice = 8000, price = 18000, stock = 24, minStock = 5, imagePath = "res:prod_americano"),
            Product(sku = "KPI-003", name = "Caffe Latte", category = "Kopi", costPrice = 12000, price = 24000, stock = 18, minStock = 5, imagePath = "res:prod_caffe_latte"),
            Product(sku = "NON-001", name = "Matcha Latte", category = "Minuman", costPrice = 13500, price = 25000, stock = 4, minStock = 5, imagePath = "res:prod_matcha_latte"),
            Product(sku = "NON-002", name = "Chocolate Hazelnut", category = "Minuman", costPrice = 12000, price = 23000, stock = 16, minStock = 5, imagePath = "res:prod_choco_hazelnut"),
            Product(sku = "NON-003", name = "Es Teh Leci", category = "Minuman", costPrice = 7000, price = 16000, stock = 30, minStock = 5, imagePath = "res:prod_es_teh_leci"),
            Product(sku = "MKN-001", name = "Croissant Butter", category = "Makanan", costPrice = 10500, price = 20000, stock = 3, minStock = 5, imagePath = "res:prod_croissant"),
            Product(sku = "MKN-002", name = "Roti Bakar Coklat", category = "Makanan", costPrice = 9500, price = 19000, stock = 15, minStock = 5, imagePath = "res:prod_roti_bakar"),
            Product(sku = "SNK-001", name = "Kentang Goreng", category = "Snack", costPrice = 8000, price = 17000, stock = 20, minStock = 5, imagePath = "res:prod_kentang_goreng"),
            Product(sku = "SNK-002", name = "Dimsum Ayam 4 pcs", category = "Snack", costPrice = 11500, price = 21000, stock = 12, minStock = 5, imagePath = "res:prod_dimsum_ayam")
        )

        defaults.forEach { product ->
            val values = ContentValues().apply {
                put("sku", product.sku)
                put("name", product.name)
                put("category", product.category)
                put("cost_price", product.costPrice)
                put("price", product.price)
                put("stock", product.stock)
                put("min_stock", product.minStock)
                put("default_discount_percent", product.defaultDiscountPercent)
                put("image_path", product.imagePath)
            }
            val id = db.insert(TABLE_PRODUCTS, null, values)
            insertMovementInternal(
                db = db,
                productId = id,
                productName = product.name,
                type = StockMovement.TYPE_IN,
                quantityDelta = product.stock,
                stockBefore = 0,
                stockAfter = product.stock,
                unitCost = product.costPrice,
                note = "Stok awal produk",
                timestamp = now
            )
        }
    }

    private fun seedDefaultTaxConfigs(db: SQLiteDatabase) {
        val defaults = listOf(
            TaxChargeConfig(
                name = "PBJT / PB1 Restoran",
                category = TaxChargeConfig.CATEGORY_TAX,
                valueType = TaxChargeConfig.VALUE_PERCENT,
                value = 10.0,
                isInclusive = false,
                isEnabled = true
            ),
            TaxChargeConfig(
                name = "Service Charge",
                category = TaxChargeConfig.CATEGORY_CHARGE,
                valueType = TaxChargeConfig.VALUE_PERCENT,
                value = 5.0,
                isInclusive = false,
                isEnabled = false
            ),
            TaxChargeConfig(
                name = "PPN (Retail)",
                category = TaxChargeConfig.CATEGORY_TAX,
                valueType = TaxChargeConfig.VALUE_PERCENT,
                value = 11.0,
                isInclusive = false,
                isEnabled = false
            ),
            TaxChargeConfig(
                name = "Biaya Kemasan",
                category = TaxChargeConfig.CATEGORY_CHARGE,
                valueType = TaxChargeConfig.VALUE_FIXED,
                value = 2000.0,
                isInclusive = false,
                isEnabled = false
            )
        )

        defaults.forEach { cfg ->
            val values = ContentValues().apply {
                put("name", cfg.name)
                put("category", cfg.category)
                put("value_type", cfg.valueType)
                put("value", cfg.value)
                put("is_inclusive", if (cfg.isInclusive) 1 else 0)
                put("is_enabled", if (cfg.isEnabled) 1 else 0)
            }
            db.insert(TABLE_TAX_CONFIGS, null, values)
        }
    }

    private fun seedDefaultDiscountConfigs(db: SQLiteDatabase) {
        val defaults = listOf(
            DiscountConfig(name = "Member 5%", valueType = DiscountConfig.VALUE_PERCENT, value = 5L, scope = DiscountConfig.SCOPE_TRANSACTION, isEnabled = true),
            DiscountConfig(name = "Promo 10%", valueType = DiscountConfig.VALUE_PERCENT, value = 10L, scope = DiscountConfig.SCOPE_BOTH, isEnabled = true),
            DiscountConfig(name = "Happy Hour 15%", valueType = DiscountConfig.VALUE_PERCENT, value = 15L, scope = DiscountConfig.SCOPE_ITEM, isEnabled = true),
            DiscountConfig(name = "Potongan Rp 5.000", valueType = DiscountConfig.VALUE_FIXED, value = 5000L, scope = DiscountConfig.SCOPE_BOTH, isEnabled = true)
        )

        defaults.forEach { disc ->
            val values = ContentValues().apply {
                put("name", disc.name)
                put("value_type", disc.valueType)
                put("value", disc.value)
                put("scope", disc.scope)
                put("is_enabled", if (disc.isEnabled) 1 else 0)
            }
            db.insert(TABLE_DISCOUNT_CONFIGS, null, values)
        }
    }

    fun getAllCategories(): List<Category> {
        val list = mutableListOf<Category>()
        val sql = """
            SELECT c.id, c.name, COUNT(p.id) AS product_count
            FROM $TABLE_CATEGORIES c
            LEFT JOIN $TABLE_PRODUCTS p ON LOWER(p.category) = LOWER(c.name)
            GROUP BY c.id, c.name
            ORDER BY c.name ASC
        """.trimIndent()
        val cursor = readableDatabase.rawQuery(sql, null)
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    Category(
                        id = it.getLong(0),
                        name = it.getString(1),
                        productCount = it.getInt(2)
                    )
                )
            }
        }
        return list
    }

    fun insertCategory(name: String): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        val values = ContentValues().apply { put("name", trimmed) }
        val id = writableDatabase.insertWithOnConflict(
            TABLE_CATEGORIES,
            null,
            values,
            SQLiteDatabase.CONFLICT_IGNORE
        )
        PosLogger.i("Inserted category '$trimmed' id=$id")
        return id
    }

    fun renameCategory(categoryId: Long, oldName: String, newName: String): Boolean {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return false
        val db = writableDatabase
        db.beginTransaction()
        try {
            val catValues = ContentValues().apply { put("name", trimmed) }
            val updated = db.updateWithOnConflict(
                TABLE_CATEGORIES,
                catValues,
                "id = ?",
                arrayOf(categoryId.toString()),
                SQLiteDatabase.CONFLICT_IGNORE
            )
            if (updated <= 0) return false

            val prodValues = ContentValues().apply { put("category", trimmed) }
            db.update(TABLE_PRODUCTS, prodValues, "LOWER(category) = LOWER(?)", arrayOf(oldName))
            db.setTransactionSuccessful()
            PosLogger.i("Renamed category '$oldName' -> '$trimmed'")
            return true
        } finally {
            db.endTransaction()
        }
    }

    fun deleteCategory(categoryId: Long, categoryName: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_CATEGORIES, "id = ?", arrayOf(categoryId.toString()))
            val prodValues = ContentValues().apply { put("category", "Umum") }
            db.update(TABLE_PRODUCTS, prodValues, "LOWER(category) = LOWER(?)", arrayOf(categoryName))
            db.setTransactionSuccessful()
            PosLogger.w("Deleted category '$categoryName'")
        } finally {
            db.endTransaction()
        }
    }

    fun getAllProducts(): List<Product> {
        val result = mutableListOf<Product>()
        val cursor = readableDatabase.query(
            TABLE_PRODUCTS,
            null,
            null,
            null,
            null,
            null,
            "category ASC, name ASC"
        )
        cursor.use {
            while (it.moveToNext()) {
                result.add(readProduct(it))
            }
        }
        return result
    }

    fun getProductById(productId: Long): Product? {
        val cursor = readableDatabase.query(
            TABLE_PRODUCTS,
            null,
            "id = ?",
            arrayOf(productId.toString()),
            null,
            null,
            null
        )
        cursor.use {
            if (it.moveToFirst()) return readProduct(it)
        }
        return null
    }

    private fun readProduct(cursor: Cursor): Product {
        return Product(
            id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
            sku = cursor.getString(cursor.getColumnIndexOrThrow("sku")),
            name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
            category = cursor.getString(cursor.getColumnIndexOrThrow("category")),
            costPrice = cursor.getLong(cursor.getColumnIndexOrThrow("cost_price")),
            price = cursor.getLong(cursor.getColumnIndexOrThrow("price")),
            stock = cursor.getInt(cursor.getColumnIndexOrThrow("stock")),
            minStock = cursor.getInt(cursor.getColumnIndexOrThrow("min_stock")),
            defaultDiscountPercent = cursor.getInt(cursor.getColumnIndexOrThrow("default_discount_percent")),
            imagePath = cursor.getString(cursor.getColumnIndexOrThrow("image_path"))
        )
    }

    fun insertProduct(product: Product): Long {
        val db = writableDatabase
        db.beginTransaction()
        try {
            ensureCategoryExists(db, product.category)
            val skuValue = product.sku.ifBlank { generateSku(product.category) }
            val values = ContentValues().apply {
                put("sku", skuValue)
                put("name", product.name)
                put("category", product.category)
                put("cost_price", product.costPrice)
                put("price", product.price)
                put("stock", product.stock)
                put("min_stock", product.minStock)
                put("default_discount_percent", product.defaultDiscountPercent.coerceIn(0, 100))
                put("image_path", product.imagePath)
            }
            val id = db.insert(TABLE_PRODUCTS, null, values)
            if (product.stock > 0) {
                insertMovementInternal(
                    db = db,
                    productId = id,
                    productName = product.name,
                    type = StockMovement.TYPE_IN,
                    quantityDelta = product.stock,
                    stockBefore = 0,
                    stockAfter = product.stock,
                    unitCost = product.costPrice,
                    note = "Stok awal produk baru",
                    timestamp = System.currentTimeMillis()
                )
            }
            db.setTransactionSuccessful()
            return id
        } finally {
            db.endTransaction()
        }
    }

    fun updateProduct(product: Product) {
        ensureCategoryExists(writableDatabase, product.category)
        val values = ContentValues().apply {
            put("sku", product.sku.ifBlank { generateSku(product.category) })
            put("name", product.name)
            put("category", product.category)
            put("cost_price", product.costPrice)
            put("price", product.price)
            put("min_stock", product.minStock)
            put("default_discount_percent", product.defaultDiscountPercent.coerceIn(0, 100))
            put("image_path", product.imagePath)
        }
        writableDatabase.update(TABLE_PRODUCTS, values, "id = ?", arrayOf(product.id.toString()))
    }

    private fun ensureCategoryExists(db: SQLiteDatabase, categoryName: String) {
        val trimmed = categoryName.trim()
        if (trimmed.isEmpty()) return
        val values = ContentValues().apply { put("name", trimmed) }
        db.insertWithOnConflict(TABLE_CATEGORIES, null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun deleteProduct(productId: Long) {
        writableDatabase.delete(TABLE_PRODUCTS, "id = ?", arrayOf(productId.toString()))
    }

    fun getAllTaxConfigs(): List<TaxChargeConfig> {
        val list = mutableListOf<TaxChargeConfig>()
        val cursor = readableDatabase.query(
            TABLE_TAX_CONFIGS,
            null,
            null,
            null,
            null,
            null,
            "category ASC, id ASC"
        )
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    TaxChargeConfig(
                        id = it.getLong(it.getColumnIndexOrThrow("id")),
                        name = it.getString(it.getColumnIndexOrThrow("name")),
                        category = it.getString(it.getColumnIndexOrThrow("category")),
                        valueType = it.getString(it.getColumnIndexOrThrow("value_type")),
                        value = it.getDouble(it.getColumnIndexOrThrow("value")),
                        isInclusive = it.getInt(it.getColumnIndexOrThrow("is_inclusive")) == 1,
                        isEnabled = it.getInt(it.getColumnIndexOrThrow("is_enabled")) == 1
                    )
                )
            }
        }
        return list
    }

    fun getEnabledTaxConfigs(): List<TaxChargeConfig> {
        return getAllTaxConfigs().filter { it.isEnabled }
    }

    fun insertTaxConfig(config: TaxChargeConfig): Long {
        val values = ContentValues().apply {
            put("name", config.name.trim())
            put("category", config.category)
            put("value_type", config.valueType)
            put("value", config.value)
            put("is_inclusive", if (config.isInclusive) 1 else 0)
            put("is_enabled", if (config.isEnabled) 1 else 0)
        }
        val id = writableDatabase.insert(TABLE_TAX_CONFIGS, null, values)
        PosLogger.i("Added tax/charge config '${config.name}' (${config.rateLabel})")
        return id
    }

    fun setTaxConfigEnabled(id: Long, enabled: Boolean) {
        val values = ContentValues().apply {
            put("is_enabled", if (enabled) 1 else 0)
        }
        writableDatabase.update(TABLE_TAX_CONFIGS, values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteTaxConfig(id: Long) {
        writableDatabase.delete(TABLE_TAX_CONFIGS, "id = ?", arrayOf(id.toString()))
    }

    fun getAllDiscountConfigs(): List<DiscountConfig> {
        val list = mutableListOf<DiscountConfig>()
        val cursor = readableDatabase.query(
            TABLE_DISCOUNT_CONFIGS,
            null,
            null,
            null,
            null,
            null,
            "id DESC"
        )
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    DiscountConfig(
                        id = it.getLong(it.getColumnIndexOrThrow("id")),
                        name = it.getString(it.getColumnIndexOrThrow("name")),
                        valueType = it.getString(it.getColumnIndexOrThrow("value_type")),
                        value = it.getLong(it.getColumnIndexOrThrow("value")),
                        scope = it.getString(it.getColumnIndexOrThrow("scope")),
                        isEnabled = it.getInt(it.getColumnIndexOrThrow("is_enabled")) == 1
                    )
                )
            }
        }
        return list
    }

    fun getEnabledItemDiscounts(): List<DiscountConfig> {
        return getAllDiscountConfigs().filter { it.isEnabled && it.appliesToItem() }
    }

    fun getEnabledTransactionDiscounts(): List<DiscountConfig> {
        return getAllDiscountConfigs().filter { it.isEnabled && it.appliesToTransaction() }
    }

    fun insertDiscountConfig(config: DiscountConfig): Long {
        val values = ContentValues().apply {
            put("name", config.name.trim())
            put("value_type", config.valueType)
            put("value", config.value)
            put("scope", config.scope)
            put("is_enabled", if (config.isEnabled) 1 else 0)
        }
        val id = writableDatabase.insert(TABLE_DISCOUNT_CONFIGS, null, values)
        PosLogger.i("Added discount config '${config.name}' (${config.badgeLabel})")
        return id
    }

    fun setDiscountConfigEnabled(id: Long, enabled: Boolean) {
        val values = ContentValues().apply {
            put("is_enabled", if (enabled) 1 else 0)
        }
        writableDatabase.update(TABLE_DISCOUNT_CONFIGS, values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteDiscountConfig(id: Long) {
        writableDatabase.delete(TABLE_DISCOUNT_CONFIGS, "id = ?", arrayOf(id.toString()))
    }

    fun recordStockIn(
        productId: Long,
        addedQuantity: Int,
        updatedCostPrice: Long? = null,
        updatedSellPrice: Long? = null,
        note: String = "Barang masuk"
    ): Boolean {
        if (addedQuantity <= 0) return false
        val product = getProductById(productId) ?: return false

        val db = writableDatabase
        db.beginTransaction()
        try {
            val stockBefore = product.stock
            val stockAfter = stockBefore + addedQuantity
            val finalCost = updatedCostPrice?.takeIf { it > 0L } ?: product.costPrice
            val finalPrice = updatedSellPrice?.takeIf { it > 0L } ?: product.price

            val values = ContentValues().apply {
                put("stock", stockAfter)
                put("cost_price", finalCost)
                put("price", finalPrice)
            }
            db.update(TABLE_PRODUCTS, values, "id = ?", arrayOf(productId.toString()))

            insertMovementInternal(
                db = db,
                productId = productId,
                productName = product.name,
                type = StockMovement.TYPE_IN,
                quantityDelta = addedQuantity,
                stockBefore = stockBefore,
                stockAfter = stockAfter,
                unitCost = finalCost,
                note = note.trim().ifBlank { "Restock barang masuk" },
                timestamp = System.currentTimeMillis()
            )
            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    fun recordStockOut(
        productId: Long,
        removedQuantity: Int,
        note: String = "Penyesuaian stok"
    ): Boolean {
        if (removedQuantity <= 0) return false
        val product = getProductById(productId) ?: return false
        if (product.stock <= 0) return false

        val actualRemoved = removedQuantity.coerceAtMost(product.stock)
        val db = writableDatabase
        db.beginTransaction()
        try {
            val stockBefore = product.stock
            val stockAfter = (stockBefore - actualRemoved).coerceAtLeast(0)

            val values = ContentValues().apply { put("stock", stockAfter) }
            db.update(TABLE_PRODUCTS, values, "id = ?", arrayOf(productId.toString()))

            insertMovementInternal(
                db = db,
                productId = productId,
                productName = product.name,
                type = StockMovement.TYPE_OUT,
                quantityDelta = -actualRemoved,
                stockBefore = stockBefore,
                stockAfter = stockAfter,
                unitCost = product.costPrice,
                note = note.trim().ifBlank { "Barang keluar / penyesuaian" },
                timestamp = System.currentTimeMillis()
            )
            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    fun saveTransaction(transaction: Transaction): Long {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val headerValues = ContentValues().apply {
                put("invoice_number", transaction.invoiceNumber)
                put("timestamp", transaction.timestamp)
                put("payment_method", transaction.paymentMethod)
                put("subtotal", transaction.subtotal)
                put("item_discount_total", transaction.itemDiscountTotal)
                put("discount_percent", transaction.discountPercent)
                put("discount_amount", transaction.discountAmount)
                put("discount_label", transaction.discountLabel)
                put("charge_total", transaction.chargeTotal)
                put("tax_amount", transaction.taxAmount)
                put("grand_total", transaction.grandTotal)
                put("paid_amount", transaction.paidAmount)
                put("change_amount", transaction.changeAmount)
            }
            val transactionId = db.insert(TABLE_TRANSACTIONS, null, headerValues)

            transaction.items.forEach { item ->
                val itemValues = ContentValues().apply {
                    put("transaction_id", transactionId)
                    put("product_id", item.product.id)
                    put("product_name", item.product.name)
                    put("product_category", item.product.category)
                    put("unit_cost_price", item.product.costPrice)
                    put("unit_price", item.product.price)
                    put("quantity", item.quantity)
                    put("discount_type", item.discountType)
                    put("discount_value", item.discountValue)
                    put("discount_label", item.discountLabel)
                }
                db.insert(TABLE_TRANSACTION_ITEMS, null, itemValues)

                val currentStock = readCurrentStock(db, item.product.id)
                val nextStock = (currentStock - item.quantity).coerceAtLeast(0)
                db.execSQL(
                    "UPDATE $TABLE_PRODUCTS SET stock = ? WHERE id = ?",
                    arrayOf(nextStock, item.product.id)
                )
                insertMovementInternal(
                    db = db,
                    productId = item.product.id,
                    productName = item.product.name,
                    type = StockMovement.TYPE_SALE,
                    quantityDelta = -item.quantity,
                    stockBefore = currentStock,
                    stockAfter = nextStock,
                    unitCost = item.product.costPrice,
                    note = "Penjualan ${transaction.invoiceNumber}",
                    timestamp = transaction.timestamp
                )
            }

            transaction.appliedFees.forEach { fee ->
                val feeValues = ContentValues().apply {
                    put("transaction_id", transactionId)
                    put("name", fee.name)
                    put("category", fee.category)
                    put("rate_label", fee.rateLabel)
                    put("amount", fee.amount)
                    put("is_inclusive", if (fee.isInclusive) 1 else 0)
                }
                db.insert(TABLE_TRANSACTION_FEES, null, feeValues)
            }

            db.setTransactionSuccessful()
            PosLogger.i("Saved transaction ${transaction.invoiceNumber}, id=$transactionId")
            return transactionId
        } finally {
            db.endTransaction()
        }
    }

    private fun readCurrentStock(db: SQLiteDatabase, productId: Long): Int {
        val cursor = db.query(
            TABLE_PRODUCTS,
            arrayOf("stock"),
            "id = ?",
            arrayOf(productId.toString()),
            null,
            null,
            null
        )
        cursor.use {
            if (it.moveToFirst()) return it.getInt(0)
        }
        return 0
    }

    private fun insertMovementInternal(
        db: SQLiteDatabase,
        productId: Long,
        productName: String,
        type: String,
        quantityDelta: Int,
        stockBefore: Int,
        stockAfter: Int,
        unitCost: Long,
        note: String,
        timestamp: Long
    ) {
        val values = ContentValues().apply {
            put("product_id", productId)
            put("product_name", productName)
            put("type", type)
            put("quantity_delta", quantityDelta)
            put("stock_before", stockBefore)
            put("stock_after", stockAfter)
            put("unit_cost", unitCost)
            put("note", note)
            put("timestamp", timestamp)
        }
        db.insert(TABLE_STOCK_MOVEMENTS, null, values)
    }

    fun getAllStockMovements(limit: Int = 100): List<StockMovement> {
        val movements = mutableListOf<StockMovement>()
        val cursor = readableDatabase.query(
            TABLE_STOCK_MOVEMENTS,
            null,
            null,
            null,
            null,
            null,
            "timestamp DESC, id DESC",
            limit.toString()
        )
        cursor.use {
            while (it.moveToNext()) {
                movements.add(
                    StockMovement(
                        id = it.getLong(it.getColumnIndexOrThrow("id")),
                        productId = it.getLong(it.getColumnIndexOrThrow("product_id")),
                        productName = it.getString(it.getColumnIndexOrThrow("product_name")),
                        type = it.getString(it.getColumnIndexOrThrow("type")),
                        quantityDelta = it.getInt(it.getColumnIndexOrThrow("quantity_delta")),
                        stockBefore = it.getInt(it.getColumnIndexOrThrow("stock_before")),
                        stockAfter = it.getInt(it.getColumnIndexOrThrow("stock_after")),
                        unitCost = it.getLong(it.getColumnIndexOrThrow("unit_cost")),
                        note = it.getString(it.getColumnIndexOrThrow("note")),
                        timestamp = it.getLong(it.getColumnIndexOrThrow("timestamp"))
                    )
                )
            }
        }
        return movements
    }

    fun getTopSellingProducts(limit: Int = 5): List<TopProductStat> {
        val stats = mutableListOf<TopProductStat>()
        val sql = """
            SELECT product_name, product_category, SUM(quantity) AS total_sold, SUM(quantity * unit_price) AS total_revenue
            FROM $TABLE_TRANSACTION_ITEMS
            GROUP BY product_name, product_category
            ORDER BY total_sold DESC, total_revenue DESC
            LIMIT ?
        """.trimIndent()
        val cursor = readableDatabase.rawQuery(sql, arrayOf(limit.toString()))
        cursor.use {
            while (it.moveToNext()) {
                stats.add(
                    TopProductStat(
                        productName = it.getString(0),
                        category = it.getString(1),
                        totalSold = it.getInt(2),
                        totalRevenue = it.getLong(3)
                    )
                )
            }
        }
        return stats
    }

    fun getAllTransactions(): List<Transaction> {
        val transactions = mutableListOf<Transaction>()
        val cursor = readableDatabase.query(
            TABLE_TRANSACTIONS,
            null,
            null,
            null,
            null,
            null,
            "timestamp DESC"
        )
        cursor.use {
            while (it.moveToNext()) {
                val id = it.getLong(it.getColumnIndexOrThrow("id"))
                transactions.add(
                    Transaction(
                        id = id,
                        invoiceNumber = it.getString(it.getColumnIndexOrThrow("invoice_number")),
                        timestamp = it.getLong(it.getColumnIndexOrThrow("timestamp")),
                        paymentMethod = it.getString(it.getColumnIndexOrThrow("payment_method")),
                        items = getItemsForTransaction(id),
                        subtotal = it.getLong(it.getColumnIndexOrThrow("subtotal")),
                        itemDiscountTotal = it.getLong(it.getColumnIndexOrThrow("item_discount_total")),
                        discountPercent = it.getInt(it.getColumnIndexOrThrow("discount_percent")),
                        discountAmount = it.getLong(it.getColumnIndexOrThrow("discount_amount")),
                        discountLabel = it.getString(it.getColumnIndexOrThrow("discount_label")),
                        chargeTotal = it.getLong(it.getColumnIndexOrThrow("charge_total")),
                        taxAmount = it.getLong(it.getColumnIndexOrThrow("tax_amount")),
                        appliedFees = getFeesForTransaction(id),
                        grandTotal = it.getLong(it.getColumnIndexOrThrow("grand_total")),
                        paidAmount = it.getLong(it.getColumnIndexOrThrow("paid_amount")),
                        changeAmount = it.getLong(it.getColumnIndexOrThrow("change_amount"))
                    )
                )
            }
        }
        return transactions
    }

    private fun getItemsForTransaction(transactionId: Long): List<CartItem> {
        val items = mutableListOf<CartItem>()
        val cursor = readableDatabase.query(
            TABLE_TRANSACTION_ITEMS,
            null,
            "transaction_id = ?",
            arrayOf(transactionId.toString()),
            null,
            null,
            "id ASC"
        )
        cursor.use {
            while (it.moveToNext()) {
                val product = Product(
                    id = it.getLong(it.getColumnIndexOrThrow("product_id")),
                    name = it.getString(it.getColumnIndexOrThrow("product_name")),
                    category = it.getString(it.getColumnIndexOrThrow("product_category")),
                    costPrice = it.getLong(it.getColumnIndexOrThrow("unit_cost_price")),
                    price = it.getLong(it.getColumnIndexOrThrow("unit_price")),
                    stock = 0
                )
                items.add(
                    CartItem(
                        product = product,
                        quantity = it.getInt(it.getColumnIndexOrThrow("quantity")),
                        discountType = it.getString(it.getColumnIndexOrThrow("discount_type")),
                        discountValue = it.getLong(it.getColumnIndexOrThrow("discount_value")),
                        discountLabel = it.getString(it.getColumnIndexOrThrow("discount_label"))
                    )
                )
            }
        }
        return items
    }

    private fun getFeesForTransaction(transactionId: Long): List<AppliedFee> {
        val fees = mutableListOf<AppliedFee>()
        val cursor = readableDatabase.query(
            TABLE_TRANSACTION_FEES,
            null,
            "transaction_id = ?",
            arrayOf(transactionId.toString()),
            null,
            null,
            "id ASC"
        )
        cursor.use {
            while (it.moveToNext()) {
                fees.add(
                    AppliedFee(
                        name = it.getString(it.getColumnIndexOrThrow("name")),
                        category = it.getString(it.getColumnIndexOrThrow("category")),
                        rateLabel = it.getString(it.getColumnIndexOrThrow("rate_label")),
                        amount = it.getLong(it.getColumnIndexOrThrow("amount")),
                        isInclusive = it.getInt(it.getColumnIndexOrThrow("is_inclusive")) == 1
                    )
                )
            }
        }
        return fees
    }

    fun deleteTransaction(transactionId: Long) {
        writableDatabase.delete(TABLE_TRANSACTIONS, "id = ?", arrayOf(transactionId.toString()))
    }

    fun clearAllTransactions() {
        writableDatabase.delete(TABLE_TRANSACTIONS, null, null)
    }

    private fun generateSku(category: String): String {
        val prefix = category.take(3).uppercase().ifBlank { "PRD" }
        val suffix = (System.currentTimeMillis() % 10000).toString().padStart(4, '0')
        return "$prefix-$suffix"
    }

    companion object {
        private const val DATABASE_NAME = "kasirku_pos.db"
        private const val DATABASE_VERSION = 5
        private const val TABLE_CATEGORIES = "categories"
        private const val TABLE_PRODUCTS = "products"
        private const val TABLE_TRANSACTIONS = "transactions"
        private const val TABLE_TRANSACTION_ITEMS = "transaction_items"
        private const val TABLE_TRANSACTION_FEES = "transaction_fees"
        private const val TABLE_STOCK_MOVEMENTS = "stock_movements"
        private const val TABLE_TAX_CONFIGS = "tax_configs"
        private const val TABLE_DISCOUNT_CONFIGS = "discount_configs"
    }
}
