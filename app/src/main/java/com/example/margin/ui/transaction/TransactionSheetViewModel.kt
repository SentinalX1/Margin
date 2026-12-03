package com.example.margin.ui.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.margin.AppContainer
import com.example.margin.domain.model.Category
import com.example.margin.domain.model.CategoryType
import com.example.margin.domain.model.TransactionType
import com.example.margin.domain.model.UserPreferences
import com.example.margin.domain.model.Wallet
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TransactionSheetData(
    val activeWallets: List<Wallet> = emptyList(),
    val expenseCategories: List<Category> = emptyList(),
    val incomeCategories: List<Category> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
)

class TransactionSheetViewModel(
    private val container: AppContainer,
) : ViewModel() {

    val data: StateFlow<TransactionSheetData> = combine(
        container.walletRepository.observeActive(),
        container.categoryRepository.observeActiveByType(CategoryType.EXPENSE),
        container.categoryRepository.observeActiveByType(CategoryType.INCOME),
        container.preferencesRepository.preferencesFlow,
    ) { wallets, expCats, incCats, prefs ->
        TransactionSheetData(
            activeWallets = wallets,
            expenseCategories = expCats,
            incomeCategories = incCats,
            preferences = prefs,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionSheetData())

    fun createInlineCategory(
        name: String,
        type: CategoryType,
        iconKey: String,
        colorHex: Long,
        onCreated: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val id = container.categoryRepository.createCategory(name, type, iconKey, colorHex)
            onCreated(id)
        }
    }

    fun saveTransaction(
        existingId: Long?,
        type: TransactionType,
        amountMinor: Long,
        walletId: Long,
        toWalletId: Long?,
        categoryId: Long?,
        description: String,
        date: LocalDate,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            container.transactionRepository.saveTransaction(
                id = existingId,
                type = type,
                amountMinor = amountMinor,
                walletId = walletId,
                toWalletId = toWalletId,
                categoryId = categoryId,
                description = description,
                date = date,
            )
            onDone()
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TransactionSheetViewModel(container) as T
    }
}
