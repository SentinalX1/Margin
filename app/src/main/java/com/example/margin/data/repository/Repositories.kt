package com.example.margin.data.repository

import androidx.room.withTransaction
import com.example.margin.data.local.MarginDatabase
import com.example.margin.data.local.dao.ReminderJoinedTuple
import com.example.margin.data.local.dao.TransactionJoinedTuple
import com.example.margin.data.local.dao.WalletBalanceTuple
import com.example.margin.data.local.entity.BudgetEntity
import com.example.margin.data.local.entity.CategoryEntity
import com.example.margin.data.local.entity.ReminderEntity
import com.example.margin.data.local.entity.TransactionEntity
import com.example.margin.data.local.entity.WalletEntity
import com.example.margin.domain.model.BudgetProgress
import com.example.margin.domain.model.Category
import com.example.margin.domain.model.CategorySpend
import com.example.margin.domain.model.CategoryType
import com.example.margin.domain.model.MonthlyCashFlow
import com.example.margin.domain.model.MonthlyOverview
import com.example.margin.domain.model.RecapSummary
import com.example.margin.domain.model.RecurrenceType
import com.example.margin.domain.model.ReminderItem
import com.example.margin.domain.model.ReminderStatus
import com.example.margin.domain.model.ReminderType
import com.example.margin.domain.model.RepaymentDirection
import com.example.margin.domain.model.TransactionItem
import com.example.margin.domain.model.TransactionType
import com.example.margin.domain.model.Wallet
import com.example.margin.domain.model.WalletCardStyle
import com.example.margin.domain.model.WalletType
import com.example.margin.domain.usecase.RecapGenerator
import com.example.margin.domain.usecase.RecurrenceCalculator
import com.example.margin.worker.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

private fun WalletBalanceTuple.toDomain() = Wallet(
    id = id,
    name = name,
    type = type,
    providerCode = providerCode,
    customProviderName = customProviderName,
    openingBalanceMinor = openingBalanceMinor,
    currentBalanceMinor = openingBalanceMinor + netTransactionMinor,
    style = style,
    isArchived = isArchived,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
)

private fun CategoryEntity.toDomain() = Category(
    id = id,
    name = name,
    type = type,
    iconKey = iconKey,
    colorHex = colorHex,
    isDefault = isDefault,
    isArchived = isArchived,
)

private fun TransactionJoinedTuple.toDomain() = TransactionItem(
    id = id,
    type = type,
    amountMinor = amountMinor,
    walletId = walletId,
    walletName = walletName,
    toWalletId = toWalletId,
    toWalletName = toWalletName,
    categoryId = categoryId,
    categoryName = categoryName,
    categoryIconKey = categoryIconKey,
    categoryColorHex = categoryColorHex,
    description = description,
    date = date,
    createdAtEpochMs = createdAtEpochMs,
)

private fun ReminderJoinedTuple.toDomain() = ReminderItem(
    id = id,
    type = type,
    repaymentDirection = repaymentDirection,
    title = title,
    amountMinor = amountMinor,
    description = description,
    dueDate = dueDate,
    notificationTime = notificationTime,
    walletId = walletId,
    walletName = walletName,
    recurrence = recurrence,
    customIntervalDays = customIntervalDays,
    recurrenceEndDate = recurrenceEndDate,
    status = status,
    linkedTransactionId = linkedTransactionId,
)

class WalletRepository(private val db: MarginDatabase) {
    private val walletDao = db.walletDao()
    private val transactionDao = db.transactionDao()
    private val reminderDao = db.reminderDao()

    fun observeAll(): Flow<List<Wallet>> =
        walletDao.observeAllWithBalances().map { list -> list.map { it.toDomain() } }

    fun observeActive(): Flow<List<Wallet>> =
        observeAll().map { list -> list.filter { !it.isArchived } }

    fun observeById(walletId: Long): Flow<Wallet?> =
        walletDao.observeByIdWithBalance(walletId).map { it?.toDomain() }

    suspend fun saveWallet(
        id: Long? = null,
        name: String,
        type: WalletType,
        providerCode: String?,
        customProviderName: String?,
        openingBalanceMinor: Long,
        style: WalletCardStyle,
    ): Long {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Wallet name cannot be blank" }
        return if (id == null || id == 0L) {
            walletDao.insert(
                WalletEntity(
                    name = trimmed,
                    type = type,
                    providerCode = providerCode,
                    customProviderName = customProviderName?.trim()?.takeIf { it.isNotEmpty() },
                    openingBalanceMinor = openingBalanceMinor,
                    style = style,
                )
            )
        } else {
            val existing = walletDao.getById(id) ?: return 0L
            walletDao.update(
                existing.copy(
                    name = trimmed,
                    type = type,
                    providerCode = providerCode,
                    customProviderName = customProviderName?.trim()?.takeIf { it.isNotEmpty() },
                    openingBalanceMinor = openingBalanceMinor,
                    style = style,
                )
            )
            id
        }
    }

    suspend fun setArchived(walletId: Long, archived: Boolean) {
        walletDao.setArchived(walletId, archived)
    }

    suspend fun countTransactions(walletId: Long): Int =
        transactionDao.countForWallet(walletId)

    suspend fun deleteWallet(walletId: Long) {
        db.withTransaction {
            reminderDao.clearWalletReference(walletId)
            transactionDao.deleteForWallet(walletId)
            walletDao.deleteById(walletId)
        }
    }
}

class CategoryRepository(private val db: MarginDatabase) {
    private val categoryDao = db.categoryDao()
    private val transactionDao = db.transactionDao()
    private val budgetDao = db.budgetDao()

    suspend fun ensureDefaultsSeeded() {
        if (categoryDao.count() == 0) {
            categoryDao.insertAll(MarginDatabase.defaultCategories())
        }
    }

    fun observeAll(): Flow<List<Category>> =
        categoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeActiveByType(type: CategoryType): Flow<List<Category>> =
        categoryDao.observeActiveByType(type).map { list -> list.map { it.toDomain() } }

    suspend fun createCategory(
        name: String,
        type: CategoryType,
        iconKey: String = "category",
        colorHex: Long = 0xFF9DB8A3,
    ): Long {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Category name cannot be blank" }
        val existing = categoryDao.findByTypeAndName(type, trimmed)
        if (existing != null) {
            if (existing.isArchived) {
                categoryDao.setArchived(existing.id, false)
            }
            return existing.id
        }
        return categoryDao.insert(
            CategoryEntity(
                name = trimmed,
                type = type,
                iconKey = iconKey,
                colorHex = colorHex,
                isDefault = false,
            )
        )
    }

    suspend fun updateCategory(id: Long, name: String, iconKey: String, colorHex: Long) {
        val existing = categoryDao.getById(id) ?: return
        categoryDao.update(
            existing.copy(
                name = name.trim().ifEmpty { existing.name },
                iconKey = iconKey,
                colorHex = colorHex,
            )
        )
    }

    suspend fun setArchived(id: Long, archived: Boolean) {
        categoryDao.setArchived(id, archived)
    }

    suspend fun deleteCustomCategory(id: Long) {
        db.withTransaction {
            val target = categoryDao.getById(id) ?: return@withTransaction
            if (target.isDefault) return@withTransaction
            val fallback = categoryDao.observeActiveByType(target.type).first()
                .firstOrNull { it.isDefault && it.name.equals("Other", ignoreCase = true) }
            transactionDao.reassignCategory(id, fallback?.id)
            budgetDao.deleteForCategory(id)
            categoryDao.deleteCustom(id)
        }
    }
}

class TransactionRepository(private val db: MarginDatabase) {
    private val transactionDao = db.transactionDao()

    fun observeAll(): Flow<List<TransactionItem>> =
        transactionDao.observeAllJoined().map { list -> list.map { it.toDomain() } }

    fun observeByMonth(yearMonth: YearMonth): Flow<List<TransactionItem>> =
        transactionDao.observeByDateRangeJoined(yearMonth.atDay(1), yearMonth.atEndOfMonth())
            .map { list -> list.map { it.toDomain() } }

    fun observeForWallet(walletId: Long): Flow<List<TransactionItem>> =
        transactionDao.observeForWalletJoined(walletId).map { list -> list.map { it.toDomain() } }

    suspend fun getById(id: Long): TransactionEntity? = transactionDao.getById(id)

    suspend fun saveTransaction(
        id: Long? = null,
        type: TransactionType,
        amountMinor: Long,
        walletId: Long,
        toWalletId: Long?,
        categoryId: Long?,
        description: String,
        date: LocalDate,
    ): Long {
        require(amountMinor > 0L) { "Amount must be positive" }
        if (type == TransactionType.TRANSFER) {
            require(toWalletId != null && toWalletId != walletId) { "Transfer requires two distinct wallets" }
        }
        val cleanedCategoryId = if (type == TransactionType.TRANSFER) null else categoryId
        val cleanedToWalletId = if (type == TransactionType.TRANSFER) toWalletId else null

        return if (id == null || id == 0L) {
            transactionDao.insert(
                TransactionEntity(
                    type = type,
                    amountMinor = amountMinor,
                    walletId = walletId,
                    toWalletId = cleanedToWalletId,
                    categoryId = cleanedCategoryId,
                    description = description.trim(),
                    date = date,
                )
            )
        } else {
            val existing = transactionDao.getById(id) ?: return 0L
            transactionDao.update(
                existing.copy(
                    type = type,
                    amountMinor = amountMinor,
                    walletId = walletId,
                    toWalletId = cleanedToWalletId,
                    categoryId = cleanedCategoryId,
                    description = description.trim(),
                    date = date,
                )
            )
            id
        }
    }

    suspend fun deleteTransaction(id: Long) {
        transactionDao.deleteById(id)
    }
}

class BudgetRepository(private val db: MarginDatabase) {
    private val budgetDao = db.budgetDao()
    private val categoryDao = db.categoryDao()
    private val transactionDao = db.transactionDao()

    fun observeBudgetsForMonth(yearMonth: YearMonth): Flow<List<BudgetProgress>> {
        val start = yearMonth.atDay(1)
        val end = yearMonth.atEndOfMonth()
        return combine(
            budgetDao.observeForMonth(yearMonth),
            categoryDao.observeAll(),
            transactionDao.observeByDateRangeJoined(start, end),
        ) { budgets, categories, transactions ->
            val categoryById = categories.associateBy { it.id }
            val spendByCategory = transactions
                .filter { it.type == TransactionType.EXPENSE && it.categoryId != null }
                .groupBy { it.categoryId!! }
                .mapValues { (_, list) -> list.sumOf { it.amountMinor } }

            budgets.mapNotNull { b ->
                val cat = categoryById[b.categoryId]?.toDomain() ?: return@mapNotNull null
                BudgetProgress(
                    budgetId = b.id,
                    category = cat,
                    yearMonth = b.yearMonth,
                    limitMinor = b.limitMinor,
                    spentMinor = spendByCategory[b.categoryId] ?: 0L,
                )
            }.sortedWith(
                compareByDescending<BudgetProgress> { it.ratioUsed }
                    .thenByDescending { it.spentMinor }
                    .thenByDescending { it.limitMinor }
                    .thenBy { it.category.name }
            )
        }
    }

    fun observeMonthsWithBudgets(): Flow<List<YearMonth>> =
        budgetDao.observeAll().map { list -> list.map { it.yearMonth }.distinct().sortedDescending() }

    suspend fun upsertBudget(categoryId: Long, yearMonth: YearMonth, limitMinor: Long) {
        require(limitMinor > 0L) { "Budget limit must be positive" }
        val existing = budgetDao.getByCategoryAndMonth(categoryId, yearMonth)
        if (existing != null) {
            budgetDao.upsert(existing.copy(limitMinor = limitMinor))
        } else {
            budgetDao.upsert(BudgetEntity(categoryId = categoryId, yearMonth = yearMonth, limitMinor = limitMinor))
        }
    }

    suspend fun deleteBudget(budgetId: Long) {
        budgetDao.deleteById(budgetId)
    }

    suspend fun copyFromPreviousMonth(targetMonth: YearMonth): Int {
        val prev = targetMonth.minusMonths(1)
        val prevBudgets = budgetDao.observeForMonth(prev).first()
        if (prevBudgets.isEmpty()) return 0
        val existingCategoryIds = budgetDao.observeForMonth(targetMonth).first().map { it.categoryId }.toSet()
        val toInsert = prevBudgets
            .filter { it.categoryId !in existingCategoryIds }
            .map { BudgetEntity(categoryId = it.categoryId, yearMonth = targetMonth, limitMinor = it.limitMinor) }
        if (toInsert.isNotEmpty()) {
            budgetDao.insertAllIgnore(toInsert)
        }
        return toInsert.size
    }
}

class ReminderRepository(
    private val db: MarginDatabase,
    private val scheduler: ReminderScheduler,
) {
    private val reminderDao = db.reminderDao()
    private val transactionDao = db.transactionDao()
    private val categoryDao = db.categoryDao()

    fun observeAll(): Flow<List<ReminderItem>> =
        reminderDao.observeAllJoined().map { list -> list.map { it.toDomain() } }

    fun observeUpcomingActive(): Flow<List<ReminderItem>> =
        observeAll().map { list -> list.filter { it.status == ReminderStatus.ACTIVE } }

    suspend fun getById(id: Long): ReminderEntity? = reminderDao.getById(id)

    suspend fun saveReminder(
        id: Long? = null,
        type: ReminderType,
        repaymentDirection: RepaymentDirection?,
        title: String,
        amountMinor: Long,
        description: String,
        dueDate: LocalDate,
        notificationTime: LocalTime?,
        walletId: Long?,
        recurrence: RecurrenceType,
        customIntervalDays: Int?,
        recurrenceEndDate: LocalDate?,
    ): Long {
        val trimmedTitle = title.trim()
        require(trimmedTitle.isNotEmpty()) { "Reminder title cannot be blank" }
        require(amountMinor > 0L) { "Amount must be positive" }

        val entity = if (id == null || id == 0L) {
            ReminderEntity(
                type = type,
                repaymentDirection = if (type == ReminderType.REPAYMENT) repaymentDirection ?: RepaymentDirection.I_OWE else null,
                title = trimmedTitle,
                amountMinor = amountMinor,
                description = description.trim(),
                dueDate = dueDate,
                notificationTime = notificationTime,
                walletId = walletId,
                recurrence = recurrence,
                customIntervalDays = if (recurrence == RecurrenceType.CUSTOM) (customIntervalDays ?: 7).coerceAtLeast(1) else null,
                recurrenceEndDate = if (recurrence != RecurrenceType.NONE) recurrenceEndDate else null,
                status = ReminderStatus.ACTIVE,
            )
        } else {
            val existing = reminderDao.getById(id) ?: return 0L
            existing.copy(
                type = type,
                repaymentDirection = if (type == ReminderType.REPAYMENT) repaymentDirection ?: RepaymentDirection.I_OWE else null,
                title = trimmedTitle,
                amountMinor = amountMinor,
                description = description.trim(),
                dueDate = dueDate,
                notificationTime = notificationTime,
                walletId = walletId,
                recurrence = recurrence,
                customIntervalDays = if (recurrence == RecurrenceType.CUSTOM) (customIntervalDays ?: 7).coerceAtLeast(1) else null,
                recurrenceEndDate = if (recurrence != RecurrenceType.NONE) recurrenceEndDate else null,
            )
        }

        val savedId = if (entity.id == 0L) {
            reminderDao.insert(entity)
        } else {
            reminderDao.update(entity)
            entity.id
        }

        val saved = reminderDao.getById(savedId)
        if (saved != null && saved.status == ReminderStatus.ACTIVE) {
            scheduler.schedule(saved)
        }
        return savedId
    }

    suspend fun deleteReminder(id: Long) {
        reminderDao.deleteById(id)
        scheduler.cancel(id)
    }

    /**
     * Marks a reminder paid/received. If recurring with a valid next date, advances dueDate;
     * otherwise transitions status to COMPLETED.
     * Optionally records a real transaction in the user's chosen wallet.
     */
    suspend fun completeReminder(
        reminderId: Long,
        recordTransaction: Boolean,
        overrideWalletId: Long? = null,
    ) {
        var updatedEntity: ReminderEntity? = null
        db.withTransaction {
            val reminder = reminderDao.getById(reminderId) ?: return@withTransaction
            var txId: Long? = reminder.linkedTransactionId

            if (recordTransaction) {
                val targetWalletId = overrideWalletId ?: reminder.walletId
                if (targetWalletId != null) {
                    val isIncome = reminder.type == ReminderType.REPAYMENT &&
                        reminder.repaymentDirection == RepaymentDirection.OWED_TO_ME
                    val txType = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE
                    val catType = if (isIncome) CategoryType.INCOME else CategoryType.EXPENSE
                    val categories = categoryDao.observeActiveByType(catType).first()
                    val preferredCat = when {
                        isIncome -> categories.firstOrNull { it.name.equals("Refunds", true) }
                            ?: categories.firstOrNull { it.name.equals("Other", true) }
                        reminder.type == ReminderType.PAYMENT -> categories.firstOrNull { it.name.equals("Bills", true) }
                            ?: categories.firstOrNull { it.name.equals("Other", true) }
                        else -> categories.firstOrNull { it.name.equals("Other", true) }
                    } ?: categories.firstOrNull()

                    txId = transactionDao.insert(
                        TransactionEntity(
                            type = txType,
                            amountMinor = reminder.amountMinor,
                            walletId = targetWalletId,
                            categoryId = preferredCat?.id,
                            description = reminder.title,
                            date = LocalDate.now(),
                        )
                    )
                }
            }

            val nextDate = RecurrenceCalculator.nextDueDate(
                currentDueDate = reminder.dueDate,
                recurrence = reminder.recurrence,
                customIntervalDays = reminder.customIntervalDays,
                endDate = reminder.recurrenceEndDate,
            )

            updatedEntity = if (nextDate != null) {
                reminder.copy(
                    dueDate = nextDate,
                    status = ReminderStatus.ACTIVE,
                    linkedTransactionId = txId,
                )
            } else {
                reminder.copy(
                    status = ReminderStatus.COMPLETED,
                    linkedTransactionId = txId,
                )
            }
            reminderDao.update(updatedEntity!!)
        }

        val finalReminder = updatedEntity
        if (finalReminder != null) {
            if (finalReminder.status == ReminderStatus.ACTIVE) {
                scheduler.schedule(finalReminder)
            } else {
                scheduler.cancel(finalReminder.id)
            }
        }
    }

    suspend fun rescheduleAllActive() {
        reminderDao.getAllActive().forEach { scheduler.schedule(it) }
    }
}

class ReportRepository(private val db: MarginDatabase) {
    private val transactionDao = db.transactionDao()
    private val budgetDao = db.budgetDao()

    fun observeMonthlyOverview(yearMonth: YearMonth): Flow<MonthlyOverview> {
        val start = yearMonth.atDay(1)
        val end = yearMonth.atEndOfMonth()
        return combine(
            transactionDao.observeByDateRangeJoined(start, end),
            budgetDao.observeForMonth(yearMonth),
        ) { txs, budgets ->
            val income = txs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor }
            val expense = txs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor }
            val totalBudget = budgets.sumOf { it.limitMinor }
            MonthlyOverview(
                yearMonth = yearMonth,
                incomeMinor = income,
                expenseMinor = expense,
                totalBudgetMinor = totalBudget,
            )
        }
    }

    fun observeCategorySpendsForMonth(yearMonth: YearMonth): Flow<List<CategorySpend>> {
        val prevMonth = yearMonth.minusMonths(1)
        return transactionDao.observeByDateRangeJoined(prevMonth.atDay(1), yearMonth.atEndOfMonth())
            .map { txs ->
                computeCategorySpends(txs.map { it.toDomain() }, yearMonth)
            }
    }

    fun observeRecap(targetMonth: YearMonth, currencyCode: String): Flow<RecapSummary> {
        val startMonth = targetMonth.minusMonths(3)
        return combine(
            transactionDao.observeByDateRangeJoined(startMonth.atDay(1), targetMonth.atEndOfMonth()),
            budgetDao.observeForMonth(targetMonth),
        ) { txs, budgets ->
            val domainTxs = txs.map { it.toDomain() }
            val monthlyFlows = (3L downTo 0L).map { offset ->
                val ym = targetMonth.minusMonths(offset)
                val monthTxs = domainTxs.filter { YearMonth.from(it.date) == ym }
                MonthlyCashFlow(
                    yearMonth = ym,
                    incomeMinor = monthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor },
                    expenseMinor = monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor },
                )
            }
            val categorySpends = computeCategorySpends(domainTxs, targetMonth)
            val totalBudget = budgets.sumOf { it.limitMinor }
            RecapGenerator.buildRecap(
                targetMonth = targetMonth,
                monthlyCashFlows = monthlyFlows,
                categorySpends = categorySpends,
                totalBudgetMinor = totalBudget,
                currencyCode = currencyCode,
            )
        }
    }

    fun observeCashFlows(monthsBack: Int, endMonth: YearMonth = YearMonth.now()): Flow<List<MonthlyCashFlow>> {
        val startMonth = endMonth.minusMonths((monthsBack - 1).coerceAtLeast(0).toLong())
        return transactionDao.observeByDateRangeJoined(startMonth.atDay(1), endMonth.atEndOfMonth())
            .map { txs ->
                val domainTxs = txs.map { it.toDomain() }
                ((monthsBack - 1).coerceAtLeast(0) downTo 0).map { offset ->
                    val ym = endMonth.minusMonths(offset.toLong())
                    val monthTxs = domainTxs.filter { YearMonth.from(it.date) == ym }
                    MonthlyCashFlow(
                        yearMonth = ym,
                        incomeMinor = monthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor },
                        expenseMinor = monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor },
                    )
                }
            }
    }

    private fun computeCategorySpends(
        transactions: List<TransactionItem>,
        targetMonth: YearMonth,
    ): List<CategorySpend> {
        val currentExpenses = transactions.filter {
            it.type == TransactionType.EXPENSE && YearMonth.from(it.date) == targetMonth && it.categoryId != null
        }
        val totalExpense = currentExpenses.sumOf { it.amountMinor }
        if (totalExpense == 0L) return emptyList()

        val prevMonth = targetMonth.minusMonths(1)
        val prevByCat = transactions
            .filter { it.type == TransactionType.EXPENSE && YearMonth.from(it.date) == prevMonth && it.categoryId != null }
            .groupBy { it.categoryId!! }
            .mapValues { (_, list) -> list.sumOf { it.amountMinor } }

        return currentExpenses
            .groupBy { it.categoryId!! }
            .map { (catId, list) ->
                val first = list.first()
                val spent = list.sumOf { it.amountMinor }
                CategorySpend(
                    categoryId = catId,
                    categoryName = first.categoryName ?: "Other",
                    iconKey = first.categoryIconKey ?: "category",
                    colorHex = first.categoryColorHex ?: 0xFF8A9A90,
                    spentMinor = spent,
                    shareOfExpense = (spent.toDouble() / totalExpense.toDouble()).toFloat(),
                    previousMonthMinor = prevByCat[catId] ?: 0L,
                )
            }
            .sortedByDescending { it.spentMinor }
    }
}
