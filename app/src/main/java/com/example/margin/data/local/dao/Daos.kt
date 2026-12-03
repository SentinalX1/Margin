package com.example.margin.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.margin.data.local.entity.BudgetEntity
import com.example.margin.data.local.entity.CategoryEntity
import com.example.margin.data.local.entity.ReminderEntity
import com.example.margin.data.local.entity.TransactionEntity
import com.example.margin.data.local.entity.WalletEntity
import com.example.margin.domain.model.CategoryType
import com.example.margin.domain.model.RecurrenceType
import com.example.margin.domain.model.ReminderStatus
import com.example.margin.domain.model.ReminderType
import com.example.margin.domain.model.RepaymentDirection
import com.example.margin.domain.model.TransactionType
import com.example.margin.domain.model.WalletCardStyle
import com.example.margin.domain.model.WalletType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

data class WalletBalanceTuple(
    val id: Long,
    val name: String,
    val type: WalletType,
    val providerCode: String?,
    val customProviderName: String?,
    val openingBalanceMinor: Long,
    val style: WalletCardStyle,
    val isArchived: Boolean,
    val sortOrder: Int,
    val createdAtEpochMs: Long,
    val netTransactionMinor: Long,
)

data class TransactionJoinedTuple(
    val id: Long,
    val type: TransactionType,
    val amountMinor: Long,
    val walletId: Long,
    val walletName: String,
    val toWalletId: Long?,
    val toWalletName: String?,
    val categoryId: Long?,
    val categoryName: String?,
    val categoryIconKey: String?,
    val categoryColorHex: Long?,
    val description: String,
    val date: LocalDate,
    val createdAtEpochMs: Long,
)

data class ReminderJoinedTuple(
    val id: Long,
    val type: ReminderType,
    val repaymentDirection: RepaymentDirection?,
    val title: String,
    val amountMinor: Long,
    val description: String,
    val dueDate: LocalDate,
    val notificationTime: LocalTime?,
    val walletId: Long?,
    val walletName: String?,
    val recurrence: RecurrenceType,
    val customIntervalDays: Int?,
    val recurrenceEndDate: LocalDate?,
    val status: ReminderStatus,
    val linkedTransactionId: Long?,
)

@Dao
interface WalletDao {
    @Query(
        """
        SELECT w.*,
            COALESCE((
                SELECT SUM(
                    CASE
                        WHEN t.type = 'INCOME' AND t.walletId = w.id THEN t.amountMinor
                        WHEN t.type = 'EXPENSE' AND t.walletId = w.id THEN -t.amountMinor
                        WHEN t.type = 'TRANSFER' AND t.toWalletId = w.id THEN t.amountMinor
                        WHEN t.type = 'TRANSFER' AND t.walletId = w.id THEN -t.amountMinor
                        ELSE 0
                    END
                )
                FROM transactions t
                WHERE t.walletId = w.id OR t.toWalletId = w.id
            ), 0) AS netTransactionMinor
        FROM wallets w
        ORDER BY w.isArchived ASC, w.sortOrder ASC, w.createdAtEpochMs ASC
        """
    )
    fun observeAllWithBalances(): Flow<List<WalletBalanceTuple>>

    @Query(
        """
        SELECT w.*,
            COALESCE((
                SELECT SUM(
                    CASE
                        WHEN t.type = 'INCOME' AND t.walletId = w.id THEN t.amountMinor
                        WHEN t.type = 'EXPENSE' AND t.walletId = w.id THEN -t.amountMinor
                        WHEN t.type = 'TRANSFER' AND t.toWalletId = w.id THEN t.amountMinor
                        WHEN t.type = 'TRANSFER' AND t.walletId = w.id THEN -t.amountMinor
                        ELSE 0
                    END
                )
                FROM transactions t
                WHERE t.walletId = w.id OR t.toWalletId = w.id
            ), 0) AS netTransactionMinor
        FROM wallets w
        WHERE w.id = :walletId
        """
    )
    fun observeByIdWithBalance(walletId: Long): Flow<WalletBalanceTuple?>

    @Query("SELECT * FROM wallets WHERE id = :walletId")
    suspend fun getById(walletId: Long): WalletEntity?

    @Query("SELECT COUNT(*) FROM wallets WHERE isArchived = 0")
    suspend fun countActive(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(wallet: WalletEntity): Long

    @Update
    suspend fun update(wallet: WalletEntity)

    @Query("UPDATE wallets SET isArchived = :archived WHERE id = :walletId")
    suspend fun setArchived(walletId: Long, archived: Boolean)

    @Query("DELETE FROM wallets WHERE id = :walletId")
    suspend fun deleteById(walletId: Long)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY isArchived ASC, isDefault DESC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE isArchived = 0 AND type = :type ORDER BY isDefault DESC, name ASC")
    fun observeActiveByType(type: CategoryType): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?

    @Query("SELECT * FROM categories WHERE type = :type AND LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByTypeAndName(type: CategoryType, name: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(category: CategoryEntity): Long

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("UPDATE categories SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("DELETE FROM categories WHERE id = :id AND isDefault = 0")
    suspend fun deleteCustom(id: Long)
}

@Dao
interface TransactionDao {
    @Query(
        """
        SELECT t.id, t.type, t.amountMinor, t.walletId,
            COALESCE(w.name, 'Wallet') AS walletName,
            t.toWalletId,
            tw.name AS toWalletName,
            t.categoryId,
            c.name AS categoryName,
            c.iconKey AS categoryIconKey,
            c.colorHex AS categoryColorHex,
            t.description,
            t.date,
            t.createdAtEpochMs
        FROM transactions t
        LEFT JOIN wallets w ON t.walletId = w.id
        LEFT JOIN wallets tw ON t.toWalletId = tw.id
        LEFT JOIN categories c ON t.categoryId = c.id
        ORDER BY t.date DESC, t.createdAtEpochMs DESC
        """
    )
    fun observeAllJoined(): Flow<List<TransactionJoinedTuple>>

    @Query(
        """
        SELECT t.id, t.type, t.amountMinor, t.walletId,
            COALESCE(w.name, 'Wallet') AS walletName,
            t.toWalletId,
            tw.name AS toWalletName,
            t.categoryId,
            c.name AS categoryName,
            c.iconKey AS categoryIconKey,
            c.colorHex AS categoryColorHex,
            t.description,
            t.date,
            t.createdAtEpochMs
        FROM transactions t
        LEFT JOIN wallets w ON t.walletId = w.id
        LEFT JOIN wallets tw ON t.toWalletId = tw.id
        LEFT JOIN categories c ON t.categoryId = c.id
        WHERE t.date BETWEEN :startDate AND :endDate
        ORDER BY t.date DESC, t.createdAtEpochMs DESC
        """
    )
    fun observeByDateRangeJoined(startDate: LocalDate, endDate: LocalDate): Flow<List<TransactionJoinedTuple>>

    @Query(
        """
        SELECT t.id, t.type, t.amountMinor, t.walletId,
            COALESCE(w.name, 'Wallet') AS walletName,
            t.toWalletId,
            tw.name AS toWalletName,
            t.categoryId,
            c.name AS categoryName,
            c.iconKey AS categoryIconKey,
            c.colorHex AS categoryColorHex,
            t.description,
            t.date,
            t.createdAtEpochMs
        FROM transactions t
        LEFT JOIN wallets w ON t.walletId = w.id
        LEFT JOIN wallets tw ON t.toWalletId = tw.id
        LEFT JOIN categories c ON t.categoryId = c.id
        WHERE t.walletId = :walletId OR t.toWalletId = :walletId
        ORDER BY t.date DESC, t.createdAtEpochMs DESC
        """
    )
    fun observeForWalletJoined(walletId: Long): Flow<List<TransactionJoinedTuple>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE walletId = :walletId OR toWalletId = :walletId")
    suspend fun countForWallet(walletId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions WHERE walletId = :walletId OR toWalletId = :walletId")
    suspend fun deleteForWallet(walletId: Long)

    @Query("UPDATE transactions SET categoryId = :fallbackCategoryId WHERE categoryId = :deletedCategoryId")
    suspend fun reassignCategory(deletedCategoryId: Long, fallbackCategoryId: Long?)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE yearMonth = :yearMonth")
    fun observeForMonth(yearMonth: YearMonth): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets ORDER BY yearMonth DESC")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE categoryId = :categoryId AND yearMonth = :yearMonth LIMIT 1")
    suspend fun getByCategoryAndMonth(categoryId: Long, yearMonth: YearMonth): BudgetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: BudgetEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(budgets: List<BudgetEntity>)

    @Query("DELETE FROM budgets WHERE id = :budgetId")
    suspend fun deleteById(budgetId: Long)

    @Query("DELETE FROM budgets WHERE categoryId = :categoryId")
    suspend fun deleteForCategory(categoryId: Long)
}

@Dao
interface ReminderDao {
    @Query(
        """
        SELECT r.*, w.name AS walletName
        FROM reminders r
        LEFT JOIN wallets w ON r.walletId = w.id
        ORDER BY r.status ASC, r.dueDate ASC, r.id ASC
        """
    )
    fun observeAllJoined(): Flow<List<ReminderJoinedTuple>>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getById(id: Long): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE status = 'ACTIVE'")
    suspend fun getAllActive(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ReminderEntity): Long

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE reminders SET walletId = NULL WHERE walletId = :walletId")
    suspend fun clearWalletReference(walletId: Long)
}
