package com.example.margin.domain.model

import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

data class Wallet(
    val id: Long,
    val name: String,
    val type: WalletType,
    val providerCode: String?,
    val customProviderName: String?,
    val openingBalanceMinor: Long,
    val currentBalanceMinor: Long,
    val style: WalletCardStyle,
    val isArchived: Boolean,
    val sortOrder: Int,
    val createdAtEpochMs: Long,
) {
    val badgeText: String
        get() = when (type) {
            WalletType.CASH -> "CASH"
            WalletType.SAVINGS -> "SAVE"
            WalletType.CUSTOM -> customProviderName?.take(6)?.uppercase()?.ifBlank { "CUSTOM" } ?: "CUSTOM"
            WalletType.BANK -> BankProvider.fromCode(providerCode)?.code
                ?: customProviderName?.take(4)?.uppercase()?.ifBlank { "BANK" }
                ?: "BANK"
            WalletType.MOBILE_MONEY -> when (MobileMoneyProvider.fromCode(providerCode)) {
                MobileMoneyProvider.AIRTEL_MONEY -> "AIRTEL"
                MobileMoneyProvider.TNM_MPAMBA -> "MPAMBA"
                else -> customProviderName?.take(6)?.uppercase()?.ifBlank { "MOBILE" } ?: "MOBILE"
            }
        }

    val subtitleLabel: String
        get() = when (type) {
            WalletType.BANK -> {
                val bank = BankProvider.fromCode(providerCode)
                if (bank == null || bank == BankProvider.CUSTOM) {
                    customProviderName?.takeIf { it.isNotBlank() } ?: "Bank Account"
                } else {
                    bank.displayName
                }
            }
            WalletType.MOBILE_MONEY -> {
                val provider = MobileMoneyProvider.fromCode(providerCode)
                if (provider == null || provider == MobileMoneyProvider.CUSTOM) {
                    customProviderName?.takeIf { it.isNotBlank() } ?: "Mobile Money"
                } else {
                    provider.displayName
                }
            }
            WalletType.SAVINGS -> customProviderName?.takeIf { it.isNotBlank() } ?: "Savings Account"
            WalletType.CASH -> customProviderName?.takeIf { it.isNotBlank() } ?: "Cash Wallet"
            WalletType.CUSTOM -> customProviderName?.takeIf { it.isNotBlank() } ?: "Custom Wallet"
        }

    val roleLabel: String
        get() = when (type) {
            WalletType.BANK -> "Bank Account"
            WalletType.MOBILE_MONEY -> "Mobile Wallet"
            WalletType.SAVINGS -> "Savings Account"
            WalletType.CASH -> "Cash Wallet"
            WalletType.CUSTOM -> "Custom Account"
        }
}

data class Category(
    val id: Long,
    val name: String,
    val type: CategoryType,
    val iconKey: String,
    val colorHex: Long,
    val isDefault: Boolean,
    val isArchived: Boolean,
)

data class TransactionItem(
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

data class BudgetProgress(
    val budgetId: Long,
    val category: Category,
    val yearMonth: YearMonth,
    val limitMinor: Long,
    val spentMinor: Long,
) {
    val remainingMinor: Long get() = limitMinor - spentMinor
    val ratioUsed: Float
        get() = if (limitMinor <= 0L) 0f else (spentMinor.toDouble() / limitMinor.toDouble()).toFloat()
    val percentUsed: Int get() = (ratioUsed * 100f).toInt()
    val isWarning: Boolean get() = ratioUsed >= 0.80f && ratioUsed <= 1.0f
    val isExceeded: Boolean get() = spentMinor > limitMinor
}

data class ReminderItem(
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
) {
    val isIncomingMoney: Boolean
        get() = type == ReminderType.REPAYMENT && repaymentDirection == RepaymentDirection.OWED_TO_ME

    val actionButtonLabel: String
        get() = if (isIncomingMoney) "Mark received" else "Mark paid"
}

data class UserPreferences(
    val userName: String = "",
    val namePromptDismissed: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val currencyCode: String = CurrencyOption.MWK.code,
    val dateFormat: DateFormatOption = DateFormatOption.DMY_SHORT,
    val hideBalances: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val defaultNotificationHour: Int = 9,
    val defaultNotificationMinute: Int = 0,
    val appLockEnabled: Boolean = false,
    val biometricUnlockEnabled: Boolean = false,
    val hasPinSet: Boolean = false,
    val pinHash: String? = null,
    val lockPromptDismissed: Boolean = false,
    val dismissedMajorTag: String = "",
    val dismissedMajorAtMs: Long = 0L,
) {
    val defaultNotificationTime: LocalTime
        get() = LocalTime.of(defaultNotificationHour.coerceIn(0, 23), defaultNotificationMinute.coerceIn(0, 59))

    fun shouldShowMajorUpdate(tagName: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (dismissedMajorTag != tagName) return true
        val elapsedMs = nowMs - dismissedMajorAtMs
        return elapsedMs >= MAJOR_UPDATE_COOLDOWN_MS
    }

    companion object {
        const val MAJOR_UPDATE_COOLDOWN_MS: Long = 24L * 60L * 60L * 1000L
    }
}

data class CategorySpend(
    val categoryId: Long,
    val categoryName: String,
    val iconKey: String,
    val colorHex: Long,
    val spentMinor: Long,
    val shareOfExpense: Float,
    val previousMonthMinor: Long = 0L,
)

data class MonthlyCashFlow(
    val yearMonth: YearMonth,
    val incomeMinor: Long,
    val expenseMinor: Long,
) {
    val netMinor: Long get() = incomeMinor - expenseMinor
}

data class MonthlyOverview(
    val yearMonth: YearMonth,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val totalBudgetMinor: Long,
) {
    val netMinor: Long get() = incomeMinor - expenseMinor
    val remainingBudgetMinor: Long get() = totalBudgetMinor - expenseMinor
    val budgetRatioUsed: Float
        get() = if (totalBudgetMinor <= 0L) 0f else (expenseMinor.toDouble() / totalBudgetMinor.toDouble()).toFloat()
}

data class RecapSummary(
    val yearMonth: YearMonth,
    val totalIncomeMinor: Long,
    val totalExpenseMinor: Long,
    val netCashFlowMinor: Long,
    val previousMonthExpenseMinor: Long?,
    val previousMonthIncomeMinor: Long?,
    val threeMonthAvgExpenseMinor: Long?,
    val pctChangeVsPrevMonth: Double?,
    val pctChangeVsThreeMonthAvg: Double?,
    val categorySpends: List<CategorySpend>,
    val topCategory: CategorySpend?,
    val fourMonthTrend: List<MonthlyCashFlow>,
    val totalBudgetMinor: Long,
    val budgetAdherenceSummary: String,
    val shortInsight: String,
    val notableChanges: List<String>,
)
