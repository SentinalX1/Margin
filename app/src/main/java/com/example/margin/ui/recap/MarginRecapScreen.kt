package com.example.margin.ui.recap

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.margin.domain.model.RecapSummary
import com.example.margin.domain.model.UserPreferences
import com.example.margin.ui.components.CategoryDonutChart
import com.example.margin.ui.components.CategoryIconMapper
import com.example.margin.ui.components.MarginCard
import com.example.margin.ui.components.MonthlyTrendBarChart
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.tabular
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

data class RecapUiState(
    val recap: RecapSummary? = null,
    val preferences: UserPreferences = UserPreferences(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class RecapViewModel(
    private val targetMonth: YearMonth,
    private val container: AppContainer,
) : ViewModel() {

    val uiState: StateFlow<RecapUiState> = combine(
        container.preferencesRepository.preferencesFlow,
        container.preferencesRepository.preferencesFlow.flatMapLatest { prefs ->
            container.reportRepository.observeRecap(targetMonth, prefs.currencyCode)
        },
    ) { prefs, recap ->
        RecapUiState(recap = recap, preferences = prefs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecapUiState())

    class Factory(
        private val targetMonth: YearMonth,
        private val container: AppContainer,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RecapViewModel(targetMonth, container) as T
    }
}

@Composable
fun MarginRecapScreen(
    viewModel: RecapViewModel,
    onClose: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarginThemeTokens.colors
    val recap = state.recap
    val pageCount = 8
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.background,
                        colors.primary.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                        colors.background,
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        if (recap != null) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Story progress segments + close
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        repeat(pageCount) { index ->
                            val filled = index <= pagerState.currentPage
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.5.dp)
                                    .clip(CircleShape)
                                    .background(if (filled) colors.secondary else colors.divider),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Margin Recap · ${DateFormatter.formatMonthYear(recap.yearMonth)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.secondary,
                            )
                        }
                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close recap", tint = colors.textPrimary)
                        }
                    }
                }

                // Story pages + invisible left/right tap zones
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        RecapStoryPage(
                            page = page,
                            recap = recap,
                            currencyCode = state.preferences.currencyCode,
                            hideBalances = state.preferences.hideBalances,
                        )
                    }

                    // Tap left/right edges to navigate stories smoothly
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(0.25f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    if (pagerState.currentPage > 0) {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                    }
                                }
                        )
                        Spacer(modifier = Modifier.weight(0.5f))
                        Box(
                            modifier = Modifier
                                .weight(0.25f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    if (pagerState.currentPage < pageCount - 1) {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                    } else {
                                        onClose()
                                    }
                                }
                        )
                    }
                }

                Text(
                    text = "Swipe or tap edges · ${pagerState.currentPage + 1} of $pageCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun RecapStoryPage(
    page: Int,
    recap: RecapSummary,
    currencyCode: String,
    hideBalances: Boolean,
) {
    val colors = MarginThemeTokens.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        when (page) {
            0 -> {
                Text("Cash flow summary", style = MaterialTheme.typography.labelLarge, color = colors.secondary)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = DateFormatter.formatMonthYear(recap.yearMonth),
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(24.dp))
                MarginCard {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        RecapBigRow("Total income", MoneyFormatter.format(recap.totalIncomeMinor, currencyCode, masked = hideBalances), colors.income)
                        RecapBigRow("Total expenses", MoneyFormatter.format(recap.totalExpenseMinor, currencyCode, masked = hideBalances), colors.expense)
                        RecapBigRow(
                            "Net cash flow",
                            MoneyFormatter.format(recap.netCashFlowMinor, currencyCode, showPlusSign = true, masked = hideBalances),
                            if (recap.netCashFlowMinor >= 0L) colors.primary else colors.coral,
                        )
                    }
                }
            }
            1 -> {
                Text("Spending by category", style = MaterialTheme.typography.labelLarge, color = colors.secondary)
                Spacer(Modifier.height(16.dp))
                if (recap.categorySpends.isEmpty()) {
                    Text("No expense categories recorded this month.", style = MaterialTheme.typography.headlineMedium, color = colors.textSecondary)
                } else {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CategoryDonutChart(
                            categories = recap.categorySpends,
                            centerLabel = "Total spent",
                            centerValue = MoneyFormatter.formatCompact(recap.totalExpenseMinor, currencyCode, hideBalances),
                        )
                    }
                    Spacer(Modifier.height(22.dp))
                    MarginCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            recap.categorySpends.take(5).forEach { cat ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(cat.categoryName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text(
                                        text = "${MoneyFormatter.format(cat.spentMinor, currencyCode, masked = hideBalances)} (${(cat.shareOfExpense * 100f).roundToInt()}%)",
                                        style = MaterialTheme.typography.bodyMedium.tabular(),
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                Text("Top category", style = MaterialTheme.typography.labelLarge, color = colors.secondary)
                Spacer(Modifier.height(12.dp))
                val top = recap.topCategory
                if (top == null) {
                    Text("No spending recorded for this month.", style = MaterialTheme.typography.headlineMedium, color = colors.textSecondary)
                } else {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(top.colorHex).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = CategoryIconMapper.iconFor(top.iconKey),
                            contentDescription = null,
                            tint = Color(top.colorHex),
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(top.categoryName, style = MaterialTheme.typography.displayMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = MoneyFormatter.format(top.spentMinor, currencyCode, masked = hideBalances),
                        style = MaterialTheme.typography.displayLarge.tabular(),
                        color = Color(top.colorHex),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Represented ${(top.shareOfExpense * 100f).roundToInt()}% of all spending in ${DateFormatter.formatShortMonth(recap.yearMonth)}.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                    )
                }
            }
            3 -> {
                Text("Compared to last month", style = MaterialTheme.typography.labelLarge, color = colors.secondary)
                Spacer(Modifier.height(12.dp))
                val prevExp = recap.previousMonthExpenseMinor
                val pct = recap.pctChangeVsPrevMonth
                if (prevExp == null || pct == null) {
                    Text("Not enough prior month data yet", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Keep tracking next month to compare your month-over-month pace.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                    )
                } else {
                    val direction = if (pct > 0) "higher" else "lower"
                    val rounded = abs(pct).roundToInt()
                    Text(
                        text = if (rounded == 0) "Right in line with last month" else "$rounded% $direction than ${DateFormatter.formatShortMonth(recap.yearMonth.minusMonths(1))}",
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.textPrimary,
                    )
                    Spacer(Modifier.height(20.dp))
                    MarginCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            RecapBigRow("This month", MoneyFormatter.format(recap.totalExpenseMinor, currencyCode, masked = hideBalances), colors.textPrimary)
                            RecapBigRow("Last month", MoneyFormatter.format(prevExp, currencyCode, masked = hideBalances), colors.textSecondary)
                        }
                    }
                }
            }
            4 -> {
                Text("Vs 3-month average", style = MaterialTheme.typography.labelLarge, color = colors.secondary)
                Spacer(Modifier.height(12.dp))
                val avg = recap.threeMonthAvgExpenseMinor
                val pct = recap.pctChangeVsThreeMonthAvg
                if (avg == null || pct == null) {
                    Text("Building your baseline", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Once prior months have expenses, Margin compares your spending against your 3-month rolling average.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                    )
                } else {
                    val rounded = abs(pct).roundToInt()
                    val verb = if (pct >= 0) "above" else "below"
                    Text(
                        text = "$rounded% $verb your 3-month average",
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.textPrimary,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = recap.shortInsight,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(18.dp))
                    MarginCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            RecapBigRow("This month", MoneyFormatter.format(recap.totalExpenseMinor, currencyCode, masked = hideBalances), colors.textPrimary)
                            RecapBigRow("3-month average", MoneyFormatter.format(avg, currencyCode, masked = hideBalances), colors.secondary)
                        }
                    }
                }
            }
            5 -> {
                Text("4-month spending trend", style = MaterialTheme.typography.labelLarge, color = colors.secondary)
                Spacer(Modifier.height(12.dp))
                Text("How outflows evolved", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                Spacer(Modifier.height(20.dp))
                MarginCard {
                    MonthlyTrendBarChart(
                        flows = recap.fourMonthTrend,
                        currencyCode = currencyCode,
                        hideBalances = hideBalances,
                        showIncomeBars = false,
                    )
                }
            }
            6 -> {
                Text("Budget performance", style = MaterialTheme.typography.labelLarge, color = colors.secondary)
                Spacer(Modifier.height(12.dp))
                Text(recap.budgetAdherenceSummary, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                if (recap.totalBudgetMinor > 0L) {
                    Spacer(Modifier.height(20.dp))
                    val ratio = (recap.totalExpenseMinor.toDouble() / recap.totalBudgetMinor.toDouble()).toFloat()
                    LinearProgressIndicator(
                        progress = { ratio.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape),
                        color = when {
                            ratio > 1f -> colors.coral
                            ratio >= 0.8f -> colors.warning
                            else -> colors.primary
                        },
                        trackColor = colors.surfaceElevated,
                        strokeCap = StrokeCap.Round,
                    )
                }
            }
            else -> {
                Text("Notable changes", style = MaterialTheme.typography.labelLarge, color = colors.secondary)
                Spacer(Modifier.height(12.dp))
                Text("What stood out", style = MaterialTheme.typography.displayMedium, color = colors.textPrimary)
                Spacer(Modifier.height(20.dp))
                MarginCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        recap.notableChanges.forEach { bullet ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 7.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(colors.secondary),
                                )
                                Text(bullet, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecapBigRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MarginThemeTokens.colors.textSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.tabular().copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
        )
    }
}
