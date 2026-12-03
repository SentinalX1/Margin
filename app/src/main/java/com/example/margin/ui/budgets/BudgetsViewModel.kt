package com.example.margin.ui.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.margin.AppContainer
import com.example.margin.domain.model.BudgetProgress
import com.example.margin.domain.model.Category
import com.example.margin.domain.model.CategoryType
import com.example.margin.domain.model.UserPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

data class BudgetsUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val budgets: List<BudgetProgress> = emptyList(),
    val availableExpenseCategories: List<Category> = emptyList(),
    val monthsWithBudgets: List<YearMonth> = emptyList(),
    val totalBudgetMinor: Long = 0L,
    val totalSpentMinor: Long = 0L,
    val preferences: UserPreferences = UserPreferences(),
) {
    val totalRemainingMinor: Long get() = totalBudgetMinor - totalSpentMinor
    val totalRatioUsed: Float
        get() = if (totalBudgetMinor <= 0L) 0f else (totalSpentMinor.toDouble() / totalBudgetMinor.toDouble()).toFloat()
}

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetsViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())

    val uiState: StateFlow<BudgetsUiState> = combine(
        selectedMonth,
        selectedMonth.flatMapLatest { ym -> container.budgetRepository.observeBudgetsForMonth(ym) },
        container.categoryRepository.observeActiveByType(CategoryType.EXPENSE),
        container.budgetRepository.observeMonthsWithBudgets(),
        container.preferencesRepository.preferencesFlow,
    ) { ym, budgets, expenseCats, historyMonths, prefs ->
        BudgetsUiState(
            selectedMonth = ym,
            budgets = budgets,
            availableExpenseCategories = expenseCats,
            monthsWithBudgets = historyMonths,
            totalBudgetMinor = budgets.sumOf { it.limitMinor },
            totalSpentMinor = budgets.sumOf { it.spentMinor },
            preferences = prefs,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetsUiState())

    fun previousMonth() {
        selectedMonth.value = selectedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        selectedMonth.value = selectedMonth.value.plusMonths(1)
    }

    fun selectMonth(ym: YearMonth) {
        selectedMonth.value = ym
    }

    fun saveBudget(categoryId: Long, limitMinor: Long) {
        viewModelScope.launch {
            container.budgetRepository.upsertBudget(categoryId, selectedMonth.value, limitMinor)
        }
    }

    fun createCategoryAndSaveBudget(
        categoryName: String,
        iconKey: String,
        colorHex: Long,
        limitMinor: Long,
    ) {
        viewModelScope.launch {
            val catId = container.categoryRepository.createCategory(
                name = categoryName,
                type = CategoryType.EXPENSE,
                iconKey = iconKey,
                colorHex = colorHex,
            )
            container.budgetRepository.upsertBudget(catId, selectedMonth.value, limitMinor)
        }
    }

    fun deleteBudget(budgetId: Long) {
        viewModelScope.launch {
            container.budgetRepository.deleteBudget(budgetId)
        }
    }

    fun copyPreviousMonth() {
        viewModelScope.launch {
            container.budgetRepository.copyFromPreviousMonth(selectedMonth.value)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = BudgetsViewModel(container) as T
    }
}
