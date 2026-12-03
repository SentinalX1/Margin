package com.example.margin.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.margin.AppContainer
import com.example.margin.domain.format.DateFormatter
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.BudgetProgress
import com.example.margin.domain.model.CategorySpend
import com.example.margin.domain.model.MonthlyCashFlow
import com.example.margin.domain.model.MonthlyOverview
import com.example.margin.domain.model.RecapSummary
import com.example.margin.domain.model.UserPreferences
import com.example.margin.ui.components.CategoryDonutChart
import com.example.margin.ui.components.EmptyStateCard
import com.example.margin.ui.components.MarginCard
import com.example.margin.ui.components.MonthlyTrendBarChart
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.tabular
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

data class ReportsUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val overview: MonthlyOverview = MonthlyOverview(YearMonth.now(), 0L, 0L, 0L),
    val categorySpends: List<CategorySpend> = emptyList(),
    val sixMonthTrend: List<MonthlyCashFlow> = emptyList(),
    val budgets: List<BudgetProgress> = emptyList(),
    val recap: RecapSummary? = null,
    val preferences: UserPreferences = UserPreferences(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())

    val uiState: StateFlow<ReportsUiState> = combine(
        selectedMonth,
        selectedMonth.flatMapLatest { ym -> container.reportRepository.observeMonthlyOverview(ym) },
        selectedMonth.flatMapLatest { ym -> container.reportRepository.observeCategorySpendsForMonth(ym) },
        selectedMonth.flatMapLatest { ym -> container.reportRepository.observeCashFlows(6, ym) },
        selectedMonth.flatMapLatest { ym -> container.budgetRepository.observeBudgetsForMonth(ym) },
        combine(selectedMonth, container.preferencesRepository.preferencesFlow) { ym, prefs -> ym to prefs }
            .flatMapLatest { (ym, prefs) -> container.reportRepository.observeRecap(ym, prefs.currencyCode) },
        container.preferencesRepository.preferencesFlow,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        ReportsUiState(
            selectedMonth = values[0] as YearMonth,
            overview = values[1] as MonthlyOverview,
            categorySpends = values[2] as List<CategorySpend>,
            sixMonthTrend = values[3] as List<MonthlyCashFlow>,
            budgets = values[4] as List<BudgetProgress>,
            recap = values[5] as RecapSummary,
            preferences = values[6] as UserPreferences,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportsUiState())

    fun previousMonth() {
        selectedMonth.value = selectedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        selectedMonth.value = selectedMonth.value.plusMonths(1)
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ReportsViewModel(container) as T
    }
}

@Composable
fun ReportsScreen(
    viewModel: ReportsViewModel,
    onBack: () -> Unit,
    onOpenRecap: (YearMonth) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarginThemeTokens.colors
    val currency = state.preferences.currencyCode
    val masked = state.preferences.hideBalances

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                    }
                    Text("Reports", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                }
                Button(
                    onClick = { onOpenRecap(state.selectedMonth) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.secondary, contentColor = colors.onSecondary),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Recap")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = viewModel::previousMonth) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month", tint = colors.textPrimary)
                }
                Text(DateFormatter.formatMonthYear(state.selectedMonth), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                IconButton(onClick = viewModel::nextMonth) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = colors.textPrimary)
                }
            }
        }

        // Income vs Expenses + plain-language explanation
        item {
            MarginCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Income vs Expenses", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Income", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text(MoneyFormatter.format(state.overview.incomeMinor, currency, masked = masked), style = MaterialTheme.typography.titleLarge.tabular(), color = colors.income)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Expenses", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text(MoneyFormatter.format(state.overview.expenseMinor, currency, masked = masked), style = MaterialTheme.typography.titleLarge.tabular(), color = colors.expense)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Net", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Text(
                                text = MoneyFormatter.format(state.overview.netMinor, currency, showPlusSign = true, masked = masked),
                                style = MaterialTheme.typography.titleLarge.tabular(),
                                color = if (state.overview.netMinor >= 0L) colors.primary else colors.coral,
                            )
                        }
                    }
                    state.recap?.let { recap ->
                        Text(recap.shortInsight, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                }
            }
        }

        // 6-month trend
        item {
            MarginCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Monthly trend (6 months)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    MonthlyTrendBarChart(
                        flows = state.sixMonthTrend,
                        currencyCode = currency,
                        hideBalances = masked,
                        showIncomeBars = true,
                    )
                }
            }
        }

        // Spending by category
        item {
            if (state.categorySpends.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.BarChart,
                    title = "No expenses in ${DateFormatter.formatMonthYear(state.selectedMonth)}",
                    subtitle = "Log expenses to view category shares and month-over-month comparisons.",
                )
            } else {
                MarginCard {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("Spending by category", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CategoryDonutChart(
                                categories = state.categorySpends,
                                centerLabel = DateFormatter.formatShortMonth(state.selectedMonth),
                                centerValue = MoneyFormatter.formatCompact(state.overview.expenseMinor, currency, masked),
                            )
                        }
                        state.categorySpends.forEach { cat ->
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(cat.categoryName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text(
                                        text = "${MoneyFormatter.format(cat.spentMinor, currency, masked = masked)} · ${(cat.shareOfExpense * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.bodyMedium.tabular(),
                                        color = colors.textSecondary,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { cat.shareOfExpense.coerceIn(0.02f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                                    color = Color(cat.colorHex),
                                    trackColor = colors.surfaceElevated,
                                    strokeCap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Comparison with previous months
        state.recap?.let { recap ->
            item {
                MarginCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Comparison with prior months", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        recap.notableChanges.forEach { note ->
                            Text("• $note", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                    }
                }
            }
        }

        // Budget performance
        if (state.budgets.isNotEmpty()) {
            item {
                MarginCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Budget performance", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        state.budgets.forEach { b ->
                            val statusColor = when {
                                b.isExceeded -> colors.coral
                                b.isWarning -> colors.warning
                                else -> colors.primary
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(b.category.name, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                                Text(
                                    text = "${b.percentUsed}% (${MoneyFormatter.format(b.spentMinor, currency, masked = masked)} / ${MoneyFormatter.format(b.limitMinor, currency, masked = masked)})",
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                    color = statusColor,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
