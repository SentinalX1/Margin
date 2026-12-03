package com.example.margin.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.margin.data.local.dao.BudgetDao
import com.example.margin.data.local.dao.CategoryDao
import com.example.margin.data.local.dao.ReminderDao
import com.example.margin.data.local.dao.TransactionDao
import com.example.margin.data.local.dao.WalletDao
import com.example.margin.data.local.entity.BudgetEntity
import com.example.margin.data.local.entity.CategoryEntity
import com.example.margin.data.local.entity.ReminderEntity
import com.example.margin.data.local.entity.TransactionEntity
import com.example.margin.data.local.entity.WalletEntity
import com.example.margin.domain.model.CategoryType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        WalletEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        ReminderEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class MarginDatabase : RoomDatabase() {
    abstract fun walletDao(): WalletDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        fun build(context: Context, applicationScope: CoroutineScope): MarginDatabase {
            lateinit var instance: MarginDatabase
            instance = Room.databaseBuilder(
                context.applicationContext,
                MarginDatabase::class.java,
                "margin.db",
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        applicationScope.launch(Dispatchers.IO) {
                            instance.categoryDao().insertAll(defaultCategories())
                        }
                    }
                })
                .build()
            return instance
        }

        fun defaultCategories(): List<CategoryEntity> = listOf(
            // Expense defaults
            CategoryEntity(name = "Food", type = CategoryType.EXPENSE, iconKey = "restaurant", colorHex = 0xFF9DB8A3, isDefault = true),
            CategoryEntity(name = "Transport", type = CategoryType.EXPENSE, iconKey = "directions_car", colorHex = 0xFFD4B36A, isDefault = true),
            CategoryEntity(name = "Shopping", type = CategoryType.EXPENSE, iconKey = "shopping_bag", colorHex = 0xFF8BB5B0, isDefault = true),
            CategoryEntity(name = "Bills", type = CategoryType.EXPENSE, iconKey = "receipt_long", colorHex = 0xFFE5A94C, isDefault = true),
            CategoryEntity(name = "Rent", type = CategoryType.EXPENSE, iconKey = "home", colorHex = 0xFF7CA48F, isDefault = true),
            CategoryEntity(name = "Entertainment", type = CategoryType.EXPENSE, iconKey = "movie", colorHex = 0xFFB09CD6, isDefault = true),
            CategoryEntity(name = "Health", type = CategoryType.EXPENSE, iconKey = "medical_services", colorHex = 0xFFE07A6B, isDefault = true),
            CategoryEntity(name = "Education", type = CategoryType.EXPENSE, iconKey = "school", colorHex = 0xFF7FA6C9, isDefault = true),
            CategoryEntity(name = "Personal care", type = CategoryType.EXPENSE, iconKey = "spa", colorHex = 0xFFC59B76, isDefault = true),
            CategoryEntity(name = "Family", type = CategoryType.EXPENSE, iconKey = "family_restroom", colorHex = 0xFF9AB891, isDefault = true),
            CategoryEntity(name = "Data & Airtime", type = CategoryType.EXPENSE, iconKey = "wifi", colorHex = 0xFF79A8B8, isDefault = true),
            CategoryEntity(name = "Other", type = CategoryType.EXPENSE, iconKey = "category", colorHex = 0xFF8A9A90, isDefault = true),
            // Income defaults
            CategoryEntity(name = "Salary", type = CategoryType.INCOME, iconKey = "payments", colorHex = 0xFF9DB8A3, isDefault = true),
            CategoryEntity(name = "Business", type = CategoryType.INCOME, iconKey = "storefront", colorHex = 0xFFD4B36A, isDefault = true),
            CategoryEntity(name = "Freelance", type = CategoryType.INCOME, iconKey = "laptop_mac", colorHex = 0xFF7CA48F, isDefault = true),
            CategoryEntity(name = "Gifts", type = CategoryType.INCOME, iconKey = "card_giftcard", colorHex = 0xFFB09CD6, isDefault = true),
            CategoryEntity(name = "Refunds", type = CategoryType.INCOME, iconKey = "replay", colorHex = 0xFF79A8B8, isDefault = true),
            CategoryEntity(name = "Other", type = CategoryType.INCOME, iconKey = "category", colorHex = 0xFF8A9A90, isDefault = true),
        )
    }
}
