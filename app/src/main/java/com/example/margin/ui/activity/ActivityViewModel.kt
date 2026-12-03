package com.example.margin.ui.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.margin.AppContainer
import com.example.margin.domain.model.Category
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

enum class SortOrder(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
}

data class ActivityFilter(
    val types: Set<TransactionType> = emptySet(),
    val categoryIds: Set<Long> = emptySet(),
    val walletIds: Set<Long> = emptySet(),
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val minAmountMinor: Long? = null,
    val maxAmountMinor: Long? = null,
) {
    val activeCount: Int
        get() = listOf(
            types.isNotEmpty(),
            categoryIds.isNotEmpty(),
            walletIds.isNotEmpty(),
            startDate != null || endDate != null,
            minAmountMinor != null || maxAmountMinor != null,
        ).count { it }
}

data class ActivityUiState(
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.NEWEST,
    val filter: ActivityFilter = ActivityFilter(),
    val groupedTransactions: List<Pair<LocalDate, List<TransactionItem>>> = emptyList(),
    val allCategories: List<Category> = emptyList(),
    val allWallets: List<Wallet> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
)

class ActivityViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val sortOrder = MutableStateFlow(SortOrder.NEWEST)
    private val filter = MutableStateFlow(ActivityFilter())

    val uiState: StateFlow<ActivityUiState> = combine(
        container.transactionRepository.observeAll(),
        container.categoryRepository.observeAll(),
        container.walletRepository.observeAll(),
        container.preferencesRepository.preferencesFlow,
        searchQuery,
        sortOrder,
        filter,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allTxs = values[0] as List<TransactionItem>
        @Suppress("UNCHECKED_CAST")
        val categories = values[1] as List<Category>
        @Suppress("UNCHECKED_CAST")
        val wallets = values[2] as List<Wallet>
        val prefs = values[3] as UserPreferences
        val query = (values[4] as String).trim()
        val sort = values[5] as SortOrder
        val currentFilter = values[6] as ActivityFilter

        val filtered = allTxs.filter { tx ->
            val matchesQuery = query.isEmpty() ||
                tx.description.contains(query, ignoreCase = true) ||
                (tx.categoryName?.contains(query, ignoreCase = true) == true) ||
                tx.walletName.contains(query, ignoreCase = true) ||
                (tx.toWalletName?.contains(query, ignoreCase = true) == true)

            val matchesType = currentFilter.types.isEmpty() || tx.type in currentFilter.types
            val matchesCat = currentFilter.categoryIds.isEmpty() ||
                (tx.categoryId != null && tx.categoryId in currentFilter.categoryIds)
            val matchesWallet = currentFilter.walletIds.isEmpty() ||
                tx.walletId in currentFilter.walletIds ||
                (tx.toWalletId != null && tx.toWalletId in currentFilter.walletIds)
            val matchesStart = currentFilter.startDate == null || !tx.date.isBefore(currentFilter.startDate)
            val matchesEnd = currentFilter.endDate == null || !tx.date.isAfter(currentFilter.endDate)
            val matchesMin = currentFilter.minAmountMinor == null || tx.amountMinor >= currentFilter.minAmountMinor
            val matchesMax = currentFilter.maxAmountMinor == null || tx.amountMinor <= currentFilter.maxAmountMinor

            matchesQuery && matchesType && matchesCat && matchesWallet && matchesStart && matchesEnd && matchesMin && matchesMax
        }

        val sorted = when (sort) {
            SortOrder.NEWEST -> filtered.sortedWith(compareByDescending<TransactionItem> { it.date }.thenByDescending { it.createdAtEpochMs })
            SortOrder.OLDEST -> filtered.sortedWith(compareBy<TransactionItem> { it.date }.thenBy { it.createdAtEpochMs })
        }

        val grouped = sorted.groupBy { it.date }.toList()

        ActivityUiState(
            searchQuery = values[4] as String,
            sortOrder = sort,
            filter = currentFilter,
            groupedTransactions = grouped,
            allCategories = categories.filter { !it.isArchived },
            allWallets = wallets,
            preferences = prefs,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ActivityUiState())

    fun updateSearch(query: String) {
        searchQuery.value = query
    }

    fun toggleSortOrder() {
        sortOrder.value = if (sortOrder.value == SortOrder.NEWEST) SortOrder.OLDEST else SortOrder.NEWEST
    }

    fun applyFilter(newFilter: ActivityFilter) {
        filter.value = newFilter
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            container.transactionRepository.deleteTransaction(id)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ActivityViewModel(container) as T
    }
}
