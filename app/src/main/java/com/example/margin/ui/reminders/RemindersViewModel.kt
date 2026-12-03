package com.example.margin.ui.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.margin.AppContainer
import com.example.margin.domain.model.RecurrenceType
import com.example.margin.domain.model.ReminderItem
import com.example.margin.domain.model.ReminderStatus
import com.example.margin.domain.model.ReminderType
import com.example.margin.domain.model.RepaymentDirection
import com.example.margin.domain.model.UserPreferences
import com.example.margin.domain.model.Wallet
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class RemindersUiState(
    val activeReminders: List<ReminderItem> = emptyList(),
    val completedReminders: List<ReminderItem> = emptyList(),
    val activeWallets: List<Wallet> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
)

class RemindersViewModel(
    private val container: AppContainer,
) : ViewModel() {

    val uiState: StateFlow<RemindersUiState> = combine(
        container.reminderRepository.observeAll(),
        container.walletRepository.observeActive(),
        container.preferencesRepository.preferencesFlow,
    ) { reminders, wallets, prefs ->
        RemindersUiState(
            activeReminders = reminders.filter { it.status == ReminderStatus.ACTIVE },
            completedReminders = reminders.filter { it.status == ReminderStatus.COMPLETED },
            activeWallets = wallets,
            preferences = prefs,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RemindersUiState())

    fun saveReminder(
        id: Long?,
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
    ) {
        viewModelScope.launch {
            container.reminderRepository.saveReminder(
                id = id,
                type = type,
                repaymentDirection = repaymentDirection,
                title = title,
                amountMinor = amountMinor,
                description = description,
                dueDate = dueDate,
                notificationTime = notificationTime,
                walletId = walletId,
                recurrence = recurrence,
                customIntervalDays = customIntervalDays,
                recurrenceEndDate = recurrenceEndDate,
            )
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            container.reminderRepository.deleteReminder(id)
        }
    }

    fun completeReminder(id: Long, recordTransaction: Boolean, walletId: Long?) {
        viewModelScope.launch {
            container.reminderRepository.completeReminder(id, recordTransaction, walletId)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = RemindersViewModel(container) as T
    }
}
