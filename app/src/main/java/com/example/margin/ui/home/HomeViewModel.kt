package com.example.margin.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.margin.AppContainer
import com.example.margin.domain.model.CategorySpend
import com.example.margin.domain.model.MonthlyOverview
import com.example.margin.domain.model.RecapSummary
import com.example.margin.domain.model.ReminderItem
import com.example.margin.domain.model.TransactionItem
import com.example.margin.domain.model.UserPreferences
import com.example.margin.domain.model.Wallet
import com.example.margin.domain.usecase.RecapGenerator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class HomeUiState(
    val today: LocalDate = LocalDate.now(),
    val totalBalanceMinor: Long = 0L,
    val activeWallets: List<Wallet> = emptyList(),
    val monthlyOverview: MonthlyOverview = MonthlyOverview(YearMonth.now(), 0L, 0L, 0L),
    val recapCard: RecapSummary? = null,
    val topCategorySpends: List<CategorySpend> = emptyList(),
    val upcomingReminders: List<ReminderItem> = emptyList(),
    val recentTransactions: List<TransactionItem> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
)

class HomeViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val currentMonth = YearMonth.now()
    private val activeRecapMonth = RecapGenerator.activeHomeRecapMonth(LocalDate.now())

    @Suppress("OPT_IN_USAGE")
    private val recapFlow: Flow<RecapSummary?> = container.preferencesRepository.preferencesFlow
        .flatMapLatest { prefs ->
            if (activeRecapMonth == null) {
                flowOf(null)
            } else {
                container.reportRepository.observeRecap(activeRecapMonth, prefs.currencyCode)
            }
        }

    val uiState: StateFlow<HomeUiState> = combine(
        container.walletRepository.observeActive(),
        container.reportRepository.observeMonthlyOverview(currentMonth),
        container.reportRepository.observeCategorySpendsForMonth(currentMonth),
        container.reminderRepository.observeUpcomingActive(),
        container.transactionRepository.observeAll(),
        container.preferencesRepository.preferencesFlow,
        recapFlow,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val wallets = values[0] as List<Wallet>
        val overview = values[1] as MonthlyOverview
        @Suppress("UNCHECKED_CAST")
        val categorySpends = values[2] as List<CategorySpend>
        @Suppress("UNCHECKED_CAST")
        val reminders = values[3] as List<ReminderItem>
        @Suppress("UNCHECKED_CAST")
        val transactions = values[4] as List<TransactionItem>
        val prefs = values[5] as UserPreferences
        val recap = values[6] as RecapSummary?

        val visibleRecap = recap?.takeIf { it.totalExpenseMinor > 0L || it.totalIncomeMinor > 0L }

        HomeUiState(
            today = LocalDate.now(),
            totalBalanceMinor = wallets.sumOf { it.currentBalanceMinor },
            activeWallets = wallets,
            monthlyOverview = overview,
            recapCard = visibleRecap,
            topCategorySpends = categorySpends.take(4),
            upcomingReminders = reminders.take(3),
            recentTransactions = transactions.take(5),
            preferences = prefs,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun toggleHideBalances() {
        viewModelScope.launch {
            container.preferencesRepository.toggleHideBalances()
        }
    }

    fun completeReminder(reminderId: Long, recordTransaction: Boolean, walletId: Long?) {
        viewModelScope.launch {
            container.reminderRepository.completeReminder(
                reminderId = reminderId,
                recordTransaction = recordTransaction,
                overrideWalletId = walletId,
            )
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(container) as T
    }
}
