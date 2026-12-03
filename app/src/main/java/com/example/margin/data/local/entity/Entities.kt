package com.example.margin.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.margin.domain.model.CategoryType
import com.example.margin.domain.model.RecurrenceType
import com.example.margin.domain.model.ReminderStatus
import com.example.margin.domain.model.ReminderType
import com.example.margin.domain.model.RepaymentDirection
import com.example.margin.domain.model.TransactionType
import com.example.margin.domain.model.WalletCardStyle
import com.example.margin.domain.model.WalletType
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val type: WalletType,
    val providerCode: String? = null,
    val customProviderName: String? = null,
    val openingBalanceMinor: Long = 0L,
    val style: WalletCardStyle = WalletCardStyle.DEEP_PINE,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "categories",
    indices = [Index(value = ["type", "name"], unique = true)],
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val type: CategoryType,
    val iconKey: String,
    val colorHex: Long,
    val isDefault: Boolean = false,
    val isArchived: Boolean = false,
)

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["date"]),
        Index(value = ["walletId"]),
        Index(value = ["toWalletId"]),
        Index(value = ["categoryId"]),
        Index(value = ["type"]),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: TransactionType,
    val amountMinor: Long,
    val walletId: Long,
    val toWalletId: Long? = null,
    val categoryId: Long? = null,
    val description: String = "",
    val date: LocalDate,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "budgets",
    indices = [
        Index(value = ["yearMonth"]),
        Index(value = ["categoryId", "yearMonth"], unique = true),
    ],
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val categoryId: Long,
    val yearMonth: YearMonth,
    val limitMinor: Long,
)

@Entity(
    tableName = "reminders",
    indices = [
        Index(value = ["dueDate"]),
        Index(value = ["status"]),
    ],
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: ReminderType,
    val repaymentDirection: RepaymentDirection? = null,
    val title: String,
    val amountMinor: Long,
    val description: String = "",
    val dueDate: LocalDate,
    val notificationTime: LocalTime? = null,
    val walletId: Long? = null,
    val recurrence: RecurrenceType = RecurrenceType.NONE,
    val customIntervalDays: Int? = null,
    val recurrenceEndDate: LocalDate? = null,
    val status: ReminderStatus = ReminderStatus.ACTIVE,
    val linkedTransactionId: Long? = null,
)
