package com.example.margin.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.margin.AppContainer
import com.example.margin.domain.model.ReminderItem
import com.example.margin.domain.model.ReminderStatus
import com.example.margin.domain.model.ReminderType
import com.example.margin.domain.model.RepaymentDirection
import com.example.margin.domain.model.TransactionItem
import com.example.margin.domain.model.TransactionType
import com.example.margin.domain.model.UserPreferences
import com.example.margin.domain.model.Wallet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class DayMarkers(
    val hasIncome: Boolean = false,
    val hasExpense: Boolean = false,
    val hasReminder: Boolean = false,
)

data class CalendarUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val today: LocalDate = LocalDate.now(),
    val markersByDate: Map<LocalDate, DayMarkers> = emptyMap(),
    val selectedDayIncomeMinor: Long = 0L,
    val selectedDayExpenseMinor: Long = 0L,
    val selectedDayTransactions: List<TransactionItem> = emptyList(),
    val selectedDayPaymentsDue: List<ReminderItem> = emptyList(),
    val selectedDayExpectedRepayments: List<ReminderItem> = emptyList(),
    val activeWallets: List<Wallet> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
) {
    val selectedDayNetMinor: Long get() = selectedDayIncomeMinor - selectedDayExpenseMinor
}

class CalendarViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val currentMonth = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<CalendarUiState> = combine(
        currentMonth,
        selectedDate,
        container.transactionRepository.observeAll(),
        container.reminderRepository.observeAll(),
        container.walletRepository.observeActive(),
        container.preferencesRepository.preferencesFlow,
    ) { values ->
        val month = values[0] as YearMonth
        val day = values[1] as LocalDate
        @Suppress("UNCHECKED_CAST")
        val txs = values[2] as List<TransactionItem>
        @Suppress("UNCHECKED_CAST")
        val reminders = values[3] as List<ReminderItem>
        @Suppress("UNCHECKED_CAST")
        val wallets = values[4] as List<Wallet>
        val prefs = values[5] as UserPreferences

        val activeReminders = reminders.filter { it.status == ReminderStatus.ACTIVE }

        val monthTxs = txs.filter { YearMonth.from(it.date) == month }
        val monthReminders = activeReminders.filter { YearMonth.from(it.dueDate) == month }

        val markerDates = (monthTxs.map { it.date } + monthReminders.map { it.dueDate }).toSet()
        val markers = markerDates.associateWith { d ->
            val dTxs = monthTxs.filter { it.date == d }
            DayMarkers(
                hasIncome = dTxs.any { it.type == TransactionType.INCOME },
                hasExpense = dTxs.any { it.type == TransactionType.EXPENSE },
                hasReminder = monthReminders.any { it.dueDate == d },
            )
        }

        val dayTxs = txs.filter { it.date == day }
        val dayReminders = activeReminders.filter { it.dueDate == day }

        val paymentsDue = dayReminders.filter {
            it.type == ReminderType.PAYMENT ||
                (it.type == ReminderType.REPAYMENT && it.repaymentDirection == RepaymentDirection.I_OWE)
        }
        val expectedRepayments = dayReminders.filter {
            it.type == ReminderType.REPAYMENT && it.repaymentDirection == RepaymentDirection.OWED_TO_ME
        }

        CalendarUiState(
            currentMonth = month,
            selectedDate = day,
            today = LocalDate.now(),
            markersByDate = markers,
            selectedDayIncomeMinor = dayTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor },
            selectedDayExpenseMinor = dayTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor },
            selectedDayTransactions = dayTxs,
            selectedDayPaymentsDue = paymentsDue,
            selectedDayExpectedRepayments = expectedRepayments,
            activeWallets = wallets,
            preferences = prefs,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarUiState())

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        currentMonth.value = YearMonth.from(date)
    }

    fun previousMonth() {
        val next = currentMonth.value.minusMonths(1)
        currentMonth.value = next
        selectedDate.value = next.atDay(1)
    }

    fun nextMonth() {
        val next = currentMonth.value.plusMonths(1)
        currentMonth.value = next
        selectedDate.value = next.atDay(1)
    }

    fun jumpToMonth(yearMonth: YearMonth) {
        currentMonth.value = yearMonth
        selectedDate.value = yearMonth.atDay(1)
    }

    fun jumpToToday() {
        val today = LocalDate.now()
        currentMonth.value = YearMonth.from(today)
        selectedDate.value = today
    }

    fun completeReminder(reminderId: Long, recordTransaction: Boolean, walletId: Long?) {
        viewModelScope.launch {
            container.reminderRepository.completeReminder(reminderId, recordTransaction, walletId)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = CalendarViewModel(container) as T
    }
}
